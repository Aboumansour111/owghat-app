package ir.aboumansour.owghat

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

fun Modifier.pullUp(by: Dp) = layout { m, c ->
    val p = m.measure(c); val d = by.roundToPx()
    layout(p.width, (p.height - d).coerceAtLeast(0)) { p.place(0, -d) }
}

@Composable
fun HomeScreen(go: (String) -> Unit) {
    val city = AppState.selectedCity
    val data = AppState.selectedData
    if (city == null || data == null) { Welcome(go); return }
    var now by remember(city.id) { mutableLongStateOf(localNow(city.tz)) }
    LaunchedEffect(city.id) {
        while (true) { now = localNow(city.tz); delay(1000 - System.currentTimeMillis() % 1000) }
    }
    val ed = epochDayOf(now)
    val off = AppState.hijriOffset
    val times = remember(data, ed) { data.days[dayKey(ed)] }
    val today = remember(data, ed) { momentsOf(data, ed) }
    val around = remember(data, ed) { aroundMoments(data, now) }
    val occ = remember(ed, off) { occasionsFor(ed, off) }
    val next = around.firstOrNull { it.at > now }
    val prev = around.lastOrNull { it.at <= now }
    val left = AppState.daysLeft(city.id)

    // فاز آسمان و موقعیت خورشید/ماه
    fun at(i: Int, list: List<Moment>) = list.firstOrNull { it.idx == i }?.at
    val fajr = at(1, today); val sunrise = at(2, today); val maghrib = at(5, today); val pref = at(6, today)
    val phase = if (fajr != null && sunrise != null && maghrib != null) when {
        now < fajr -> Phase.Night
        now < sunrise + 30 * 60_000 -> Phase.Dawn
        now < maghrib - 40 * 60_000 -> Phase.Day
        now < (pref ?: maghrib) + 25 * 60_000 -> Phase.Sunset
        else -> Phase.Night
    } else {
        val h = ((now % DAY_MS) / 3_600_000).toInt()
        when (h) { in 5..6 -> Phase.Dawn; in 7..16 -> Phase.Day; in 17..18 -> Phase.Sunset; else -> Phase.Night }
    }
    val isSun: Boolean; val frac: Float
    if (sunrise != null && maghrib != null && now in sunrise..maghrib) {
        isSun = true; frac = (now - sunrise).toFloat() / (maghrib - sunrise)
    } else {
        isSun = false
        val start: Long; val end: Long
        if (maghrib != null && now > maghrib) {
            start = maghrib; end = at(2, momentsOf(data, ed + 1)) ?: (maghrib + 11 * 3_600_000L)
        } else {
            end = sunrise ?: (now + 3_600_000L); start = at(5, momentsOf(data, ed - 1)) ?: (end - 11 * 3_600_000L)
        }
        frac = ((now - start).toFloat() / (end - start).coerceAtLeast(1L)).coerceIn(0f, 1f)
    }
    val cols = phaseColors(phase)
    val c0 by animateColorAsState(cols[0], tween(1500), label = "c0")
    val c1 by animateColorAsState(cols[1], tween(1500), label = "c1")
    val c2 by animateColorAsState(cols[2], tween(1500), label = "c2")
    val ctx = LocalContext.current

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                    .background(Brush.verticalGradient(listOf(c0, c1, c2)))
            ) {
                if (phase == Phase.Night) NightStars(Modifier.matchParentSize())
                Mountains(Modifier.matchParentSize())
                Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 60.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.logo_full), "درباره ما",
                            Modifier.size(42.dp).shadow(6.dp, CircleShape).clip(CircleShape).clickable { go("about") })
                        Spacer(Modifier.width(10.dp))
                        Text("اوقات شرعی یمانی", color = Color.White, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        CityChip(city, go)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(WEEKDAYS[faWeekday(ed)], color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.titleMedium)
                        if (isHoliday(ed, occ)) {
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = CircleShape, color = HolidayRed) {
                                Text("تعطیل", color = Color.White, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(shamsiText(ed), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 44.sp)
                    Text("${hijriText(ed, off)}   •   ${gregText(ed)}", color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    SunArc(frac, isSun, Modifier.fillMaxWidth().height(110.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text("طلوع ${fmtHM(times?.getOrNull(2))}", color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        Text("غروب ${fmtHM(times?.getOrNull(5))}", color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item {
            Box(Modifier.pullUp(44.dp)) { CountdownCard(next, prev, now) }
        }
        if (times == null || (left != null && left < 30)) item {
            WarningCard(
                if (times == null) "اوقات امروز برای ${city.name} موجود نیست. لطفاً اوقات را به‌روزرسانی کنید."
                else "تنها ${fa(left!!)} روز از اوقات ذخیره‌شده ${city.name} باقی مانده است.",
            ) { AppState.startDownload(city, false) }
        }
        if (occ.isNotEmpty()) item { OccasionsCard("مناسبت‌های امروز", occ) }
        item {
            Text("اوقات شرعی ${city.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp))
        }
        if (times != null) {
            val nextIdx = today.firstOrNull { it.at == next?.at }?.idx
            for (r in 0 until 4) item {
                Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    for (c in 0 until 2) {
                        val i = r * 2 + c
                        val m = today.firstOrNull { it.idx == i }
                        PrayerTile(i, times.getOrNull(i), isNext = i == nextIdx,
                            isPast = m != null && m.at <= now, modifier = Modifier.weight(1f).padding(4.dp))
                    }
                }
            }
        }
        item {
            Text(SOURCE_TEXT, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.secondary, textDecoration = TextDecoration.Underline,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 20.dp, end = 20.dp)
                    .clip(RoundedCornerShape(8.dp)).clickable { openUrl(ctx, SOURCE_URL) }.padding(6.dp))
        }
    }
}

@Composable
private fun CityChip(city: City, go: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f), modifier = Modifier.clip(CircleShape).clickable { open = true }) {
            Row(Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = StarYellow, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(city.name, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Icon(Icons.Default.ArrowDropDown, null, tint = Color.White)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (id in AppState.ids) {
                val c = cityById(id) ?: continue
                DropdownMenuItem(
                    text = { Text(c.name, fontWeight = if (id == city.id) FontWeight.Bold else FontWeight.Normal) },
                    onClick = { AppState.select(id); open = false },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("مدیریت شهرها…") }, onClick = { open = false; go("cities") })
        }
    }
}

@Composable
private fun CountdownCard(next: Moment?, prev: Moment?, now: Long) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
        if (next == null) {
            Text("داده‌ای برای شمارش معکوس موجود نیست", Modifier.padding(24.dp))
            return@Card
        }
        val t = rememberInfiniteTransition(label = "pulse")
        val s by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "s")
        Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("مانده تا ${PRAYER_NAMES[next.idx]}", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fmtCountdown(next.at - now), fontSize = 40.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                val mins = ((next.at % DAY_MS) / 60_000).toInt()
                Text("ساعت ${fa(p2(mins / 60) + ":" + p2(mins % 60))}", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                Modifier.size(76.dp).scale(s).shadow(8.dp, CircleShape)
                    .background(Brush.linearGradient(listOf(Sky, Navy)), CircleShape),
                contentAlignment = Alignment.Center,
            ) { PrayerIcon(next.idx, Color.White, Modifier.size(44.dp)) }
        }
        val p = if (prev != null) ((now - prev.at).toFloat() / (next.at - prev.at).coerceAtLeast(1L)).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
            progress = { p },
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 18.dp).height(8.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
fun PrayerTile(idx: Int, time: String?, isNext: Boolean, isPast: Boolean, modifier: Modifier = Modifier) {
    val accent = PRAYER_COLORS[idx]
    val t = rememberInfiniteTransition(label = "tile")
    val sc by t.animateFloat(1f, if (isNext) 1.025f else 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "sc")
    Card(
        modifier.scale(sc).alpha(if (isPast) 0.6f else 1f),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isNext) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 8.dp else 2.dp),
        border = if (isNext) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .then(if (isNext) Modifier.background(Brush.linearGradient(listOf(Navy, Color(0xFF0098D4)))) else Modifier)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(46.dp).background(if (isNext) Color.White.copy(alpha = 0.18f) else accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { PrayerIcon(idx, if (isNext) StarYellow else accent, Modifier.size(30.dp)) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(PRAYER_NAMES[idx], style = MaterialTheme.typography.labelLarge,
                    color = if (isNext) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fmtHM(time), fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = if (isNext) Color.White else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun WarningCard(text: String, onUpdate: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, null, tint = Color(0xFFE09000))
            Spacer(Modifier.width(10.dp))
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(6.dp))
            FilledTonalButton(onClick = onUpdate, contentPadding = PaddingValues(horizontal = 12.dp)) {
                Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("به‌روزرسانی")
            }
        }
    }
}

@Composable
fun OccasionsCard(title: String, occ: List<Occasion>, prefix: ((Occasion) -> String)? = null) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            for (o in occ) OccasionRow(o, prefix?.invoke(o))
        }
    }
}

@Composable
fun OccasionRow(o: Occasion, prefix: String? = null) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(if (o.holiday) holidayColor() else MaterialTheme.colorScheme.secondary, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text((prefix?.let { "$it  " } ?: "") + o.title + if (o.holiday) " (تعطیل)" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = if (o.holiday) holidayColor() else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Welcome(go: (String) -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(phaseColors(Phase.Day))),
    ) {
        Mountains(Modifier.matchParentSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Image(painterResource(R.drawable.logo_full), null, Modifier.size(140.dp).shadow(16.dp, CircleShape).clip(CircleShape))
            Spacer(Modifier.height(24.dp))
            Text("اوقات شرعی یمانی", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("برای شروع، شهر خود را انتخاب کنید تا اوقات یک سال به‌صورت آفلاین ذخیره شود.",
                color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Button(onClick = { go("picker") }, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.LocationOn, null); Spacer(Modifier.width(6.dp)); Text("انتخاب شهر")
            }
        }
    }
}
