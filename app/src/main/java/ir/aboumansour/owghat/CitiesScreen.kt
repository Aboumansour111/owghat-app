package ir.aboumansour.owghat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ScreenTitle(title: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") }
        else Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CitiesScreen(go: (String) -> Unit) {
    var confirmDelete by remember { mutableStateOf<City?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle("شهرهای من")
            if (AppState.ids.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LocationOn, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز شهری اضافه نشده است.", textAlign = TextAlign.Center)
                }
            }
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
                items(AppState.ids.toList(), key = { it }) { id ->
                    val c = cityById(id) ?: return@items
                    CityCard(c, onDelete = { confirmDelete = c })
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { go("picker") },
            icon = { Icon(Icons.Default.Add, null) }, text = { Text("افزودن شهر") },
            containerColor = Navy, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
    confirmDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("حذف ${c.name}") },
            text = { Text("اوقات ذخیره‌شده این شهر حذف شود؟") },
            confirmButton = { TextButton(onClick = { AppState.delete(c.id); confirmDelete = null }) { Text("حذف", color = holidayColor()) } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("انصراف") } },
        )
    }
}

@Composable
private fun CityCard(c: City, onDelete: () -> Unit) {
    val selected = AppState.selectedId == c.id
    val left = AppState.daysLeft(c.id)
    val last = AppState.data[c.id]?.lastEpoch
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = { AppState.select(c.id) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 6.dp else 2.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).background(
                    if (selected) Brush.linearGradient(listOf(Navy, Sky)) else Brush.linearGradient(listOf(Taupe.copy(alpha = 0.25f), Taupe.copy(alpha = 0.25f))),
                    CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (selected) Icons.Default.Check else Icons.Default.LocationOn, null,
                    tint = if (selected) Color.White else Taupe)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${c.province} • ${c.country}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (last != null && left != null) {
                    Text("اوقات تا ${shamsiText(last)} (${fa(left.coerceAtLeast(0))} روز)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (left < 30) holidayColor() else MaterialTheme.colorScheme.secondary)
                }
            }
            IconButton(onClick = { AppState.startDownload(c, false) }) { Icon(Icons.Default.Refresh, "به‌روزرسانی") }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "بیشتر") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("دریافت مجدد کامل") }, leadingIcon = { Icon(Icons.Default.Refresh, null) },
                        onClick = { menu = false; AppState.startDownload(c, true) })
                    DropdownMenuItem(text = { Text("حذف", color = holidayColor()) }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = holidayColor()) },
                        onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun CityPickerScreen(onBack: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var openProv by rememberSaveable { mutableStateOf<String?>(null) }
    val pick: (City) -> Unit = { c ->
        AppState.startDownload(c, c.id !in AppState.ids)
        onBack()
    }
    val query = remember(q) { normFa(q) }
    val province = openProv?.let { n -> PROVINCES.firstOrNull { it.name == n } }
    BackHandler(enabled = province != null && query.isEmpty()) { openProv = null }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle(
            if (province != null && query.isEmpty()) province.name else "انتخاب شهر",
            if (province != null && query.isEmpty()) ({ openProv = null }) else onBack,
        )
        OutlinedTextField(
            value = q, onValueChange = { q = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("جستجوی شهر در همه استان‌ها") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (q.isNotEmpty()) IconButton(onClick = { q = "" }) { Icon(Icons.Default.Close, "پاک کردن") }
            },
            singleLine = true, shape = RoundedCornerShape(18.dp),
        )
        Spacer(Modifier.height(8.dp))
        when {
            query.isNotEmpty() -> {
                val res = remember(query) {
                    val starts = ArrayList<City>(); val contains = ArrayList<City>(); val prov = ArrayList<City>()
                    for (c in ALL_CITIES) {
                        when {
                            c.key.startsWith(query) -> starts += c
                            c.key.contains(query) -> contains += c
                            normFa(c.province).contains(query) -> prov += c
                        }
                    }
                    val cmp = Comparator<City> { a, b -> faCompare(a.name, b.name) }
                    starts.sortedWith(cmp) + contains.sortedWith(cmp) + prov.sortedWith(cmp)
                }
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                    item(key = "count") {
                        Text("${fa(res.size)} نتیجه", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(6.dp))
                    }
                    items(res, key = { it.id }) { c -> CityRow(c, true) { pick(c) } }
                    if (res.isEmpty()) item { Text("شهری یافت نشد", Modifier.padding(24.dp)) }
                }
            }
            province != null -> {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                    item(key = "hdr") {
                        Text("${fa(province.cities.size)} شهر • ${province.country}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(6.dp))
                    }
                    items(province.cities, key = { it.id }) { c -> CityRow(c, false) { pick(c) } }
                }
            }
            else -> {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                    var lastCountry = ""
                    for (p in PROVINCES) {
                        if (p.country != lastCountry) {
                            lastCountry = p.country
                            val country = p.country
                            item(key = "h_$country") {
                                Text(country, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp, start = 6.dp))
                            }
                        }
                        item(key = "p_${p.country}_${p.name}") {
                            Card(
                                onClick = { openProv = p.name },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, fontWeight = FontWeight.Bold)
                                        p.cities.firstOrNull { it.capital }?.let {
                                            Text("مرکز: ${it.name}", style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text("${fa(p.cities.size)} شهر", style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CityRow(c: City, showProvince: Boolean, onClick: () -> Unit) {
    val have = c.id in AppState.ids
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.LocationOn, null, tint = Sky, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.name, fontWeight = FontWeight.Bold)
                if (c.capital) {
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text("مرکز استان", style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                    }
                }
            }
            if (showProvince) Text(c.province, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (have) Icon(Icons.Default.Check, "ذخیره‌شده", tint = MaterialTheme.colorScheme.secondary)
    }
}
