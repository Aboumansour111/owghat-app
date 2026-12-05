package ir.aboumansour.owghat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun mb(bytes: Long): String {
    val v = bytes / 1_048_576.0
    return fa(String.format(java.util.Locale.US, "%.1f", v)) + " مگابایت"
}

@Composable
private fun StopGlyph() {
    Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.onSecondaryContainer))
}

@Composable
fun AzanSection() {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val tick = AzanState.tick // بازخوانی وضعیت مجوزها پس از بازگشت از تنظیمات
    var askDownload by remember { mutableStateOf(false) }
    var askExact by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (!AzanScheduler.canExact(ctx)) askExact = true
    }

    fun turnOn(idx: Int) {
        AzanState.setEnabled(idx, true)
        if (!AzanState.hasAnyVoice()) { askDownload = true; return }
        if (needsNotifPermission(ctx)) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else if (!AzanScheduler.canExact(ctx)) askExact = true
    }

    SectionCard("اذان‌گو") {
        Text("صدای اذان را انتخاب و دانلود کنید. فایل صوتی فقط یک بار دانلود و روی گوشی ذخیره می‌شود.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        for (v in AZAN_VOICES) VoiceRow(v)

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(6.dp))
        Text("پخش خودکار اذان", fontWeight = FontWeight.Bold)
        for ((idx, name) in AZAN_PRAYERS) {
            val on = AzanState.enabled[idx] == true
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable { if (on) AzanState.setEnabled(idx, false) else turnOn(idx) }
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(PRAYER_COLORS[idx]))
                Spacer(Modifier.width(10.dp))
                Text(name, Modifier.weight(1f))
                Switch(checked = on, onCheckedChange = { if (it) turnOn(idx) else AzanState.setEnabled(idx, false) })
            }
        }
        val anyOn = AzanState.enabled.values.any { it }
        if (anyOn && !AzanState.hasAnyVoice()) {
            Spacer(Modifier.height(6.dp))
            Notice(Icons.Default.Warning, "هنوز صدای اذانی دانلود نشده است؛ تا دانلود نکنید، اذان پخش نمی‌شود.", MaterialTheme.colorScheme.error)
        }
        if (anyOn && AzanState.hasAnyVoice()) {
            AzanState.nextText?.let {
                Spacer(Modifier.height(6.dp))
                Notice(Icons.Default.Notifications, "اذان بعدی: $it", MaterialTheme.colorScheme.secondary)
            } ?: run {
                Spacer(Modifier.height(6.dp))
                Notice(Icons.Default.Warning, "برای زمان‌بندی اذان، ابتدا اوقات یک شهر را دریافت کنید.", MaterialTheme.colorScheme.error)
            }
            if (needsNotifPermission(ctx)) {
                Spacer(Modifier.height(6.dp))
                Notice(Icons.Default.Warning, "اجازه نمایش اعلان داده نشده؛ دکمه «توقف» اذان دیده نمی‌شود.", MaterialTheme.colorScheme.error)
                TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("اجازه اعلان") }
            }
            if (!AzanScheduler.canExact(ctx)) {
                Spacer(Modifier.height(6.dp))
                Notice(Icons.Default.Warning, "اجازه «هشدار و یادآور» خاموش است؛ اذان ممکن است با تأخیر پخش شود.", MaterialTheme.colorScheme.error)
                TextButton(onClick = { openExactAlarmSettings(ctx) }) { Text("روشن کردن در تنظیمات") }
            }
        }

        if (anyOn) {
            Spacer(Modifier.height(8.dp))
            val ok = isIgnoringBattery(ctx)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp),
            ) {
                Text(if (ok) "بهینه‌سازی باتری برای این برنامه خاموش است ✓" else "نکته: بهینه‌سازی باتری",
                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                if (!ok) {
                    Spacer(Modifier.height(4.dp))
                    Text("برخی گوشی‌ها (مثل شیائومی، هوآوی و سامسونگ) برای صرفه‌جویی در باتری، هشدارهای برنامه را متوقف می‌کنند. " +
                        "برای پخش مطمئن اذان، بهینه‌سازی باتری را برای «اوقات شرعی یمانی» خاموش کنید.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { openBatterySettings(ctx) }, shape = RoundedCornerShape(14.dp)) {
                        Text("تنظیمات بهینه‌سازی باتری")
                    }
                }
            }
        }
    }

    if (askDownload) {
        val sel = AZAN_VOICES.firstOrNull { it.id == AzanState.voice } ?: AZAN_VOICES[0]
        AlertDialog(
            onDismissRequest = { askDownload = false },
            title = { Text("دانلود صدای اذان", fontWeight = FontWeight.Bold) },
            text = { Text("برای پخش اذان، ابتدا صدای یکی از اذان‌گوها را دانلود کنید.\nصدای انتخاب‌شده: ${sel.label} (${mb(sel.bytes)})") },
            confirmButton = {
                TextButton(onClick = {
                    askDownload = false
                    AzanState.download(sel)
                    if (needsNotifPermission(ctx)) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else if (!AzanScheduler.canExact(ctx)) askExact = true
                }) { Text("دانلود") }
            },
            dismissButton = { TextButton(onClick = { askDownload = false }) { Text("بعداً") } },
        )
    }
    if (askExact) {
        AlertDialog(
            onDismissRequest = { askExact = false },
            title = { Text("اجازه زمان‌بندی دقیق", fontWeight = FontWeight.Bold) },
            text = { Text("برای پخش اذان سرِ وقت، اجازه «هشدار و یادآور» (Alarms & reminders) را برای این برنامه روشن کنید.") },
            confirmButton = { TextButton(onClick = { askExact = false; openExactAlarmSettings(ctx) }) { Text("رفتن به تنظیمات") } },
            dismissButton = { TextButton(onClick = { askExact = false }) { Text("بعداً") } },
        )
    }
}

@Composable
private fun Notice(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun VoiceRow(v: AzanVoice) {
    val selected = AzanState.voice == v.id
    val has = AzanState.downloaded[v.id] == true
    val d = AzanState.dl[v.id]
    val border = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp))
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(18.dp))
            .clickable { AzanState.selectVoice(v.id) }.padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = { AzanState.selectVoice(v.id) })
            Column(Modifier.weight(1f)) {
                Text(v.label, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (has) {
                        Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("دانلود شده  •  ${mb(v.bytes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    } else {
                        Text(mb(v.bytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            when {
                has -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(onClick = { AzanState.togglePreview(v) }) {
                        if (AzanState.playing == v.id) StopGlyph() else Icon(Icons.Default.PlayArrow, "پخش نمونه")
                    }
                    IconButton(onClick = { AzanState.delete(v) }) { Icon(Icons.Default.Delete, "حذف", tint = MaterialTheme.colorScheme.error) }
                }
                d != null && d.running -> IconButton(onClick = { AzanState.cancel(v) }) { Icon(Icons.Default.Close, "لغو") }
                d?.error != null -> FilledTonalButton(onClick = { AzanState.download(v) }) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("تلاش مجدد")
                }
                else -> FilledTonalButton(onClick = { AzanState.download(v) }) {
                    Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("دانلود")
                }
            }
        }
        if (d != null && d.running) {
            val total = if (d.total > 0) d.total else v.bytes
            val p = (d.done.toFloat() / total).coerceIn(0f, 1f)
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                LinearProgressIndicator(progress = { p },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text("${fa((p * 100).toInt())}٪  •  ${mb(d.done)} از ${mb(total)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (d?.error != null && !d.running) {
            Text(d.error, Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
