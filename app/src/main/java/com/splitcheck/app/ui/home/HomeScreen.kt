package com.splitcheck.app.ui.home

import com.splitcheck.app.ui.theme.OnHeroSoft
import com.splitcheck.app.ui.theme.OnHero
import com.splitcheck.app.ui.components.heroBackground
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import com.splitcheck.app.ui.components.AppBottomSheet
import java.math.BigDecimal
import com.splitcheck.app.ui.summary.SummaryViewModel
import com.splitcheck.app.ui.summary.DebtRow
import com.splitcheck.app.ui.common.RatesStatus
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.data.local.AppDatabase
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.AnimatedVisibility
import com.splitcheck.app.ui.common.personName
import androidx.compose.ui.platform.LocalConfiguration
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.AmountStyles
import com.splitcheck.app.ui.theme.CardSurface
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Negative
import com.splitcheck.app.ui.theme.OnAccent
import com.splitcheck.app.ui.theme.Positive
import com.splitcheck.app.ui.theme.SectionLabel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.painterResource
import com.splitcheck.app.R
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.ui.common.appViewModel
import com.splitcheck.app.ui.common.daysAgo
import com.splitcheck.app.ui.common.formatDay
import com.splitcheck.app.ui.components.AnimatedAmount
import com.splitcheck.app.ui.components.Avatar
import com.splitcheck.app.ui.components.DashedDivider
import com.splitcheck.app.ui.components.IconBadge
import com.splitcheck.app.ui.components.ErrorView
import com.splitcheck.app.ui.components.LoadingView
import com.splitcheck.app.ui.components.RatesErrorBanner
import com.splitcheck.app.ui.components.RatesFooter
import com.splitcheck.app.ui.components.SoftCard
import com.splitcheck.app.ui.components.color
import com.splitcheck.app.ui.components.icon
import com.splitcheck.app.ui.components.readableWidth
import com.splitcheck.app.ui.components.title

