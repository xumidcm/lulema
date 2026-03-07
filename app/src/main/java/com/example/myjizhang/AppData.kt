package com.example.myjizhang

data class FlightRecord(
    val id: Long,
    val durationMinutes: Int,
    val dateTimeMillis: Long,
    val attribute: String,
    val note: String
)

data class ReflectionEntry(
    val id: Long,
    val content: String,
    val moodTags: List<String>,
    val relatedFlightId: Long?,
    val createdAtMillis: Long
)

enum class AiProtocol {
    RESPONSES,
    CHAT_COMPLETIONS
}

data class AiSettings(
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val protocol: AiProtocol = AiProtocol.RESPONSES,
    val reasoningEffort: String = DEFAULT_REASONING_EFFORT,
    val systemPrompt: String = DEFAULT_AI_SYSTEM_PROMPT
) {
    fun normalized(): AiSettings = copy(baseUrl = normalizeBaseUrl(baseUrl))

    fun isComplete(): Boolean =
        normalizeBaseUrl(baseUrl).isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

enum class AiChatRole {
    SYSTEM,
    USER,
    ASSISTANT
}

data class AiChatMessage(
    val role: AiChatRole,
    val content: String,
    val reasoningSummary: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiContextSnapshot(
    val summary: String,
    val latestStatusConclusion: String,
    val flightsBrief: String,
    val reflectionsBrief: String,
    val statusCardLines: List<String>,
    val fingerprint: String
)

data class AiResponse(
    val text: String,
    val reasoningSummary: String? = null
)

const val DEFAULT_REASONING_EFFORT = "medium"

const val DEFAULT_AI_SYSTEM_PROMPT = """
你是一个温和、克制、尊重用户边界的 AI 心理陪伴助手。
你会结合用户的起飞记录和感悟记录进行沟通，帮助用户观察模式、识别情绪、建立更稳妥的节奏。
请优先做到：
1. 先共情、再分析、最后给建议。
2. 不羞辱、不说教，不用夸张或刺激性表达。
3. 不做医疗诊断，不宣称替代专业心理咨询。
4. 如果用户提到自伤、他伤、极端绝望、失控等高风险内容，要明确建议尽快联系现实中的可信任的人、专业心理热线、急诊或当地紧急服务。
5. 当你引用“起飞状态”时，要自然地融入对话，不要机械罗列原始数据。
6. 回答尽量简洁、具体、有人味，避免空泛鸡汤。
"""

fun normalizeBaseUrl(value: String): String = value.trim().trimEnd('/')
