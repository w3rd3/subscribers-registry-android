@file:OptIn(ExperimentalMaterial3Api::class)

package com.freebuff.subscribers.ui

import android.content.Intent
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.freebuff.subscribers.data.Currency
import com.freebuff.subscribers.data.Dates
import com.freebuff.subscribers.data.PayMethod
import com.freebuff.subscribers.data.Subscriber
import com.freebuff.subscribers.ui.theme.AppColors
import com.freebuff.subscribers.ui.theme.LocalAppColors
import kotlinx.coroutines.launch

private const val TAB_HOME = 0
private const val TAB_RECORD = 1
private const val TAB_SETTINGS = 2

/* --------------------------------- Screen -------------------------------- */

@Composable
fun SubscribersApp(
    dark: Boolean,
    onSetDark: (Boolean) -> Unit,
    vm: SubscribersViewModel = viewModel()
) {
    val c = LocalAppColors.current
    val items = vm.items
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var tab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    var formOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }

    val editing = items.firstOrNull { it.id == editingId }
    val pendingDelete = items.firstOrNull { it.id == pendingDeleteId }

    fun openForm(id: String?) {
        editingId = id
        formOpen = true
    }

    Scaffold(
        containerColor = c.bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (formOpen) {
                        IconButton(onClick = {
                            formOpen = false
                            editingId = null
                        }) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = c.onNavy)
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (formOpen) {
                                if (editing == null) "إضافة مشترك" else "تعديل مشترك"
                            } else {
                                "سجل المشتركين والحسابات"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                formOpen -> "البيانات الشهرية والاشتراك"
                                tab == TAB_HOME -> "الرئيسية — بحث وإضافة"
                                tab == TAB_RECORD -> "السجل الشهري والتصدير"
                                else -> "الإعدادات والربط"
                            },
                            fontSize = 10.5.sp,
                            color = c.onNavyMuted
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = c.navy,
                    titleContentColor = c.onNavy,
                    navigationIconContentColor = c.onNavy,
                    actionIconContentColor = c.onNavy
                )
            )
        },
        bottomBar = {
            if (!formOpen) {
                NavigationBar(containerColor = c.card, contentColor = c.muted) {
                    NavigationBarItem(
                        selected = tab == TAB_HOME,
                        onClick = { tab = TAB_HOME },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("الرئيسية", fontWeight = FontWeight.Bold) },
                        colors = navColors(c)
                    )
                    NavigationBarItem(
                        selected = tab == TAB_RECORD,
                        onClick = { tab = TAB_RECORD },
                        icon = { Icon(Icons.Filled.List, contentDescription = null) },
                        label = { Text("السجل", fontWeight = FontWeight.Bold) },
                        colors = navColors(c)
                    )
                    NavigationBarItem(
                        selected = tab == TAB_SETTINGS,
                        onClick = { tab = TAB_SETTINGS },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("الإعدادات", fontWeight = FontWeight.Bold) },
                        colors = navColors(c)
                    )
                }
            }
        }
    ) { innerPadding ->
        when {
            formOpen -> SubscriberFormScreen(
                initial = editing,
                existing = items,
                modifier = Modifier.padding(innerPadding),
                onCancel = {
                    formOpen = false
                    editingId = null
                },
                onSave = { saved ->
                    val isNew = editing == null
                    vm.upsert(saved)
                    formOpen = false
                    editingId = null
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isNew) "تمت إضافة المشترك ${saved.name}" else "تم تحديث بيانات ${saved.name}"
                        )
                    }
                }
            )

            tab == TAB_HOME -> HomeScreen(
                items = items,
                vm = vm,
                modifier = Modifier.padding(innerPadding),
                onAdd = { openForm(null) },
                onEdit = { openForm(it) },
                onDelete = { pendingDeleteId = it },
                onTogglePaid = { subscriber, month, paid ->
                    vm.setMonthPaid(subscriber.id, month, paid)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (paid) "تم تأكيد دفع ${Dates.monthLabel(month)} — ${subscriber.name}"
                            else "تم إلغاء دفع ${Dates.monthLabel(month)} — ${subscriber.name}"
                        )
                    }
                }
            )

            tab == TAB_RECORD -> RecordScreen(
                items = items,
                vm = vm,
                modifier = Modifier.padding(innerPadding),
                onTogglePaid = { subscriber, month, paid ->
                    vm.setMonthPaid(subscriber.id, month, paid)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (paid) "سُجّل دفع ${Dates.monthLabel(month)} — ${subscriber.name}"
                            else "أُلغي دفع ${Dates.monthLabel(month)} — ${subscriber.name}"
                        )
                    }
                },
                onExported = { file ->
                    scope.launch { snackbarHostState.showSnackbar("تم إنشاء التقرير: ${file.name}") }
                }
            )

            else -> SettingsScreen(
                dark = dark,
                onSetDark = onSetDark,
                vm = vm,
                modifier = Modifier.padding(innerPadding)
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

@Composable
private fun navColors(c: AppColors) = NavigationBarItemDefaults.colors(
    selectedIconColor = c.primary,
    selectedTextColor = c.primary,
    indicatorColor = c.blueSoft,
    unselectedIconColor = c.muted,
    unselectedTextColor = c.muted
)

/* ---------------------------------- Home --------------------------------- */

@Composable
private fun HomeScreen(
    items: List<Subscriber>,
    vm: SubscribersViewModel,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onTogglePaid: (Subscriber, String, Boolean) -> Unit
) {
    val c = LocalAppColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val currentMonth = Dates.currentMonthKey()

    val filtered = remember(items, query) {
        val q = query.trim()
        if (q.isEmpty()) items else items.filter { s ->
            s.name.contains(q, ignoreCase = true) ||
                s.account.contains(q, ignoreCase = true) ||
                s.sender.contains(q, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { HomeHeader(items, currentMonth) }

            item {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إضافة مشترك", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("بحث عن مشترك بالاسم أو الحساب أو المرسل", fontSize = 12.5.sp) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(19.dp))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors(c)
                )
            }

            if (filtered.isEmpty()) {
                item { EmptyState(hasAny = items.isNotEmpty(), onAdd = onAdd) }
            } else {
                items(filtered, key = { it.id }) { subscriber ->
                    HomeCard(
                        subscriber = subscriber,
                        monthKey = currentMonth,
                        onTogglePaid = { paid -> onTogglePaid(subscriber, currentMonth, paid) },
                        onEdit = { onEdit(subscriber.id) },
                        onDelete = { onDelete(subscriber.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(items: List<Subscriber>, monthKey: String) {
    val c = LocalAppColors.current
    val paid = items.filter { it.isPaid(monthKey) }
    val unpaid = items.filterNot { it.isPaid(monthKey) }

    Column {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = c.navy),
            border = BorderStroke(1.dp, c.navy)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "شهر " + Dates.monthLabel(monthKey),
                    fontSize = 11.sp,
                    color = c.onNavyMuted,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "المحصّل هذا الشهر: " + totalsText(totals(paid)),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.onNavy
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "المتبقي على المشتركين: " + totalsText(outstanding(items, monthKey)),
                    fontSize = 12.sp,
                    color = c.onNavyMuted
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeaderPill("المشتركون", items.size.toString(), Color(0x33FFFFFF), c.onNavy)
                    HeaderPill("مدفوع", paid.size.toString(), Color(0x3322C55E), Color(0xFF86EFAC))
                    HeaderPill("غير مدفوع", unpaid.size.toString(), Color(0x33EF4444), Color(0xFFFCA5A5))
                }
            }
        }
    }
}

@Composable
private fun HeaderPill(label: String, value: String, background: Color, foreground: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$label $value", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = foreground)
    }
}

@Composable
private fun HomeCard(
    subscriber: Subscriber,
    monthKey: String,
    onTogglePaid: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = LocalAppColors.current
    val paid = subscriber.isPaid(monthKey)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = if (paid) c.paidRow else c.card),
        border = BorderStroke(1.dp, if (paid) c.paidBorder else c.line)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(subscriber.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Text(
                        "حساب ${subscriber.account} · اشتراك منذ ${subscriber.startDate}",
                        fontSize = 10.5.sp,
                        color = c.muted
                    )
                }
                PayBadge(subscriber.method, subscriber.currency)
            }

            Spacer(Modifier.height(10.dp))
            Row {
                MiniField("السرعة", subscriber.speedMbps?.let { "$it ميغا" } ?: "—", Modifier.weight(1f))
                MiniField("الأجرة الشهرية", subscriber.amount?.let { money(it, subscriber.currency) } ?: "—", Modifier.weight(1f))
                MiniField("المتبقي", "${subscriber.remainingMonths(monthKey).size} شهر", Modifier.weight(1f))
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = c.line)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onTogglePaid(!paid) }
                        .padding(end = 6.dp),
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
                        if (paid) "مدفوع هذا الشهر" else "غير مدفوع هذا الشهر",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (paid) c.green else c.muted
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = c.muted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = c.red.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniField(label: String, value: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Column(modifier = modifier) {
        Text(label, fontSize = 10.sp, color = c.muted)
        Text(
            value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun PayBadge(method: PayMethod, currency: Currency) {
    val c = LocalAppColors.current
    val background = if (method == PayMethod.SHAM_CASH) c.amberSoft else c.greenSoft
    val foreground = if (method == PayMethod.SHAM_CASH) c.amber else c.green
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            method.label + " · " + currency.symbol,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = foreground
        )
    }
}

@Composable
private fun EmptyState(hasAny: Boolean, onAdd: () -> Unit) {
    val c = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = c.muted.copy(alpha = 0.4f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (hasAny) "لا يوجد مشتركون مطابقون" else "لا يوجد مشتركون بعد",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = c.ink
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (hasAny) "جرّب كلمة بحث أخرى." else "اضغط زر «إضافة مشترك» لتسجيل أول مشترك.",
                fontSize = 12.sp,
                color = c.muted,
                textAlign = TextAlign.Center
            )
            if (!hasAny) {
                Spacer(Modifier.height(12.dp))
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
    var startDate by remember(initial?.id) { mutableStateOf(initial?.startDate ?: Dates.today()) }
    var payMethod by remember(initial?.id) { mutableStateOf(initial?.method ?: PayMethod.CASH) }
    var currency by remember(initial?.id) { mutableStateOf(initial?.currency ?: Currency.SYP) }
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
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = if (initial == null) "بيانات المشترك الجديد" else "تعديل بيانات المشترك",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
                Text(
                    "الدفع شهري من تاريخ الاشتراك، ويُحسب المتبقي تلقائياً.",
                    fontSize = 10.5.sp,
                    color = c.muted
                )
                Spacer(Modifier.height(14.dp))

                FormField("اسم المشترك *") {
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
                    FormField("رقم الحساب *", Modifier.weight(1f)) {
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
                    FormField("السرعة (ميغا)", Modifier.weight(1f)) {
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

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField("الأجرة الشهرية", Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("150000", fontSize = 13.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            colors = formColors(c)
                        )
                    }
                    FormField("تاريخ الاشتراك", Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("2026-12-07", fontSize = 13.sp) },
                            singleLine = true,
                            trailingIcon = {
                                TextButton(onClick = { startDate = Dates.today() }) {
                                    Text("اليوم", fontSize = 10.sp, color = c.primary)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = formColors(c)
                        )
                    }
                }

                FormField("طريقة الدفع *") {
                    Column {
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
                                    option.label,
                                    fontSize = 13.sp,
                                    color = c.ink,
                                    fontWeight = if (payMethod == option) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                FormField("العملة *") {
                    Column {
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
                                    option.label,
                                    fontSize = 13.sp,
                                    color = c.ink,
                                    fontWeight = if (currency == option) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("(${option.symbol})", fontSize = 11.sp, color = c.muted)
                            }
                        }
                    }
                }

                FormField("اسم المرسل") {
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

                if (error != null) {
                    Spacer(Modifier.height(8.dp))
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

                Spacer(Modifier.height(16.dp))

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
                            val dateOk = Dates.parse(startDate.trim()) != null

                            error = when {
                                trimmedName.isEmpty() -> "الرجاء إدخال اسم المشترك"
                                trimmedAccount.isEmpty() -> "الرجاء إدخال رقم الحساب"
                                existing.any { it.account.trim() == trimmedAccount && it.id != initial?.id } ->
                                    "رقم الحساب \"$trimmedAccount\" مستخدم لمشترك آخر"
                                speed.isNotBlank() && parsedSpeed == null -> "السرعة يجب أن تكون رقماً صحيحاً"
                                amount.isNotBlank() && parsedAmount == null -> "الأجرة يجب أن تكون رقماً صحيحاً"
                                !dateOk -> "تاريخ الاشتراك يجب أن يكون بصيغة 2026-12-07"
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
                                        startDate = startDate.trim()
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                    ) {
                        Text(
                            if (initial == null) "حفظ" else "حفظ التعديلات",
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
private fun FormField(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = LocalAppColors.current
    Column(modifier = modifier.padding(bottom = 12.dp)) {
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = c.formLabel,
            modifier = Modifier.padding(bottom = 5.dp)
        )
        content()
    }
}

@Composable
internal fun formColors(c: AppColors) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = c.fieldBg,
    unfocusedContainerColor = c.fieldBg,
    focusedTextColor = c.ink,
    unfocusedTextColor = c.ink,
    focusedBorderColor = c.primary,
    unfocusedBorderColor = c.line
)

@Composable
internal fun fieldColors(c: AppColors) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = c.card,
    unfocusedContainerColor = c.card,
    focusedTextColor = c.ink,
    unfocusedTextColor = c.ink,
    focusedBorderColor = c.primary,
    unfocusedBorderColor = c.line
)

/* ------------------------------- PDF sharing ------------------------------ */

internal fun sharePdf(context: android.content.Context, file: java.io.File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة تقرير PDF"))
    }
}