@Composable
fun HomeScreen(
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onOpenSummary: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
) {
    val viewModel = appViewModel { HomeViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val summaryViewModel = appViewModel { SummaryViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary by summaryViewModel.uiState.collectAsStateWithLifecycle()
    val deletedTitle by viewModel.deletedTitle.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var openedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

    val deletedMessage = deletedTitle?.let { stringResource(R.string.home_deleted, it) }
    val undoLabel = stringResource(R.string.home_undo)
    LaunchedEffect(deletedMessage) {
        if (deletedMessage != null) {
            val result = snackbar.showSnackbar(deletedMessage, actionLabel = undoLabel, withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
            viewModel.deletedMessageShown()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> LoadingView(Modifier.padding(padding))
            state.loadFailed -> ErrorView(stringResource(R.string.error_load), viewModel::retry, Modifier.padding(padding))
            else -> HomeContent(
                state = state,
                myDebts = summary.debts.filter { it.involvesMe },
                padding = padding,
                viewModel = viewModel,
                onAddExpense = onAddExpense,
                onOpenFriends = onOpenFriends,
                onOpenSummary = onOpenSummary,
                onOpenAssistant = onOpenAssistant,
                onOpenSettings = { settingsOpen = true },
                onOpen = { openedId = it },
            )
        }
    }

    if (settingsOpen) SettingsSheet(viewModel, state.rates, onOpenGuide = { settingsOpen = false; onOpenGuide() }, onDismiss = { settingsOpen = false })

    val opened = state.days.flatMap { it.items }.firstOrNull { it.id == openedId }
    if (opened != null) {
        ExpenseSheet(
            row = opened,
            onDismiss = { openedId = null },
            onEdit = {
                val id = opened.id
                openedId = null
                onEditExpense(id)
            },
            onDelete = {
                openedId = null
                viewModel.deleteExpense(opened.id)
            },
        )
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    myDebts: List<DebtRow>,
    padding: PaddingValues,
    viewModel: HomeViewModel,
    onAddExpense: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenSummary: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    val filtered = state.searchQuery.isNotEmpty() || state.selectedCategory != null
    val hasExpenses = state.days.isNotEmpty() || filtered
    var searchOpen by rememberSaveable { mutableStateOf(false) }

    val wide = Modifier.readableWidth().padding(horizontal = 18.dp)
    val section = wide.padding(vertical = 6.dp)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            val hasCard = !hasExpenses || myDebts.isNotEmpty()
            Column(Modifier.fillMaxWidth().heroBackground(overlap = if (hasCard) 64.dp else 6.dp).padding(bottom = 6.dp)) {
                Row(Modifier.readableWidth().padding(start = 22.dp, end = 10.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.app_name), color = OnHero, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onOpenAssistant) {
                        Icon(painterResource(R.drawable.ic_assistant), contentDescription = stringResource(R.string.assistant_title), tint = OnHero)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title), tint = OnHero)
                    }
                }
                if (hasExpenses) {
                    Balance(state, Modifier.readableWidth().padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 22.dp))
                    if (myDebts.isNotEmpty()) MyDebtsCard(myDebts, state.currency, onOpenSummary, wide)
                } else {
                    Text(
                        stringResource(R.string.start_title),
                        color = OnHero,
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.readableWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp),
                    )
                    StartCard(state.friendsCount > 0, onOpenFriends, onAddExpense, wide)
                }
            }
        }
        item { RatesErrorBanner(state.rates, state.missingCurrencies, viewModel::refreshRates, section) }
        if (!hasExpenses) return@LazyColumn

        if (state.stats.size > 1) {
            item { StatsCard(state, viewModel::onCategorySelect, section) }
        }
        item {
            Column(wide.padding(top = 8.dp)) {
                Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_expenses), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            if (searchOpen) viewModel.onSearchQueryChange("")
                            searchOpen = !searchOpen
                        },
                    ) {
                        Icon(
                            if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = stringResource(if (searchOpen) R.string.action_cancel else R.string.home_search_open),
                            tint = InkSoft,
                        )
                    }
                }
                AnimatedVisibility(searchOpen) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.home_search), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, focusedBorderColor = Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (state.days.isEmpty()) {
            item {
                Column(wide.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.home_filter_empty), color = InkSoft)
                    TextButton(
                        onClick = {
                            viewModel.onSearchQueryChange("")
                            viewModel.onCategorySelect(null)
                            searchOpen = false
                        },
                    ) { Text(stringResource(R.string.home_filter_reset), fontWeight = FontWeight.Bold) }
                }
            }
        }
        state.days.forEach { day ->
            item(key = "day-${day.dayStart}") {
                Text(dayLabel(day.dayStart), style = SectionLabel, modifier = wide.padding(start = 4.dp, top = 10.dp, bottom = 8.dp))
            }
            itemsIndexed(day.items, key = { _, row -> row.id }) { index, row ->
                val top = if (index == 0) 20.dp else 0.dp
                val bottom = if (index == day.items.lastIndex) 20.dp else 0.dp
                Column(wide.animateItem().clip(RoundedCornerShape(top, top, bottom, bottom)).background(CardSurface)) {
                    if (index > 0) HorizontalDivider(Modifier.padding(start = 74.dp, end = 16.dp), color = Line)
                    ExpenseItem(row, state.currency, onClick = { onOpen(row.id) })
                }
            }
        }
    }
}

