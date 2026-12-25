package com.splitcheck.app.ui.home

import com.splitcheck.app.ui.common.personName
import androidx.compose.ui.platform.LocalConfiguration
import com.splitcheck.app.ui.theme.CardSurface
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitcheck.app.R
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.domain.model.CategorySpending
import com.splitcheck.app.ui.common.appViewModel
import com.splitcheck.app.ui.common.daysAgo
import com.splitcheck.app.ui.common.formatDay
import com.splitcheck.app.ui.components.AnimatedAmount
import com.splitcheck.app.ui.components.Avatar
import com.splitcheck.app.ui.components.DashedDivider
import com.splitcheck.app.ui.components.EmojiBadge
import com.splitcheck.app.ui.components.EmptyView
import com.splitcheck.app.ui.components.ErrorView
import com.splitcheck.app.ui.components.GlowCard
import com.splitcheck.app.ui.components.LoadingView
import com.splitcheck.app.ui.components.Pill
import com.splitcheck.app.ui.components.RatesErrorBanner
import com.splitcheck.app.ui.components.RatesFooter
import com.splitcheck.app.ui.components.SoftCard
import com.splitcheck.app.ui.components.color
import com.splitcheck.app.ui.components.emoji
import com.splitcheck.app.ui.components.readableWidth
import com.splitcheck.app.ui.components.title
import com.splitcheck.app.ui.theme.AmountStyles
import com.splitcheck.app.ui.theme.Coral
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Lime
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Mint
import com.splitcheck.app.ui.theme.Night
import com.splitcheck.app.ui.theme.SectionLabel
import com.splitcheck.app.ui.theme.Violet
import com.splitcheck.app.ui.theme.White

