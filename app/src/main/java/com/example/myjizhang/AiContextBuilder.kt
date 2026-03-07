package com.example.myjizhang

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

fun buildAiContextSnapshot(
    flights: List<FlightRecord>,
    reflections: List<ReflectionEntry>
): AiContextSnapshot {
    if (flights.isEmpty() && reflections.isEmpty()) {
        return AiContextSnapshot(
            summary = "暂无任何起飞或感悟记录。请把这次对话当作普通陪伴聊天，并鼓励用户先从一次真实记录开始。",
            latestStatusConclusion = "暂未读取到起飞记录",
            flightsBrief = "暂无起飞记录",
            reflectionsBrief = "暂无感悟记录",
            statusCardLines = listOf("暂无起飞记录", "暂无感悟记录", "AI 会先以普通陪伴模式沟通"),
            fingerprint = "empty"
        )
    }

    val latestFlight = flights.maxByOrNull { it.dateTimeMillis }
    val now = LocalDateTime.now()
    val zoneId = ZoneId.systemDefault()
    val sevenDaysAgo = now.minusDays(7)
    val thirtyDaysAgo = now.minusDays(30)

    fun Long.toDateTime(): LocalDateTime = Instant.ofEpochMilli(this).atZone(zoneId).toLocalDateTime()

    val flightsLast7Days = flights.filter { it.dateTimeMillis.toDateTime().isAfter(sevenDaysAgo) }
    val flightsLast30Days = flights.filter { it.dateTimeMillis.toDateTime().isAfter(thirtyDaysAgo) }
    val totalMinutes = flights.sumOf { it.durationMinutes }
    val totalHours = (totalMinutes / 60f * 10).roundToInt() / 10f

    val attributeDistribution = flights.groupingBy { it.attribute.ifBlank { "未分类" } }.eachCount()
        .entries.sortedByDescending { it.value }
        .joinToString("、") { "${it.key}${it.value}次" }
        .ifBlank { "暂无" }

    val moodDistribution = reflections.flatMap { it.moodTags }.groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }
        .take(6)
        .joinToString("、") { "${it.key}${it.value}次" }
        .ifBlank { "暂无标签" }

    val recentReflectionTimeline = reflections.sortedByDescending { it.createdAtMillis }
        .take(10)
        .joinToString("\n") {
            val date = formatDateTime(it.createdAtMillis)
            val tags = if (it.moodTags.isEmpty()) "无标签" else it.moodTags.joinToString("/")
            "- [$date][$tags] ${it.content.take(60)}"
        }
        .ifBlank { "暂无感悟" }

    val recentFlightsBrief = flights.sortedByDescending { it.dateTimeMillis }
        .take(20)
        .joinToString("\n") {
            "- ${formatDateTime(it.dateTimeMillis)}，时长${it.durationMinutes}分钟，属性${it.attribute}，备注${it.note.ifBlank { "无" }}"
        }

    val linkedReflections = latestFlight?.let { flight ->
        reflections.filter { it.relatedFlightId == flight.id }
    }.orEmpty()
    val linkedReflectionsText = linkedReflections.take(5).joinToString("\n") {
        val tags = if (it.moodTags.isEmpty()) "无标签" else it.moodTags.joinToString("/")
        "- ${formatDateTime(it.createdAtMillis)} [$tags] ${it.content.take(80)}"
    }.ifBlank { "最近一次起飞暂无关联感悟" }

    val latestFlightText = latestFlight?.let {
        val days = ChronoUnit.DAYS.between(it.dateTimeMillis.toDateTime().toLocalDate(), now.toLocalDate())
        val agoText = when {
            days <= 0 -> "今天"
            days == 1L -> "昨天"
            else -> "$days 天前"
        }
        "最近一次起飞在${formatDateTime(it.dateTimeMillis)}（$agoText），时长${it.durationMinutes}分钟，属性为${it.attribute}，备注：${it.note.ifBlank { "无" }}。"
    } ?: "暂无起飞记录。"

    val conclusion = buildStatusConclusion(
        flightsLast7Days = flightsLast7Days,
        flightsLast30Days = flightsLast30Days,
        totalMinutes = totalMinutes,
        latestFlight = latestFlight,
        reflections = reflections
    )

    val statusCardLines = buildList {
        add(conclusion)
        latestFlight?.let {
            add("最近一次：${formatDateTime(it.dateTimeMillis)} · ${it.durationMinutes}分钟 · ${it.attribute}")
        } ?: add("最近一次：暂无")
        add("近7天 ${flightsLast7Days.size} 次，近30天 ${flightsLast30Days.size} 次，全历史 ${flights.size} 次")
        if (moodDistribution.isNotBlank()) add("感悟标签：$moodDistribution")
    }

    val summary = """
        用户的起飞状态画像如下：
        结论：$conclusion
        $latestFlightText
        近7天起飞 ${flightsLast7Days.size} 次，总时长 ${flightsLast7Days.sumOf { it.durationMinutes }} 分钟。
        近30天起飞 ${flightsLast30Days.size} 次，总时长 ${flightsLast30Days.sumOf { it.durationMinutes }} 分钟。
        全历史起飞 ${flights.size} 次，总时长 ${totalMinutes} 分钟（约 ${totalHours} 小时）。
        起飞属性分布：$attributeDistribution
        感悟情绪标签分布：$moodDistribution

        最近 20 条起飞简表：
        $recentFlightsBrief

        最近 10 条感悟摘录：
        $recentReflectionTimeline

        与最近一次起飞关联的感悟：
        $linkedReflectionsText

        回答时请自然地把这些信息融合进共情、提问和建议中，不要生硬罗列数据。
    """.trimIndent()

    return AiContextSnapshot(
        summary = summary,
        latestStatusConclusion = conclusion,
        flightsBrief = recentFlightsBrief,
        reflectionsBrief = recentReflectionTimeline,
        statusCardLines = statusCardLines,
        fingerprint = listOf(
            flights.size,
            reflections.size,
            latestFlight?.dateTimeMillis ?: 0L,
            latestFlight?.durationMinutes ?: 0,
            reflections.maxOfOrNull { it.createdAtMillis } ?: 0L,
            moodDistribution
        ).joinToString("|")
    )
}

