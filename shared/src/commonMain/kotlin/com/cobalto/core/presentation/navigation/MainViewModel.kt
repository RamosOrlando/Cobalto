package com.cobalto.core.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cobalto.core.common.util.getCurrentIsoDate
import com.cobalto.core.domain.util.ResultState
import com.cobalto.features.auth.domain.repository.AuthRepository
import com.cobalto.features.user.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.daysUntil

data class UserHeaderState(
    val fullName: String = "",
    val roleName: String = "",
    val email: String = "",
    val planName: String = "",
    val daysRemaining: Int = -999
)

class MainViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _userHeaderState = MutableStateFlow(UserHeaderState())
    val userHeaderState = _userHeaderState.asStateFlow()

    private val _quoteModeEnabled = MutableStateFlow(false)
    val quoteModeEnabled = _quoteModeEnabled.asStateFlow()

    private var syncJob: Job? = null

    init {
        observeUserSession()
    }

    fun toggleQuoteMode() {
        _quoteModeEnabled.update { !it }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeUserSession() {
        authRepository.getUserIdFlow()
            .distinctUntilChanged()
            .flatMapLatest { userId ->
                syncJob?.cancel()
                println("MainViewModel: User session changed: $userId")
                if (userId == null) {
                    _userHeaderState.value = UserHeaderState()
                    flowOf(UserHeaderState())
                } else {
                    val authEmail = authRepository.getCurrentUserEmail() ?: ""
                    _userHeaderState.value = UserHeaderState(email = authEmail)

                    // Sync in strict FK dependency order: metadata -> user -> subscription history
                    syncJob = viewModelScope.launch {
                        userRepository.syncUserSessionData(userId)
                    }

                    combine(
                        userRepository.getUserFlow(userId),
                        userRepository.getRolesFlow(),
                        userRepository.getSubscriptionHistoryFlow(userId),
                        userRepository.getActivePlansFlow()
                    ) { userRes, rolesRes, subsRes, plansRes ->
                        val currentEmail = authRepository.getCurrentUserEmail() ?: authEmail
                        if (userRes is ResultState.Success && rolesRes is ResultState.Success &&
                            subsRes is ResultState.Success && plansRes is ResultState.Success
                        ) {
                            val user = userRes.data
                            val roles = rolesRes.data
                            val subs = subsRes.data
                            val plans = plansRes.data

                            if (user != null) {
                                val role = roles.find { it.roleId == user.roleId }
                                val latestSub = subs.maxByOrNull { it.startDate }
                                val plan = latestSub?.let { sub ->
                                    plans.find { it.planId == sub.planId }
                                }

                                val daysRemaining = latestSub?.let { sub ->
                                    try {
                                        val now = Instant.parse(getCurrentIsoDate())
                                            .toLocalDateTime(TimeZone.currentSystemDefault()).date
                                        val end = LocalDate.parse(sub.endDate.substringBefore("T"))
                                        now.daysUntil(end)
                                    } catch (e: Exception) {
                                        -1
                                    }
                                } ?: -999

                                UserHeaderState(
                                    fullName = "${user.name} ${user.lastName}".trim(),
                                    roleName = role?.name ?: "Usuario",
                                    email = user.email.ifBlank { currentEmail },
                                    planName = plan?.name ?: if (latestSub != null) "Plan #${latestSub.planId}" else "Sin Plan",
                                    daysRemaining = daysRemaining
                                )
                            } else {
                                UserHeaderState(
                                    email = currentEmail,
                                    planName = "Sin Plan",
                                    daysRemaining = -999
                                )
                            }
                        } else {
                            null
                        }
                    }.filterNotNull()
                }
            }
            .onEach { newState ->
                _userHeaderState.value = newState
            }
            .launchIn(viewModelScope)
    }
}
