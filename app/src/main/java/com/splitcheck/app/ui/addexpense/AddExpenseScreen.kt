package com.splitcheck.app.ui.addexpense

import androidx.annotation.StringRes
import com.splitcheck.app.domain.model.SplitError
import androidx.compose.foundation.layout.PaddingValues
import com.splitcheck.app.ui.common.personName
import com.splitcheck.app.ui.theme.CardSurface
import com.splitcheck.app.ui.theme.Strong
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitcheck.app.R
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.ui.common.appViewModel
import com.splitcheck.app.ui.components.Avatar
import com.splitcheck.app.ui.components.CurrencyChip
import com.splitcheck.app.ui.components.CurrencySheet
import com.splitcheck.app.ui.components.ErrorView
import com.splitcheck.app.ui.components.LoadingView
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
import com.splitcheck.app.ui.theme.Night
import com.splitcheck.app.ui.theme.SectionLabel
import com.splitcheck.app.ui.theme.Violet
import com.splitcheck.app.ui.theme.White

@Composable
fun AddExpenseScreen(expenseId: Long? = null, onBack: () -> Unit) {
    val viewModel = appViewModel { AddExpenseViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository, expenseId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) { if (state.saved) onBack() }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
            Text(stringResource(R.string.add_title), style = MaterialTheme.typography.titleLarge)
        }
        when {
            state.isLoading -> LoadingView()
            state.loadFailed -> ErrorView(stringResource(R.string.error_load), viewModel::retry)
            else -> AddExpenseForm(state, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExpenseForm(state: AddExpenseUiState, viewModel: AddExpenseViewModel) {
    var currencySheet by rememberSaveable { mutableStateOf(false) }
    val namesById = state.friends.associateBy { it.id }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SoftCard(Modifier.readableWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = state.amountText,
                    onValueChange = viewModel::onAmountChange,
                    textStyle = AmountStyles.Input.copy(color = if (state.amountError) Coral else Ink),
                    cursorBrush = SolidColor(Violet),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (state.amountText.isEmpty()) {
                            Text(stringResource(R.string.add_amount_hint), style = AmountStyles.Input, color = Line)
                        }
                        inner()
                    },
                )
                CurrencyChip(state.currency, onClick = { currencySheet = true })
            }
            if (state.amountError) {
                Text(stringResource(R.string.add_amount_error), color = Coral, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                placeholder = { Text(stringResource(R.string.add_name)) },
                isError = state.titleError,
                supportingText = if (state.titleError) ({ Text(stringResource(R.string.add_name_error)) }) else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, focusedBorderColor = Violet),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SoftCard(Modifier.readableWidth()) {
            Text(stringResource(R.string.add_category), style = SectionLabel)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { category ->
                    CategoryChip(category, selected = category == state.category) { viewModel.onCategoryChange(category) }
                }
            }
        }

        SoftCard(Modifier.readableWidth()) {
            Text(stringResource(R.string.add_tip_title), style = SectionLabel)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0", "10", "15").forEach { pct ->
                    val selected = state.tipPercentText == pct
                    Button(
                        onClick = { viewModel.onTipPercentChange(pct) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Violet else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) White else Ink,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (pct == "0") stringResource(R.string.add_tip_none) else "+$pct%")
                    }
                }
            }
            if (state.finalAmount != null && state.tipPercentText != "0") {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.add_total_with_tip, MoneyFormatter.format(state.finalAmount, state.currency)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Violet,
                )
            }
        }

        SoftCard(Modifier.readableWidth()) {
            Text(stringResource(R.string.add_payer), style = SectionLabel)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.friends.forEach { friend ->
                    PersonChip(friend, selected = friend.id == state.payerId) { viewModel.onPayerChange(friend.id) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.add_participants), style = SectionLabel)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.friends.forEach { friend ->
                    PersonChip(friend, selected = friend.id in state.participantIds) { viewModel.onParticipantToggle(friend.id) }
                }
            }
            if (state.participantsError) {
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.add_participants_error), color = Coral, style = MaterialTheme.typography.bodySmall)
            }
            if (state.friends.size == 1) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.add_only_me), color = InkSoft, style = MaterialTheme.typography.bodySmall)
            }
        }

        SoftCard(Modifier.readableWidth()) {
            Text(stringResource(R.string.add_split_mode), style = SectionLabel)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SplitMode.entries.forEach { mode ->
                    val selected = state.splitMode == mode
                    Button(
                        onClick = { viewModel.onSplitModeChange(mode) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Violet else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) White else Ink,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(mode.label), maxLines = 1)
                    }
                }
            }
            if (state.splitMode != SplitMode.EQUAL) {
                val suffix = when (state.splitMode) {
                    SplitMode.EXACT -> MoneyFormatter.symbol(state.currency)
                    SplitMode.PERCENTAGE -> "%"
                    else -> "×"
                }
                state.friends.filter { it.id in state.participantIds }.forEach { friend ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(personName(friend.name), size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(personName(friend.name), modifier = Modifier.weight(1f), maxLines = 1)
                        OutlinedTextField(
                            value = state.customInputs[friend.id].orEmpty(),
                            onValueChange = { viewModel.onCustomInputChange(friend.id, it) },
                            placeholder = { Text(if (state.splitMode == SplitMode.PARTS) "1" else "0") },
                            suffix = { Text(suffix) },
                            singleLine = true,
                            isError = state.customError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.width(140.dp),
                        )
                    }
                }
            }
            state.splitError?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(stringResource(error.message), color = Coral, style = MaterialTheme.typography.bodySmall)
            }
        }

        AnimatedVisibility(state.preview.isNotEmpty(), modifier = Modifier.readableWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Violet.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
                    .padding(20.dp),
            ) {
                Text(stringResource(R.string.add_preview), style = SectionLabel)
                Spacer(Modifier.height(6.dp))
                state.preview.forEach { share ->
                    val name = personName(namesById[share.friendId]?.name.orEmpty())
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(name, size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(name, modifier = Modifier.weight(1f))
                        Text(MoneyFormatter.format(share.amount, state.currency), style = AmountStyles.Row)
                    }
                }
            }
        }

        if (state.saveFailed) {
            Text(stringResource(R.string.add_save_error), color = Coral, modifier = Modifier.readableWidth(), textAlign = TextAlign.Center)
        }

        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = Strong, contentColor = Lime),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.readableWidth().height(60.dp),
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(color = Lime, strokeWidth = 2.dp, modifier = Modifier.width(22.dp).height(22.dp))
            } else {
                Text(stringResource(R.string.add_save), style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (currencySheet) {
        CurrencySheet(
            selected = state.currency,
            currencies = state.currencies,
            onSelect = {
                viewModel.onCurrencyChange(it)
                currencySheet = false
            },
            onDismiss = { currencySheet = false },
        )
    }
}

@Composable
private fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) category.color.copy(alpha = 0.18f) else CardSurface, label = "cat")
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .border(1.5.dp, if (selected) category.color else Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(category.emoji)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(category.title), fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = Ink)
    }
}

