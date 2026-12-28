package com.splitcheck.app.ui.assistant

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.splitcheck.app.R
import com.splitcheck.app.ui.components.IconBadge
import com.splitcheck.app.ui.components.readableWidth
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.CardSurface
import com.splitcheck.app.ui.theme.HeroColor
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.OnHero

@get:StringRes
val HelpTopic.title: Int
    get() = when (this) {
        HelpTopic.START -> R.string.guide_start_title
        HelpTopic.FRIENDS -> R.string.guide_friends_title
        HelpTopic.EXPENSE -> R.string.guide_expense_title
        HelpTopic.SPLIT -> R.string.guide_split_title
        HelpTopic.TIPS -> R.string.guide_tips_title
        HelpTopic.CURRENCY -> R.string.guide_currency_title
        HelpTopic.OFFLINE -> R.string.guide_offline_title
        HelpTopic.SETTLE -> R.string.guide_settle_title
        HelpTopic.SHARE -> R.string.guide_share_title
        HelpTopic.DELETE -> R.string.guide_delete_title
        HelpTopic.SETTINGS -> R.string.guide_settings_title
    }

@get:StringRes
val HelpTopic.body: Int
    get() = when (this) {
        HelpTopic.START -> R.string.guide_start_body
        HelpTopic.FRIENDS -> R.string.guide_friends_body
        HelpTopic.EXPENSE -> R.string.guide_expense_body
        HelpTopic.SPLIT -> R.string.guide_split_body
        HelpTopic.TIPS -> R.string.guide_tips_body
        HelpTopic.CURRENCY -> R.string.guide_currency_body
        HelpTopic.OFFLINE -> R.string.guide_offline_body
        HelpTopic.SETTLE -> R.string.guide_settle_body
        HelpTopic.SHARE -> R.string.guide_share_body
        HelpTopic.DELETE -> R.string.guide_delete_body
        HelpTopic.SETTINGS -> R.string.guide_settings_body
    }

@get:DrawableRes
private val HelpTopic.icon: Int
    get() = when (this) {
        HelpTopic.START -> R.drawable.ic_home
        HelpTopic.FRIENDS -> R.drawable.ic_people
        HelpTopic.EXPENSE, HelpTopic.SPLIT, HelpTopic.TIPS -> R.drawable.ic_receipt
        HelpTopic.CURRENCY, HelpTopic.SETTLE, HelpTopic.SHARE -> R.drawable.ic_transfer
        HelpTopic.OFFLINE -> R.drawable.ic_alert
        HelpTopic.DELETE, HelpTopic.SETTINGS -> R.drawable.ic_other
    }

@Composable
fun GuideScreen(onBack: () -> Unit) {
    var opened by rememberSaveable { mutableStateOf<HelpTopic?>(HelpTopic.START) }
    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.guide_title), onBack)
        LazyColumn(
            Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(HelpTopic.entries, key = { it.name }) { topic ->
                TopicCard(topic, expanded = topic == opened, onClick = { opened = topic.takeIf { it != opened } })
            }
        }
    }
}

@Composable
private fun TopicCard(topic: HelpTopic, expanded: Boolean, onClick: () -> Unit) {
    Column(Modifier.readableWidth().clip(RoundedCornerShape(22.dp)).background(CardSurface).clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(topic.icon, Accent, size = 40.dp)
            Spacer(Modifier.width(14.dp))
            Text(stringResource(topic.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = InkSoft)
        }
        AnimatedVisibility(expanded) {
            Text(stringResource(topic.body), modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 4.dp, end = 4.dp))
        }
    }
}

@Composable
internal fun BackHeader(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().background(HeroColor).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = OnHero) }
        Text(title, style = MaterialTheme.typography.titleLarge, color = OnHero, modifier = Modifier.weight(1f))
        actions()
    }
}
