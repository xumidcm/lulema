package com.example.myjizhang

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LocalStorage(context: Context) {
    private val prefs = context.getSharedPreferences("luma_store", Context.MODE_PRIVATE)

    fun loadFlights(): List<FlightRecord> {
        val raw = prefs.getString("flights", "[]") ?: "[]"
        val array = JSONArray(raw)
        val result = mutableListOf<FlightRecord>()
        for (index in 0 until array.length()) {
            val obj = array.getJSONObject(index)
            result.add(
                FlightRecord(
                    id = obj.getLong("id"),
                    durationMinutes = obj.getInt("durationMinutes"),
                    dateTimeMillis = obj.getLong("dateTimeMillis"),
                    attribute = obj.getString("attribute"),
                    note = obj.optString("note", "")
                )
            )
        }
        return result
    }

    fun saveFlights(list: List<FlightRecord>) {
        val array = JSONArray()
        list.forEach { record ->
            val obj = JSONObject()
            obj.put("id", record.id)
            obj.put("durationMinutes", record.durationMinutes)
            obj.put("dateTimeMillis", record.dateTimeMillis)
            obj.put("attribute", record.attribute)
            obj.put("note", record.note)
            array.put(obj)
        }
        prefs.edit().putString("flights", array.toString()).apply()
    }

    fun loadReflections(): List<ReflectionEntry> {
        val raw = prefs.getString("reflections", "[]") ?: "[]"
        val array = JSONArray(raw)
        val result = mutableListOf<ReflectionEntry>()
        for (index in 0 until array.length()) {
            val obj = array.getJSONObject(index)
            val tagsArray = obj.optJSONArray("moodTags") ?: JSONArray()
            val tags = mutableListOf<String>()
            for (i in 0 until tagsArray.length()) {
                tags.add(tagsArray.getString(i))
            }
            result.add(
                ReflectionEntry(
                    id = obj.getLong("id"),
                    content = obj.getString("content"),
                    moodTags = tags,
                    relatedFlightId = if (obj.isNull("relatedFlightId")) null else obj.getLong("relatedFlightId"),
                    createdAtMillis = obj.getLong("createdAtMillis")
                )
            )
        }
        return result
    }

    fun saveReflections(list: List<ReflectionEntry>) {
        val array = JSONArray()
        list.forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("content", entry.content)
            obj.put("moodTags", JSONArray(entry.moodTags))
            if (entry.relatedFlightId == null) {
                obj.put("relatedFlightId", JSONObject.NULL)
            } else {
                obj.put("relatedFlightId", entry.relatedFlightId)
            }
            obj.put("createdAtMillis", entry.createdAtMillis)
            array.put(obj)
        }
        prefs.edit().putString("reflections", array.toString()).apply()
    }

    fun nextFlightId(): Long {
        val next = prefs.getLong("flight_next_id", 1L)
        prefs.edit().putLong("flight_next_id", next + 1).apply()
        return next
    }

    fun nextReflectionId(): Long {
        val next = prefs.getLong("reflection_next_id", 1L)
        prefs.edit().putLong("reflection_next_id", next + 1).apply()
        return next
    }

    fun loadAiSettings(): AiSettings {
        return AiSettings(
            baseUrl = prefs.getString("ai_base_url", "") ?: "",
            apiKey = prefs.getString("ai_api_key", "") ?: "",
            model = prefs.getString("ai_model", "") ?: "",
            protocol = prefs.getString("ai_protocol", AiProtocol.RESPONSES.name)
                ?.let { runCatching { AiProtocol.valueOf(it) }.getOrDefault(AiProtocol.RESPONSES) }
                ?: AiProtocol.RESPONSES,
            reasoningEffort = prefs.getString("ai_reasoning_effort", DEFAULT_REASONING_EFFORT)
                ?: DEFAULT_REASONING_EFFORT,
            systemPrompt = prefs.getString("ai_system_prompt", DEFAULT_AI_SYSTEM_PROMPT)
                ?: DEFAULT_AI_SYSTEM_PROMPT
        ).normalized()
    }

    fun saveAiSettings(settings: AiSettings) {
        val normalized = settings.normalized()
        prefs.edit()
            .putString("ai_base_url", normalized.baseUrl)
            .putString("ai_api_key", normalized.apiKey)
            .putString("ai_model", normalized.model)
            .putString("ai_protocol", normalized.protocol.name)
            .putString("ai_reasoning_effort", normalized.reasoningEffort)
            .putString("ai_system_prompt", normalized.systemPrompt)
            .apply()
    }
}
