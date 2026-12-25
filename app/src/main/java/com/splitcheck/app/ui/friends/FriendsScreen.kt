package com.splitcheck.app.ui.friends

import com.splitcheck.app.ui.common.personName
import com.splitcheck.app.ui.theme.CardSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitcheck.app.R
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.ui.common.appViewModel
import com.splitcheck.app.ui.components.Avatar
import com.splitcheck.app.ui.components.EmptyView
import com.splitcheck.app.ui.components.ErrorView
import com.splitcheck.app.ui.components.LoadingView
import com.splitcheck.app.ui.components.SoftCard
import com.splitcheck.app.ui.components.readableWidth
import com.splitcheck.app.ui.theme.AmountStyles
import com.splitcheck.app.ui.theme.Coral
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Lime
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Mint
import com.splitcheck.app.ui.theme.Night
import com.splitcheck.app.ui.theme.Violet
import com.splitcheck.app.ui.theme.White

@Composable
fun FriendsScreen() {
    val viewModel = appViewModel { FriendsViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val inUse = stringResource(R.string.friends_in_use)
    val saveError = stringResource(R.string.friends_save_error)

    LaunchedEffect(state.message) {
        when (state.message) {
            FriendsMessage.InUse -> snackbar.showSnackbar(inUse)
            FriendsMessage.SaveFailed -> snackbar.showSnackbar(saveError)
            null -> return@LaunchedEffect
        }
        viewModel.messageShown()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets.statusBars, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        when {
            state.isLoading -> LoadingView(Modifier.padding(padding))
            state.loadFailed -> ErrorView(stringResource(R.string.error_load), viewModel::retry, Modifier.padding(padding))
            else -> FriendsContent(state, viewModel, padding)
        }
    }
}

@Composable
private fun FriendsContent(state: FriendsUiState, viewModel: FriendsViewModel, padding: PaddingValues) {
    LazyColumn(
        Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(Modifier.readableWidth().padding(top = 8.dp, start = 4.dp, bottom = 6.dp)) {
                Text(stringResource(R.string.friends_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.friends_subtitle, MoneyFormatter.symbol(state.currency)), color = InkSoft)
            }
        }
        item {
            SoftCard(Modifier.readableWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.newName,
                        onValueChange = viewModel::onNameChange,
                        placeholder = { Text(stringResource(R.string.friends_name)) },
                        isError = state.nameError,
                        supportingText = if (state.nameError) ({ Text(stringResource(R.string.friends_name_error)) }) else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.addFriend() }),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, focusedBorderColor = Violet),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = viewModel::addFriend,
                        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Night),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(56.dp),
                    ) { Text(stringResource(R.string.friends_add), fontWeight = FontWeight.Bold) }
                }
            }
        }
        items(state.friends, key = { it.friend.id }) { row ->
            FriendItem(row, state.currency, Modifier.readableWidth().animateItem(), onDelete = { viewModel.deleteFriend(row.friend.id) })
        }
        if (state.friends.none { !it.friend.isMe }) {
            item {
                EmptyView("👯", stringResource(R.string.friends_empty_title), stringResource(R.string.friends_empty_hint), Modifier.readableWidth())
            }
        }
    }
}

@Composable
private fun FriendItem(row: FriendRow, currency: String, modifier: Modifier = Modifier, onDelete: () -> Unit) {
    val sign = row.balance.signum()
    val (label, color) = when {
        sign > 0 -> stringResource(R.string.friends_owed) to Mint
        sign < 0 -> stringResource(R.string.friends_owes) to Coral
        else -> stringResource(R.string.friends_even) to InkSoft
    }
    Row(
        modifier
            .background(CardSurface, RoundedCornerShape(22.dp))
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(personName(row.friend.name), highlighted = row.friend.isMe)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(personName(row.friend.name), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (row.friend.isMe) Text(stringResource(R.string.friends_me), color = Violet, style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(MoneyFormatter.format(row.balance.abs(), currency), style = AmountStyles.Row, color = if (sign == 0) InkSoft else color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
        if (row.friend.isMe) {
            Spacer(Modifier.width(14.dp))
        } else {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.friends_delete, row.friend.name), tint = InkSoft)
            }
        }
    }
}