private fun buildStatusConclusion(
    flightsLast7Days: List<FlightRecord>,
    flightsLast30Days: List<FlightRecord>,
    totalMinutes: Int,
    latestFlight: FlightRecord?,
    reflections: List<ReflectionEntry>
): String {
    val latestTags = reflections.sortedByDescending { it.createdAtMillis }
        .take(5)
        .flatMap { it.moodTags }

    val fatigueLike = latestTags.count { it.contains("疲", ignoreCase = true) || it.contains("空", ignoreCase = true) }
    val calmLike = latestTags.count { it.contains("平静", ignoreCase = true) || it.contains("轻松", ignoreCase = true) }

    return when {
        latestFlight == null -> "目前还没有起飞记录，适合先建立最基础的记录习惯。"
        flightsLast7Days.size >= 5 -> "近期起飞频率偏高，建议重点关注冲动出现的时段和触发场景。"
        flightsLast30Days.size >= 12 -> "近一个月起飞频率较密集，适合和用户一起讨论节奏、诱因和替代行为。"
        fatigueLike > calmLike -> "最近的感悟里疲惫和空耗感偏多，沟通时应更多关注恢复感和自责情绪。"
        calmLike >= 2 -> "最近感悟里出现了一些平静或轻松信号，可以肯定用户已有一定自我觉察。"
        totalMinutes >= 2000 -> "从全历史看，用户已经积累了较长时间的起飞行为轨迹，适合做模式复盘。"
        else -> "当前状态相对平稳，但仍可以围绕最近一次起飞体验做温和追问。"
    }
}

fun buildLocalGreeting(snapshot: AiContextSnapshot): String {
    return when (snapshot.fingerprint) {
        "empty" -> "我在这里陪你聊聊。现在还没有读取到起飞记录，如果你愿意，也可以从最近一次状态开始说。"
        else -> "我大概看到了你最近的状态：${snapshot.latestStatusConclusion}。如果你愿意，我们可以从最近一次起飞后的感受聊起。"
    }
}
