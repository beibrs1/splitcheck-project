package com.splitcheck.app.ui.summary

import com.splitcheck.app.ui.theme.OnHeroSoft
import com.splitcheck.app.ui.theme.OnHero
import com.splitcheck.app.ui.components.heroBackground
import com.splitcheck.app.ui.components.AppDialog
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.domain.ShareLabels
import com.splitcheck.app.ui.common.personName
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.AmountStyles
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Negative
import com.splitcheck.app.ui.theme.OnAccent
import com.splitcheck.app.ui.theme.Positive
import com.splitcheck.app.ui.theme.SectionLabel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitcheck.app.R
import com.splitcheck.app.ui.common.appViewModel
import com.splitcheck.app.ui.components.AnimatedAmount
import com.splitcheck.app.ui.components.Avatar
import com.splitcheck.app.ui.components.CurrencyChip
import com.splitcheck.app.ui.components.CurrencySheet
import com.splitcheck.app.ui.components.DashedDivider
import com.splitcheck.app.ui.components.EmptyView
import com.splitcheck.app.ui.components.ErrorView
import com.splitcheck.app.ui.components.LoadingView
import com.splitcheck.app.ui.components.RatesErrorBanner
import com.splitcheck.app.ui.components.RatesFooter
import com.splitcheck.app.ui.components.ReceiptCard
import com.splitcheck.app.ui.components.SoftCard
import com.splitcheck.app.ui.components.readableWidth

@Composable
fun SummaryScreen() {
    val viewModel = appViewModel { SummaryViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LoadingView()
            state.loadFailed -> ErrorView(stringResource(R.string.error_load), viewModel::retry)
            else -> SummaryContent(state, viewModel)
        }
    }
}

