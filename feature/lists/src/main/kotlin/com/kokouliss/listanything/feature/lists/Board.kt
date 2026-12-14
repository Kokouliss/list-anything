package com.kokouliss.listanything.feature.lists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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

/**
 * The list as a board: a column per section, side by side, each with its items to tick or open.
 * shortcut: rows are moved between columns from the list view, by dragging there; add dragging here when it is missed.
 */
@Composable
internal fun BoardView(
    items: List<ListItem>,
    bottomSpace: Dp,
    onCheck: (ListItem, Boolean) -> Unit,
    onEdit: (itemId: String) -> Unit,
    onAddTo: (headerId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = remember(items) { items.boardColumns() }
    LazyRow(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = DsSpace.space16, top = DsSpace.space12, end = DsSpace.space16, bottom = bottomSpace),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space12),
    ) {
        items(columns, key = { it.header?.id ?: "" }) { column ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(DsSpace.borderWidth1, MaterialTheme.colorScheme.outlineVariant),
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