/** Первый запуск: вместо пустых карточек — понятный следующий шаг. */
@Composable
private fun StartCard(hasFriends: Boolean, onOpenFriends: () -> Unit, onAddExpense: () -> Unit, modifier: Modifier = Modifier) {
    SoftCard(modifier) {
        StartStep(1, stringResource(R.string.start_step_friends), done = hasFriends, active = !hasFriends)
        StartStep(2, stringResource(R.string.start_step_expense), done = false, active = hasFriends)
        StartStep(3, stringResource(R.string.start_step_settle), done = false, active = false)
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = if (hasFriends) onAddExpense else onOpenFriends,
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Text(
                stringResource(if (hasFriends) R.string.home_add_expense else R.string.start_step_friends),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun StartStep(number: Int, text: String, done: Boolean, active: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(34.dp).background(if (active) Accent else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Positive, modifier = Modifier.size(18.dp))
            } else {
                Text(number.toString(), color = if (active) OnAccent else InkSoft, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(text, color = if (active) Ink else InkSoft, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun SettingsSheet(viewModel: HomeViewModel, rates: RatesStatus, onOpenGuide: () -> Unit, onDismiss: () -> Unit) {
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val theme by viewModel.currentTheme.collectAsStateWithLifecycle()
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp),
        ) {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.settings_language), style = SectionLabel)
            SettingsGroup(
                listOf("" to stringResource(R.string.settings_language_system), "kk" to "Қазақша", "ru" to "Русский", "en" to "English"),
                selected = language,
                onSelect = viewModel::setLanguage,
            )
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.settings_theme), style = SectionLabel)
            SettingsGroup(
                listOf(
                    "light" to stringResource(R.string.theme_light),
                    "dark" to stringResource(R.string.theme_dark),
                    "system" to stringResource(R.string.theme_system),
                ),
                selected = theme,
                onSelect = viewModel::setTheme,
            )
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.settings_rates), style = SectionLabel)
            Spacer(Modifier.height(8.dp))
            RatesFooter(rates)
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.settings_help), style = SectionLabel)
            TextButton(onClick = onOpenGuide, contentPadding = PaddingValues(vertical = 12.dp)) {
                Text(stringResource(R.string.guide_title), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsGroup(options: List<Pair<String, String>>, selected: String?, onSelect: (String) -> Unit) {
    Column(
        Modifier.padding(top = 8.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        options.forEachIndexed { index, (value, label) ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Line)
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = value == selected, role = Role.RadioButton, onClick = { onSelect(value) })
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, modifier = Modifier.weight(1f))
                if (value == selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Accent)
            }
        }
    }
}

@Composable
private fun dayLabel(dayStart: Long): String = when (daysAgo(dayStart)) {
    0 -> stringResource(R.string.home_today)
    1 -> stringResource(R.string.home_yesterday)
    else -> formatDay(dayStart, LocalConfiguration.current.locales[0])
}

@Composable
private fun Balance(state: HomeUiState, modifier: Modifier = Modifier) {
    val sign = state.myBalance.signum()
    val label = when {
        sign > 0 -> R.string.home_owed_to_me
        sign < 0 -> R.string.home_i_owe
        state.missingCurrencies.isNotEmpty() -> R.string.balance_no_rates
        else -> R.string.home_settled
    }
    Column(modifier) {
        Text(stringResource(label), color = OnHero, style = MaterialTheme.typography.titleMedium)
        if (label != R.string.balance_no_rates) {
            AnimatedAmount(
                amount = state.myBalance.abs(),
                currency = state.currency,
                style = AmountStyles.Hero,
                color = OnHero,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            stringResource(R.string.home_total_spent) + ": " + MoneyFormatter.format(state.totalSpent, state.currency),
            color = OnHeroSoft,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Главный ответ приложения — кто кому должен — сразу на первом экране. */
@Composable
private fun MyDebtsCard(debts: List<DebtRow>, currency: String, onOpenSummary: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(CardSurface)
            .clickable(onClick = onOpenSummary)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_who_owes), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.home_all_debts), color = Accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Accent)
        }
        debts.take(3).forEach { debt ->
            val name = personName(if (debt.iOwe) debt.toName else debt.fromName)
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(name, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(if (debt.iOwe) R.string.home_you_owe_to else R.string.home_owes_you),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                    )
                }
                Text(MoneyFormatter.format(debt.amount, currency), style = AmountStyles.Row, color = if (debt.iOwe) Negative else Positive)
            }
        }
    }
}