@Composable
private fun ManualRateCard(currency: String, noRatesAtAll: Boolean, onSave: (String) -> Unit, modifier: Modifier = Modifier) {
    var dialog by rememberSaveable { mutableStateOf(false) }
    var rateText by rememberSaveable(currency) { mutableStateOf("") }
    SoftCard(modifier) {
        if (noRatesAtAll) {
            Text(stringResource(R.string.summary_no_rates), color = InkSoft, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }
        TextButton(onClick = { dialog = true }) {
            Text(stringResource(R.string.summary_manual_rate), color = Accent, fontWeight = FontWeight.Bold)
        }
    }
    if (dialog) {
        val valid = rateText.trim().replace(',', '.').toBigDecimalOrNull()?.let { it.signum() > 0 } == true
        AppDialog(
            onDismissRequest = { dialog = false },
            title = { Text(stringResource(R.string.summary_manual_rate_title, currency)) },
            text = {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    placeholder = { Text("1 USD = ? $currency") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = { onSave(rateText); dialog = false; rateText = "" }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { dialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun SummaryContent(state: SummaryUiState, viewModel: SummaryViewModel) {
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.summary_share_chooser)
    val meName = stringResource(R.string.me_name)
    val shareLabels = ShareLabels(
        title = stringResource(R.string.share_title),
        optimized = stringResource(R.string.share_optimized),
        header = stringResource(R.string.share_header),
        allSettled = stringResource(R.string.share_all_settled),
        payment = stringResource(R.string.share_payment),
        rates = stringResource(R.string.share_rates),
    )
    val settlementTitle = stringResource(R.string.summary_settlement_title)
    var currencySheet by rememberSaveable { mutableStateOf(false) }
    val appear = remember { MutableTransitionState(false).apply { targetState = true } }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .heroBackground(height = 176.dp)
            .padding(horizontal = 18.dp)
            .padding(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.readableWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.headlineMedium, color = OnHero)
                Text(stringResource(R.string.summary_subtitle), color = OnHeroSoft)
            }
            CurrencyChip(state.currency, onClick = { currencySheet = true }, background = OnHero.copy(alpha = 0.18f), content = OnHero)
        }

        RatesErrorBanner(state.rates, state.missingCurrencies, viewModel::refreshRates, Modifier.readableWidth())

        state.manualRateCurrency?.let { currency ->
            ManualRateCard(
                currency = currency,
                noRatesAtAll = state.rates.updatedAt == null,
                onSave = { viewModel.setManualRate(currency, it) },
                modifier = Modifier.readableWidth(),
            )
        }

        if (!state.hasExpenses) {
            SoftCard(Modifier.readableWidth()) {
                EmptyView(R.drawable.ic_receipt, stringResource(R.string.summary_empty_title), stringResource(R.string.summary_empty_hint))
            }
            return@Column
        }

        // Без курса долги не посчитаны: «Все в расчёте» здесь было бы неправдой.
        if (state.debts.isEmpty() && state.missingCurrencies.isNotEmpty()) {
            SoftCard(Modifier.readableWidth()) { Text(stringResource(R.string.balance_no_rates), color = InkSoft) }
            return@Column
        }

        AnimatedVisibility(
            visibleState = appear,
            enter = slideInVertically(tween(650)) { it / 2 } + expandVertically(tween(650)) + fadeIn(tween(650)),
            modifier = Modifier.readableWidth(),
        ) {
            ReceiptCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.summary_receipt), style = SectionLabel.copy(letterSpacing = 3.sp), modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(12.dp))
                if (state.rawDebtsCount > state.optimizedDebtsCount && state.optimizedDebtsCount > 0) {
                    Text(
                        stringResource(R.string.summary_optimization_desc, state.rawDebtsCount, state.optimizedDebtsCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Accent,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                    )
                }
                Text(stringResource(R.string.summary_my_balance), color = InkSoft, modifier = Modifier.align(Alignment.CenterHorizontally))
                val sign = state.myBalance.signum()
                AnimatedAmount(
                    amount = state.myBalance,
                    currency = state.currency,
                    style = AmountStyles.Large,
                    color = when { sign > 0 -> Positive; sign < 0 -> Negative; else -> Ink },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                DashedDivider()
                if (state.debts.isEmpty()) {
                    Text(
                        stringResource(R.string.summary_settled),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp),
                    )
                }
                state.debts.forEachIndexed { index, debt ->
                    if (index > 0) DashedDivider()
                    DebtLine(debt, state.currency, onSettle = { viewModel.settle(debt, settlementTitle) })
                }
                DashedDivider()
                RatesFooter(state.rates)
            }
        }

        if (state.debts.isNotEmpty()) {
            Button(
                onClick = { shareSummary(context, viewModel.shareText(shareLabels, meName), chooserTitle) },
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.readableWidth().height(56.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.summary_share), style = MaterialTheme.typography.titleMedium)
            }
        }

        SoftCard(Modifier.readableWidth()) {
            Text(stringResource(R.string.summary_payment_details), style = SectionLabel)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.paymentDetails,
                onValueChange = viewModel::updatePaymentDetails,
                placeholder = { Text(stringResource(R.string.summary_payment_details_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Line,
                    focusedBorderColor = Accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.summary_details_note), style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
    }

    if (currencySheet) {
        CurrencySheet(
            selected = state.currency,
            currencies = state.currencies,
            onSelect = {
                viewModel.selectCurrency(it)
                currencySheet = false
            },
            onDismiss = { currencySheet = false },
        )
    }
}

@Composable
private fun DebtLine(debt: DebtRow, currency: String, onSettle: () -> Unit) {
    var confirm by rememberSaveable(debt.fromId, debt.toId) { mutableStateOf(false) }
    if (confirm) {
        AppDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.summary_settle_confirm)) },
            text = {
                Text(
                    stringResource(
                        R.string.summary_settle_details,
                        personName(debt.fromName),
                        personName(debt.toName),
                        MoneyFormatter.format(debt.amount, currency),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { confirm = false; onSettle() }) { Text(stringResource(R.string.summary_settle), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    val color = when {
        !debt.involvesMe -> Ink
        debt.iOwe -> Negative
        else -> Positive
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(personName(debt.fromName), size = 36.dp)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = InkSoft, modifier = Modifier.padding(horizontal = 6.dp))
            Avatar(personName(debt.toName), size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                "${personName(debt.fromName)} → ${personName(debt.toName)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedAmount(debt.amount, currency, AmountStyles.Row.copy(fontSize = AmountStyles.Large.fontSize * 0.7f), color, Modifier.weight(1f))
            TextButton(
                onClick = { confirm = true },
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.background(Accent.copy(alpha = 0.10f), CircleShape),
            ) { Text(stringResource(R.string.summary_settle), color = Accent, fontWeight = FontWeight.Bold) }
        }
    }
}
