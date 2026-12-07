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
import androidx.compose.material.icons.filled.List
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.freebuff.subscribers.data.Currency
import com.freebuff.subscribers.data.PayMethod
import com.freebuff.subscribers.data.Subscriber
import com.freebuff.subscribers.ui.theme.AppColors
import com.freebuff.subscribers.ui.theme.LocalAppColors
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

private fun totals(list: List<Subscriber>): Map<Currency, Double> {
    val map = LinkedHashMap<Currency, Double>()
    list.forEach { s ->
        val amount = s.amount ?: 0.0
        if (amount > 0.0) map[s.currency] = (map[s.currency] ?: 0.0) + amount
    }
    return map
}

private fun totalsText(map: Map<Currency, Double>): String {
    if (map.isEmpty()) return "0"
    return map.entries.joinToString("  +  ") { entry ->
        fmt(entry.value) + " " + entry.key.symbol
    }
}

private const val VIEW_LOG = 0
private const val VIEW_FORM = 1

/* --------------------------------- Screen -------------------------------- */

@Composable
fun SubscribersApp(
    dark: Boolean,
    onToggleTheme: () -> Unit,
    vm: SubscribersViewModel = viewModel()
) {
    val c = LocalAppColors.current
    val items = vm.items
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("all") }
    var statusFilter by rememberSaveable { mutableStateOf("all") }
    var view by rememberSaveable { mutableStateOf(VIEW_LOG) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }

    val editing = items.firstOrNull { it.id == editingId }
    val pendingDelete = items.firstOrNull { it.id == pendingDeleteId }
    val paidCount = items.count { it.paid }

    val filtered = remember(items, query, typeFilter, statusFilter) {
        val q = query.trim()
        items.filter { s ->
            val typeOk = typeFilter == "all" || s.method.code == typeFilter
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

    fun openNewForm() {
        editingId = null
        view = VIEW_FORM
    }

    Scaffold(
        containerColor = c.bg,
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
                            color = c.onNavyMuted
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Text(
                            text = if (dark) "☀" else "🌙",
                            fontSize = 18.sp,
                            color = c.onNavy
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = c.navy,
                    titleContentColor = c.onNavy,
                    actionIconContentColor = c.onNavy
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = c.card, contentColor = c.muted) {
                NavigationBarItem(
                    selected = view == VIEW_LOG,
                    onClick = { view = VIEW_LOG },
                    icon = { Icon(Icons.Filled.List, contentDescription = null) },
                    label = { Text("السجل", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = c.primary,
                        selectedTextColor = c.primary,
                        indicatorColor = c.blueSoft,
                        unselectedIconColor = c.muted,
                        unselectedTextColor = c.muted
                    )
                )
                NavigationBarItem(
                    selected = view == VIEW_FORM,
                    onClick = { openNewForm() },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    label = { Text("إضافة", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = c.primary,
                        selectedTextColor = c.primary,
                        indicatorColor = c.blueSoft,
                        unselectedIconColor = c.muted,
                        unselectedTextColor = c.muted
                    )
                )
            }
        },
        floatingActionButton = {
            if (view == VIEW_LOG) {
                ExtendedFloatingActionButton(
                    onClick = { openNewForm() },
                    containerColor = c.primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("إضافة مشترك", fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { innerPadding ->
        if (view == VIEW_LOG) {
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
                    EmptyState(
                        hasAny = items.isNotEmpty(),
                        onAdd = { openNewForm() }
                    )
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
                                    view = VIEW_FORM
                                },
                                onDelete = { pendingDeleteId = subscriber.id }
                            )
                        }
                    }
                }
            }
        } else {
            SubscriberFormScreen(
                initial = editing,
                existing = items,
                modifier = Modifier.padding(innerPadding),
                onCancel = {
                    editingId = null
                    view = VIEW_LOG
                },
                onSave = { saved ->
                    val isNew = editing == null
                    vm.upsert(saved)
                    editingId = null
                    view = VIEW_LOG
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isNew) "تمت إضافة المشترك ${saved.name}" else "تم تحديث بيانات ${saved.name}"
                        )
                    }
                }
            )
        }
    }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = c.card,
            title = { Text("حذف المشترك", color = c.ink) },
            text = {
                Text(
                    "هل تريد حذف \"${pendingDelete.name}\" (حساب ${pendingDelete.account})؟",
                    color = c.ink
                )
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
                    Text("حذف", color = c.red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("إلغاء", color = c.muted)
                }
            }
        )
    }
}

/* --------------------------------- Parts --------------------------------- */

