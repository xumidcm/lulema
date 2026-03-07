package com.example.myjizhang

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class AiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    fun testConnection(settings: AiSettings): String {
        val response = send(
            settings = settings,
            messages = listOf(AiChatMessage(AiChatRole.USER, "请只回复“连接成功”。")),
            snapshot = AiContextSnapshot(
                summary = "这只是一个最小连接测试，不需要分析状态。",
                latestStatusConclusion = "连接测试",
                flightsBrief = "",
                reflectionsBrief = "",
                statusCardLines = emptyList(),
                fingerprint = "test"
            ),
            greetingMode = true
        )
        return response.text.ifBlank { "连接成功，但返回了空文本。" }
    }

    fun send(
        settings: AiSettings,
        messages: List<AiChatMessage>,
        snapshot: AiContextSnapshot,
        greetingMode: Boolean = false
    ): AiResponse {
        val normalized = settings.normalized()
        require(normalized.isComplete()) { "请先在设置页填写完整的 API 地址、密钥和模型名。" }
        val endpoint = when (normalized.protocol) {
            AiProtocol.RESPONSES -> "${normalized.baseUrl}/v1/responses"
            AiProtocol.CHAT_COMPLETIONS -> "${normalized.baseUrl}/v1/chat/completions"
        }

        val payload = when (normalized.protocol) {
            AiProtocol.RESPONSES -> buildResponsesPayload(normalized, messages, snapshot, greetingMode)
            AiProtocol.CHAT_COMPLETIONS -> buildChatCompletionsPayload(normalized, messages, snapshot, greetingMode)
        }

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${normalized.apiKey}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException(extractErrorMessage(response.code, body))
                }
                val json = JSONObject(body)
                when (normalized.protocol) {
                    AiProtocol.RESPONSES -> parseResponsesResponse(json)
                    AiProtocol.CHAT_COMPLETIONS -> parseChatCompletionsResponse(json)
                }
            }
        } catch (exception: Exception) {
            throw IOException(mapNetworkException(exception), exception)
        }
    }

    private fun buildResponsesPayload(
        settings: AiSettings,
        messages: List<AiChatMessage>,
        snapshot: AiContextSnapshot,
        greetingMode: Boolean
    ): JSONObject {
        val input = JSONArray()
        input.put(
            JSONObject()
                .put("role", "system")
                .put("content", JSONArray().put(JSONObject().put("type", "input_text").put("text", buildSystemPrompt(settings, snapshot))))
        )

        val conversationMessages = if (greetingMode && messages.isEmpty()) {
            listOf(AiChatMessage(AiChatRole.USER, "请先基于当前状态，主动给我一句温和的开场问候，并顺势邀请我继续说。"))
        } else {
            messages
        }

        conversationMessages.forEach { message ->
            input.put(
                JSONObject()
                    .put("role", message.role.name.lowercase())
                    .put("content", JSONArray().put(JSONObject().put("type", "input_text").put("text", message.content)))
            )
        }

        return JSONObject()
            .put("model", settings.model)
            .put("input", input)
            .put("reasoning", JSONObject().put("effort", settings.reasoningEffort))
    }

    private fun buildChatCompletionsPayload(
        settings: AiSettings,
        messages: List<AiChatMessage>,
        snapshot: AiContextSnapshot,
        greetingMode: Boolean
    ): JSONObject {
        val payloadMessages = JSONArray()
        payloadMessages.put(JSONObject().put("role", "system").put("content", buildSystemPrompt(settings, snapshot)))
        val conversationMessages = if (greetingMode && messages.isEmpty()) {
            listOf(AiChatMessage(AiChatRole.USER, "请先基于当前状态，主动给我一句温和的开场问候，并顺势邀请我继续说。"))
        } else {
            messages
        }
        conversationMessages.forEach { message ->
            payloadMessages.put(
                JSONObject()
                    .put("role", message.role.name.lowercase())
                    .put("content", message.content)
            )
        }

        return JSONObject()
            .put("model", settings.model)
            .put("messages", payloadMessages)
            .put("reasoning_effort", settings.reasoningEffort)
    }

    private fun buildSystemPrompt(settings: AiSettings, snapshot: AiContextSnapshot): String {
        return buildString {
            appendLine(settings.systemPrompt)
            appendLine()
            appendLine("以下是用户最新的起飞状态画像，请自然地融入沟通：")
            appendLine(snapshot.summary)
        }.trim()
    }

    private fun parseResponsesResponse(json: JSONObject): AiResponse {
        val directText = json.optString("output_text")
        if (directText.isNotBlank()) {
            return AiResponse(text = directText.trim())
        }

        val output = json.optJSONArray("output") ?: JSONArray()
        var text: String? = null
        var reasoningSummary: String? = null

        for (index in 0 until output.length()) {
            val item = output.optJSONObject(index) ?: continue
            when (item.optString("type")) {
                "message" -> {
                    val content = item.optJSONArray("content") ?: JSONArray()
                    for (contentIndex in 0 until content.length()) {
                        val contentItem = content.optJSONObject(contentIndex) ?: continue
                        val candidate = when (contentItem.optString("type")) {
                            "output_text", "text" -> contentItem.optString("text")
                            else -> ""
                        }
                        if (candidate.isNotBlank()) {
                            text = candidate.trim()
                            break
                        }
                    }
                }

                "reasoning" -> {
                    val summary = item.optJSONArray("summary") ?: JSONArray()
                    val parts = buildList {
                        for (summaryIndex in 0 until summary.length()) {
                            val summaryItem = summary.optJSONObject(summaryIndex) ?: continue
                            val candidate = summaryItem.optString("text")
                            if (candidate.isNotBlank()) add(candidate.trim())
                        }
                    }
                    if (parts.isNotEmpty()) {
                        reasoningSummary = parts.joinToString("\n")
                    }
                }
            }
            if (!text.isNullOrBlank()) break
        }

        if (!text.isNullOrBlank()) {
            return AiResponse(text = text, reasoningSummary = reasoningSummary)
        }

        throw IOException("模型返回了思考内容，但没有给出可读的最终答复。请换一个模型或协议再试。")
    }

    private fun parseChatCompletionsResponse(json: JSONObject): AiResponse {
        val choices = json.optJSONArray("choices") ?: JSONArray()
        if (choices.length() == 0) {
            throw IOException("服务返回成功，但没有任何候选结果。")
        }
        val message = choices.optJSONObject(0)?.optJSONObject("message")
            ?: throw IOException("服务返回成功，但消息体为空。")

        val contentValue = message.opt("content")
        val text = when (contentValue) {
            is String -> contentValue.trim()
            is JSONArray -> buildString {
                for (index in 0 until contentValue.length()) {
                    val item = contentValue.optJSONObject(index) ?: continue
                    val part = item.optString("text")
                    if (part.isNotBlank()) appendLine(part.trim())
                }
            }.trim()
            else -> ""
        }

        val reasoningSummary = message.optString("reasoning_content").ifBlank {
            message.optString("reasoning")
        }.ifBlank {
            choices.optJSONObject(0)?.optString("reasoning") ?: ""
        }.ifBlank { null }

        if (text.isNotBlank()) {
            return AiResponse(text = text, reasoningSummary = reasoningSummary)
        }

        throw IOException("模型返回了 reasoning，但没有返回最终正文。请换一个兼容度更高的模型或协议。")
    }

    private fun extractErrorMessage(code: Int, body: String): String {
        val parsed = runCatching {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message")
                ?: json.optString("message")
        }.getOrNull().orEmpty()

        return when {
            parsed.isNotBlank() -> "请求失败（$code）：$parsed"
            code == 401 -> "鉴权失败：请检查 API Key 是否正确。"
            code == 404 -> "请求地址不存在：请检查 Base URL 和协议是否匹配。"
            code >= 500 -> "服务端暂时不可用（$code），请稍后重试。"
            else -> "请求失败（$code）。"
        }
    }

    private fun mapNetworkException(exception: Exception): String {
        val message = exception.message.orEmpty()
        return when {
            message.contains("timeout", ignoreCase = true) -> "请求超时：请检查网络、服务地址或模型响应速度。"
            message.contains("Unable to resolve host", ignoreCase = true) -> "无法解析服务地址：请检查 Base URL。"
            message.contains("Failed to connect", ignoreCase = true) -> "无法连接到服务：请检查 Base URL、端口或代理配置。"
            message.isNotBlank() -> message
            else -> "请求失败，请稍后重试。"
        }
    }
}
