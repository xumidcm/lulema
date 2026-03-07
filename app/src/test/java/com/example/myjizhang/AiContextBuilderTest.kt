package com.example.myjizhang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiContextBuilderTest {
    @Test
    fun `buildAiContextSnapshot returns empty summary when no records`() {
        val snapshot = buildAiContextSnapshot(emptyList(), emptyList())

        assertEquals("empty", snapshot.fingerprint)
        assertTrue(snapshot.summary.contains("暂无任何起飞或感悟记录"))
        assertTrue(snapshot.statusCardLines.first().contains("暂无起飞记录"))
    }

    @Test
    fun `buildAiContextSnapshot summarizes full history`() {
        val flights = listOf(
            FlightRecord(1, 30, System.currentTimeMillis() - 86_400_000L, "冲动", "加班后"),
            FlightRecord(2, 20, System.currentTimeMillis() - 3_600_000L, "习惯", "睡前")
        )
        val reflections = listOf(
            ReflectionEntry(1, "今天有点空，想放空自己。", listOf("疲惫", "空虚"), 2, System.currentTimeMillis())
        )

        val snapshot = buildAiContextSnapshot(flights, reflections)

        assertTrue(snapshot.summary.contains("全历史起飞 2 次"))
        assertTrue(snapshot.summary.contains("最近 20 条起飞简表"))
        assertTrue(snapshot.summary.contains("最近 10 条感悟摘录"))
        assertTrue(snapshot.latestStatusConclusion.isNotBlank())
        assertTrue(snapshot.fingerprint != "empty")
    }
}
