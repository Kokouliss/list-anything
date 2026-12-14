package com.kokouliss.listanything.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ds.tokens.DsSpace

/** A setting as one row: its name, what it is set to, and an icon that says what a tap does. */
@Composable
fun SettingRow(
    title: String,
    value: String,
    @DrawableRes trailingIcon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Button,
    @DrawableRes icon: Int? = null,
    hint: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = DsSpace.space16, vertical = DsSpace.space12),
) {
    Row(
        modifier.fillMaxWidth().clickable(role = role, onClick = onClick).padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        // Decoration: the title next to it says the same.
        icon?.let { AppIcon(it, null, Modifier.padding(end = DsSpace.space16), tint = quiet) }
        Column(Modifier.weight(1f).padding(end = DsSpace.space16)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            // A row that only does something has no value, and an empty line would part the title from its hint.
            if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = quiet) }
        }
        AppIcon(trailingIcon, null, tint = quiet)
    }
}

/** A setting that is on or off, as one row. The whole row is the control. */
@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    hint: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = DsSpace.space16, vertical = DsSpace.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val quiet = MaterialTheme.colorScheme.onSurfaceVariant
        icon?.let { AppIcon(it, null, Modifier.padding(end = DsSpace.space16), tint = quiet) }
        Column(Modifier.weight(1f).padding(end = DsSpace.space16)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = quiet) }
        }
        // A second click target inside the row would be read out twice.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** A setting with one choice out of a few: a row that shows the choice, and a menu with the others. */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    hint: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = DsSpace.space16, vertical = DsSpace.space12),
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        SettingRow(
            title = title,
            value = options.firstOrNull { it.first == selected }?.second.orEmpty(),
            trailingIcon = AppIcons.ArrowDropDown,
            onClick = { expanded = true },
            role = Role.DropdownList,
            icon = icon,
            hint = hint,
            contentPadding = contentPadding,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                DropdownMenuItem(
                    text = { Text(label) },
                    trailingIcon = if (isSelected) ({ AppIcon(AppIcons.Check, null) }) else null,
                    modifier = Modifier.semantics { this.selected = isSelected },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}