@Composable
fun HomeScreen(
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit = {},
) {
    val viewModel = appViewModel { HomeViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deletedTitle by viewModel.deletedTitle.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var openedId by rememberSaveable { mutableStateOf<Long?>(null) }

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
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!state.isLoading && !state.loadFailed && state.days.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddExpense,
                    containerColor = Lime,
                    contentColor = Night,
                    shape = RoundedCornerShape(22.dp),
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.home_add_expense), fontWeight = FontWeight.Bold) },
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingView(Modifier.padding(padding))
            state.loadFailed -> ErrorView(stringResource(R.string.error_load), viewModel::retry, Modifier.padding(padding))
            else -> HomeContent(state, padding, viewModel, onAddExpense, onOpen = { openedId = it })
        }
    }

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
    padding: PaddingValues,
    viewModel: HomeViewModel,
    onAddExpense: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.readableWidth().padding(top = 8.dp, start = 4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_greeting), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        listOf("" to "SYS", "ru" to "RU", "en" to "EN", "kk" to "ҚАЗ").forEach { (tag, label) ->
                            val selected = currentLang == tag
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { viewModel.setLanguage(tag) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    val currentTheme by viewModel.currentTheme.collectAsStateWithLifecycle()
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        listOf("light" to "☀️", "dark" to "🌙", "system" to "💻").forEach { (mode, icon) ->
                            val selected = currentTheme == mode
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { viewModel.setTheme(mode) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    icon,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        item { BalanceCard(state, Modifier.readableWidth()) }
        item {
            RatesErrorBanner(state.rates, state.missingCurrencies, viewModel::refreshRates, Modifier.readableWidth())
        }
        if (state.stats.isNotEmpty()) {
            item { StatsCard(state.stats, state.currency, Modifier.readableWidth()) }
        }
        item {
            Column(Modifier.readableWidth()) {
                Text(
                    stringResource(R.string.home_expenses),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp),
                )
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.home_search)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Line,
                        focusedBorderColor = Violet,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (state.days.isEmpty()) {
            item {
                SoftCard(Modifier.readableWidth()) {
                    EmptyView("🧾", stringResource(R.string.home_empty_title), stringResource(R.string.home_empty_hint))
                    Button(
                        onClick = onAddExpense,
                        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Night),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.home_add_expense), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        state.days.forEach { day ->
            item(key = "day-${day.dayStart}") {
                Text(
                    dayLabel(day.dayStart),
                    style = SectionLabel,
                    modifier = Modifier.readableWidth().padding(start = 6.dp, top = 4.dp),
                )
            }
            items(day.items, key = { it.id }) { row ->
                ExpenseItem(row, state.currency, Modifier.readableWidth().animateItem(), onClick = { onOpen(row.id) })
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
private fun BalanceCard(state: HomeUiState, modifier: Modifier = Modifier) {
    val sign = state.myBalance.signum()
    val (label, accent) = when {
        sign > 0 -> stringResource(R.string.home_owed_to_me) to Mint
        sign < 0 -> stringResource(R.string.home_i_owe) to Coral
        else -> stringResource(R.string.home_settled) to Lime
    }
    GlowCard(modifier) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_balance), color = White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Pill(label, accent.copy(alpha = 0.22f), accent)
            }
            Spacer(Modifier.height(10.dp))
            AnimatedAmount(
                amount = state.myBalance.abs(),
                currency = state.currency,
                style = AmountStyles.Hero,
                color = White,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat(stringResource(R.string.home_total_spent), MoneyFormatter.format(state.totalSpent, state.currency), Modifier.weight(1.4f))
                MiniStat(stringResource(R.string.home_friends_count), state.friendsCount.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            RatesFooter(state.rates, onDark = true)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(label, color = White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(value, color = White, style = AmountStyles.Row, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatsCard(stats: List<CategorySpending>, currency: String, modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(1f, tween(900), label = "stats")
    SoftCard(modifier.animateContentSize()) {
        Text(stringResource(R.string.home_stats), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
            val gap = 4.dp.toPx()
            val usable = size.width - gap * (stats.size - 1)
            var x = 0f
            stats.forEach { item ->
                val w = usable * item.fraction * progress
                drawRoundRect(item.category.color, Offset(x, 0f), Size(w.coerceAtLeast(0f), size.height), CornerRadius(size.height / 2))
                x += w + gap
            }
        }
        Spacer(Modifier.height(14.dp))
        stats.take(5).forEach { item ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(item.category.color, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text("${item.category.emoji}  ${stringResource(item.category.title)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("${Math.round(item.fraction * 100)}%", color = InkSoft, style = AmountStyles.Small)
                Spacer(Modifier.width(12.dp))
                Text(MoneyFormatter.format(item.amount, currency), style = AmountStyles.Row.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun ExpenseItem(row: ExpenseRow, currency: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val subtitle = if (row.isSettlement) {
        stringResource(R.string.home_settlement, personName(row.payerName), personName(row.receiverName))
    } else {
        stringResource(R.string.home_paid_by, personName(row.payerName)) + " · " +
            pluralStringResource(R.plurals.participants, row.shares.size, row.shares.size)
    }
    Row(
        modifier
            .background(CardSurface, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.isSettlement) EmojiBadge("🤝", Mint) else EmojiBadge(row.category.emoji, row.category.color)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(row.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(MoneyFormatter.format(row.amount, row.currency), style = AmountStyles.Row, color = if (row.isSettlement) Mint else Ink)
            if (row.convertedAmount != null) {
                Text("≈ " + MoneyFormatter.format(row.convertedAmount, currency), style = AmountStyles.Small, color = InkSoft)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseSheet(
    row: ExpenseRow,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardSurface,
    ) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (row.isSettlement) EmojiBadge("🤝", Mint, size = 56.dp) else EmojiBadge(row.category.emoji, row.category.color, size = 56.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.headlineSmall)
                    if (!row.isSettlement) Text(stringResource(row.category.title), color = InkSoft)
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
                        colors = ButtonDefaults.buttonColors(containerColor = Violet.copy(alpha = 0.12f), contentColor = Violet),
                        modifier = Modifier.weight(1f).height(52.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text(stringResource(R.string.action_edit), fontWeight = FontWeight.Bold) }
                }
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = Coral.copy(alpha = 0.12f), contentColor = Coral),
                    modifier = Modifier.weight(if (row.isSettlement) 1f else 1f).height(52.dp),
                    contentPadding = PaddingValues(0.dp),
                ) { Text(stringResource(R.string.detail_delete), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