@Composable
private fun HeaderStats(items: List<Subscriber>) {
    val c = LocalAppColors.current
    val paid = items.filter { it.paid }
    val unpaid = items.filterNot { it.paid }

    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("المشتركين", items.size.toString(), c.primary, Modifier.weight(1f))
            StatTile("مدفوع", paid.size.toString(), c.green, Modifier.weight(1f))
            StatTile("غير مدفوع", unpaid.size.toString(), c.red, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = c.card),
            border = BorderStroke(1.dp, c.line)
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إجمالي المحصّل", fontSize = 10.5.sp, color = c.muted, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = totalsText(totals(paid)),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.green,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(c.line)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("المتبقّي", fontSize = 10.5.sp, color = c.muted, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = totalsText(totals(unpaid)),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (unpaid.isEmpty()) c.ink else c.red,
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
    val c = LocalAppColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = c.card),
        border = BorderStroke(1.dp, c.line)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(accent, CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    color = c.muted,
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
    val c = LocalAppColors.current
    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("بحث بالاسم أو رقم الحساب أو المرسل", fontSize = 13.sp) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(19.dp))
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.card,
                unfocusedContainerColor = c.card,
                focusedTextColor = c.ink,
                unfocusedTextColor = c.ink,
                focusedBorderColor = c.primary,
                unfocusedBorderColor = c.line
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
                label = { Text("كل الطرق", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = c.card,
                    labelColor = c.muted,
                    selectedContainerColor = c.blueSoft,
                    selectedLabelColor = c.primary
                )
            )
            PayMethod.entries.forEach { method ->
                FilterChip(
                    selected = typeFilter == method.code,
                    onClick = { onTypeFilterChange(method.code) },
                    label = { Text(method.label, fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = c.card,
                        labelColor = c.muted,
                        selectedContainerColor = c.blueSoft,
                        selectedLabelColor = c.primary
                    )
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = statusFilter == "all",
                onClick = { onStatusFilterChange("all") },
                label = { Text("كل الحالات", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = c.card,
                    labelColor = c.muted,
                    selectedContainerColor = c.blueSoft,
                    selectedLabelColor = c.primary
                )
            )
            FilterChip(
                selected = statusFilter == "paid",
                onClick = { onStatusFilterChange("paid") },
                label = { Text("مدفوع", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = c.card,
                    labelColor = c.muted,
                    selectedContainerColor = c.greenSoft,
                    selectedLabelColor = c.green
                )
            )
            FilterChip(
                selected = statusFilter == "unpaid",
                onClick = { onStatusFilterChange("unpaid") },
                label = { Text("غير مدفوع", fontSize = 11.5.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = c.card,
                    labelColor = c.muted,
                    selectedContainerColor = c.redSoft,
                    selectedLabelColor = c.red
                )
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
    val c = LocalAppColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (subscriber.paid) c.paidRow else c.card
        ),
        border = BorderStroke(1.dp, if (subscriber.paid) c.paidBorder else c.line)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscriber.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.ink
                    )
                    Text(
                        text = "رقم الحساب: ${subscriber.account}",
                        fontSize = 11.5.sp,
                        color = c.muted
                    )
                }
                PayBadge(subscriber.method, subscriber.currency)
            }

            Spacer(Modifier.height(10.dp))

            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Text("السرعة", fontSize = 10.5.sp, color = c.muted)
                    Text(
                        text = subscriber.speedMbps?.let { "$it ميغا" } ?: "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("اسم المرسل", fontSize = 10.5.sp, color = c.muted)
                    Text(
                        text = subscriber.sender.ifBlank { "—" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("المبلغ", fontSize = 10.5.sp, color = c.muted)
                    Text(
                        text = subscriber.amount?.let { fmt(it) + " " + subscriber.currency.symbol } ?: "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subscriber.paid) c.green else c.ink
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = c.line)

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
                            checkedColor = c.green,
                            uncheckedColor = c.muted,
                            checkmarkColor = if (subscriber.paid) Color(0xFF04150F) else Color.White
                        )
                    )
                    Text(
                        text = if (subscriber.paid) "مدفوع" else "غير مدفوع",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subscriber.paid) c.green else c.muted
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "تعديل",
                        tint = c.muted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف",
                        tint = c.red.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PayBadge(method: PayMethod, currency: Currency) {
    val c = LocalAppColors.current
    val background = when (method) {
        PayMethod.SHAM_CASH -> c.amberSoft
        PayMethod.CASH -> c.greenSoft
    }
    val foreground = when (method) {
        PayMethod.SHAM_CASH -> c.amber
        PayMethod.CASH -> c.green
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = method.label + " · " + currency.symbol,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = foreground
        )
    }
}

@Composable
private fun EmptyState(hasAny: Boolean, onAdd: () -> Unit) {
    val c = LocalAppColors.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = c.muted.copy(alpha = 0.4f),
                modifier = Modifier.size(46.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (hasAny) "لا يوجد مشتركين مطابقين" else "لا يوجد مشتركين بعد",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = c.ink
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (hasAny) {
                    "غيّر كلمة البحث أو الفلاتر."
                } else {
                    "اضغط قسم «إضافة» في الأسفل لتسجيل أول مشترك."
                },
                fontSize = 12.5.sp,
                color = c.muted,
                textAlign = TextAlign.Center
            )
            if (!hasAny) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة مشترك", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

/* ------------------------------- Form screen ------------------------------ */

@Composable
private fun SubscriberFormScreen(
    initial: Subscriber?,
    existing: List<Subscriber>,
    onCancel: () -> Unit,
    onSave: (Subscriber) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var account by remember(initial?.id) { mutableStateOf(initial?.account ?: "") }
    var speed by remember(initial?.id) { mutableStateOf(initial?.speedMbps?.toString() ?: "") }
    var sender by remember(initial?.id) { mutableStateOf(initial?.sender ?: "") }
    var amount by remember(initial?.id) {
        mutableStateOf(initial?.amount?.let { fmt(it).replace(",", "") } ?: "")
    }
    var payMethod by remember(initial?.id) { mutableStateOf(initial?.method ?: PayMethod.CASH) }
    var currency by remember(initial?.id) { mutableStateOf(initial?.currency ?: Currency.SYP) }
    var paid by remember(initial?.id) { mutableStateOf(initial?.paid ?: true) }
    var error by remember(initial?.id) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = c.card,
            border = BorderStroke(1.dp, c.line)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (initial == null) "إضافة مشترك جديد" else "تعديل بيانات المشترك",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
                if (initial != null) {
                    Text(
                        text = "رقم الحساب ${initial.account}",
                        fontSize = 11.5.sp,
                        color = c.muted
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
                        colors = formColors(c)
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
                            colors = formColors(c)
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
                            colors = formColors(c)
                        )
                    }
                }

                FormField(label = "طريقة الدفع *") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PayMethod.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { payMethod = option }
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = payMethod == option,
                                    onClick = { payMethod = option },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = c.primary,
                                        unselectedColor = c.muted
                                    )
                                )
                                Text(
                                    text = option.label,
                                    fontSize = 13.sp,
                                    color = c.ink,
                                    fontWeight = if (payMethod == option) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                FormField(label = "العملة *") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Currency.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { currency = option }
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = currency == option,
                                    onClick = { currency = option },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = c.primary,
                                        unselectedColor = c.muted
                                    )
                                )
                                Text(
                                    text = option.label,
                                    fontSize = 13.sp,
                                    color = c.ink,
                                    fontWeight = if (currency == option) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "(${option.symbol})",
                                    fontSize = 11.sp,
                                    color = c.muted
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
                        colors = formColors(c)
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
                            Text(currency.symbol, fontSize = 12.sp, color = c.muted)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = formColors(c)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.softBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = paid,
                        onCheckedChange = { paid = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = c.green,
                            checkedThumbColor = Color(0xFF04150F),
                            uncheckedTrackColor = c.line,
                            uncheckedThumbColor = c.muted
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("تم الدفع", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Text("ضع علامة صح عند استلام المبلغ", fontSize = 10.5.sp, color = c.muted)
                    }
                }

                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error ?: "",
                        color = c.red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.redSoft)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("إلغاء", color = c.muted, fontWeight = FontWeight.Bold)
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
                                        method = payMethod,
                                        currency = currency,
                                        sender = sender.trim(),
                                        amount = if (amount.isBlank()) null else parsedAmount,
                                        paid = paid
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                    ) {
                        Text(
                            text = if (initial == null) "حفظ" else "حفظ التعديلات",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun FormField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = LocalAppColors.current
    Column(modifier = modifier.padding(bottom = 12.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = c.formLabel,
            modifier = Modifier.padding(bottom = 5.dp)
        )
        content()
    }
}

@Composable
private fun formColors(c: AppColors) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = c.fieldBg,
    unfocusedContainerColor = c.fieldBg,
    focusedTextColor = c.ink,
    unfocusedTextColor = c.ink,
    focusedBorderColor = c.primary,
    unfocusedBorderColor = c.line
)
