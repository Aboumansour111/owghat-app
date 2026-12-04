@file:OptIn(ExperimentalMaterial3Api::class)

package ir.aboumansour.owghat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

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
        MonthHeader(cy, cm, off,
            onPrev = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
            onNext = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } })
        AnimatedVisibility(pager.currentPage != BASE_PAGE, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            TextButton(onClick = { scope.launch { pager.animateScrollToPage(BASE_PAGE) } }) { Text("بازگشت به امروز") }
        }
        WeekdayHeader()
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), beyondViewportPageCount = 1) { page ->
            val (y, m) = monthOfPage(tj.y, tj.m, page)
            val pageOffset = (pager.currentPage - page) + pager.currentPageOffsetFraction
            val o = abs(pageOffset).coerceIn(0f, 1f)
            Box(Modifier.graphicsLayer {
                alpha = 1f - 0.45f * o
                val sc = 1f - 0.08f * o
                scaleX = sc; scaleY = sc
                rotationY = pageOffset * -8f
                cameraDistance = 12f * density
            }) {
                MonthGrid(y, m, todayEd, off) { sheetEd = it }
            }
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

private val HeaderGrad = listOf(Color(0xFF231F7A), Navy, Color(0xFF0B7FC4), Color(0xFF00A9E8))

@Composable
private fun MonthHeader(cy: Int, cm: Int, off: Int, onPrev: () -> Unit, onNext: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(10.dp, RoundedCornerShape(30.dp), ambientColor = Navy, spotColor = Sky)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(HeaderGrad))
    ) {
        NightStars(Modifier.matchParentSize())
        Canvas(Modifier.matchParentSize()) {
            val r = size.height * 0.42f
            drawPath(crescentPath(Offset(size.width * 0.12f, size.height * 0.3f), r * 0.5f), StarYellow.copy(alpha = 0.18f))
            drawCircle(Color.White.copy(alpha = 0.06f), size.height * 0.9f, Offset(size.width * 0.95f, size.height * 1.1f))
        }
        Row(Modifier.padding(vertical = 16.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = onPrev,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.White.copy(alpha = 0.16f), contentColor = Color.White)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "ماه قبل")
            }
            AnimatedContent(
                targetState = cy * 12 + cm, modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInVertically(tween(260)) { it / 2 * dir } + fadeIn(tween(260))) togetherWith
                        (slideOutVertically(tween(200)) { -it / 2 * dir } + fadeOut(tween(200)))
                }, label = "month",
            ) { key ->
                val y = Math.floorDiv(key - 1, 12); val m = key - y * 12
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${J_MONTHS[m - 1]} ${fa(y)}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    val first = jToEpoch(y, m, 1); val last = first + jMonthLen(y, m) - 1
                    val h1 = hijri(first, off); val h2 = hijri(last, off)
                    val g1 = epochToG(first); val g2 = epochToG(last)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeaderChip((if (h1.m == h2.m) H_MONTHS[h1.m - 1] else "${H_MONTHS[h1.m - 1]} – ${H_MONTHS[h2.m - 1]}") + " ${fa(h2.y)}", StarYellow)
                    }
                    Spacer(Modifier.height(4.dp))
                    HeaderChip("${G_MONTHS[g1.m - 1]} – ${G_MONTHS[g2.m - 1]} ${fa(g2.y)}", Sky)
                }
            }
            FilledTonalIconButton(onClick = onNext,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.White.copy(alpha = 0.16f), contentColor = Color.White)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "ماه بعد")
            }
        }
    }
}

@Composable
private fun HeaderChip(text: String, dot: Color) {
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(dot, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun WeekdayHeader() {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHigh).padding(vertical = 8.dp)
    ) {
        WEEK_SHORT.forEachIndexed { i, s ->
            Text(s, Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                color = if (i == 6) holidayColor() else cs.primary)
        }
    }
}

@Composable
private fun MonthGrid(y: Int, m: Int, todayEd: Long, off: Int, onDay: (Long) -> Unit) {
    val first = remember(y, m) { jToEpoch(y, m, 1) }
    val len = remember(y, m) { jMonthLen(y, m) }
    val occ = remember(y, m, off) { List(len) { occasionsFor(first + it, off) } }
    val lead = faWeekday(first)
    val rows = (lead + len + 6) / 7
    Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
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
    val friday = faWeekday(ed) == 6
    val holiday = isHoliday(ed, occ)
    val cs = MaterialTheme.colorScheme
    val red = holidayColor()
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        today -> Brush.linearGradient(listOf(Navy, Color(0xFF0B7FC4), Sky))
        holiday -> Brush.verticalGradient(listOf(red.copy(alpha = 0.16f), red.copy(alpha = 0.05f)))
        else -> Brush.verticalGradient(listOf(cs.surfaceContainerLowest, cs.surfaceContainerHigh))
    }
    val fg = when { today -> Color.White; holiday -> red; else -> cs.onSurface }
    val glow = if (today) {
        val t = rememberInfiniteTransition(label = "glow")
        t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "g").value
    } else 0f
    Box(
        modifier.aspectRatio(0.8f).padding(3.dp)
            .then(
                if (today) Modifier
                    .drawBehind {
                        drawRoundRect(
                            Brush.radialGradient(listOf(Sky.copy(alpha = 0.55f * glow), Color.Transparent),
                                center = center, radius = size.maxDimension * 0.85f),
                            topLeft = Offset(-6.dp.toPx(), -6.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(size.width + 12.dp.toPx(), size.height + 12.dp.toPx()),
                            cornerRadius = CornerRadius(20.dp.toPx()),
                        )
                    }
                    .shadow(8.dp, shape, ambientColor = Sky, spotColor = Sky)
                else Modifier.shadow(if (holiday) 1.dp else 2.dp, shape, ambientColor = Navy.copy(alpha = 0.3f), spotColor = Navy.copy(alpha = 0.3f))
            )
            .clip(shape).background(bg)
            .border(
                if (today) 2.dp else 1.dp,
                if (today) Brush.sweepGradient(listOf(StarYellow, Sky, Color.White, StarYellow))
                else Brush.linearGradient(listOf(if (holiday) red.copy(alpha = 0.35f) else cs.outlineVariant, cs.outlineVariant.copy(alpha = 0.4f))),
                shape,
            )
            .clickable { onDay(ed) },
    ) {
        Text(fa(hijri(ed, off).d), Modifier.align(Alignment.TopStart).padding(start = 6.dp, top = 3.dp),
            fontSize = 9.sp, color = fg.copy(alpha = 0.6f))
        if (friday && !today) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp).size(5.dp).background(red.copy(alpha = 0.55f), CircleShape))
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fa(jd), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = fg)
            Text(fa(epochToG(ed).d), fontSize = 10.sp, color = fg.copy(alpha = 0.6f), lineHeight = 12.sp)
        }
        if (occ.isNotEmpty()) {
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (o in occ.take(3)) {
                    val c = when {
                        o.holiday -> if (today) Color(0xFFFF8A80) else red
                        o.lunar -> if (today) StarYellow else Color(0xFF0090C8)
                        else -> if (today) Color.White else Color(0xFFB8860B)
                    }
                    Box(Modifier.size(width = if (o.holiday) 10.dp else 5.dp, height = 5.dp).background(c, CircleShape))
                }
            }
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
