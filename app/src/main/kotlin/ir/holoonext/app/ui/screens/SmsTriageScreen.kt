package ir.holoonext.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.sms.SmsDirection
import ir.holoonext.app.data.local.entity.AutoRuleEntity
import ir.holoonext.app.data.local.entity.CategoryType
import ir.holoonext.app.data.local.entity.SmsQueueEntity
import ir.holoonext.app.data.local.entity.SmsQueueState
import ir.holoonext.app.ui.HolooUiState
import ir.holoonext.app.ui.components.EmptyStateCard
import ir.holoonext.app.ui.components.HolooSegmentedControl
import ir.holoonext.app.ui.components.MoneyText
import ir.holoonext.app.ui.theme.HolooTheme
import ir.holoonext.app.ui.theme.tabularPersian

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsTriageScreen(
    state: HolooUiState,
    onBack: () -> Unit,
    onScanInbox: () -> Unit,
    onParseSandbox: (sender: String, body: String) -> Unit,
    onApproveSms: (smsId: Long, accountId: Long, categoryId: Long?, description: String) -> Unit,
    onApproveAll: () -> Unit,
    onSetSmsState: (smsId: Long, state: SmsQueueState) -> Unit,
    onSaveAutoRule: (AutoRuleEntity) -> Unit,
    onDeleteAutoRule: (AutoRuleEntity) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var tabIdx by remember { mutableIntStateOf(0) } // 0=PENDING, 1=APPROVED, 2=IGNORED
    var showSandbox by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var approvingSms by remember { mutableStateOf<SmsQueueEntity?>(null) }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScanInbox()
        } else {
            onMessage("دسترسی پیامک داده نشد — می‌توانید از «چسباندن متن» استفاده کنید")
        }
    }

    val pendingCount = remember(state.smsQueue) { state.smsQueue.count { it.state == SmsQueueState.PENDING } }

    val activeState = when (tabIdx) {
        1 -> SmsQueueState.APPROVED
        2 -> SmsQueueState.IGNORED
        else -> SmsQueueState.PENDING
    }
    val items = remember(state.smsQueue, activeState) {
        state.smsQueue.filter { it.state == activeState }
    }
    val catById = remember(state.categories) { state.categories.associateBy { it.id } }
    val accMap = remember(state.smsAccountMaps) { state.smsAccountMaps.associate { it.accountTail to it.accountId } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                }
                Text("صندوق پیامک بانکی", style = MaterialTheme.typography.titleLarge)
            }
            Row {
                IconButton(onClick = { showRules = true }) {
                    Icon(Icons.Rounded.Rule, contentDescription = "قوانین خودکار")
                }
                IconButton(onClick = { showSandbox = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "آزمایش/ورود دستی پیامک")
                }
            }
        }

        // Action strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                    if (ok) onScanInbox() else smsPermLauncher.launch(Manifest.permission.READ_SMS)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("اسکن صندوق پیامک")
            }
            OutlinedButton(
                onClick = { showSandbox = true },
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("چسباندن متن")
            }
        }

        Spacer(Modifier.height(10.dp))

        HolooSegmentedControl(
            items = listOf(
                if (pendingCount > 0) "در انتظار (${JalaliDate.toPersianDigits(pendingCount.toString())})" else "در انتظار",
                "ثبت‌شده",
                "نادیده",
            ),
            selectedIndex = tabIdx,
            onSelect = { tabIdx = it },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        if (activeState == SmsQueueState.PENDING && items.size > 1 && state.accounts.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onApproveAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("تأیید و ثبت همه (${JalaliDate.toPersianDigits(items.size.toString())} مورد)")
            }
        }

        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Sms,
                title = "موردی در این بخش نیست",
                subtitle = "پارسر کاملاً آفلاین و امن بیش از ۲۵ بانک ایرانی را بدون اینترنت شناسایی می‌کند و پیامک‌های رمز/تولد را فیلتر می‌کند.",
                actionLabel = "تست با متن پیامک",
                onAction = { showSandbox = true },
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { sms ->
                    val isIncome = sms.direction == SmsDirection.INCOME
                    val mappedAccountId = sms.accountTail?.let { accMap[it] } ?: state.accounts.firstOrNull()?.id
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sms.bankName} • ${sms.caption}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = buildString {
                                            append(JalaliDate.fromEpochDay(sms.transactionEpochDay).formatShort(state.prefs.persianDigits))
                                            if (!sms.accountTail.isNullOrBlank()) append(" • پایان حساب ${sms.accountTail}")
                                            sms.suggestedCategoryId?.let { cid ->
                                                catById[cid]?.let { append(" • پیشنهاد: ${it.title}") }
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabularPersian(state.prefs.persianDigits),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                MoneyText(
                                    rials = if (isIncome) sms.amountRials else -sms.amountRials,
                                    unit = state.prefs.currencyUnit,
                                    persianDigits = state.prefs.persianDigits,
                                    showSign = true,
                                    color = if (isIncome) HolooTheme.semantic.income else HolooTheme.semantic.expense,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = sms.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (activeState == SmsQueueState.PENDING) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (mappedAccountId != null) {
                                                onApproveSms(sms.id, mappedAccountId, sms.suggestedCategoryId, "${sms.bankName} — ${sms.caption}")
                                            } else {
                                                approvingSms = sms
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ثبت سریع")
                                    }
                                    FilledTonalButton(
                                        onClick = { approvingSms = sms },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("ویرایش")
                                    }
                                    IconButton(onClick = { onSetSmsState(sms.id, SmsQueueState.IGNORED) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "نادیده گرفتن")
                                    }
                                }
                            } else if (activeState == SmsQueueState.IGNORED) {
                                Spacer(Modifier.height(6.dp))
                                TextButton(onClick = { onSetSmsState(sms.id, SmsQueueState.PENDING) }) {
                                    Text("برگرداندن به در انتظار")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSandbox) {
        var sender by remember { mutableStateOf("blubank") }
        var body by remember { mutableStateOf("بلوبانک\n250,000 تومان از حساب شما برداشت شد.\nخرید از دیجی کالا\nموجودی: 4,100,000 تومان") }
        ModalBottomSheet(
            onDismissRequest = { showSandbox = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("آزمایش و ورود دستی پیامک بانکی", style = MaterialTheme.typography.titleLarge)
                Text(
                    "بدون نیاز به دسترسی READ_SMS، هر پیامک بانکی را اینجا بچسبانید تا فوراً استخراج و به صندوق اضافه شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = sender,
                    onValueChange = { sender = it },
                    label = { Text("سرشماره / نام بانک") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("متن پیامک") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
                Button(
                    onClick = {
                        onParseSandbox(sender, body)
                        showSandbox = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("تحلیل و افزودن به صندوق")
                }
            }
        }
    }

    approvingSms?.let { sms ->
        val defaultAccId = sms.accountTail?.let { accMap[it] } ?: state.accounts.firstOrNull()?.id ?: 0L
        var accId by remember(sms.id) { mutableLongStateOf(defaultAccId) }
        var catId by remember(sms.id) { mutableStateOf(sms.suggestedCategoryId) }
        var desc by remember(sms.id) { mutableStateOf("${sms.bankName} — ${sms.caption}") }
        val filteredCats = remember(state.categories, sms.direction) {
            val target = if (sms.direction == SmsDirection.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
            state.categories.filter { it.type == target }
        }
        ModalBottomSheet(
            onDismissRequest = { approvingSms = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("تأیید و تطبیق حساب", style = MaterialTheme.typography.titleLarge)
                Text("حساب", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.accounts.forEach { acc ->
                        FilterChip(selected = accId == acc.id, onClick = { accId = acc.id }, label = { Text(acc.title) })
                    }
                }
                Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filteredCats.forEach { cat ->
                        FilterChip(
                            selected = catId == cat.id,
                            onClick = { catId = if (catId == cat.id) null else cat.id },
                            label = { Text(cat.title) },
                        )
                    }
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("شرح") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        if (accId != 0L) onApproveSms(sms.id, accId, catId, desc)
                        approvingSms = null
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text("ثبت در دفتر تراکنش‌ها")
                }
            }
        }
    }

    if (showRules) {
        var keyword by remember { mutableStateOf("") }
        var selectedCat by remember { mutableStateOf(state.categories.firstOrNull()?.id ?: 0L) }
        ModalBottomSheet(
            onDismissRequest = { showRules = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("قوانین دسته‌بندی خودکار پیامک", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        label = { Text("کلمه کلیدی (با | جدا کنید)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            if (keyword.isNotBlank() && selectedCat != 0L) {
                                onSaveAutoRule(AutoRuleEntity(keyword = keyword.trim(), categoryId = selectedCat))
                                keyword = ""
                            }
                        },
                    ) { Text("افزودن") }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.categories.forEach { cat ->
                        FilterChip(selected = selectedCat == cat.id, onClick = { selectedCat = cat.id }, label = { Text(cat.title) })
                    }
                }
                state.autoRules.forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.keyword, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                catById[rule.categoryId]?.title ?: "-",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { onDeleteAutoRule(rule) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                        }
                    }
                }
            }
        }
    }
}
