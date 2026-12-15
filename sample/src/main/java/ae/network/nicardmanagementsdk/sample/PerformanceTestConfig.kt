package ae.network.nicardmanagementsdk.sample

import org.json.JSONObject
import java.io.File

data class PerformanceTestConfig(
    val rootUrl: String,
    val bankCode: String,
    val cardIdentifierId: String,
    val cardIdentifierType: String,
    val token: String,
) {
    companion object {
        fun fromPath(path: String?): PerformanceTestConfig? {
            if (path.isNullOrBlank()) {
                return null
            }
            val file = File(path)
            if (!file.isFile) {
                return null
            }
            return fromJson(file.readText(Charsets.UTF_8))
        }

        private fun fromJson(data: String): PerformanceTestConfig {
            val json = try {
                JSONObject(data)
            } catch (error: Exception) {
                throw IllegalArgumentException("Invalid performance configuration payload", error)
            }

            fun required(name: String): String = json.optString(name).trim().also {
                require(it.isNotEmpty()) { "Performance configuration is missing '$name'" }
            }

            return PerformanceTestConfig(
                rootUrl = required("rootUrl"),
                bankCode = required("bankCode"),
                cardIdentifierId = required("cardIdentifierId"),
                cardIdentifierType = required("cardIdentifierType"),
                token = required("token"),
            )
        }
    }
}
