package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.TaskBreakdownProposal
import com.example.domain.DateTimeFormatters
import com.example.ui.AssistantMessage
import com.example.ui.AssistantUiState
import com.example.ui.BreakdownUiState
import com.example.ui.LifeRadarUiState
import com.example.ui.components.AiMessageBubble
import com.example.ui.components.LifeRadarErrorState
import com.example.ui.theme.LocalLifeRadarColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(
    uiState: LifeRadarUiState,
    messages: List<AssistantMessage>,
    assistantState: AssistantUiState,
    breakdownState: BreakdownUiState,
    onBack: () -> Unit,
    onSetConsent: (Boolean) -> Unit,
    onSendPrompt: (String) -> Unit,
    onRequestBreakdown: (String) -> Unit,
    onConfirmBreakdown: (TaskBreakdownProposal, Long?) -> Unit,
    onDismissBreakdown: () -> Unit,
    onClearConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val consented = uiState.preferences.aiContextSharingConsented
    var promptText by remember { mutableStateOf("") }
    var breakdownGoalText by remember { mutableStateOf("") }
    var showBreakdownBox by remember { mutableStateOf(false) }
    val extended = LocalLifeRadarColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("assistant_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Life Assistant", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Advisory intelligence • Never acts without confirmation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearConversation) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear conversation")
                    }
                }
            }

            if (!consented) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, extended.aiAccent.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = extended.aiAccent)
                                    Text("Privacy Disclosure & Consent", style = MaterialTheme.typography.titleLarge)
                                }
                                Text(
                                    text = "LifeRadar keeps your tasks, events, reminders, notes, goals, and habits locally on your device by default.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "When you opt in to the AI Life Assistant, a concise factual summary of your active tasks, deadlines, events, and daily load is sent securely via Firebase AI Logic (Gemini) strictly to answer your request. You can revoke this consent at any time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("AI Safeguards:", style = MaterialTheme.typography.labelLarge)
                                        Text("• Clearly separates facts from suggestions", style = MaterialTheme.typography.bodySmall)
                                        Text("• Never invents tasks, events, or completed items", style = MaterialTheme.typography.bodySmall)
                                        Text("• Always asks for your tap before creating tasks", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Button(
                                    onClick = { onSetConsent(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("accept_ai_consent_button")
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Enable AI Life Assistant")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("assistant_messages_list"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Plan my day realistically",
                                "What am I likely to forget?",
                                "Is my schedule overloaded?",
                                "Prepare tomorrow's priorities"
                            ).forEach { q ->
                                AssistChip(
                                    onClick = { onSendPrompt(q) },
                                    label = { Text(q) },
                                    enabled = assistantState !is AssistantUiState.Loading && assistantState !is AssistantUiState.Streaming
                                )
                            }
                            AssistChip(
                                onClick = { showBreakdownBox = !showBreakdownBox },
                                leadingIcon = {
                                    Icon(Icons.Outlined.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("Break Down a Goal") },
                                modifier = Modifier.testTag("toggle_breakdown_chip")
                            )
                        }
                    }

                    if (showBreakdownBox || breakdownState !is BreakdownUiState.Idle) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, extended.aiAccent.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "AI Task Breakdown (Review Before Saving)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = extended.aiAccent
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = breakdownGoalText,
                                            onValueChange = { breakdownGoalText = it },
                                            placeholder = { Text("e.g., Prepare for biology midterm") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("breakdown_goal_input")
                                        )
                                        Button(
                                            onClick = { onRequestBreakdown(breakdownGoalText) },
                                            enabled = breakdownState !is BreakdownUiState.Loading,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("Draft") }
                                    }

                                    when (breakdownState) {
                                        is BreakdownUiState.Idle -> Unit
                                        is BreakdownUiState.Loading -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                Text("Drafting realistic steps...", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        is BreakdownUiState.Error -> {
                                            LifeRadarErrorState(message = breakdownState.message)
                                        }
                                        is BreakdownUiState.Ready -> {
                                            val proposal = breakdownState.proposal
                                            HorizontalDivider()
                                            Text(proposal.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "Priority: ${proposal.priorityLabel} • Est: ${DateTimeFormatters.formatDuration(proposal.estimatedMinutes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = "Why: ${proposal.rationale}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            proposal.suggestedSubtasks.forEachIndexed { idx, step ->
                                                Text("${idx + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                                            ) {
                                                Text(
                                                    text = "Pacing: ${proposal.recoveryNote}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp)
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        onConfirmBreakdown(proposal, uiState.visibleCategories.firstOrNull()?.id)
                                                        breakdownGoalText = ""
                                                        showBreakdownBox = false
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Confirm & Save")
                                                }
                                                OutlinedButton(
                                                    onClick = onDismissBreakdown,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) { Text("Discard") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (messages.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Ready when you are", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Tap a smart prompt above or ask anything about your priorities, deadlines, or balance. Currently grounded on ${uiState.snapshot.activeTaskCount} active tasks and ${uiState.snapshot.upcomingEvents.size} upcoming events.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            AiMessageBubble(text = msg.text, isUser = msg.isUser, isStreaming = msg.isStreaming)
                        }
                    }

                    if (assistantState is AssistantUiState.Loading) {
                        item {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Analyzing your LifeRadar horizon...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if (assistantState is AssistantUiState.Error) {
                        item { LifeRadarErrorState(message = assistantState.message) }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = { Text("Ask LifeRadar Assistant...") },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_prompt_input")
                    )
                    Button(
                        onClick = {
                            if (promptText.trim().isNotBlank()) {
                                onSendPrompt(promptText.trim())
                                promptText = ""
                            }
                        },
                        enabled = promptText.trim().isNotBlank() &&
                            assistantState !is AssistantUiState.Loading &&
                            assistantState !is AssistantUiState.Streaming,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("assistant_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send prompt")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Context sharing active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onSetConsent(false) }) { Text("Pause AI Access") }
                }
            }
        }
    }
}
