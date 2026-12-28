package com.splitcheck.app.ui.components

import com.splitcheck.app.ui.theme.CardSurface
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.splitcheck.app.R
import com.splitcheck.app.data.remote.RatesApi
import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.ui.common.RatesStatus
import com.splitcheck.app.ui.common.formatDateTime
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Negative

@Composable
fun RatesFooter(
    status: RatesStatus,
    modifier: Modifier = Modifier,
) {
    val main = InkSoft
    val link = Accent
    val updated = status.updatedAt?.let { stringResource(R.string.rates_updated, formatDateTime(it)) }
        ?: stringResource(R.string.rates_never_loaded)
    val sourceLabel = stringResource(R.string.rates_source)
    val source = buildAnnotatedString {
        append(stringResource(R.string.rates_source_prefix).trimEnd() + " ")
        withLink(
            LinkAnnotation.Url(
                RatesApi.SOURCE_URL,
                TextLinkStyles(SpanStyle(color = link, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)),
            ),
        ) { append(sourceLabel) }
    }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(updated, style = MaterialTheme.typography.labelMedium, color = main)
            if (status.isRefreshing) {
                Spacer(Modifier.width(8.dp))
                CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 2.dp, color = link)
            }
        }
        Text(source, style = MaterialTheme.typography.labelMedium, color = main)
    }
}

@Composable
fun RatesErrorBanner(
    status: RatesStatus,
    missingCurrencies: Set<String>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = status.error
    if (error == null && missingCurrencies.isEmpty()) return
    val lines = buildList {
        if (error != null) add(ratesErrorMessage(error))
        if (missingCurrencies.isNotEmpty()) {
            add(stringResource(R.string.rates_missing_currencies, missingCurrencies.sorted().joinToString()))
        }
        if (status.updatedAt != null && error != null) {
            add(stringResource(R.string.rates_using_cached, formatDateTime(status.updatedAt)))
        }
    }
    Surface(modifier.fillMaxWidth(), color = Negative.copy(alpha = 0.10f).compositeOver(CardSurface), shape = RoundedCornerShape(22.dp)) {
        Row(
            Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_alert), contentDescription = null, tint = Negative)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                lines.forEachIndexed { index, line ->
                    Text(
                        line,
                        style = if (index == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                        color = if (index == 0) Ink else InkSoft,
                    )
                }
            }
            TextButton(onClick = onRetry, enabled = !status.isRefreshing) {
                Text(stringResource(R.string.retry), color = Accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ratesErrorMessage(error: RatesError): String = when (error) {
    RatesError.Timeout -> stringResource(R.string.rates_error_timeout)
    RatesError.NoNetwork -> stringResource(R.string.rates_error_network)
    is RatesError.Server -> stringResource(R.string.rates_error_server, error.code?.toString() ?: "—")
    RatesError.EmptyResponse -> stringResource(R.string.rates_error_empty)
    is RatesError.MissingCurrency -> stringResource(R.string.rates_error_missing, error.currency)
}
