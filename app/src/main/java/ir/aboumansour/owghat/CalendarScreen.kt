@file:OptIn(ExperimentalMaterial3Api::class)

package ir.aboumansour.owghat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private const val BASE_PAGE = 1200

private fun monthOfPage(ty: Int, tm: Int, page: Int): Pair<Int, Int> {
    val idx = ty * 12 + (tm - 1) + (page - BASE_PAGE)
    return Pair(Math.floorDiv(idx, 12), Math.floorMod(idx, 12) + 1)
}

@Composable
fun CalendarScreen() {
    val tz = AppState.selectedCity?.tz ?: 3.5
    val todayEd = remember { epochDayOf(localNow(tz)) }
    val tj = remember(todayEd) { epochToJ(todayEd) }
    val off = AppState.hijriOffset
    val pager = rememberPagerState(initialPage = BASE_PAGE) { BASE_PAGE * 2 }
    val scope = rememberCoroutineScope()
    var sheetEd by remember { mutableStateOf<Long?>(null) }
    val (cy, cm) = monthOfPage(tj.y, tj.m, pager.currentPage)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()) {
        // سرصفحه ماه
        Box(
            Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Navy, Color(0xFF0098D4))))
                .padding(vertical = 14.dp, horizontal = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "ماه قبل")
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${J_MONTHS[cm - 1]} ${fa(cy)}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    val first = jToEpoch(cy, cm, 1); val last = first + jMonthLen(cy, cm) - 1
                    val h1 = hijri(first, off); val h2 = hijri(last, off)
                    val g1 = epochToG(first); val g2 = epochToG(last)
                    Text(
                        (if (h1.m == h2.m) H_MONTHS[h1.m - 1] else "${H_MONTHS[h1.m - 1]} – ${H_MONTHS[h2.m - 1]}") + " ${fa(h2.y)}",
                        color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                    )
                    Text("${G_MONTHS[g1.m - 1]} – ${G_MONTHS[g2.m - 1]} ${fa(g2.y)}",
                        color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                }
                FilledTonalIconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "ماه بعد")
                }
            }
        }
        if (pager.currentPage != BASE_PAGE) {
            TextButton(onClick = { scope.launch { pager.animateScrollToPage(BASE_PAGE) } },
                modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("بازگشت به امروز") }
        }
        Row(Modifier.padding(horizontal = 12.dp)) {
            WEEK_SHORT.forEachIndexed { i, s ->
                Text(s, Modifier.weight(1f).padding(vertical = 6.dp), fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = if (i == 6) holidayColor() else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), beyondViewportPageCount = 1) { page ->
            val (y, m) = monthOfPage(tj.y, tj.m, page)
            MonthGrid(y, m, todayEd, off) { sheetEd = it }
        }
        // مناسبت‌های ماه
        val monthOcc = remember(cy, cm, off) {
            val f = jToEpoch(cy, cm, 1)
            (0 until jMonthLen(cy, cm)).flatMap { d -> occasionsFor(f + d, off).map { (d + 1) to it } }
        }
        if (monthOcc.isNotEmpty()) {
            Card(
                Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("مناسبت‌های ${J_MONTHS[cm - 1]}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    for ((d, o) in monthOcc) OccasionRow(o, "${fa(d)} ${J_MONTHS[cm - 1]}:")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    sheetEd?.let { ed ->
        ModalBottomSheet(
            onDismissRequest = { sheetEd = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) { DayDetails(ed, off) }
    }
}

@Composable
private fun MonthGrid(y: Int, m: Int, todayEd: Long, off: Int, onDay: (Long) -> Unit) {
    val first = remember(y, m) { jToEpoch(y, m, 1) }
    val len = remember(y, m) { jMonthLen(y, m) }
    val occ = remember(y, m, off) { List(len) { occasionsFor(first + it, off) } }
    val lead = faWeekday(first)
    val rows = (lead + len + 6) / 7
    Column(Modifier.padding(horizontal = 12.dp)) {
        for (r in 0 until rows) {
            Row {
                for (c in 0 until 7) {
                    val i = r * 7 + c - lead
                    if (i in 0 until len) {
                        DayCell(first + i, i + 1, occ[i], first + i == todayEd, off, Modifier.weight(1f), onDay)
                    } else Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DayCell(ed: Long, jd: Int, occ: List<Occasion>, today: Boolean, off: Int, modifier: Modifier, onDay: (Long) -> Unit) {
    val holiday = isHoliday(ed, occ)
    val cs = MaterialTheme.colorScheme
    val bg = when {
        today -> Brush.linearGradient(listOf(Navy, Color(0xFF0098D4)))
        holiday -> Brush.linearGradient(listOf(holidayColor().copy(alpha = 0.10f), holidayColor().copy(alpha = 0.10f)))
        else -> Brush.linearGradient(listOf(cs.surfaceContainer, cs.surfaceContainer))
    }
    val fg = when { today -> Color.White; holiday -> holidayColor(); else -> cs.onSurface }
    Box(
        modifier.aspectRatio(0.82f).padding(3.dp).clip(RoundedCornerShape(14.dp)).background(bg)
            .then(if (!today) Modifier.border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)) else Modifier)
            .clickable { onDay(ed) },
    ) {
        Text(fa(hijri(ed, off).d), Modifier.align(Alignment.TopStart).padding(start = 5.dp, top = 2.dp),
            fontSize = 9.sp, color = fg.copy(alpha = 0.6f))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fa(jd), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = fg)
            Text(fa(epochToG(ed).d), fontSize = 10.sp, color = fg.copy(alpha = 0.6f), lineHeight = 12.sp)
        }
        if (occ.isNotEmpty()) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(6.dp)
                    .background(if (today) StarYellow else if (occ.any { it.holiday }) holidayColor() else cs.secondary, CircleShape)
            )
        }
    }
}

@Composable
private fun DayDetails(ed: Long, off: Int) {
    val occ = remember(ed, off) { occasionsFor(ed, off) }
    val city = AppState.selectedCity
    val times = AppState.selectedData?.days?.get(dayKey(ed))
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).background(Brush.linearGradient(listOf(Navy, Sky)), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(fa(epochToJ(ed).d), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("${WEEKDAYS[faWeekday(ed)]} ${shamsiText(ed)}", fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isHoliday(ed, occ)) holidayColor() else MaterialTheme.colorScheme.onSurface)
                Text("قمری: ${hijriText(ed, off)}", style = MaterialTheme.typography.bodyMedium)
                Text("میلادی: ${gregText(ed)}", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (occ.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            for (o in occ) OccasionRow(o)
        }
        Spacer(Modifier.height(14.dp))
        if (city != null && times != null) {
            Text("اوقات شرعی ${city.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            for (r in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    for (c in 0 until 2) {
                        val i = r * 2 + c
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PrayerIcon(i, PRAYER_COLORS[i], Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(PRAYER_NAMES[i], Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Text(fmtHM(times.getOrNull(i)), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Text(if (city == null) "برای دیدن اوقات، ابتدا یک شهر اضافه کنید." else "اوقات این روز برای ${city.name} ذخیره نشده است.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
