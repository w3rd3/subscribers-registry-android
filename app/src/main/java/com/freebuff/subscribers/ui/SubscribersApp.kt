@file:OptIn(ExperimentalMaterial3Api::class)

package com.freebuff.subscribers.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.freebuff.subscribers.data.PayType
import com.freebuff.subscribers.data.Subscriber
import com.freebuff.subscribers.ui.theme.Amber
import com.freebuff.subscribers.ui.theme.AmberSoft
import com.freebuff.subscribers.ui.theme.Bg
import com.freebuff.subscribers.ui.theme.BlueSoft
import com.freebuff.subscribers.ui.theme.Green
import com.freebuff.subscribers.ui.theme.GreenSoft
import com.freebuff.subscribers.ui.theme.Ink
import com.freebuff.subscribers.ui.theme.Line
import com.freebuff.subscribers.ui.theme.Muted
import com.freebuff.subscribers.ui.theme.Navy
import com.freebuff.subscribers.ui.theme.PaidRow
import com.freebuff.subscribers.ui.theme.Primary
import com.freebuff.subscribers.ui.theme.Red
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

/* ------------------------------- Formatting ------------------------------- */

private fun fmt(value: Double?): String {
    if (value == null) return "—"
    val nf = NumberFormat.getNumberInstance(Locale.US)
    nf.maximumFractionDigits = 2
    nf.minimumFractionDigits = 0
    return nf.format(value)
}

private fun totals(list: List<Subscriber>): Map<PayType, Double> {
    val map = LinkedHashMap<PayType, Double>()
    list.forEach { s ->
        val amount = s.amount ?: 0.0
        if (amount > 0.0) map[s.payType] = (map[s.payType] ?: 0.0) + amount
    }
    return map
}

private fun totalsText(map: Map<PayType, Double>): String {
    if (map.isEmpty()) return "0"
    return map.entries.joinToString("  +  ") { entry ->
        fmt(entry.value) + " " + entry.key.currency
    }
}

/* --------------------------------- Screen -------------------------------- */

@Composable
fun SubscribersApp(vm: SubscribersViewModel = viewModel()) {
    val items = vm.items
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("all") }
    var statusFilter by rememberSaveable { mutableStateOf("all") }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }

    val editing = items.firstOrNull { it.id == editingId }
    val pendingDelete = items.firstOrNull { it.id == pendingDeleteId }
    val paidCount = items.count { it.paid }

    val filtered = remember(items, query, typeFilter, statusFilter) {
        val q = query.trim()
        items.filter { s ->
            val typeOk = typeFilter == "all" || s.payType.code == typeFilter
            val statusOk = when (statusFilter) {
                "paid" -> s.paid
                "unpaid" -> !s.paid
                else -> true
            }
            val queryOk = q.isEmpty() ||
                s.name.contains(q, ignoreCase = true) ||
                s.account.contains(q, ignoreCase = true) ||
                s.sender.contains(q, ignoreCase = true)
            typeOk && statusOk && queryOk
        }
    }

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "سجل المشتركين والحسابات",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$paidCount مدفوع من ${items.size} مشترك",
                            fontSize = 11.sp,
                            color = Color(0xFFC7D5F6)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingId = null
                    showForm = true
                },
                containerColor = Primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("إضافة مشترك", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HeaderStats(items = items)
            SearchAndFilters(
                query = query,
                onQueryChange = { query = it },
                typeFilter = typeFilter,
                onTypeFilterChange = { typeFilter = it },
                statusFilter = statusFilter,
                onStatusFilterChange = { statusFilter = it }
            )

            if (filtered.isEmpty()) {
                EmptyState(hasAny = items.isNotEmpty())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { subscriber ->
                        SubscriberCard(
                            subscriber = subscriber,
                            onTogglePaid = {
                                vm.togglePaid(subscriber.id)
                                val message = if (subscriber.paid) {
                                    "تم إلغاء علامة الدفع — ${subscriber.name}"
                                } else {
                                    "تم تأكيد الدفع — ${subscriber.name}"
                                }
                                scope.launch { snackbarHostState.showSnackbar(message) }
                            },
                            onEdit = {
                                editingId = subscriber.id
                                showForm = true
                            },
                            onDelete = { pendingDeleteId = subscriber.id }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        SubscriberFormDialog(
            initial = editing,
            existing = items,
            onDismiss = { showForm = false },
            onSave = { saved ->
                val isNew = editing == null
                vm.upsert(saved)
                showForm = false
                editingId = null
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isNew) "تمت إضافة المشترك ${saved.name}" else "تم تحديث بيانات ${saved.name}"
                    )
                }
            }
        )
    }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("حذف المشترك") },
            text = {
                Text("هل تريد حذف \"${pendingDelete.name}\" (حساب ${pendingDelete.account})؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = pendingDelete.name
                        vm.delete(pendingDelete.id)
                        pendingDeleteId = null
                        scope.launch { snackbarHostState.showSnackbar("تم حذف $name") }
                    }
                ) {
                    Text("حذف", color = Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("إلغاء", color = Muted)
                }
            }
        )
    }
}