/** Диаграмма и фильтр в одном месте: нажатие на категорию оставляет в списке только её траты. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsCard(state: HomeUiState, onSelect: (Category?) -> Unit, modifier: Modifier = Modifier) {
    val selected = state.selectedCategory
    SoftCard(modifier) {
        Text(stringResource(R.string.home_stats), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val gap = 4.dp.toPx()
            val usable = size.width - gap * (state.stats.size - 1)
            var x = 0f
            state.stats.forEach { item ->
                val w = (usable * item.fraction).coerceAtLeast(0f)
                val alpha = if (selected == null || selected == item.category) 1f else 0.25f
                drawRoundRect(item.category.color, Offset(x, 0f), Size(w, size.height), CornerRadius(size.height / 2), alpha = alpha)
                x += w + gap
            }
        }
        Spacer(Modifier.height(14.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.stats.forEach { item ->
                val isSelected = selected == item.category
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) Accent else MaterialTheme.colorScheme.surfaceVariant)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(if (isSelected) null else item.category) })
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(9.dp).background(item.category.color, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${stringResource(item.category.title)} ${Math.round(item.fraction * 100)}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) OnAccent else Ink,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpenseItem(row: ExpenseRow, currency: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val subtitle = if (row.isSettlement) {
        stringResource(R.string.home_settlement, personName(row.payerName), personName(row.receiverName))
    } else {
        stringResource(R.string.home_paid_by, personName(row.payerName))
    }
    val myShare = row.shares.firstOrNull { it.name == AppDatabase.ME_NAME }?.amount ?: BigDecimal.ZERO
    val lent = if (row.payerName == AppDatabase.ME_NAME) row.amount - myShare else BigDecimal.ZERO
    Column(
        modifier
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (row.isSettlement) IconBadge(R.drawable.ic_transfer, Positive) else IconBadge(row.category.icon, row.category.color)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(row.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!row.isSettlement) {
                    when {
                        lent.signum() > 0 -> Text(
                            stringResource(R.string.home_you_lent, MoneyFormatter.format(lent, row.currency)),
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Positive,
                        )
                        row.payerName != AppDatabase.ME_NAME && myShare.signum() > 0 -> Text(
                            stringResource(R.string.home_you_borrowed, MoneyFormatter.format(myShare, row.currency)),
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Negative,
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(MoneyFormatter.format(row.amount, row.currency), style = AmountStyles.Row, color = Ink)
                if (row.convertedAmount != null) {
                    Text("≈ " + MoneyFormatter.format(row.convertedAmount, currency), style = AmountStyles.Small, color = InkSoft)
                }
            }
        }
    }
}

@Composable
private fun ExpenseSheet(
    row: ExpenseRow,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (row.isSettlement) IconBadge(R.drawable.ic_transfer, Positive, size = 56.dp) else IconBadge(row.category.icon, row.category.color, size = 56.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.headlineSmall)
                    val category = stringResource(row.category.title)
                    if (!row.isSettlement && row.title != category) Text(category, color = InkSoft)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(MoneyFormatter.format(row.amount, row.currency), style = AmountStyles.Large)
            DashedDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.detail_paid), color = InkSoft, modifier = Modifier.weight(1f))
                Avatar(personName(row.payerName), size = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(personName(row.payerName), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.detail_shares), style = SectionLabel)
            Spacer(Modifier.height(8.dp))
            row.shares.forEach { share ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(personName(share.name), size = 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(personName(share.name), modifier = Modifier.weight(1f))
                    Text(MoneyFormatter.format(share.amount, row.currency), style = AmountStyles.Row)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (!row.isSettlement) {
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent.copy(alpha = 0.12f), contentColor = Accent),
                        modifier = Modifier.weight(1f).height(52.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text(stringResource(R.string.action_edit), fontWeight = FontWeight.Bold) }
                }
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = Negative.copy(alpha = 0.12f), contentColor = Negative),
                    modifier = Modifier.weight(if (row.isSettlement) 1f else 1f).height(52.dp),
                    contentPadding = PaddingValues(0.dp),
                ) { Text(stringResource(R.string.detail_delete), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
