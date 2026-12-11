package dev.ukorganizer.device

import dev.ukorganizer.root.RootManager
import java.util.Base64

object LanguageOverrides {
    const val NAMESPACE = "device_personalization_services"
    const val BUNDLE = "SmartNotification__bundle_supported_languages"
    const val SUPPORTED = "SmartNotification__supported_languages"
    const val SUMMARIES = "SmartNotification__summaries_supported_languages"
    private val ukField = byteArrayOf(0x0a, 0x02, 0x75, 0x6b)

    fun addUkrainian(encoded: String): String {
        val bytes = decode(encoded)
        var i = 0
        var hasUk = false
        while (i < bytes.size) {
            val start = i
            val key = readVarint(bytes, i).also { i = it.next }
            require(key.value ushr 3 != 0L) { "invalid field" }
            val wire = (key.value and 7).toInt()
            when (wire) {
                0 -> i = readVarint(bytes, i).next
                1 -> { i += 8; require(i <= bytes.size) }
                2 -> {
                    val length = readVarint(bytes, i).also { i = it.next }.value
                    require(length in 0..Int.MAX_VALUE && length <= bytes.size - i)
                    if ((key.value ushr 3) == 1L && bytes.copyOfRange(i, i + length.toInt()).contentEquals("uk".toByteArray())) hasUk = true
                    i += length.toInt()
                }
                5 -> { i += 4; require(i <= bytes.size) }
                else -> throw IllegalArgumentException("unsupported protobuf wire type")
            }
            require(i > start)
        }
        return if (hasUk) encoded else encode(bytes + ukField)
    }

    fun hasUkrainian(encoded: String): Boolean = addUkrainian(encoded) == encoded
    fun isValid(encoded: String): Boolean = runCatching { addUkrainian(encoded); true }.getOrDefault(false)

    private fun decode(value: String): ByteArray {
        require(value.isNotBlank())
        val normalized = value + "=".repeat((4 - value.length % 4) % 4)
        return runCatching { Base64.getDecoder().decode(normalized) }
            .getOrElse { throw IllegalArgumentException("invalid base64", it) }
    }
    private fun encode(value: ByteArray): String = Base64.getEncoder().withoutPadding().encodeToString(value)
    private data class Varint(val value: Long, val next: Int)
    private fun readVarint(bytes: ByteArray, start: Int): Varint {
        var result = 0L; var shift = 0; var i = start
        while (i < bytes.size && shift < 64) {
            val b = bytes[i++].toInt() and 0xff
            result = result or ((b and 0x7f).toLong() shl shift)
            if (b and 0x80 == 0) return Varint(result, i)
            shift += 7
        }
        throw IllegalArgumentException("invalid varint")
    }
}

class DeviceConfigManager(private val root: RootManager) {
    data class Value(val key: String, val value: String?, val localOverride: Boolean, val error: String? = null)
    data class ApplyResult(val success: Boolean, val changed: List<String>, val error: String? = null)

    fun read(key: String): Value {
        val get = root.execute(listOf("device_config", "get", LanguageOverrides.NAMESPACE, key))
        val list = root.execute(listOf("device_config", "list_local_overrides"))
        val value = get.stdout.trim().takeIf { it.isNotEmpty() && it != "null" }
        return Value(key, value, list.stdout.lineSequence().any { it.contains("${LanguageOverrides.NAMESPACE} $key=") }, get.stderr.trim().takeIf { get.exitCode != 0 })
    }

    fun applyUkrainian(keys: List<String>): ApplyResult {
        val before = keys.associateWith(::read)
        val changed = mutableListOf<String>()
        return try {
            keys.forEach { key ->
                val old = before.getValue(key).value ?: error("missing value for $key")
                require(LanguageOverrides.isValid(old)) { "invalid protobuf/base64: $key" }
                val next = if (key == LanguageOverrides.BUNDLE || key == LanguageOverrides.SUMMARIES) LanguageOverrides.addUkrainian(old) else old
                if (next == old) return@forEach
                val result = root.execute(listOf("device_config", "override", LanguageOverrides.NAMESPACE, key, next))
                require(result.exitCode == 0) { result.stderr.ifBlank { "override failed: $key" } }
                require(read(key).value == next) { "verification failed: $key" }
                changed += key
            }
            ApplyResult(true, changed)
        } catch (e: Exception) {
            changed.asReversed().forEach { key -> before[key]?.value?.let { root.execute(listOf("device_config", "override", LanguageOverrides.NAMESPACE, key, it)) } }
            ApplyResult(false, changed, e.message)
        }
    }

    fun clearOverride(key: String): Boolean = root.execute(listOf("device_config", "clear_override", LanguageOverrides.NAMESPACE, key)).exitCode == 0
}
