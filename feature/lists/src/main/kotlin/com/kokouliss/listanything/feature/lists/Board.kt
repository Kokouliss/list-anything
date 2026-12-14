package com.kokouliss.listanything.feature.lists

import android.content.ClipData
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.ui.component.AppIcon
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.theme.tabular
import ds.tokens.DsSpace

/** One column of the board: a section heading, or null for the items above the first one, with its items. */
internal data class BoardColumn(val header: ListItem?, val items: List<ListItem>)

/** The rows of a list, in the order the list shows them, as the columns of a board. */
internal fun List<ListItem>.boardColumns(): List<BoardColumn> {
    val columns = mutableListOf(BoardColumn(null, emptyList()))
    forEach { row ->
        if (row.isHeader) columns += BoardColumn(row, emptyList()) else columns[columns.lastIndex] = columns.last().let { it.copy(items = it.items + row) }
    }
    // Without loose items the first column would stand empty, unless it is the only one.
    return if (columns.size > 1 && columns.first().items.isEmpty()) columns.drop(1) else columns
}

/** Wide enough for a line of an item, narrow enough that the next column shows at the edge of a phone. */
private val ColumnWidth = DsSpace.space96 * 3

/** What a held row carries to the column it is let go over. It never leaves the app. */
private class HeldRow(val itemId: String)

/**
 * The list as a board: a column per section, side by side, each with its items to tick or open. A
 * row that is held can be carried to another column, where it joins the end; [onMove] gets its id
 * and the heading of that column, null for the column without one. The board scrolls while the row
 * waits at an edge. A screen reader moves a row with the actions of the row instead.
 * shortcut: a row lands at the end of the column, not where it was let go; place it from the list view. Add a place among the rows when that is missed.
 */
