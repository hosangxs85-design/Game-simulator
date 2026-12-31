package com.example.engine

import com.example.model.VmBridgeEvent
import com.example.model.VmUrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class VmGatewayCallResult(
    val ok: Boolean,
    val statusCode: Int? = null,
    val latencyMs: Int? = null,
    val bodySnippet: String? = null,
    val errorMessage: String? = null,
)

/**
 * Real HTTP gateway client for external Linux VM controllers (noVNC / KasmVNC / custom QEMU-KVM gateway).
 * Never mocks a running VM — unreachable or unconfigured endpoints are reported transparently.
 */
object VmGatewayClient {
    private const val CONNECT_TIMEOUT_MS = 4500
    private const val READ_TIMEOUT_MS = 5000

    suspend fun probeEndpoint(rawBaseUrl: String, appendStatusPath: Boolean = false): VmGatewayCallResult =
        withContext(Dispatchers.IO) {
            val base = VmUrlValidator.normalizeAndValidateHttpUrl(rawBaseUrl)
                ?: return@withContext VmGatewayCallResult(
                    ok = false,
                    errorMessage = "URL không hợp lệ (chỉ hỗ trợ http:// hoặc https://)",
                )
            val targetUrl = if (appendStatusPath) {
                base.trimEnd('/') + "/status"
            } else {
                base
            }
            val startNs = System.nanoTime()
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/json, text/html, */*")
                }
                val code = conn.responseCode
                val latency = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                val stream = if (code in 200..399) conn.inputStream else conn.errorStream
                val snippet = stream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                        reader.readText().take(240).replace('\n', ' ').trim()
                    }
                }
                VmGatewayCallResult(
                    ok = code in 200..399,
                    statusCode = code,
                    latencyMs = latency,
                    bodySnippet = snippet?.ifBlank { null },
                    errorMessage = if (code in 200..399) null else "Máy chủ phản hồi HTTP $code",
                )
            } catch (e: Throwable) {
                val latency = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                VmGatewayCallResult(
                    ok = false,
                    latencyMs = latency,
                    errorMessage = e.message?.take(140) ?: "Không thể kết nối tới Gateway",
                )
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun sendPowerAction(rawControlApiUrl: String, action: String): VmGatewayCallResult =
        withContext(Dispatchers.IO) {
            val base = VmUrlValidator.normalizeAndValidateHttpUrl(rawControlApiUrl)
                ?: return@withContext VmGatewayCallResult(
                    ok = false,
                    errorMessage = "Chưa cấu hình Control API URL hợp lệ",
                )
            val safeAction = when (action.lowercase()) {
                "start", "stop", "restart" -> action.lowercase()
                else -> return@withContext VmGatewayCallResult(ok = false, errorMessage = "Hành động nguồn không hợp lệ")
            }
            postJson(
                targetUrl = "${base.trimEnd('/')}/power/$safeAction",
                jsonBody = """{"source":"devos-room-bridge","action":"$safeAction"}""",
            )
        }

    suspend fun sendBridgeEvent(rawControlApiUrl: String, event: VmBridgeEvent): VmGatewayCallResult =
        withContext(Dispatchers.IO) {
            val base = VmUrlValidator.normalizeAndValidateHttpUrl(rawControlApiUrl)
                ?: return@withContext VmGatewayCallResult(
                    ok = false,
                    errorMessage = "Chưa cấu hình Control API URL",
                )
            postJson(
                targetUrl = "${base.trimEnd('/')}/bridge/events",
                jsonBody = event.toJsonString(),
            )
        }

    private fun postJson(targetUrl: String, jsonBody: String): VmGatewayCallResult {
        val startNs = System.nanoTime()
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = conn.responseCode
            val latency = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val snippet = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText().take(200).replace('\n', ' ').trim()
                }
            }
            VmGatewayCallResult(
                ok = code in 200..399,
                statusCode = code,
                latencyMs = latency,
                bodySnippet = snippet?.ifBlank { null },
                errorMessage = if (code in 200..399) null else "HTTP $code",
            )
        } catch (e: Throwable) {
            val latency = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            VmGatewayCallResult(
                ok = false,
                latencyMs = latency,
                errorMessage = e.message?.take(120) ?: "Không gửi được sự kiện tới Gateway",
            )
        } finally {
            conn?.disconnect()
        }
    }
}
