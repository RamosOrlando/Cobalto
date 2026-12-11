package com.cobalto.core.common.util.excel

internal actual fun buildZipArchive(entries: List<Pair<String, ByteArray>>): ByteArray {
    val body = ByteBuffer()
    val centralDir = ByteBuffer()

    entries.forEach { (name, data) ->
        val nameBytes = name.encodeToByteArray()
        val crc = crc32(data)
        val localHeaderOffset = body.size

        // Local file header (PK\x03\x04)
        body.writeIntLE(0x04034B50)
        body.writeShortLE(20) // version needed to extract
        body.writeShortLE(0x0800) // UTF-8 filename flag
        body.writeShortLE(0) // STORE (uncompressed)
        body.writeShortLE(0) // mod time
        body.writeShortLE(0) // mod date
        body.writeIntLE(crc)
        body.writeIntLE(data.size)
        body.writeIntLE(data.size)
        body.writeShortLE(nameBytes.size)
        body.writeShortLE(0) // extra field length
        body.writeBytes(nameBytes)
        body.writeBytes(data)

        // Central directory header (PK\x01\x02)
        centralDir.writeIntLE(0x02014B50)
        centralDir.writeShortLE(20) // version made by
        centralDir.writeShortLE(20) // version needed
        centralDir.writeShortLE(0x0800) // UTF-8 filename flag
        centralDir.writeShortLE(0) // STORE
        centralDir.writeShortLE(0) // mod time
        centralDir.writeShortLE(0) // mod date
        centralDir.writeIntLE(crc)
        centralDir.writeIntLE(data.size)
        centralDir.writeIntLE(data.size)
        centralDir.writeShortLE(nameBytes.size)
        centralDir.writeShortLE(0) // extra field length
        centralDir.writeShortLE(0) // file comment length
        centralDir.writeShortLE(0) // disk number start
        centralDir.writeShortLE(0) // internal file attributes
        centralDir.writeIntLE(0) // external file attributes
        centralDir.writeIntLE(localHeaderOffset)
        centralDir.writeBytes(nameBytes)
    }

    val centralDirOffset = body.size
    val centralDirBytes = centralDir.toByteArray()
    body.writeBytes(centralDirBytes)

    // End of central directory record (PK\x05\x06)
    body.writeIntLE(0x06054B50)
    body.writeShortLE(0) // disk number
    body.writeShortLE(0) // start disk
    body.writeShortLE(entries.size)
    body.writeShortLE(entries.size)
    body.writeIntLE(centralDirBytes.size)
    body.writeIntLE(centralDirOffset)
    body.writeShortLE(0) // comment length

    return body.toByteArray()
}

private val crc32Table: IntArray = IntArray(256) { i ->
    var c = i
    repeat(8) {
        c = if ((c and 1) != 0) {
            (c ushr 1) xor 0xEDB88320.toInt()
        } else {
            c ushr 1
        }
    }
    c
}

private fun crc32(bytes: ByteArray): Int {
    var crc = -1
    for (b in bytes) {
        val index = (crc xor (b.toInt() and 0xFF)) and 0xFF
        crc = (crc ushr 8) xor crc32Table[index]
    }
    return crc.inv()
}

private class ByteBuffer(initialCapacity: Int = 4096) {
    private var buffer = ByteArray(initialCapacity)
    var size: Int = 0
        private set

    fun writeBytes(bytes: ByteArray) {
        ensureCapacity(size + bytes.size)
        bytes.copyInto(buffer, destinationOffset = size)
        size += bytes.size
    }

    fun writeShortLE(value: Int) {
        ensureCapacity(size + 2)
        buffer[size++] = (value and 0xFF).toByte()
        buffer[size++] = ((value ushr 8) and 0xFF).toByte()
    }

    fun writeIntLE(value: Int) {
        ensureCapacity(size + 4)
        buffer[size++] = (value and 0xFF).toByte()
        buffer[size++] = ((value ushr 8) and 0xFF).toByte()
        buffer[size++] = ((value ushr 16) and 0xFF).toByte()
        buffer[size++] = ((value ushr 24) and 0xFF).toByte()
    }

    fun toByteArray(): ByteArray = buffer.copyOf(size)

    private fun ensureCapacity(required: Int) {
        if (required <= buffer.size) return
        var newCapacity = buffer.size * 2
        while (newCapacity < required) {
            newCapacity *= 2
        }
        buffer = buffer.copyOf(newCapacity)
    }
}
