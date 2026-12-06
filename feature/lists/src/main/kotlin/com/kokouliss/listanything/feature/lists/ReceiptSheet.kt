package com.kokouliss.listanything.feature.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.domain.model.ReceiptMatch
import com.kokouliss.listanything.core.ui.R as CoreR
import com.kokouliss.listanything.core.ui.component.AppLoader
import com.kokouliss.listanything.core.ui.component.TornPaper
import com.kokouliss.listanything.core.ui.theme.tabular
import ds.tokens.DsSpace

/**
 * The receipt line by line, in the order it is printed so it reads beside the paper, each with the
 * item it checks off. Nothing changes on the list until the button at the foot is pressed.
 */
@Composable
internal fun ReceiptSheet(
    check: ReceiptCheck,
    /** The items of the list, for the open ones a line can be paired with. */
    items: List<ListItem>,
    currency: String,
    onApply: (picks: Map<Int, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, shape = TornPaper, containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = DsSpace.space16)) {
            Text(
                stringResource(R.string.feature_lists_receipt_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = DsSpace.space24).semantics { heading() },
            )
            Text(
                stringResource(R.string.feature_lists_receipt_private),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = DsSpace.space24, vertical = DsSpace.space4),
            )
            when (check) {
                ReceiptCheck.Reading -> Reading()
                is ReceiptCheck.Review -> Review(check.matches, items, currency, onApply, onDismiss)
            }
        }
    }
}

@Composable
private fun Reading() {
    val reading = stringResource(R.string.feature_lists_receipt_reading)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(DsSpace.space24)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space16),
    ) {
        AppLoader(Modifier.size(48.dp))
        Text(reading, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Review(
    matches: List<ReceiptMatch>,
    items: List<ListItem>,
    currency: String,
    onApply: (Map<Int, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    // Line to the id of the item it checks off. Starts from the guesses; the user fixes them.
    var picks by rememberSaveable(matches) {
        mutableStateOf(matches.withIndex().mapNotNull { (index, match) -> match.item?.let { index to it.id } }.toMap())
    }
    // Lines whose box the user unticked: they keep their item but check nothing.
    var unticked by rememberSaveable(matches) { mutableStateOf(emptySet<Int>()) }
    val open = items.filter { !it.isHeader && !it.isChecked }
    val byId = open.associateBy { it.id }
    val chosen = picks.filter { (index, id) -> index !in unticked && id in byId }
    val forgotten = open.filter { it.id !in chosen.values }

    Text(
        stringResource(R.string.feature_lists_receipt_hint),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(start = DsSpace.space24, end = DsSpace.space24, top = DsSpace.space12, bottom = DsSpace.space4),
    )
    matches.forEachIndexed { index, match ->
        val item = picks[index]?.let(byId::get)
        val price = formatPrice(match.line.unitCents, locale, currency)
        ReceiptRow(
            match = match,
            item = item,
            ticked = index !in unticked,
            price = if (match.line.quantity > 1) "${match.line.quantity} × $price" else price,
            // Items no other line has taken yet.
            choices = open.filter { it.id !in picks.filterKeys { other -> other != index }.values && it.id != item?.id },
            onTick = { tick -> unticked = if (tick) unticked - index else unticked + index },
            onPick = { id ->
                picks = if (id == null) picks - index else picks + (index to id)
                unticked = unticked - index
            },
        )
    }
    if (forgotten.isNotEmpty()) {
        Text(
            stringResource(R.string.feature_lists_receipt_forgot, forgotten.joinToString(", ") { it.text }),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(start = DsSpace.space24, end = DsSpace.space24, top = DsSpace.space16)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    Row(
        Modifier.fillMaxWidth().padding(start = DsSpace.space24, end = DsSpace.space24, top = DsSpace.space16),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space8, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.core_ui_cancel)) }
        Button(onClick = { onApply(chosen) }, enabled = chosen.isNotEmpty()) {
            Text(pluralStringResource(R.plurals.feature_lists_receipt_apply, chosen.size, chosen.size))
        }
    }
}

/** One line of the receipt: the box, the item it checks off (tap to change it), what the paper says and the price. */
@Composable
private fun ReceiptRow(
    match: ReceiptMatch,
    item: ListItem?,
    ticked: Boolean,
    price: String,
    choices: List<ListItem>,
    onTick: (Boolean) -> Unit,
    onPick: (String?) -> Unit,
) {
    var choosing by remember { mutableStateOf(false) }
    val pick = stringResource(R.string.feature_lists_receipt_pick)
    Row(Modifier.fillMaxWidth().padding(start = DsSpace.space12, end = DsSpace.space24), verticalAlignment = Alignment.CenterVertically) {
        // A line with no item has nothing to check off, so it has no box; the space keeps the rows in line.
        Box(Modifier.size(DsSpace.sizeTargetTouch), contentAlignment = Alignment.Center) {
            if (item != null) {
                Checkbox(checked = ticked, onCheckedChange = onTick, modifier = Modifier.semantics { contentDescription = item.text })
            }
        }
        Box(Modifier.weight(1f)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = pick, role = Role.DropdownList) { choosing = true }
                    .padding(vertical = DsSpace.space8),
            ) {
                Text(
                    item?.text ?: pick,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    match.line.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                choices.forEach { choice ->
                    DropdownMenuItem(
                        text = { Text(choice.text, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        onClick = {
                            choosing = false
                            onPick(choice.id)
                        },
                    )
                }
                if (item != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.feature_lists_receipt_none)) },
                        onClick = {
                            choosing = false
                            onPick(null)
                        },
                    )
                }
            }
        }
        Text(price, style = MaterialTheme.typography.bodyMedium.tabular(), modifier = Modifier.padding(start = DsSpace.space12))
    }
}
