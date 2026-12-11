package com.cobalto.core.common.util.excel

internal expect fun buildZipArchive(entries: List<Pair<String, ByteArray>>): ByteArray
