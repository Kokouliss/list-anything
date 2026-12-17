package com.kokouliss.listanything.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.kokouliss.listanything.core.ui.component.BackButton
import com.kokouliss.listanything.core.ui.component.pageWidth
import com.kokouliss.listanything.core.ui.theme.ListAnythingTheme
import ds.tokens.DsSpace

/** Each question with its answer, in the order a new person meets them. The answers name the app's own buttons, so change both together. */
private val Questions = listOf(
    R.string.feature_auth_help_q_space to R.string.feature_auth_help_a_space,
    R.string.feature_auth_help_q_invite to R.string.feature_auth_help_a_invite,
    R.string.feature_auth_help_q_offline to R.string.feature_auth_help_a_offline,
    R.string.feature_auth_help_q_remind to R.string.feature_auth_help_a_remind,
    R.string.feature_auth_help_q_quiet to R.string.feature_auth_help_a_quiet,
    R.string.feature_auth_help_q_deleted to R.string.feature_auth_help_a_deleted,
    R.string.feature_auth_help_q_receipt to R.string.feature_auth_help_a_receipt,
    R.string.feature_auth_help_q_home to R.string.feature_auth_help_a_home,
    R.string.feature_auth_help_q_account to R.string.feature_auth_help_a_account,
    R.string.feature_auth_help_q_more to R.string.feature_auth_help_a_more,
)

/** All of it on one page, open: ten short answers read faster than ten rows to tap. */
@Composable
internal fun HelpScreen(onBack: () -> Unit, onWelcome: () -> Unit) {
    val title = stringResource(R.string.feature_auth_help)
    Scaffold(
        modifier = Modifier.semantics { paneTitle = title },
        topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .pageWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = DsSpace.space16, end = DsSpace.space16, bottom = DsSpace.space24),
        ) {
            Questions.forEach { (question, answer) ->
                Text(
                    stringResource(question),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = DsSpace.space24).semantics { heading() },
                )
                Text(
                    stringResource(answer),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = DsSpace.space4),
                )
            }
            OutlinedButton(onClick = onWelcome, modifier = Modifier.padding(top = DsSpace.space24)) {
                Text(stringResource(R.string.feature_auth_welcome_again))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun HelpScreenPreview() {
    ListAnythingTheme { HelpScreen(onBack = {}, onWelcome = {}) }
}
