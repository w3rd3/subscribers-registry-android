@file:OptIn(ExperimentalMaterial3Api::class)

package com.freebuff.subscribers.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.subscribers.data.Dates
import com.freebuff.subscribers.data.Subscriber
import com.freebuff.subscribers.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun RecordScreen(
    items: List<Subscriber>,
    vm: SubscribersViewModel,
    modifier: Modifier = Modifier,
    onTogglePaid: (Subscriber, String, Boolean) -> Unit,
    onExported: (File) -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var monthKey by rememberSaveable { mutableStateOf(Dates.currentMonthKey()) }
    var day by rememberSaveable { mutableIntStateOf(0) }
    var exporting by remember { mutableStateOf(false) }

    val months = remember(items) {
        (Dates.recentMonths(24) + items.map { Dates.monthKeyOf(it.startDate, it.createdAt) })
            .distinct()
            .sortedDescending()
    }

    val filtered = remember(items, monthKey, day) {
        items.filter { day == 0 || Dates.dayOf(it.startDate, it.createdAt) == day }
    }
    val paid = filtered.filter { it.isPaid(monthKey) }
    val unpaid = filtered.filterNot { it.isPaid(monthKey) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = c.navy)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("السجل الشهري", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.onNavy)
                    Text(
                        "اختر الشهر واليوم ثم صدّر التقرير بصيغة PDF.",
                        fontSize = 10.5.sp,
                        color = c.onNavyMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PickerBox(
                            label = "الشهر",
                            value = Dates.monthLabel(monthKey),
                            modifier = Modifier.weight(1f)
                        ) { close ->
                            months.forEach { key ->
                                DropdownMenuItem(
                                    text = { Text(Dates.monthLabel(key), fontSize = 12.sp) },
                                    onClick = {
                                        monthKey = key
                                        close()
                                    }
                                )
                            }
                        }
                        PickerBox(
                            label = "اليوم",
                            value = if (day == 0) "كل الأيام" else "يوم $day",
                            modifier = Modifier.weight(0.7f)
                        ) { close ->
                            DropdownMenuItem(
                                text = { Text("كل الأيام", fontSize = 12.sp) },
                                onClick = { day = 0; close() }
                            )
                            (1..31).forEach { value ->
                                DropdownMenuItem(
                                    text = { Text("يوم $value", fontSize = 12.sp) },
                                    onClick = { day = value; close() }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("المشتركون", filtered.size.toString(), c.primary, Modifier.weight(1f))
                SummaryTile("مدفوع", paid.size.toString(), c.green, Modifier.weight(1f))
                SummaryTile("غير مدفوع", unpaid.size.toString(), c.red, Modifier.weight(1f))
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = c.card),
                border = BorderStroke(1.dp, c.line)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المحصّل", fontSize = 10.sp, color = c.muted, fontWeight = FontWeight.SemiBold)
                            Text(totalsText(totals(paid)), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.green)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المتبقي على المشتركين", fontSize = 10.sp, color = c.muted, fontWeight = FontWeight.SemiBold)
                            Text(totalsText(outstanding(filtered, monthKey)), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.red)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    if (exporting) return@Button
                    exporting = true
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            PdfExporter.export(context, monthKey, day, filtered)
                        }
                        exporting = false
                        onExported(file)
                        sharePdf(context, file)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (exporting) "جارٍ إنشاء التقرير..." else "تصدير PDF",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = Color.White
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    "لا يوجد مشتركون لهذا الشهر أو اليوم.",
                    fontSize = 12.5.sp,
                    color = c.muted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            items(filtered, key = { it.id }) { subscriber ->
                RecordCard(
                    subscriber = subscriber,
                    monthKey = monthKey,
                    onTogglePaid = { paidNow -> onTogglePaid(subscriber, monthKey, paidNow) }
                )
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = c.card),
        border = BorderStroke(1.dp, c.line)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(label, fontSize = 10.sp, color = c.muted, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun PickerBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    menu: @Composable (close: () -> Unit) -> Unit
) {
    val c = LocalAppColors.current
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(label, fontSize = 10.sp, color = c.onNavyMuted, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x22FFFFFF))
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    value,
                    fontSize = 12.sp,
                    color = c.onNavy,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = c.onNavyMuted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                menu { expanded = false }
            }
        }
    }
}

@Composable
private fun RecordCard(
    subscriber: Subscriber,
    monthKey: String,
    onTogglePaid: (Boolean) -> Unit
) {
    val c = LocalAppColors.current
    val paid = subscriber.isPaid(monthKey)
    val remainingList = subscriber.remainingMonths(monthKey)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (paid) c.paidRow else c.card),
        border = BorderStroke(1.dp, if (paid) c.paidBorder else c.line)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(subscriber.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Text(
                        "حساب ${subscriber.account} · ${subscriber.method.label} · ${subscriber.currency.symbol}",
                        fontSize = 10.5.sp,
                        color = c.muted
                    )
                }
                Text(
                    subscriber.amount?.let { money(it, subscriber.currency) } ?: "—",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = c.line)
            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onTogglePaid(!paid) }
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = paid,
                        onCheckedChange = { onTogglePaid(it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = c.green,
                            uncheckedColor = c.muted,
                            checkmarkColor = if (paid) Color(0xFF04150F) else Color.White
                        )
                    )
                    Text(
                        if (paid) "مدفوع" else "غير مدفوع",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (paid) c.green else c.red
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (remainingList.isEmpty()) "مسدَّد بالكامل" else "المتبقي: ${remainingList.size} شهر",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (remainingList.isEmpty()) c.green else c.red
                )
            }

            // السطر الأخير: المتبقي من الاشتراك بالمبلغ.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (remainingList.isEmpty()) c.greenSoft else c.redSoft)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    remainingText(subscriber, monthKey),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (remainingList.isEmpty()) c.green else c.red
                )
            }
        }
    }
}
