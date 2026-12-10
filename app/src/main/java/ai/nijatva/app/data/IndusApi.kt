package ai.nijatva.app.data

import com.nijatva.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Settings for the optional "Indus AI" answer backend.
 *
 * Leave both values empty in gradle.properties to keep the app on the built-in
 * demo.  Fill them in, and adapt [IndusApiClient] to the real Indus AI request
 * and response format, to route answers through the API instead.
 *
 * Both values end up inside the installed app, so do not build a public release
 * with a production secret here; use a proxy service instead.
 */
data class IndusApiConfig(
    val baseUrl: String = BuildConfig.INDUS_API_BASE_URL,
    val apiKey: String = BuildConfig.INDUS_API_KEY,
    val model: String = "",
) {
    val isConfigured: Boolean get() = baseUrl.isNotBlank()
}

/** An error from the configured Indus AI endpoint. */
class IndusApiException(message: String) : Exception(message)

/**
 * Minimal HTTP client for an OpenAI-style chat completion endpoint:
 *
 * ```
 * POST {baseUrl}
 * {"model": "<model id>", "messages": [{"role": "user", "content": "..."}]}
 * ```
 *
 * The answer is read from `choices[0].message.content`.
 * Rebuild this class against the real Indus AI API if the format differs; the
 * rest of the app only sees blocks.
 */
class IndusApiClient(private val config: IndusApiConfig) {

    suspend fun complete(request: ReplyRequest): String = withContext(Dispatchers.IO) {
        post(buildBody(request))
    }

    private fun buildBody(request: ReplyRequest): JSONObject {
        val messages = JSONArray()
        if (request.gem != null && request.gem.instructions.isNotBlank()) {
            messages.put(JSONObject().apply { put("role", "system"); put("content", request.gem.instructions) })
        }
        messages.put(JSONObject().apply { put("role", "user"); put("content", request.prompt) })
        return JSONObject().apply {
            put("model", if (model.isNotBlank()) model else request.model.id)
            put("messages", messages)
        }
    }

    private fun post(body: JSONObject): String {
        val connection = try {
            URL(config.baseUrl).openConnection() as HttpURLConnection
        } catch (e: Exception) {
            throw IndusApiException("Invalid endpoint URL (${e.message}).")
        }

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 60000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            if (config.apiKey.isNotBlank()) {
                connection.setRequestProperty("Authorization", "Bearer ${config.apiKey}")
            }

            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val statusCode = connection.responseCode
            val text = if (statusCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }

            if (statusCode !in 200..299) {
                throw IndusApiException("HTTP $statusCode${if (text.isBlank()) "." else ": ${text.take(300)}"}")
            }

            val json = try {
                JSONObject(text)
            } catch (e: Exception) {
                throw IndusApiException("The response was not valid JSON.")
            }

            val choices = json.optJSONArray("choices")
                ?: throw IndusApiException("The response did not contain 'choices'.")
            if (choices.length() == 0) throw IndusApiException("The response did not contain an answer.")
            val message = choices.getJSONObject(0).optJSONObject("message")
                ?: throw IndusApiException("The response did not contain a message.")
            val content = message.optString("content")
            if (content.isBlank()) throw IndusApiException("The response came back empty.")
            content
        } catch (e: IndusApiException) {
            throw e
        } catch (e: IOException) {
            throw IndusApiException("The request failed (${e.message ?: e.javaClass.simpleName}).")
        } catch (e: Exception) {
            throw IndusApiException("The request failed (${e.message ?: e.javaClass.simpleName}).")
        } finally {
            connection.disconnect()
        }
    }
}
