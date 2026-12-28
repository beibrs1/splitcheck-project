package com.splitcheck.app.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitcheck.app.R
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.ui.common.appViewModel
import com.splitcheck.app.ui.common.personName
import com.splitcheck.app.ui.components.readableWidth
import com.splitcheck.app.ui.components.title
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.AmountStyles
import com.splitcheck.app.ui.theme.CardSurface
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Negative
import com.splitcheck.app.ui.theme.OnAccent
import com.splitcheck.app.ui.theme.OnHero
import com.splitcheck.app.ui.theme.Positive
import kotlin.math.roundToInt

@Composable
fun AssistantScreen(onBack: () -> Unit, onOpenGuide: () -> Unit) {
    val viewModel = appViewModel { AssistantViewModel(it.friendRepository, it.expenseRepository, it.ratesRepository, it.settingsRepository) }
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Жаңа жауап келгенде тізім соңына жылжиды.
    LaunchedEffect(messages) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size) }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader(stringResource(R.string.assistant_title), onBack) {
            TextButton(onClick = onOpenGuide) { Text(stringResource(R.string.guide_title), color = OnHero, fontWeight = FontWeight.SemiBold) }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AnswerBubble {
                    Text(stringResource(R.string.assistant_hello))
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.assistant_privacy), color = InkSoft, style = MaterialTheme.typography.bodySmall)
                }
            }
            items(messages, key = { it.id }) { message ->
                Column(Modifier.readableWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            message.question,
                            color = OnAccent,
                            modifier = Modifier.widthIn(max = 300.dp).background(Accent, RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                    message.reply?.let { Answer(message, it, viewModel) }
                }
            }
        }
        InputBar(onSend = viewModel::send)
    }
}

@Composable
private fun InputBar(onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val send = {
        onSend(text)
        text = ""
    }
    Column(Modifier.fillMaxWidth().background(CardSurface).navigationBarsPadding().padding(vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(R.string.assistant_ask_debts, R.string.assistant_ask_expense, R.string.assistant_ask_spent, R.string.assistant_ask_top, R.string.assistant_ask_help).forEach {
                val suggestion = stringResource(it)
                SuggestionChip(onClick = { onSend(suggestion) }, label = { Text(suggestion) }, shape = CircleShape)
            }
        }
        Row(Modifier.readableWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.assistant_hint), maxLines = 1) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, focusedBorderColor = Accent),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = send, enabled = text.isNotBlank(), modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.assistant_send),
                    tint = if (text.isNotBlank()) Accent else InkSoft,
                )
            }
        }
    }
}

@Composable
private fun AnswerBubble(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.readableWidth()) {
        Column(
            Modifier.widthIn(max = 330.dp).background(CardSurface, RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)).padding(16.dp),
            content = content,
        )
    }
}

@Composable
private fun Answer(message: AssistantMessage, reply: AssistantReply, viewModel: AssistantViewModel) = AnswerBubble {
    when (reply) {
        AssistantReply.Greeting -> Text(stringResource(R.string.assistant_greeting))
        AssistantReply.Unknown -> Text(stringResource(R.string.assistant_unknown))
        AssistantReply.NoExpenses -> Text(stringResource(R.string.summary_empty_hint))
        AssistantReply.Failed -> Text(stringResource(R.string.error_load), color = Negative)
        is AssistantReply.NoRate -> Text(stringResource(R.string.rates_missing_currencies, reply.currencies.joinToString()))
        is AssistantReply.Help -> {
            Text(stringResource(reply.topic.title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(reply.topic.body))
        }
        is AssistantReply.Converted -> Text(
            "${MoneyFormatter.format(reply.amount, reply.from)} = ${MoneyFormatter.format(reply.result, reply.to)}",
            style = MaterialTheme.typography.titleMedium,
        )
        is AssistantReply.Spent -> {
            Text(reply.category?.let { stringResource(it.title) } ?: stringResource(R.string.home_total_spent), color = InkSoft)
            Text(MoneyFormatter.format(reply.amount, reply.currency), style = MaterialTheme.typography.headlineSmall)
            MissingNote(reply.missing)
        }
        is AssistantReply.Top -> {
            Text(stringResource(R.string.home_stats), color = InkSoft)
            reply.stats.forEach {
                AmountLine("${stringResource(it.category.title)} · ${(it.fraction * 100).roundToInt()}%", MoneyFormatter.format(it.amount, reply.currency))
            }
            MissingNote(reply.missing)
        }
        is AssistantReply.Debts -> {
            if (reply.rows.isEmpty()) Text(stringResource(R.string.summary_settled)) else Text(stringResource(R.string.summary_subtitle), color = InkSoft)
            reply.rows.forEach {
                AmountLine("${personName(reply.names[it.fromId].orEmpty())} → ${personName(reply.names[it.toId].orEmpty())}", MoneyFormatter.format(it.amount, reply.currency))
            }
            MissingNote(reply.missing)
        }
        is AssistantReply.Draft -> DraftAnswer(message, reply.draft, viewModel)
    }
}

@Composable
private fun ColumnScope.DraftAnswer(message: AssistantMessage, draft: ExpenseDraft, viewModel: AssistantViewModel) {
    val category = stringResource(draft.category.title)
    Text(stringResource(R.string.assistant_draft), color = InkSoft)
    Spacer(Modifier.height(4.dp))
    AmountLine(draft.title.ifBlank { category }, MoneyFormatter.format(draft.amount, draft.currency))
    Text("${stringResource(R.string.add_category)}: $category", style = MaterialTheme.typography.bodyMedium)
    Text("${stringResource(R.string.add_payer)}: ${personName(draft.payer.name)}", style = MaterialTheme.typography.bodyMedium)
    val names = draft.participants.map { personName(it.name) }.joinToString()
    Text("${stringResource(R.string.add_participants)}: $names", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(10.dp))
    when (message.draftStatus) {
        DraftStatus.SAVED -> Text(stringResource(R.string.assistant_saved), color = Positive, fontWeight = FontWeight.SemiBold)
        DraftStatus.CANCELLED -> Text(stringResource(R.string.assistant_cancelled), color = InkSoft)
        else -> {
            if (message.draftStatus == DraftStatus.FAILED) Text(stringResource(R.string.add_save_error), color = Negative)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { viewModel.confirmDraft(message.id, category) },
                    enabled = message.draftStatus != DraftStatus.SAVING,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
                    shape = RoundedCornerShape(14.dp),
                ) { Text(stringResource(R.string.assistant_save), fontWeight = FontWeight.Bold) }
                TextButton(onClick = { viewModel.cancelDraft(message.id) }, enabled = message.draftStatus != DraftStatus.SAVING) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

@Composable
private fun AmountLine(label: String, amount: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(amount, style = AmountStyles.Row)
    }
}

@Composable
private fun MissingNote(currencies: Set<String>) {
    if (currencies.isNotEmpty()) {
        Text(stringResource(R.string.rates_missing_currencies, currencies.joinToString()), color = Negative, style = MaterialTheme.typography.bodySmall)
    }
}
