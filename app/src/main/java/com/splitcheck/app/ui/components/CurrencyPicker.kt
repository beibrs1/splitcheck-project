package com.splitcheck.app.ui.components

import com.splitcheck.app.ui.theme.CardSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.splitcheck.app.R
import com.splitcheck.app.domain.Currencies
import com.splitcheck.app.domain.MoneyFormatter
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Line
import com.splitcheck.app.ui.theme.Violet

@Composable
fun CurrencyChip(
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Violet.copy(alpha = 0.10f),
    content: Color = Ink,
) {
    Row(
        modifier
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(Currencies.flag(currency), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(6.dp))
        Text(currency, color = content, fontWeight = FontWeight.Bold)
        Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.currency_pick), tint = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencySheet(
    selected: String,
    currencies: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    val names = remember(currencies) { currencies.associateWith { Currencies.displayName(it) } }
    val filtered = currencies.filter {
        query.isBlank() || it.contains(query, ignoreCase = true) || names[it].orEmpty().contains(query, ignoreCase = true)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = CardSurface) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.currency_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.currency_search)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, focusedBorderColor = Violet),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
            LazyColumn(Modifier.heightIn(max = 520.dp)) {
                items(filtered, key = { it }) { code ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (code == selected) Violet.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { onSelect(code) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(Currencies.flag(code), style = MaterialTheme.typography.headlineSmall)
                        Column(Modifier.weight(1f)) {
                            Text("$code · ${MoneyFormatter.symbol(code)}", fontWeight = FontWeight.Bold, color = Ink)
                            Text(names[code].orEmpty(), style = MaterialTheme.typography.bodySmall, color = InkSoft)
                        }
                        if (code == selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Violet)
                    }
                }
            }
            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }
}
