package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.PlanningStyle
import com.example.data.local.ReminderIntensity
import com.example.data.local.TaskPriority
import com.example.data.local.UserPreferences
import com.example.domain.DateTimeFormatters
import com.example.ui.LifeRadarUiState
import com.example.ui.components.LifeRadarFormInput
import com.example.ui.components.LifeRadarPrimaryButton
import com.example.ui.components.LifeRadarProgressIndicator
import com.example.ui.components.LifeRadarSecondaryButton
import com.example.ui.components.LifeRadarTimePickerField
import com.example.ui.components.OnboardingRadarIllustration
import com.example.ui.theme.LocalLifeRadarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

private data class LifeAreaOption(val label: String, val icon: ImageVector)

private val onboardingLifeAreas = listOf(
    LifeAreaOption("Studies", Icons.Outlined.School),
    LifeAreaOption("Career", Icons.Outlined.TrendingUp),
    LifeAreaOption("Work", Icons.Outlined.WorkOutline),
    LifeAreaOption("Personal projects", Icons.Outlined.Folder),
    LifeAreaOption("Finances", Icons.Outlined.AccountBalance),
    LifeAreaOption("Health", Icons.Outlined.FavoriteBorder),
    LifeAreaOption("Fitness", Icons.Outlined.FitnessCenter),
    LifeAreaOption("Family", Icons.Outlined.FamilyRestroom),
    LifeAreaOption("Relationships", Icons.Outlined.People),
    LifeAreaOption("Home", Icons.Outlined.Home),
    LifeAreaOption("Spirituality", Icons.Outlined.Spa),
    LifeAreaOption("Personal development", Icons.Outlined.SelfImprovement),
    LifeAreaOption("Social life", Icons.Outlined.Celebration),
    LifeAreaOption("Travel", Icons.Outlined.Flight),
    LifeAreaOption("Other", Icons.Outlined.Person)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    uiState: LifeRadarUiState,
    onSetStep: (Int) -> Unit,
    onSaveProfile: (String, String, String, String, String, Boolean) -> Unit,
    onSaveProfilePhotoPath: (String) -> Unit,
    onSaveLifeAreas: (Set<String>) -> Unit,
    onSaveDailySchedule: (Int, Int, Int, Int, Int, Int) -> Unit,
    onSavePriorityPreferences: (String, String) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSaveNotificationChannels: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onCreateStarterTask: (String) -> Unit,
    onCreateStarterGoal: (String) -> Unit,
    onCreateStarterHabit: (String) -> Unit,
    onCreateStarterEvent: (String) -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onCompleteOnboarding: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs: UserPreferences = uiState.preferences
    val step = prefs.onboardingCurrentStep.coerceIn(0, 7)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = LocalLifeRadarColors.current

    // Step 2 state
    var displayName by remember(prefs.userDisplayName) { mutableStateOf(prefs.userDisplayName) }
    var languageName by remember(prefs.languageName) { mutableStateOf(prefs.languageName) }
    var countryName by remember(prefs.countryName) { mutableStateOf(prefs.countryName) }
    var timeZoneId by remember(prefs.timeZoneId) { mutableStateOf(prefs.timeZoneId) }
    var weekStartDay by remember(prefs.weekStartDay) { mutableStateOf(prefs.weekStartDay) }
    var use24Hour by remember(prefs.use24HourFormat) { mutableStateOf(prefs.use24HourFormat) }

    // Step 3 state
    var selectedAreas by remember(prefs.selectedLifeAreas) { mutableStateOf(prefs.selectedLifeAreas) }

    // Step 4 state
    var wakeUpMins by remember(prefs.wakeUpMinutes) { mutableIntStateOf(prefs.wakeUpMinutes) }
    var bedTimeMins by remember(prefs.bedTimeMinutes) { mutableIntStateOf(prefs.bedTimeMinutes) }
    var workStartMins by remember(prefs.workStartMinutes) { mutableIntStateOf(prefs.workStartMinutes) }
    var workEndMins by remember(prefs.workEndMinutes) { mutableIntStateOf(prefs.workEndMinutes) }
    var planMins by remember(prefs.preferredPlanningMinutes) { mutableIntStateOf(prefs.preferredPlanningMinutes) }
    var breakMins by remember(prefs.preferredBreakMinutes) { mutableIntStateOf(prefs.preferredBreakMinutes) }

    // Step 5 state
    var planningStyle by remember(prefs.planningStyle) { mutableStateOf(prefs.planningStyle) }
    var reminderIntensity by remember(prefs.reminderIntensity) { mutableStateOf(prefs.reminderIntensity) }

    // Step 6 state
    var notifyBriefing by remember(prefs.notifyDailyBriefing) { mutableStateOf(prefs.notifyDailyBriefing) }
    var notifyTasks by remember(prefs.notifyTaskReminders) { mutableStateOf(prefs.notifyTaskReminders) }
    var notifyEvents by remember(prefs.notifyEventReminders) { mutableStateOf(prefs.notifyEventReminders) }
    var notifyDeadlines by remember(prefs.notifyDeadlineAlerts) { mutableStateOf(prefs.notifyDeadlineAlerts) }
    var notifyHabits by remember(prefs.notifyHabitReminders) { mutableStateOf(prefs.notifyHabitReminders) }
    var notifyEvening by remember(prefs.notifyEveningReview) { mutableStateOf(prefs.notifyEveningReview) }
    var notifyWeekly by remember(prefs.notifyWeeklyPlanning) { mutableStateOf(prefs.notifyWeeklyPlanning) }
    var permissionDenied by remember { mutableStateOf(false) }

    // Step 7 state
    var starterTaskDraft by remember { mutableStateOf("") }
    var starterGoalDraft by remember { mutableStateOf("") }
    var starterHabitDraft by remember { mutableStateOf("") }
    var starterEventDraft by remember { mutableStateOf("") }
    var createdTaskFlag by remember { mutableStateOf(false) }
    var createdGoalFlag by remember { mutableStateOf(false) }
    var createdHabitFlag by remember { mutableStateOf(false) }
    var createdEventFlag by remember { mutableStateOf(false) }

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
                onShowMessage("Could not save photo: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetNotificationsEnabled(granted)
        permissionDenied = !granted
        onShowMessage(if (granted) "Notifications enabled" else "Permission denied — you can enable it later in Settings.")
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read backup file.")
                }
                onRestoreBackupJson(json)
            } catch (e: Exception) {
                onShowMessage("Restore failed: ${e.localizedMessage ?: "Invalid file"}")
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Top Progress & Navigation Header (Steps 1..7)
                if (step > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onSetStep((step - 1).coerceAtLeast(0)) },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                        }
                        Text(
                            text = "Step ${step + 1} of 8",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (step < 7) {
                            TextButton(
                                onClick = { onSetStep(step + 1) },
                                modifier = Modifier.testTag("onboarding_skip_step_button")
                            ) {
                                Text("Skip")
                            }
                        } else {
                            Spacer(modifier = Modifier.width(48.dp))
                        }
                    }
                    LifeRadarProgressIndicator(
                        progress = (step + 1) / 8f,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Animated Step Content
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f),
                    label = "onboarding_step_transition"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (currentStep) {
                            // SCREEN 1 — WELCOME
                            0 -> {
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    OnboardingRadarIllustration()
                                    Text(
                                        text = "LIFERADAR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Your Life. Organized.\nAnticipated. Under Control.",
                                        style = MaterialTheme.typography.headlineLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Your life has many moving parts. LifeRadar helps you keep track of what matters.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                LifeRadarPrimaryButton(
                                    text = "Get Started",
                                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    onClick = { onSetStep(1) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_get_started_button")
                                )
                                LifeRadarSecondaryButton(
                                    text = "Restore from Local Backup",
                                    icon = Icons.Outlined.Download,
                                    onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(
                                        onClick = onCompleteOnboarding,
                                        modifier = Modifier.testTag("onboarding_skip_all_button")
                                    ) {
                                        Text("Skip setup for now")
                                    }
                                }
                            }

                            // SCREEN 2 — PERSONAL PROFILE
                            1 -> {
                                Text("Personal Profile", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "All fields are optional. Defaults match your device locale and time zone.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (prefs.profilePhotoPath.isNotBlank() && File(prefs.profilePhotoPath).exists()) {
                                            AsyncImage(
                                                model = File(prefs.profilePhotoPath),
                                                contentDescription = "Profile photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Outlined.PhotoCamera, contentDescription = "Pick photo")
                                        }
                                    }
                                    Column {
                                        Text("Profile Picture (optional)", style = MaterialTheme.typography.titleSmall)
                                        TextButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        ) { Text("Choose Photo") }
                                    }
                                }

                                LifeRadarFormInput(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    label = "Preferred Name (optional)",
                                    placeholder = "e.g., Alex",
                                    modifier = Modifier.testTag("onboarding_name_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                Text("Week Starting Day", style = MaterialTheme.typography.labelLarge)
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
                                    Column {
                                        Text("Time Format", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (use24Hour) "24-hour clock (14:30)" else "12-hour clock (2:30 PM)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = use24Hour, onCheckedChange = { use24Hour = it })
                                }
                            }

                            // SCREEN 3 — LIFE AREAS
                            2 -> {
                                Text("Your Life Areas", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Select the areas you want LifeRadar to organize. You can always customize or add more later.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    onboardingLifeAreas.forEach { area ->
                                        val isSelected = area.label in selectedAreas
                                        val bg by animateColorAsState(
                                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                            label = "area_bg"
                                        )
                                        val borderColor by animateColorAsState(
                                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            label = "area_border"
                                        )
                                        Surface(
                                            onClick = {
                                                selectedAreas = if (isSelected) selectedAreas - area.label else selectedAreas + area.label
                                            },
                                            shape = MaterialTheme.shapes.medium,
                                            color = bg,
                                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                                            modifier = Modifier.testTag("life_area_${area.label.lowercase().replace(" ", "_")}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else area.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = area.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // SCREEN 4 — DAILY SCHEDULE
                            3 -> {
                                Text("Daily Schedule Rhythm", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Optional guidance so LifeRadar avoids overload and respects your rest hours.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LifeRadarTimePickerField("Wake-up", wakeUpMins, use24Hour, { wakeUpMins = it })
                                    LifeRadarTimePickerField("Bedtime", bedTimeMins, use24Hour, { bedTimeMins = it })
                                    LifeRadarTimePickerField("Work/Study Start", workStartMins, use24Hour, { workStartMins = it })
                                    LifeRadarTimePickerField("Work/Study End", workEndMins, use24Hour, { workEndMins = it })
                                    LifeRadarTimePickerField("Planning Time", planMins, use24Hour, { planMins = it })
                                }

                                Text("Preferred Break Duration", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                                        FilterChip(
                                            selected = breakMins == mins,
                                            onClick = { breakMins = mins },
                                            label = { Text("$mins min") }
                                        )
                                    }
                                }
                            }

                            // SCREEN 5 — PRIORITY PREFERENCES
                            4 -> {
                                Text("Priority Preferences", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Choose how LifeRadar structures your day and how often it nudges you.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text("Planning Style", style = MaterialTheme.typography.titleSmall)
                                PlanningStyle.entries.forEach { style ->
                                    val selected = planningStyle == style.key
                                    Card(
                                        onClick = { planningStyle = style.key },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(style.label, style = MaterialTheme.typography.titleSmall)
                                                Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }

                                Text("Reminder Intensity", style = MaterialTheme.typography.titleSmall)
                                ReminderIntensity.entries.forEach { intensity ->
                                    val selected = reminderIntensity == intensity.key
                                    Card(
                                        onClick = { reminderIntensity = intensity.key },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(intensity.label, style = MaterialTheme.typography.titleSmall)
                                                Text(intensity.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                    }
                                }
                            }

                            // SCREEN 6 — NOTIFICATION SETUP
                            5 -> {
                                Text("Calm Notification Setup", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Timely, respectful alerts help prevent forgotten deadlines and appointments without spamming your screen.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ToggleLine("Daily briefing notification", notifyBriefing) { notifyBriefing = it }
                                        ToggleLine("Task reminders", notifyTasks) { notifyTasks = it }
                                        ToggleLine("Event reminders", notifyEvents) { notifyEvents = it }
                                        ToggleLine("Deadline alerts", notifyDeadlines) { notifyDeadlines = it }
                                        ToggleLine("Habit reminders", notifyHabits) { notifyHabits = it }
                                        ToggleLine("Evening review", notifyEvening) { notifyEvening = it }
                                        ToggleLine("Weekly planning", notifyWeekly) { notifyWeekly = it }
                                    }
                                }

                                if (prefs.notificationsEnabled) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = extended.calmSuccess.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = extended.calmSuccess)
                                            Text("Android notification permission granted.", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                } else {
                                    LifeRadarSecondaryButton(
                                        text = "Allow Notifications on This Device",
                                        icon = Icons.Outlined.NotificationsActive,
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onSetNotificationsEnabled(true)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (permissionDenied) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                "Permission was denied. LifeRadar still works completely offline — you can enable notifications later via Android Settings → Apps → LifeRadar → Notifications.",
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
                                            ) { Text("Open Android Notification Settings") }
                                        }
                                    }
                                }
                            }

                            // SCREEN 7 — STARTER CONFIGURATION
                            6 -> {
                                Text("Starter Configuration", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Optionally add your first real item now — or skip everything and start with a clean canvas.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                StarterItemCard(
                                    title = "First Task",
                                    placeholder = "e.g., Review weekly priorities",
                                    icon = Icons.Outlined.CheckCircle,
                                    value = starterTaskDraft,
                                    saved = createdTaskFlag,
                                    onValueChange = { starterTaskDraft = it },
                                    onAdd = {
                                        if (starterTaskDraft.trim().isNotBlank()) {
                                            onCreateStarterTask(starterTaskDraft.trim())
                                            starterTaskDraft = ""
                                            createdTaskFlag = true
                                        }
                                    }
                                )
                                StarterItemCard(
                                    title = "First Goal",
                                    placeholder = "e.g., Complete certification by summer",
                                    icon = Icons.Outlined.Flag,
                                    value = starterGoalDraft,
                                    saved = createdGoalFlag,
                                    onValueChange = { starterGoalDraft = it },
                                    onAdd = {
                                        if (starterGoalDraft.trim().isNotBlank()) {
                                            onCreateStarterGoal(starterGoalDraft.trim())
                                            starterGoalDraft = ""
                                            createdGoalFlag = true
                                        }
                                    }
                                )
                                StarterItemCard(
                                    title = "First Habit",
                                    placeholder = "e.g., 15 min evening walk",
                                    icon = Icons.Outlined.Repeat,
                                    value = starterHabitDraft,
                                    saved = createdHabitFlag,
                                    onValueChange = { starterHabitDraft = it },
                                    onAdd = {
                                        if (starterHabitDraft.trim().isNotBlank()) {
                                            onCreateStarterHabit(starterHabitDraft.trim())
                                            starterHabitDraft = ""
                                            createdHabitFlag = true
                                        }
                                    }
                                )
                                StarterItemCard(
                                    title = "First Event",
                                    placeholder = "e.g., Tomorrow 10:00 planning session",
                                    icon = Icons.Outlined.Event,
                                    value = starterEventDraft,
                                    saved = createdEventFlag,
                                    onValueChange = { starterEventDraft = it },
                                    onAdd = {
                                        if (starterEventDraft.trim().isNotBlank()) {
                                            onCreateStarterEvent(starterEventDraft.trim())
                                            starterEventDraft = ""
                                            createdEventFlag = true
                                        }
                                    }
                                )
                            }

                            // SCREEN 8 — PERSONALIZED HOME READY
                            7 -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = extended.calmSuccess.copy(alpha = 0.16f),
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = extended.calmSuccess,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (prefs.userDisplayName.isNotBlank()) {
                                            "Your LifeRadar is ready, ${prefs.userDisplayName}"
                                        } else {
                                            "Your Personalized Home is Ready"
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Configured exclusively from your real choices — no invented tasks or sample clutter.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SummaryRow("Active Life Areas", "${uiState.visibleCategories.size} categories enabled")
                                        SummaryRow("Planning Style", PlanningStyle.fromKey(prefs.planningStyle).label)
                                        SummaryRow("Reminder Intensity", ReminderIntensity.fromKey(prefs.reminderIntensity).label)
                                        SummaryRow(
                                            "Daily Rhythm",
                                            "${DateTimeFormatters.formatMinutesOfDay(prefs.wakeUpMinutes, prefs.use24HourFormat)} – ${DateTimeFormatters.formatMinutesOfDay(prefs.bedTimeMinutes, prefs.use24HourFormat)}"
                                        )
                                        SummaryRow(
                                            "Starter Items Created",
                                            "${uiState.tasks.size} tasks • ${uiState.goals.size} goals • ${uiState.habits.size} habits • ${uiState.events.size} events"
                                        )
                                        SummaryRow(
                                            "Notifications",
                                            if (prefs.notificationsEnabled) "Enabled" else "Off (can enable in Profile)"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Continue / Finish CTA Bar (Steps 1..7)
                if (step > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LifeRadarPrimaryButton(
                        text = if (step == 7) "Enter LifeRadar" else "Continue",
                        icon = if (step == 7) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = {
                            when (step) {
                                1 -> {
                                    onSaveProfile(displayName, languageName, countryName, timeZoneId, weekStartDay, use24Hour)
                                    onSetStep(2)
                                }
                                2 -> {
                                    onSaveLifeAreas(selectedAreas)
                                    onSetStep(3)
                                }
                                3 -> {
                                    onSaveDailySchedule(wakeUpMins, bedTimeMins, workStartMins, workEndMins, planMins, breakMins)
                                    onSetStep(4)
                                }
                                4 -> {
                                    onSavePriorityPreferences(planningStyle, reminderIntensity)
                                    onSetStep(5)
                                }
                                5 -> {
                                    onSaveNotificationChannels(
                                        notifyBriefing, notifyTasks, notifyEvents,
                                        notifyDeadlines, notifyHabits, notifyEvening, notifyWeekly
                                    )
                                    onSetStep(6)
                                }
                                6 -> onSetStep(7)
                                7 -> onCompleteOnboarding()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (step == 7) "onboarding_finish_button" else "onboarding_continue_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleLine(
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
private fun StarterItemCard(
    title: String,
    placeholder: String,
    icon: ImageVector,
    value: String,
    saved: Boolean,
    onValueChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    val extended = LocalLifeRadarColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (saved) extended.calmSuccess.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (saved) {
                    Text("Saved", style = MaterialTheme.typography.labelSmall, color = extended.calmSuccess)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LifeRadarFormInput(
                    value = value,
                    onValueChange = onValueChange,
                    label = placeholder,
                    modifier = Modifier.weight(1f)
                )
                LifeRadarSecondaryButton(
                    text = "Add",
                    onClick = onAdd,
                    enabled = value.trim().isNotBlank()
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}
