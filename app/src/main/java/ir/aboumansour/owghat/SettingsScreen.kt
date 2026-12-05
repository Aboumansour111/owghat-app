package ir.aboumansour.owghat

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun NavRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(12.dp))
        Text(text, Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null)
    }
}

@Composable
fun SettingsScreen(go: (String) -> Unit) {
    val tz = AppState.selectedCity?.tz ?: 3.5
    val today = remember { epochDayOf(localNow(tz)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle("تنظیمات")
        AzanSection()
        SectionCard("تنظیم تاریخ قمری") {
            Text("اگر تاریخ قمری با تقویم رسمی منطقه شما تفاوت دارد، آن را تا ۳ روز جابه‌جا کنید.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { AppState.changeOffset(AppState.hijriOffset + 1) }, enabled = AppState.hijriOffset < 3) {
                    Icon(Icons.Default.Add, "افزایش")
                }
                Text(
                    (if (AppState.hijriOffset > 0) "+" else "") + fa(AppState.hijriOffset) + " روز",
                    Modifier.width(80.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                )
                FilledTonalIconButton(onClick = { AppState.changeOffset(AppState.hijriOffset - 1) }, enabled = AppState.hijriOffset > -3) {
                    Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("امروز: ${hijriText(today, AppState.hijriOffset)}", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        }
        SectionCard("ظاهر") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("خودکار", "روشن", "تیره").forEachIndexed { i, s ->
                    FilterChip(selected = AppState.themeMode == i, onClick = { AppState.changeTheme(i) }, label = { Text(s) })
                }
            }
        }
        SectionCard("بیشتر") {
            NavRow(Icons.Default.LocationOn, "مدیریت شهرها") { go("cities") }
            NavRow(Icons.Default.Info, "درباره ما") { go("about") }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (_: Exception) { null } ?: ""
    }
    val t = rememberInfiniteTransition(label = "float")
    val dy by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "dy")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle("درباره ما", onBack)
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(32.dp))
                .background(Brush.verticalGradient(phaseColors(Phase.Dawn))),
            contentAlignment = Alignment.Center,
        ) {
            Mountains(Modifier.matchParentSize())
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.logo_full), null,
                    Modifier.offset(y = dy.dp).size(128.dp).shadow(18.dp, CircleShape).clip(CircleShape))
                Spacer(Modifier.height(16.dp))
                Text("اوقات شرعی یمانی", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("نسخه ${fa(version)}", color = Color.White.copy(alpha = 0.85f))
            }
        }
        Spacer(Modifier.height(6.dp))
        SectionCard("امکانات") {
            listOf(
                "اوقات هشت‌گانه شرعی برای ۴۸ شهر ایران و افغانستان",
                "ذخیره آفلاین اوقات یک سال کامل",
                "شمارش معکوس تا وقت بعدی و نمایش موقعیت خورشید",
                "تقویم شمسی با تاریخ قمری و میلادی، مناسبت‌ها و تعطیلات",
                "چند شهر همزمان و حالت روشن و تیره",
            ).forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        SectionCard("توسعه‌دهندگان") {
            Text("این اپلیکیشن توسط جمعی از مؤمنین به سید احمدالحسن (وصی و فرستاده امام مهدی علیه‌السلام) توسعه داده شده است.",
                style = MaterialTheme.typography.bodyMedium, lineHeight = 26.sp)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { openUrl(ctx, TELEGRAM_URL) }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF229ED9), contentColor = Color.White),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, null); Spacer(Modifier.width(8.dp)); Text("کانال تلگرام ما", fontWeight = FontWeight.Bold)
            }
        }
        SectionCard("منبع داده") {
            Text(SOURCE_TEXT, color = MaterialTheme.colorScheme.secondary, textDecoration = TextDecoration.Underline,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { openUrl(ctx, SOURCE_URL) }.padding(4.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}
