package com.example.myjizhang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ColumnScope.weight
import androidx.compose.foundation.layout.RowScope.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun AiScreen(
    settings: AiSettings,
    snapshot: AiContextSnapshot,
    messages: List<AiChatMessage>,
    isSending: Boolean,
    onSend: (String) -> Unit,
    onEnsureGreeting: () -> Unit,
    onClearConversation: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(snapshot.fingerprint, settings.baseUrl, settings.model, settings.protocol) {
        onEnsureGreeting()
    }

    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusSummaryCard(snapshot = snapshot)
        WarningCard()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onOpenSettings) { Text("前往设置") }
            TextButton(onClick = onClearConversation) { Text("清空会话") }
        }
        if (!settings.isComplete()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(
                    text = "请先在设置页填写 Base URL、API Key、模型名和协议，AI 才能开始对话。",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { message ->
                AiMessageBubble(message = message)
            }
            if (isSending) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("AI 正在整理你的状态…", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
            label = { Text("想和 AI 说点什么？") },
            placeholder = { Text("比如：我最近又有点控制不住，想聊聊触发点") }
        )
        Button(
            onClick = {
                if (draft.isNotBlank()) {
                    onSend(draft.trim())
                    draft = ""
                }
            },
            enabled = draft.isNotBlank() && settings.isComplete() && !isSending,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("发送")
        }
    }
}

@Composable
fun AiSettingsScreen(
    current: AiSettings,
    isTesting: Boolean,
    onSave: (AiSettings) -> Unit,
    onTestConnection: (AiSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var baseUrl by remember(current.baseUrl) { mutableStateOf(current.baseUrl) }
    var apiKey by remember(current.apiKey) { mutableStateOf(current.apiKey) }
    var model by remember(current.model) { mutableStateOf(current.model) }
    var reasoningEffort by remember(current.reasoningEffort) { mutableStateOf(current.reasoningEffort) }
    var systemPrompt by remember(current.systemPrompt) { mutableStateOf(current.systemPrompt) }
    var protocol by remember(current.protocol) { mutableStateOf(current.protocol) }

    val draftSettings = AiSettings(
        baseUrl = baseUrl,
        apiKey = apiKey,
        model = model,
        protocol = protocol,
        reasoningEffort = reasoningEffort,
        systemPrompt = systemPrompt
    ).normalized()

    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI 设置", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Base URL") },
            placeholder = { Text("https://api.openai.com") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("API Key") },
            visualTransformation = PasswordVisualTransformation()
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("模型名") },
            placeholder = { Text("gpt-4.1-mini / deepseek-r1 等") }
        )
        Text("协议")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = protocol == AiProtocol.RESPONSES,
                onClick = { protocol = AiProtocol.RESPONSES },
                label = { Text("Responses") }
            )
            FilterChip(
                selected = protocol == AiProtocol.CHAT_COMPLETIONS,
                onClick = { protocol = AiProtocol.CHAT_COMPLETIONS },
                label = { Text("Chat Completions") }
            )
        }
        OutlinedTextField(
            value = reasoningEffort,
            onValueChange = { reasoningEffort = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Reasoning Effort") },
            placeholder = { Text("low / medium / high") }
        )
        OutlinedTextField(
            value = systemPrompt,
            onValueChange = { systemPrompt = it },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = { Text("系统提示词") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onSave(draftSettings) }, modifier = Modifier.weight(1f)) {
                Text("保存")
            }
            Button(
                onClick = { onTestConnection(draftSettings) },
                enabled = draftSettings.isComplete() && !isTesting,
                modifier = Modifier.weight(1f)
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("测试连接")
                }
            }
        }
        TextButton(onClick = { systemPrompt = DEFAULT_AI_SYSTEM_PROMPT }) {
            Text("恢复默认提示词")
        }
    }
}

@Composable
private fun StatusSummaryCard(snapshot: AiContextSnapshot) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("当前起飞状态", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            snapshot.statusCardLines.forEach { line ->
                Text("• $line", color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun WarningCard() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Text(
            text = "AI 仅提供陪伴、倾听和建议，不做医疗诊断，也不能替代专业心理咨询。若出现自伤、他伤或强烈失控风险，请优先联系现实中的可信任的人、专业帮助或紧急服务。",
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun AiMessageBubble(message: AiChatMessage) {
    val isUser = message.role == AiChatRole.USER
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isUser) "你" else "AI 心理陪伴",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = message.content,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!message.reasoningSummary.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "思路摘要：${message.reasoningSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
