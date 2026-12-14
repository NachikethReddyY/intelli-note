package com.intellinote.app.ui.expenses
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intellinote.app.ui.components.IosSegmentedControl
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.Typo
import com.intellinote.engine.expenses.ExpenseBook
import com.intellinote.engine.expenses.ExpenseLedger
import com.intellinote.engine.expenses.ExpenseParser
import com.intellinote.engine.expenses.PersonBalance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** A read-only projection of the editable note. The user's text remains the source of truth. */
@Composable
fun ExpenseSummary(padId: Long, text: String, modifier: Modifier = Modifier) {
    val parsed by produceState<ExpenseBook?>(null, padId, text) {
        value = if ('+' in text && ('/' in text || '÷' in text)) {
            withContext(Dispatchers.Default) { ExpenseParser.parse(text) }
        } else null
    }
    val book = parsed ?: return
    if (book.ledgers.isEmpty() && book.issues.isEmpty()) return
    val c = IntelliNoteTheme.colors
    val focus = LocalFocusManager.current
    var open by rememberSaveable(padId) { mutableStateOf(false) }
    val single = book.ledgers.singleOrNull()
    val count = book.ledgers.sumOf { it.payments.size }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(c.cell)
            .clickable(role = Role.Button, onClickLabel = "View expense details") {
                focus.clearFocus()
                open = true
            }
            .padding(start = 16.dp, end = 12.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Shared expenses", style = IosType.headline, color = c.label)
            val detail = when {
                book.issues.isNotEmpty() -> "Check amounts and people"
                single == null -> "$count payments · ${book.ledgers.size} currencies"
                else -> "${if (count == 1) "1 payment" else "$count payments"} · ${single.people.size} people"
            }
            Text(detail, style = IosType.footnote, color = c.secondaryLabel)
        }
        if (book.issues.isEmpty() && single != null) {
            Text(single.money(single.total), style = Typo.code.copy(fontWeight = FontWeight.SemiBold),
                color = c.tint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 136.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
    }
    if (open) ExpenseSheet(padId, book) { open = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseSheet(padId: Long, book: ExpenseBook, close: () -> Unit) {
    val c = IntelliNoteTheme.colors
    var currency by rememberSaveable { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.cell,
        contentColor = c.label,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Shared expenses", style = IosType.title2, modifier = Modifier.weight(1f))
                TextButton(onClick = close, contentPadding = PaddingValues(0.dp)) { Text("Done", style = IosType.headline, color = c.tint) }
            }
            if (book.issues.isNotEmpty()) {
                LazyColumn(contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("Check these entries to see balances.", style = IosType.body) }
                    items(book.issues) { Text(it, style = IosType.callout, color = c.secondaryLabel) }
                    item { Text("People: William, Shaun\nWilliam + $20 / 2", style = Typo.code) }
                }
                return@Column
            }
            if (book.ledgers.size > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    book.ledgers.forEachIndexed { index, ledger ->
                        Text(
                            ledger.currency.code, style = Typo.code,
                            modifier = Modifier.clip(RoundedCornerShape(50))
                                .background(if (index == currency) c.fill else c.cell)
                                .selectable(index == currency, role = Role.Tab) { currency = index }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    }
                }
            }
            val ledger = book.ledgers.getOrElse(currency) { book.ledgers.first() }
            Text(ledger.money(ledger.total), style = Typo.code.copy(fontSize = 24.sp, lineHeight = 32.sp), color = c.tint, modifier = Modifier.padding(vertical = 12.dp))
            IosSegmentedControl(
                listOf("People (${ledger.people.size})", "Payments (${ledger.payments.size})"),
                selectedIndex = tab, onSelect = { tab = it },
            )
            if (tab == 0) People(padId, ledger, book.hasGuests) else Payments(ledger)
        }
    }
}

@Composable
private fun People(padId: Long, ledger: ExpenseLedger, hasGuests: Boolean) {
    val c = IntelliNoteTheme.colors
    val photos = rememberPersonPhotos(padId)
    LazyColumn(contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Text("Tap initials to add a photo on this device.", style = IosType.footnote, color = c.secondaryLabel)
        }
        items(ledger.people, key = { it.name }) { person ->
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PersonPhoto(photos, person.name)
                PersonDetails(person, ledger, Modifier.weight(1f))
            }
            HorizontalDivider(color = c.separator, thickness = .5.dp)
        }
        if (hasGuests) {
            item {
                Text("To name guests, list everyone above the payments, for example", style = IosType.footnote,
                    color = c.secondaryLabel, modifier = Modifier.padding(top = 16.dp))
                Text("People: William, Shaun, Asha, Kai, Lea, Dev", style = Typo.codeSmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item {
            Text("Payments are pooled per group. Any leftover cents go to the first people in list order.",
                style = IosType.footnote, color = c.secondaryLabel, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun PersonDetails(person: PersonBalance, ledger: ExpenseLedger, modifier: Modifier) {
    val c = IntelliNoteTheme.colors
    val balanceColor = when (person.balance.signum()) {
        1 -> c.tint
        -1 -> if (c.dark) androidx.compose.ui.graphics.Color(0xFFFF9A91) else androidx.compose.ui.graphics.Color(0xFFA9332B)
        else -> c.secondaryLabel
    }
    val net = when (person.balance.signum()) {
        1 -> "Gets back ${ledger.money(person.balance)}"
        -1 -> "Owes ${ledger.money(person.balance.abs())}"
        else -> "Settled"
    }
    Column(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 260.dp || LocalDensity.current.fontScale > 1.2f) {
                Column {
                    Text(person.name, style = IosType.headline)
                    Text(net, color = balanceColor, style = IosType.footnote.copy(fontWeight = FontWeight.Medium))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(person.name, style = IosType.headline, modifier = Modifier.weight(1f))
                    Text(net, color = balanceColor, style = IosType.footnote.copy(fontWeight = FontWeight.Medium))
                }
            }
        }
        Text("Paid ${ledger.money(person.paid)} · Share ${ledger.money(person.share)}",
            style = IosType.footnote, color = c.secondaryLabel)
    }
}

@Composable
private fun Payments(ledger: ExpenseLedger) {
    val c = IntelliNoteTheme.colors
    LazyColumn(contentPadding = PaddingValues(vertical = 16.dp)) {
        itemsIndexed(ledger.payments) { i, payment ->
            if (payment.day != null && ledger.payments.getOrNull(i - 1)?.day != payment.day) {
                Text(payment.day.orEmpty(), style = IosType.headline, modifier = Modifier.padding(top = 8.dp))
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(payment.description.ifBlank { payment.payer }, style = IosType.body)
                    Text("${payment.payer} paid · Split ${payment.split} ways", style = IosType.footnote, color = c.secondaryLabel)
                }
                Text(ledger.money(payment.amount), style = Typo.code, color = c.tint)
            }
            HorizontalDivider(color = c.separator, thickness = .5.dp)
        }
    }
}

private fun ExpenseLedger.money(amount: BigDecimal): String {
    val number = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = amount.scale()
        maximumFractionDigits = amount.scale()
    }.format(amount)
    return if (currency.symbolBefore) "${currency.symbol}$number" else "$number ${currency.code}"
}