@Composable
private fun PersonChip(friend: Friend, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) Strong else CardSurface, label = "person")
    Row(
        Modifier
            .clip(CircleShape)
            .background(background)
            .border(1.5.dp, if (selected) Strong else Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(personName(friend.name), size = 30.dp, highlighted = selected)
        Spacer(Modifier.width(8.dp))
        Text(personName(friend.name), color = if (selected) White else Ink, fontWeight = FontWeight.SemiBold)
    }
}

private val SplitMode.label: Int
    @StringRes get() = when (this) {
        SplitMode.EQUAL -> R.string.add_split_equal
        SplitMode.EXACT -> R.string.add_split_exact
        SplitMode.PERCENTAGE -> R.string.add_split_pct
        SplitMode.PARTS -> R.string.add_split_parts
    }

private val SplitError.message: Int
    @StringRes get() = when (this) {
        SplitError.NoParticipants -> R.string.split_error_no_participants
        SplitError.DuplicateParticipants -> R.string.split_error_duplicate
        SplitError.NonPositiveTotal -> R.string.split_error_non_positive
        SplitError.TooManyDecimals -> R.string.split_error_decimals
        SplitError.SharesNotEqualTotal -> R.string.split_error_not_equal_total
        SplitError.PercentNot100 -> R.string.split_error_percent_100
        SplitError.NegativeValue -> R.string.split_error_negative
        SplitError.ZeroParts -> R.string.split_error_zero_parts
    }
