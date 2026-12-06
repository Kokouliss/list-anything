package com.kokouliss.listanything.feature.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kokouliss.listanything.core.domain.model.ImageData
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.ui.component.AppIcon
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.component.PersonStamp
import com.kokouliss.listanything.core.ui.theme.tabular
import ds.tokens.DsSpace

/**
 * Who takes the item, under its text: a hand, their stamp and their name. With [onFree], on one's
 * own, a tap gives the item back.
 */
@Composable
internal fun ClaimChip(name: String, seed: Int, photo: ImageData?, onFree: (() -> Unit)?, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.feature_lists_taken_by, name)
    Row(
        modifier
            .clip(CircleShape)
            .border(DsSpace.borderWidth1, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .then(
                if (onFree == null) {
                    Modifier
                } else {
                    Modifier.clickable(onClickLabel = stringResource(R.string.feature_lists_untake), role = Role.Button, onClick = onFree)
                },
            )
            // One thing to a screen reader: "Maria takes this", not a letter, a name and an x.
            .clearAndSetSemantics { contentDescription = description }
            .padding(start = DsSpace.space8, top = DsSpace.space4, end = DsSpace.space12, bottom = DsSpace.space4),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(AppIcons.Hand, null, Modifier.size(DsSpace.sizeIconSm), MaterialTheme.colorScheme.primary)
        PersonStamp(name, seed, description, Modifier.size(DsSpace.sizeIconMd), photo)
        Text(
            name,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onFree != null) AppIcon(AppIcons.Close, null, Modifier.size(DsSpace.sizeIconSm), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * The thumbs under an item of a list that votes, with the votes for it less the votes against it
 * between them. A tap on the thumb one already gave takes the vote back.
 */
@Composable
internal fun VoteButtons(item: ListItem, currentUserId: String, onVote: (up: Boolean?) -> Unit, modifier: Modifier = Modifier) {
    val mine = when (currentUserId) {
        in item.votesUp -> true
        in item.votesDown -> false
        else -> null
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        VoteButton(
            icon = AppIcons.ThumbUp,
            label = stringResource(R.string.feature_lists_vote_up, item.text),
            given = mine == true,
            fill = MaterialTheme.colorScheme.primaryContainer,
            ink = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = { onVote(if (mine == true) null else true) },
        )
        val score = stringResource(R.string.feature_lists_vote_score, item.votesUp.size, item.votesDown.size)
        Text(
            // A real minus sign, as wide as the figures.
            item.score.toString().replace('-', '−'),
            style = MaterialTheme.typography.labelLarge.tabular(),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp).clearAndSetSemantics { contentDescription = score },
        )
        VoteButton(
            icon = AppIcons.ThumbDown,
            label = stringResource(R.string.feature_lists_vote_down, item.text),
            given = mine == false,
            fill = MaterialTheme.colorScheme.errorContainer,
            ink = MaterialTheme.colorScheme.onErrorContainer,
            onClick = { onVote(if (mine == false) null else false) },
        )
    }
}

@Composable
private fun VoteButton(icon: Int, label: String, given: Boolean, fill: Color, ink: Color, onClick: () -> Unit) {
    Box(
        Modifier
            // Wide for the finger, low so the row stays a row.
            .size(width = DsSpace.sizeTargetMin, height = DsSpace.sizeControlSm)
            .clip(CircleShape)
            .background(if (given) fill else Color.Transparent)
            .toggleable(value = given, role = Role.Checkbox, onValueChange = { onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, label, Modifier.size(DsSpace.sizeIconMd), if (given) ink else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