/* --------------------------------- Parts --------------------------------- */

@Composable
private fun HeaderStats(items: List<Subscriber>) {
    val paid = items.filter { it.paid }
    val unpaid = items.filterNot { it.paid }

    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("المشتركين", items.size.toString(), Primary, Modifier.weight(1f))
            StatTile("مدفوع", paid.size.toString(), Green, Modifier.weight(1f))
            StatTile("غير مدفوع", unpaid.size.toString(), Red, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Line)
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إجمالي المحصّل", fontSize = 10.5.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = totalsText(totals(paid)),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Green,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(Line)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("المتبقّي", fontSize = 10.5.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = totalsText(totals(unpaid)),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (unpaid.isEmpty()) Ink else Red,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(accent, CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    color = Muted,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun SearchAndFilters(
    query: String,
    onQueryChange: (String) -> Unit,
    typeFilter: String,
    onTypeFilterChange: (String) -> Unit,
    statusFilter: String,
    onStatusFilterChange: (String) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("بحث بالاسم أو رقم الحساب أو المرسل", fontSize = 13.sp) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(19.dp))
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Primary,
                unfocusedBorderColor = Line
            )
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = typeFilter == "all",
                onClick = { onTypeFilterChange("all") },
                label = { Text("كل الأنواع", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlueSoft, selectedLabelColor = Primary)
            )
            PayType.entries.forEach { type ->
                FilterChip(
                    selected = typeFilter == type.code,
                    onClick = { onTypeFilterChange(type.code) },
                    label = { Text(type.label, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlueSoft, selectedLabelColor = Primary)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = statusFilter == "all",
                onClick = { onStatusFilterChange("all") },
                label = { Text("كل الحالات", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlueSoft, selectedLabelColor = Primary)
            )
            FilterChip(
                selected = statusFilter == "paid",
                onClick = { onStatusFilterChange("paid") },
                label = { Text("مدفوع", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenSoft, selectedLabelColor = Green)
            )
            FilterChip(
                selected = statusFilter == "unpaid",
                onClick = { onStatusFilterChange("unpaid") },
                label = { Text("غير مدفوع", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFDEEF1), selectedLabelColor = Red)
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SubscriberCard(
    subscriber: Subscriber,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (subscriber.paid) PaidRow else Color.White
        ),
        border = BorderStroke(1.dp, if (subscriber.paid) Color(0xFFCDEEDF) else Line)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscriber.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = "رقم الحساب: ${subscriber.account}",
                        fontSize = 11.5.sp,
                        color = Muted
                    )
                }
                PayBadge(subscriber.payType)
            }

            Spacer(Modifier.height(10.dp))

            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Text("السرعة", fontSize = 10.5.sp, color = Muted)
                    Text(
                        text = subscriber.speedMbps?.let { "$it ميغا" } ?: "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("اسم المرسل", fontSize = 10.5.sp, color = Muted)
                    Text(
                        text = subscriber.sender.ifBlank { "—" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("المبلغ", fontSize = 10.5.sp, color = Muted)
                    Text(
                        text = subscriber.amount?.let { fmt(it) + " " + subscriber.payType.currency } ?: "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subscriber.paid) Green else Ink
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Line)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onTogglePaid() }
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = subscriber.paid,
                        onCheckedChange = { onTogglePaid() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Green,
                            uncheckedColor = Muted,
                            checkmarkColor = Color.White
                        )
                    )
                    Text(
                        text = if (subscriber.paid) "مدفوع" else "غير مدفوع",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subscriber.paid) Green else Muted
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "تعديل",
                        tint = Muted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف",
                        tint = Red.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PayBadge(type: PayType) {
    val background = when (type) {
        PayType.SHAM_CASH -> AmberSoft
        PayType.SYP_NEW -> GreenSoft
        PayType.USD -> BlueSoft
    }
    val foreground = when (type) {
        PayType.SHAM_CASH -> Amber
        PayType.SYP_NEW -> Green
        PayType.USD -> Primary
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = type.label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = foreground
        )
    }
}

@Composable
private fun EmptyState(hasAny: Boolean) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = Muted.copy(alpha = 0.4f),
                modifier = Modifier.size(46.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (hasAny) "لا يوجد مشتركين مطابقين" else "لا يوجد مشتركين بعد",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (hasAny) {
                    "غيّر كلمة البحث أو الفلاتر."
                } else {
                    "اضغط زر «إضافة مشترك» لتسجيل أول مشترك."
                },
                fontSize = 12.5.sp,
                color = Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/* ------------------------------- Form dialog ------------------------------ */

@Composable
private fun SubscriberFormDialog(
    initial: Subscriber?,
    existing: List<Subscriber>,
    onDismiss: () -> Unit,
    onSave: (Subscriber) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var account by remember { mutableStateOf(initial?.account ?: "") }
    var speed by remember { mutableStateOf(initial?.speedMbps?.toString() ?: "") }
    var sender by remember { mutableStateOf(initial?.sender ?: "") }
    var amount by remember { mutableStateOf(initial?.amount?.let { fmt(it).replace(",", "") } ?: "") }
    var payType by remember { mutableStateOf(initial?.payType ?: PayType.SHAM_CASH) }
    var paid by remember { mutableStateOf(initial?.paid ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 22.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = if (initial == null) "إضافة مشترك جديد" else "تعديل بيانات المشترك",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                if (initial != null) {
                    Text(
                        text = "رقم الحساب ${initial.account}",
                        fontSize = 11.5.sp,
                        color = Muted
                    )
                }
                Spacer(Modifier.height(14.dp))

                FormField(label = "اسم المشترك *") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("مثال: أحمد محمد", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = formColors()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField(label = "رقم الحساب *", modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = account,
                            onValueChange = { account = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("1024", fontSize = 13.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = formColors()
                        )
                    }
                    FormField(label = "السرعة (ميغا)", modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = speed,
                            onValueChange = { speed = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("20", fontSize = 13.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = formColors()
                        )
                    }
                }

                FormField(label = "نوع الدفع *") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PayType.entries.forEach { type ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { payType = type }
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = payType == type,
                                    onClick = { payType = type },
                                    colors = RadioButtonDefaults.colors(selectedColor = Primary)
                                )
                                Text(
                                    text = type.label,
                                    fontSize = 13.sp,
                                    color = Ink,
                                    fontWeight = if (payType == type) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "(${type.currency})",
                                    fontSize = 11.sp,
                                    color = Muted
                                )
                            }
                        }
                    }
                }

                FormField(label = "اسم المرسل") {
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("اسم من قام بالدفع", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = formColors()
                    )
                }

                FormField(label = "المبلغ المدفوع") {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("0", fontSize = 13.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        trailingIcon = {
                            Text(payType.currency, fontSize = 12.sp, color = Muted)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = formColors()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF5F8FF))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = paid,
                        onCheckedChange = { paid = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Green)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("تم الدفع", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("ضع علامة صح عند استلام المبلغ", fontSize = 10.5.sp, color = Muted)
                    }
                }

                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error ?: "",
                        color = Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFDEEF1))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("إلغاء", color = Muted, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            val trimmedAccount = account.trim()
                            val parsedSpeed = speed.trim().toIntOrNull()
                            val parsedAmount = amount.trim().replace(",", "").toDoubleOrNull()

                            error = when {
                                trimmedName.isEmpty() -> "الرجاء إدخال اسم المشترك"
                                trimmedAccount.isEmpty() -> "الرجاء إدخال رقم الحساب"
                                existing.any { it.account.trim() == trimmedAccount && it.id != initial?.id } ->
                                    "رقم الحساب \"$trimmedAccount\" مستخدم لمشترك آخر"
                                speed.isNotBlank() && parsedSpeed == null -> "السرعة يجب أن تكون رقماً صحيحاً"
                                amount.isNotBlank() && parsedAmount == null -> "المبلغ يجب أن يكون رقماً صحيحاً"
                                else -> null
                            }

                            if (error == null) {
                                val base = initial ?: Subscriber(name = trimmedName, account = trimmedAccount)
                                onSave(
                                    base.copy(
                                        name = trimmedName,
                                        account = trimmedAccount,
                                        speedMbps = if (speed.isBlank()) null else parsedSpeed,
                                        payType = payType,
                                        sender = sender.trim(),
                                        amount = if (amount.isBlank()) null else parsedAmount,
                                        paid = paid
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text(
                            text = if (initial == null) "حفظ" else "حفظ التعديلات",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier.padding(bottom = 12.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF28365A),
            modifier = Modifier.padding(bottom = 5.dp)
        )
        content()
    }
}

@Composable
private fun formColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color(0xFFF9FBFF),
    unfocusedContainerColor = Color(0xFFF9FBFF),
    focusedBorderColor = Primary,
    unfocusedBorderColor = Line
)
