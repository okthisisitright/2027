package com.archive2027.ui

import android.Manifest
import android.app.TimePickerDialog
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archive2027.ArchiveViewModel
import com.archive2027.data.RelisReceiver
import com.archive2027.domain.Preferences
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun SettingsScreen(preferences: Preferences, model: ArchiveViewModel, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(preferences.creditName) }
    var reduced by rememberSaveable { mutableStateOf(preferences.reducedMotion) }
    var reminder by rememberSaveable { mutableStateOf(preferences.reminder) }
    var reminderMinute by rememberSaveable { mutableIntStateOf(preferences.reminderMinute) }
    var daily by rememberSaveable { mutableStateOf(preferences.dailyPercent.toString()) }
    var weekly by rememberSaveable { mutableStateOf(preferences.weeklyDays.toString()) }
    var milestone by rememberSaveable { mutableStateOf(preferences.milestoneGrants) }
    var pack by rememberSaveable { mutableStateOf(preferences.packPrice.toString()) }
    var packageName by rememberSaveable { mutableStateOf(preferences.relisPackage) }
    var certificate by rememberSaveable { mutableStateOf(preferences.relisCertificate) }
    val context = LocalContext.current
    val busy by model.saving.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        reminder = allowed
        if (!allowed) model.show("Turn on notifications for 2027 in Android settings to enable reminders.")
    }
    var restore by rememberSaveable { mutableStateOf<String?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) model.exportBackup(uri)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) restore = uri.toString()
    }
    val time = LocalTime.of(reminderMinute / 60, reminderMinute % 60)
    val valid = name.isNotBlank() && daily.toIntOrNull() in 0..100 && weekly.toIntOrNull() in 0..7 &&
        pack.toIntOrNull() in 0..1_000_000 && ((packageName.isBlank() && certificate.isBlank()) ||
        (packageName.trim().matches(Regex("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+")) &&
        RelisReceiver.certificatePin(certificate) != null))
    Page {
        Heading("Settings")
        Section("Daily ritual")
        SettingSwitch("Reduce motion", reduced) { reduced = it }
        SettingSwitch("Daily reminder", reminder) { on ->
            if (on && Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else reminder = on
        }
        if (reminder) Action("Reminder time · ${time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))}", {
            TimePickerDialog(context, { _, hour, minute -> reminderMinute = hour * 60 + minute },
                time.hour, time.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
        }, background = Lift, foreground = White)
        Hairline()
        Section("Rewards")
        Field(name, { name = it }, "Currency name", max = 20)
        Body("Set a threshold or price to 0 to disable that option.")
        NumberField(daily, { daily = it }, "Daily completion percent", 3)
        NumberField(weekly, { weekly = it }, "Complete days per week", 1)
        NumberField(pack, { pack = it }, "Sealed pack price", 7)
        SettingSwitch("Award a pack for achieved goals", milestone) { milestone = it }
        Hairline()
        Section("Relis")
        Body("Use the package name and SHA-256 signing fingerprint from your trusted Relis build.")
        Field(packageName, { packageName = it }, "Relis package", max = 160)
        Field(certificate, { certificate = it }, "Signing fingerprint", lines = 2, max = 120)
        Hairline()
        Section("Backup")
        Body("A backup includes your photos and personal entries. Keep it somewhere private.")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Action("Export backup", { export.launch("2027-archive.zip") }, enabled = !busy, background = Lift, foreground = White)
            Action("Import backup", { import.launch(arrayOf("application/zip", "application/octet-stream")) },
                enabled = !busy, background = Lift, foreground = White)
        }
        Action("Save settings", {
            model.savePreferences(Preferences(name, reduced, reminder, reminderMinute,
                requireNotNull(daily.toIntOrNull()), requireNotNull(weekly.toIntOrNull()), milestone,
                requireNotNull(pack.toIntOrNull()), packageName, certificate), close)
        }, Modifier.fillMaxWidth(), enabled = valid && !busy)
    }
    restore?.let { uri ->
        FormDialog("Replace this archive?", { restore = null }) {
            Body("Importing replaces the photos, entries, goals, and rewards on this device. You can export a backup first.")
            Action("Replace archive", { restore = null; model.restoreBackup(Uri.parse(uri)) }, background = Rose)
        }
    }

}

@Composable
private fun SettingSwitch(label: String, state: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 49.dp).toggleable(state, role = Role.Switch, onValueChange = set),
        verticalAlignment = Alignment.CenterVertically) {
        Body(label, Modifier.weight(1f), White)
        Switch(state, onCheckedChange = null)
    }
}

@Composable
private fun NumberField(value: String, set: (String) -> Unit, label: String, length: Int) =
    Field(value, { set(it.filter { char -> char in '0'..'9' }) }, label, max = length,
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
