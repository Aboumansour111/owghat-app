package ir.aboumansour.owghat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

const val TELEGRAM_URL = "https://t.me/azan10313"
const val SOURCE_URL = "https://www.praytime-almahdyoon.com/"
const val SOURCE_TEXT = "منبع اوقات شرعی: سایت اوقات شرعی مکتب مبارک نجف اشرف"

fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) { }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppState.init(applicationContext)
        setContent {
            val dark = when (AppState.themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                OwghatTheme(dark) { AppRoot(dark) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AzanState.tick++
        AzanState.refresh()
    }
}

@Composable
fun AppRoot(dark: Boolean) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    val view = LocalView.current
    val heroVisible = tab == 0 && sub == null
    SideEffect {
        val w = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = !dark && !heroVisible
    }
    BackHandler(enabled = sub != null || tab != 0) {
        if (sub != null) sub = null else tab = 0
    }
    val go: (String) -> Unit = { r ->
        when (r) {
            "picker" -> { tab = 2; sub = "picker" }
            "about" -> sub = "about"
            "cities" -> { tab = 2; sub = null }
            else -> sub = null
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                val items = listOf(
                    Triple("خانه", Icons.Default.Home, 0), Triple("تقویم", Icons.Default.DateRange, 1),
                    Triple("قبله‌نما", QiblaIcon, 4),
                    Triple("شهرها", Icons.Default.LocationOn, 2), Triple("تنظیمات", Icons.Default.Settings, 3),
                )
                for ((label, icon, i) in items) {
                    NavigationBarItem(
                        selected = tab == i && sub != "about",
                        onClick = { tab = i; sub = null },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false) },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(bottom = pad.calculateBottomPadding())) {
            AnimatedContent(
                targetState = Pair(tab, sub),
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "nav",
            ) { (t, s) ->
                when {
                    s == "about" -> AboutScreen(onBack = { sub = null })
                    s == "picker" -> CityPickerScreen(onBack = { sub = null })
                    t == 0 -> HomeScreen(go)
                    t == 1 -> CalendarScreen()
                    t == 2 -> CitiesScreen(go)
                    t == 4 -> QiblaScreen()
                    else -> SettingsScreen(go)
                }
            }
        }
    }
    DownloadDialog()
}

@Composable
fun DownloadDialog() {
    val d = AppState.download ?: return
    AlertDialog(
        onDismissRequest = {},
        title = { Text("دریافت اوقات ${d.city.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                if (d.running) {
                    val p = if (d.total > 0) d.done.toFloat() / d.total else 0f
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(if (d.total > 0) "${fa((p * 100).toInt())}٪  •  ${fa(d.done)} از ${fa(d.total)} روز" else "…",
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(d.msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(d.error ?: "", color = MaterialTheme.colorScheme.error)
                    if (d.hasPartial) {
                        Spacer(Modifier.height(8.dp))
                        Text("می‌توانید با داده‌های دریافت‌شده ادامه دهید و بعداً دوباره تلاش کنید.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (!d.running) TextButton(onClick = { AppState.startDownload(d.city, false) }) { Text("تلاش مجدد") }
        },
        dismissButton = {
            when {
                d.running -> TextButton(onClick = { AppState.cancelDownload() }) { Text("لغو") }
                d.hasPartial -> TextButton(onClick = { AppState.continuePartial() }) { Text("ادامه با داده‌های ناقص") }
                else -> TextButton(onClick = { AppState.cancelDownload() }) { Text("بستن") }
            }
        },
    )
}
