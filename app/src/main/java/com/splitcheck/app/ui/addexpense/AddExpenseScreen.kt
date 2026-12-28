package com.splitcheck.app.ui.addexpense

import com.splitcheck.app.ui.theme.OnHeroError
import com.splitcheck.app.ui.theme.OnHero
import com.splitcheck.app.ui.theme.HeroColor
import com.splitcheck.app.ui.components.heroBackground
import androidx.compose.ui.res.painterResource
import com.splitcheck.app.ui.components.AppDialog
import com.splitcheck.app.ui.friends.FriendsViewModel
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.remember
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.annotation.StringRes
import com.splitcheck.app.domain.model.SplitError
import androidx.compose.foundation.layout.PaddingValues
import com.splitcheck.app.ui.common.personName
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.AmountStyles
import com.splitcheck.app.ui.theme.CardSurface
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Negative
import com.splitcheck.app.ui.theme.OnAccent
import com.splitcheck.app.ui.theme.SectionLabel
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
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
import com.splitcheck.app.ui.components.icon
import com.splitcheck.app.ui.components.readableWidth
import com.splitcheck.app.ui.components.title

@Composable
fun AddExpenseScreen(expenseId: Long? = null, onBack: () -> Unit) {
    val viewModel = appViewModel { AddExpenseViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository, expenseId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) { if (state.saved) onBack() }

    Column(
        Modifier
            .fillMaxSize(),
    ) {
        Row(Modifier.fillMaxWidth().background(HeroColor).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = OnHero) }
            Text(stringResource(if (expenseId == null) R.string.add_title else R.string.add_edit_title), style = MaterialTheme.typography.titleLarge, color = OnHero)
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
    var friendDialog by rememberSaveable { mutableStateOf(false) }
    var moreOpen by rememberSaveable { mutableStateOf(state.splitMode != SplitMode.EQUAL) }
    val amountFocus = remember { FocusRequester() }
    val categoryTitle = stringResource(state.category.title)

    // Новая трата начинается с суммы: клавиатура уже открыта.
    LaunchedEffect(Unit) { if (state.editingExpenseId == null && state.amountText.isEmpty()) amountFocus.requestFocus() }
    LaunchedEffect(state.splitError) { if (state.splitError != null) moreOpen = true }

    // Друг, добавленный прямо отсюда, сразу участвует в этой трате.
    var knownIds by remember { mutableStateOf(state.friends.map { it.id }.toSet()) }
    LaunchedEffect(state.friends) {
        val ids = state.friends.map { it.id }.toSet()
        (ids - knownIds).filter { it !in state.participantIds }.forEach(viewModel::onParticipantToggle)
        knownIds = ids
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // Сумма в шапке остаётся на виду, пока форма прокручивается.
        Column(Modifier.fillMaxWidth().clipToBounds().heroBackground()) {
            Column(Modifier.readableWidth().padding(start = 22.dp, end = 18.dp, top = 4.dp, bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = state.amountText,
                        onValueChange = viewModel::onAmountChange,
                        textStyle = AmountStyles.Input.copy(color = if (state.amountError) OnHeroError else OnHero),
                        cursorBrush = SolidColor(OnHero),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f).focusRequester(amountFocus),
                        decorationBox = { inner ->
                            if (state.amountText.isEmpty()) {
                                Text(stringResource(R.string.add_amount_hint), style = AmountStyles.Input, color = OnHero.copy(alpha = 0.5f))
                            }
                            inner()
                        },
                    )
                    CurrencyChip(state.currency, onClick = { currencySheet = true }, background = OnHero.copy(alpha = 0.18f), content = OnHero)
                }
                if (state.amountError) {
                    Text(stringResource(R.string.add_amount_error), color = OnHeroError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SoftCard(Modifier.readableWidth()) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    placeholder = { Text(stringResource(R.string.add_name), maxLines = 1) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, focusedBorderColor = Accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                Modifier.readableWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Category.entries.forEach { category ->
                    CategoryChip(category, selected = category == state.category) { viewModel.onCategoryChange(category) }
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
                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.add_participants), style = SectionLabel)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.friends.forEach { friend ->
                        ParticipantTile(
                            name = personName(friend.name),
                            amount = state.preview.firstOrNull { it.friendId == friend.id }?.let { MoneyFormatter.format(it.amount, state.currency) },
                            selected = friend.id in state.participantIds,
                            onClick = { viewModel.onParticipantToggle(friend.id) },
                        )
                    }
                    AddFriendTile(onClick = { friendDialog = true })
                }
                if (state.participantsError) {
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.add_participants_error), color = Negative, style = MaterialTheme.typography.bodySmall)
                }
            }

            SoftCard(Modifier.readableWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { moreOpen = !moreOpen }
                        .heightIn(min = 40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.add_more), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(
                        if (moreOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = InkSoft,
                    )
                }
                AnimatedVisibility(moreOpen) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.add_tip_title), style = SectionLabel)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("0", "10", "15").forEach { pct ->
                            val selected = state.tipPercentText == pct
                            Button(
                                onClick = { viewModel.onTipPercentChange(pct) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Accent else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) OnAccent else Ink,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (pct == "0") stringResource(R.string.add_tip_none) else "+$pct%", maxLines = 1)
                            }
                        }
                    }
                    if (state.finalAmount != null && state.tipPercentText != "0") {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.add_total_with_tip, MoneyFormatter.format(state.finalAmount, state.currency)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Accent,
                        )
                    }
                        Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.add_split_mode), style = SectionLabel)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = if (LocalConfiguration.current.screenWidthDp < 380) 2 else 4,
                    ) {
                        SplitMode.entries.forEach { mode ->
                            val selected = state.splitMode == mode
                            Button(
                                onClick = { viewModel.onSplitModeChange(mode) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Accent else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) OnAccent else Ink,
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
                        Text(stringResource(error.message), color = Negative, style = MaterialTheme.typography.bodySmall)
                    }
                    }
                }
            }
        }

        // Кнопка всегда видна над клавиатурой: не нужно листать форму до конца.
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp).navigationBarsPadding()) {
            if (state.saveFailed) {
                Text(stringResource(R.string.add_save_error), color = Negative, modifier = Modifier.readableWidth().padding(bottom = 6.dp), textAlign = TextAlign.Center)
            }
            Button(
                onClick = {
                    if (state.title.isBlank()) viewModel.onTitleChange(categoryTitle)
                    viewModel.save()
                },
                enabled = !state.isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.readableWidth().height(56.dp),
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(color = Accent, strokeWidth = 2.dp, modifier = Modifier.width(22.dp).height(22.dp))
                } else {
                    Text(
                        state.finalAmount?.let { stringResource(R.string.add_save_amount, MoneyFormatter.format(it, state.currency)) }
                            ?: stringResource(R.string.add_save),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (friendDialog) AddFriendDialog(onDismiss = { friendDialog = false })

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

/** Участник и его доля рядом: сразу видно, кто сколько платит. */
@Composable
private fun ParticipantTile(name: String, amount: String?, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Avatar(name, size = 52.dp, modifier = Modifier.alpha(if (selected) 1f else 0.35f))
            if (selected) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(20.dp).background(Accent, CircleShape).border(2.dp, CardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Check, contentDescription = null, tint = OnAccent, modifier = Modifier.size(12.dp)) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Ink else InkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(if (selected) amount ?: "—" else "—", style = AmountStyles.Small, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AddFriendTile(onClick: () -> Unit) {
    Column(
        Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.dp).background(Accent.copy(alpha = 0.10f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Accent)
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.add_friend), style = MaterialTheme.typography.labelLarge, color = Accent, maxLines = 1)
    }
}

@Composable
private fun AddFriendDialog(onDismiss: () -> Unit) {
    val viewModel = appViewModel { FriendsViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val submit = {
        val valid = state.newName.isNotBlank()
        viewModel.addFriend()
        if (valid) onDismiss()
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_friend_title)) },
        text = {
            OutlinedTextField(
                value = state.newName,
                onValueChange = viewModel::onNameChange,
                placeholder = { Text(stringResource(R.string.friends_name)) },
                isError = state.nameError,
                supportingText = if (state.nameError) ({ Text(stringResource(R.string.friends_name_error)) }) else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = { TextButton(onClick = submit) { Text(stringResource(R.string.friends_add), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) Accent else CardSurface, label = "cat")
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(category.icon), contentDescription = null, tint = if (selected) OnAccent else category.color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(category.title), fontWeight = FontWeight.Medium, color = if (selected) OnAccent else Ink)
    }
}

@Composable
private fun PersonChip(friend: Friend, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(if (selected) Accent else CardSurface, label = "person")
    Row(
        Modifier
            .clip(CircleShape)
            .background(background)
            .border(1.5.dp, if (selected) Accent else Line, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = OnAccent, modifier = Modifier.size(20.dp))
            }
        } else {
            Avatar(personName(friend.name), size = 30.dp)
        }
        Spacer(Modifier.width(8.dp))
        Text(personName(friend.name), color = if (selected) OnAccent else Ink, fontWeight = FontWeight.SemiBold)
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
