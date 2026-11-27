package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.PlanningStyle
import com.example.data.local.ReminderIntensity
import com.example.data.local.UserPreferences
import com.example.domain.DateTimeFormatters
import com.example.ui.components.LifeRadarAiEntryButton
import com.example.ui.components.LifeRadarConfirmationDialog
import com.example.ui.components.LifeRadarFormInput
import com.example.ui.components.LifeRadarListItem
import com.example.ui.components.LifeRadarPrimaryButton
import com.example.ui.components.LifeRadarSecondaryButton
import com.example.ui.components.LifeRadarTimePickerField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    visibleCategoryCount: Int,
    onOpenAssistant: () -> Unit,
    onOpenCategories: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onSaveProfile: (
        displayName: String,
        languageName: String,
        countryName: String,
        timeZoneId: String,
        weekStartDay: String,
        use24HourFormat: Boolean
    ) -> Unit,
    onSaveProfilePhotoPath: (String) -> Unit,
    onSaveDailySchedule: (Int, Int, Int, Int, Int, Int) -> Unit,
    onSavePriorityPreferences: (String, String) -> Unit,
    onSaveNotificationChannels: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetDailyCapacityMinutes: (Int) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetAiConsent: (Boolean) -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onDeleteAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember(preferences.userDisplayName) { mutableStateOf(preferences.userDisplayName) }
    var languageName by remember(preferences.languageName) { mutableStateOf(preferences.languageName) }
    var countryName by remember(preferences.countryName) { mutableStateOf(preferences.countryName) }
    var timeZoneId by remember(preferences.timeZoneId) { mutableStateOf(preferences.timeZoneId) }
    var weekStartDay by remember(preferences.weekStartDay) { mutableStateOf(preferences.weekStartDay) }
    var use24Hour by remember(preferences.use24HourFormat) { mutableStateOf(preferences.use24HourFormat) }

    var wakeUpMins by remember(preferences.wakeUpMinutes) { mutableIntStateOf(preferences.wakeUpMinutes) }
    var bedTimeMins by remember(preferences.bedTimeMinutes) { mutableIntStateOf(preferences.bedTimeMinutes) }
    var workStartMins by remember(preferences.workStartMinutes) { mutableIntStateOf(preferences.workStartMinutes) }
    var workEndMins by remember(preferences.workEndMinutes) { mutableIntStateOf(preferences.workEndMinutes) }
    var planMins by remember(preferences.preferredPlanningMinutes) { mutableIntStateOf(preferences.preferredPlanningMinutes) }
    var breakMins by remember(preferences.preferredBreakMinutes) { mutableIntStateOf(preferences.preferredBreakMinutes) }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var notificationDeniedNotice by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val destFile = File(context.filesDir, "liferadar_profile_avatar.jpg")
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                onSaveProfilePhotoPath(destFile.absolutePath)
            } catch (e: Exception) {
                onShowMessage("Could not update profile photo: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetNotificationsEnabled(granted)
        notificationDeniedNotice = !granted
        onShowMessage(
            if (granted) "Local notifications enabled"
            else "Permission denied — you can enable notifications anytime in Android Settings."
        )
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = onBuildBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
                onShowMessage("Backup exported successfully")
            } catch (e: Exception) {
                onShowMessage("Export failed: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read selected file.")
                }
                onRestoreBackupJson(json)
            } catch (e: Exception) {
                onShowMessage("Restore failed: ${e.localizedMessage ?: "Could not read file"}")
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("profile_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Profile & Preferences", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Personalization, schedule rhythm, privacy, and local backups",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LifeRadarAiEntryButton(onClick = onOpenAssistant)
                }
            }

            // Profile Identity Card
            item {
                ProfileSectionCard(title = "Personal Profile") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_avatar_picker"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (preferences.profilePhotoPath.isNotBlank() && File(preferences.profilePhotoPath).exists()) {
                                AsyncImage(
                                    model = File(preferences.profilePhotoPath),
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Person,
                                    contentDescription = "Add profile photo",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = preferences.userDisplayName.ifBlank { "LifeRadar Explorer" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${preferences.countryName} • ${preferences.timeZoneId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Change Photo")
                                }
                                if (preferences.profilePhotoPath.isNotBlank()) {
                                    TextButton(onClick = { onSaveProfilePhotoPath("") }) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }
                    }

                    LifeRadarFormInput(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = "Preferred Name (optional)"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeRadarFormInput(
                            value = languageName,
                            onValueChange = { languageName = it },
                            label = "Language",
                            modifier = Modifier.weight(1f)
                        )
                        LifeRadarFormInput(
                            value = countryName,
                            onValueChange = { countryName = it },
                            label = "Country",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LifeRadarFormInput(
                        value = timeZoneId,
                        onValueChange = { timeZoneId = it },
                        label = "Time Zone"
                    )

                    Text("Week Starts On", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Monday", "Sunday", "Saturday").forEach { day ->
                            FilterChip(
                                selected = weekStartDay == day,
                                onClick = { weekStartDay = day },
                                label = { Text(day) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("24-Hour Time Format", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = use24Hour, onCheckedChange = { use24Hour = it })
                    }

                    LifeRadarPrimaryButton(
                        text = "Save Profile",
                        onClick = {
                            onSaveProfile(displayName, languageName, countryName, timeZoneId, weekStartDay, use24Hour)
                            onShowMessage("Profile preferences saved")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Quick Links: Life Categories & Re-run Onboarding
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LifeRadarListItem(
                        title = "Life Areas & Categories",
                        subtitle = "$visibleCategoryCount active areas • Edit, reorder, hide, or add custom domains",
                        leadingIcon = Icons.Outlined.Category,
                        onClick = onOpenCategories,
                        modifier = Modifier.testTag("profile_open_categories")
                    )
                    LifeRadarListItem(
                        title = "Personalization Wizard",
                        subtitle = "Re-open the guided LifeRadar setup anytime",
                        leadingIcon = Icons.Outlined.Refresh,
                        onClick = onReopenOnboarding
                    )
                }
            }

            // Theme & Daily Rhythm
            item {
                ProfileSectionCard(title = "Appearance & Daily Schedule") {
                    Text("Theme", style = MaterialTheme.typography.labelLarge)
                    val themes = listOf("dark" to "Dark", "light" to "Light", "system" to "System")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themes.forEachIndexed { idx, (key, label) ->
                            SegmentedButton(
                                selected = preferences.themeMode == key,
                                onClick = { onSetThemeMode(key) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = themes.size),
                                modifier = Modifier.testTag("theme_option_$key")
                            ) {
                                Text(label)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Healthy Daily Capacity", style = MaterialTheme.typography.labelLarge)
                        Text(
                            DateTimeFormatters.formatDuration(preferences.dailyCapacityMinutes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = preferences.dailyCapacityMinutes.toFloat(),
                        onValueChange = { onSetDailyCapacityMinutes((it / 30f).roundToInt() * 30) },
                        valueRange = 120f..600f,
                        steps = 15
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeRadarTimePickerField("Wake", wakeUpMins, use24Hour, { wakeUpMins = it })
                        LifeRadarTimePickerField("Bed", bedTimeMins, use24Hour, { bedTimeMins = it })
                        LifeRadarTimePickerField("Work Start", workStartMins, use24Hour, { workStartMins = it })
                        LifeRadarTimePickerField("Work End", workEndMins, use24Hour, { workEndMins = it })
                        LifeRadarTimePickerField("Plan Time", planMins, use24Hour, { planMins = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Preferred Break Duration", style = MaterialTheme.typography.labelLarge)
                        Text("${breakMins} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20, 30).forEach { m ->
                            FilterChip(
                                selected = breakMins == m,
                                onClick = { breakMins = m },
                                label = { Text("${m}m") }
                            )
                        }
                    }

                    LifeRadarSecondaryButton(
                        text = "Save Daily Schedule",
                        onClick = {
                            onSaveDailySchedule(wakeUpMins, bedTimeMins, workStartMins, workEndMins, planMins, breakMins)
                            onShowMessage("Daily rhythm updated")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Planning Style & Reminder Intensity
            item {
                ProfileSectionCard(title = "Planning Style & Reminder Intensity") {
                    Text("Planning Style", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PlanningStyle.entries.forEach { style ->
                            FilterChip(
                                selected = preferences.planningStyle == style.key,
                                onClick = { onSavePriorityPreferences(style.key, preferences.reminderIntensity) },
                                label = { Text(style.label) }
                            )
                        }
                    }
                    Text(
                        text = PlanningStyle.fromKey(preferences.planningStyle).description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Reminder Intensity", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReminderIntensity.entries.forEach { intensity ->
                            FilterChip(
                                selected = preferences.reminderIntensity == intensity.key,
                                onClick = { onSavePriorityPreferences(preferences.planningStyle, intensity.key) },
                                label = { Text(intensity.label) }
                            )
                        }
                    }
                    Text(
                        text = ReminderIntensity.fromKey(preferences.reminderIntensity).description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Notifications
            item {
                ProfileSectionCard(title = "Notifications & Reminders") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Enable Local Notifications", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Optional. Only notifies for categories you switch on below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetNotificationsEnabled(enable)
                                }
                            }
                        )
                    }

                    if (notificationDeniedNotice) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Notification permission was denied. To turn it on later, open Android Settings → Apps → LifeRadar → Notifications.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                TextButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        context.startActivity(intent)
                                    }
                                ) {
                                    Text("Open System Notification Settings")
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    NotificationChannelRow("Daily Briefing", preferences.notifyDailyBriefing) {
                        onSaveNotificationChannels(
                            it, preferences.notifyTaskReminders, preferences.notifyEventReminders,
                            preferences.notifyDeadlineAlerts, preferences.notifyHabitReminders,
                            preferences.notifyEveningReview, preferences.notifyWeeklyPlanning
                        )
                    }
                    NotificationChannelRow("Task Reminders", preferences.notifyTaskReminders) {
                        onSaveNotificationChannels(
                            preferences.notifyDailyBriefing, it, preferences.notifyEventReminders,
                            preferences.notifyDeadlineAlerts, preferences.notifyHabitReminders,
                            preferences.notifyEveningReview, preferences.notifyWeeklyPlanning
                        )
                    }
                    NotificationChannelRow("Event Reminders", preferences.notifyEventReminders) {
                        onSaveNotificationChannels(
                            preferences.notifyDailyBriefing, preferences.notifyTaskReminders, it,
                            preferences.notifyDeadlineAlerts, preferences.notifyHabitReminders,
                            preferences.notifyEveningReview, preferences.notifyWeeklyPlanning
                        )
                    }
                    NotificationChannelRow("Deadline Alerts", preferences.notifyDeadlineAlerts) {
                        onSaveNotificationChannels(
                            preferences.notifyDailyBriefing, preferences.notifyTaskReminders, preferences.notifyEventReminders,
                            it, preferences.notifyHabitReminders,
                            preferences.notifyEveningReview, preferences.notifyWeeklyPlanning
                        )
                    }
                    NotificationChannelRow("Habit Reminders", preferences.notifyHabitReminders) {
                        onSaveNotificationChannels(
                            preferences.notifyDailyBriefing, preferences.notifyTaskReminders, preferences.notifyEventReminders,
                            preferences.notifyDeadlineAlerts, it,
                            preferences.notifyEveningReview, preferences.notifyWeeklyPlanning
                        )
                    }
                    NotificationChannelRow("Evening Review", preferences.notifyEveningReview) {
                        onSaveNotificationChannels(
                            preferences.notifyDailyBriefing, preferences.notifyTaskReminders, preferences.notifyEventReminders,
                            preferences.notifyDeadlineAlerts, preferences.notifyHabitReminders,
                            it, preferences.notifyWeeklyPlanning
                        )
                    }
                    NotificationChannelRow("Weekly Planning", preferences.notifyWeeklyPlanning) {
                        onSaveNotificationChannels(
                            preferences.notifyDailyBriefing, preferences.notifyTaskReminders, preferences.notifyEventReminders,
                            preferences.notifyDeadlineAlerts, preferences.notifyHabitReminders,
                            preferences.notifyEveningReview, it
                        )
                    }
                }
            }

            // Privacy, Security & Backup
            item {
                ProfileSectionCard(title = "Privacy, Backup & Data Control") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Column {
                                Text("AI Assistant Context Consent", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Send factual schedule summary to Gemini via Firebase AI Logic only when you ask the Assistant.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.aiContextSharingConsented,
                            onCheckedChange = onSetAiConsent,
                            modifier = Modifier.testTag("settings_ai_consent_switch")
                        )
                    }

                    HorizontalDivider()

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("100% Local-First Storage", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "All tasks, events, reminders, notes, goals, and habits stay locally in Room SQLite. Export or restore anytime using JSON.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LifeRadarPrimaryButton(
                            text = "Export JSON",
                            icon = Icons.Outlined.Upload,
                            onClick = { exportBackupLauncher.launch("liferadar-backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button")
                        )
                        LifeRadarSecondaryButton(
                            text = "Restore",
                            icon = Icons.Outlined.Download,
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_backup_button")
                        )
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirmDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("delete_all_data_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete All Local Data")
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        LifeRadarConfirmationDialog(
            title = "Delete all local data?",
            message = "This permanently erases all tasks, subtasks, events, reminders, notes, goals, habits, and custom categories on this device. Consider exporting a JSON backup first.",
            confirmLabel = "Delete Everything",
            isDestructive = true,
            onConfirm = {
                onDeleteAllData()
                showDeleteConfirmDialog = false
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }
}

@Composable
private fun NotificationChannelRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