@Composable
internal fun BoardView(
    items: List<ListItem>,
    bottomSpace: Dp,
    onCheck: (ListItem, Boolean) -> Unit,
    onEdit: (itemId: String) -> Unit,
    onAddTo: (headerId: String) -> Unit,
    onMove: (itemId: String, headerId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = remember(items) { items.boardColumns() }
    val rowState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val edge = with(LocalDensity.current) { DsSpace.space48.toPx() }
    val step = with(LocalDensity.current) { DsSpace.space12.toPx() }
    // Where the board stands in the window, to tell the column under a held row.
    var bounds by remember { mutableStateOf(Rect.Zero) }
    // Where across the window the held row is, NaN while none is held, and the way the board scrolls while it waits at an edge.
    var heldAt by remember { mutableFloatStateOf(Float.NaN) }
    var scroll by remember { mutableIntStateOf(0) }
    val move by rememberUpdatedState(onMove)
    val edit by rememberUpdatedState(onEdit)
    val target = remember(rowState, rtl, edge) {
        object : DragAndDropTarget {
            /** The key of the column nearest to [x] in the window, so a row let go in a gap or past the last column still lands. */
            fun columnAt(x: Float): String? {
                val info = rowState.layoutInfo
                val fromStart = (if (rtl) bounds.right - x else x - bounds.left) - info.beforeContentPadding
                return info.visibleItemsInfo.minByOrNull { maxOf(it.offset - fromStart, fromStart - (it.offset + it.size), 0f) }?.key as? String
            }

            fun rest() {
                heldAt = Float.NaN
                scroll = 0
            }

            override fun onMoved(event: DragAndDropEvent) {
                val x = event.toAndroidDragEvent().x
                heldAt = x
                val towardsRight = when {
                    x < bounds.left + edge -> -1
                    x > bounds.right - edge -> 1
                    else -> 0
                }
                scroll = if (rtl) -towardsRight else towardsRight
            }

            override fun onEntered(event: DragAndDropEvent) = onMoved(event)

            override fun onExited(event: DragAndDropEvent) = rest()

            override fun onEnded(event: DragAndDropEvent) = rest()

            override fun onDrop(event: DragAndDropEvent): Boolean {
                val held = event.toAndroidDragEvent().localState as? HeldRow ?: return false
                val column = columnAt(event.toAndroidDragEvent().x) ?: return false
                // The column without a heading has the empty key.
                move(held.itemId, column.ifEmpty { null })
                return true
            }
        }
    }
    // The key of the column a held row would join. It follows the board as it scrolls under a finger that waits.
    val over by remember(target) { derivedStateOf { heldAt.takeUnless { it.isNaN() }?.let(target::columnAt) } }
    LaunchedEffect(scroll) {
        // A step a frame, for as long as the row waits at the edge and there is board left that way.
        while (scroll != 0) {
            withFrameNanos { }
            if (rowState.scrollBy(scroll * step) == 0f) break
        }
    }
    val moveOutLabel = stringResource(R.string.feature_lists_board_move_out)
    LazyRow(
        state = rowState,
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .dragAndDropTarget(shouldStartDragAndDrop = { it.toAndroidDragEvent().localState is HeldRow }, target = target),
        contentPadding = PaddingValues(start = DsSpace.space16, top = DsSpace.space12, end = DsSpace.space16, bottom = bottomSpace),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space12),
    ) {
        items(columns, key = { it.header?.id ?: "" }) { column ->
            val held = over == (column.header?.id ?: "")
            // What a screen reader offers on each row of this column: every other column by name.
            val moves = columns.filter { it !== column }.map { other ->
                val label = other.header?.let { stringResource(R.string.feature_lists_board_move_to, it.text) } ?: moveOutLabel
                label to other.header?.id
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                // The column a held row would join shows it.
                border = BorderStroke(
                    if (held) DsSpace.borderWidth2 else DsSpace.borderWidth1,
                    if (held) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.width(ColumnWidth).fillMaxHeight(),
            ) {
                LazyColumn(contentPadding = PaddingValues(bottom = DsSpace.space8)) {
                    item(key = "title") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .then(column.header?.let { header -> Modifier.clickable { onEdit(header.id) } } ?: Modifier)
                                .padding(start = DsSpace.space16, end = DsSpace.space4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                column.header?.text ?: stringResource(R.string.feature_lists_board_no_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(vertical = DsSpace.space12).semantics { heading() },
                            )
                            Text(
                                "${column.items.count { !it.isChecked }}",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = DsSpace.space8),
                            )
                            column.header?.let { header ->
                                IconButton(onClick = { onAddTo(header.id) }) {
                                    AppIcon(
                                        AppIcons.Add,
                                        stringResource(R.string.feature_lists_add_to_section, header.text),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    items(column.items, key = { it.id }) { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = stringResource(R.string.feature_lists_edit_item)) { onEdit(item.id) }
                                .then(
                                    if (moves.isEmpty()) {
                                        Modifier
                                    } else {
                                        Modifier
                                            .dragAndDropSource { _ ->
                                                // The row is in hand: a small knock says so, as on the list.
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                DragAndDropTransferData(ClipData.newPlainText(item.text, item.text), localState = HeldRow(item.id))
                                            }
                                            // The drag source above takes the finger going up, so the clickable
                                            // never hears a tap, and placed after it the source never hears the
                                            // hold. This hears the tap first and takes nothing; the clickable
                                            // stays for the keyboard and the screen reader.
                                            .pointerInput(item.id) {
                                                awaitEachGesture {
                                                    // Not a touch the tick box took.
                                                    awaitFirstDown()
                                                    val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                                                    if (up != null) edit(item.id)
                                                }
                                            }
                                    },
                                )
                                .semantics {
                                    customActions = moves.map { (label, headerId) ->
                                        CustomAccessibilityAction(label) {
                                            onMove(item.id, headerId)
                                            true
                                        }
                                    }
                                }
                                .padding(end = DsSpace.space12),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { onCheck(item, it) },
                                modifier = Modifier.semantics { contentDescription = item.text },
                            )
                            Text(
                                if (item.quantity > 1) "${item.quantity} × ${item.text}" else item.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
