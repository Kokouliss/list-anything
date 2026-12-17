package com.kokouliss.listanything.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.kokouliss.listanything.core.ui.component.Doodle
import com.kokouliss.listanything.core.ui.component.EmptyState
import com.kokouliss.listanything.core.ui.component.pageWidth
import com.kokouliss.listanything.core.ui.component.ruledPaper
import com.kokouliss.listanything.core.ui.devicePrefs
import com.kokouliss.listanything.core.ui.theme.ListAnythingTheme
import com.kokouliss.listanything.core.ui.theme.Motion
import com.kokouliss.listanything.core.ui.theme.rememberReducedMotion
import ds.tokens.DsSpace
import kotlinx.coroutines.launch

/**
 * What nobody is there to tell a new person: where lists live, how other people get in, and how to
 * add. The texts name the app's own buttons, so change both together.
 */
private val WelcomePages = listOf(
    Triple(Doodle.Bubbles, R.string.feature_auth_welcome_spaces_title, R.string.feature_auth_welcome_spaces_text),
    Triple(Doodle.Together, R.string.feature_auth_welcome_share_title, R.string.feature_auth_welcome_share_text),
    Triple(Doodle.Plus, R.string.feature_auth_welcome_add_title, R.string.feature_auth_welcome_add_text),
)

/**
 * The welcome first, for someone new on this phone; [content], the app, once they have read or
 * skipped it. The app waits behind the pages, so an invite link is followed when they are done.
 */
@Composable
fun AfterWelcome(content: @Composable () -> Unit) {
    val prefs = devicePrefs()
    val edition = integerResource(R.integer.feature_auth_whats_new_edition)
    Crossfade(prefs.welcomed, animationSpec = tween(Motion.LONG), label = "welcome") { welcomed ->
        if (welcomed) {
            content()
        } else {
            Welcome(onDone = {
                // The whole app is news to them: the list of what changed waits for the next update.
                prefs.seenNews = edition
                prefs.welcomed = true
            })
        }
    }
}

/** Three pages to swipe or step through. [onDone] at the end, and at "Skip" on any page. */
@Composable
internal fun Welcome(onDone: () -> Unit) {
    val pager = rememberPagerState { WelcomePages.size }
    val scope = rememberCoroutineScope()
    val still = rememberReducedMotion()
    val page = pager.currentPage
    val last = page == WelcomePages.lastIndex
    val name = stringResource(R.string.feature_auth_welcome)
    // With animations off the next page is there at once. Under a finger the pages move either way.
    val show = { target: Int -> scope.launch { if (still) pager.scrollToPage(target) else pager.animateScrollToPage(target) } }
    BackHandler(page > 0) { show(page - 1) }
    Surface(Modifier.fillMaxSize().semantics { paneTitle = name }) {
        Column(
            Modifier.ruledPaper(MaterialTheme.colorScheme.primary).safeDrawingPadding().pageWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TextButton(onClick = onDone, modifier = Modifier.align(Alignment.End).padding(DsSpace.space8)) {
                Text(stringResource(R.string.feature_auth_welcome_skip))
            }
            HorizontalPager(pager, Modifier.weight(1f)) { index ->
                val (doodle, title, text) = WelcomePages[index]
                // The icon is only for a page without a drawing.
                EmptyState(icon = 0, title = stringResource(title), body = stringResource(text), doodle = doodle)
            }
            PageDots(page, WelcomePages.size)
            Button(onClick = { if (last) onDone() else show(page + 1) }, modifier = Modifier.fillMaxWidth().padding(DsSpace.space24)) {
                Text(stringResource(if (last) R.string.feature_auth_got_it else R.string.feature_auth_welcome_next))
            }
        }
    }
}

/** Which page of how many: the long dot is the one shown. A screen reader gets it in words. */
@Composable
private fun PageDots(page: Int, count: Int) {
    val words = stringResource(R.string.feature_auth_welcome_page, page + 1, count)
    // Room above, so a long text that scrolls under large letters does not end on the dots.
    Row(
        Modifier.padding(top = DsSpace.space16).clearAndSetSemantics { contentDescription = words },
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space8),
    ) {
        repeat(count) { index ->
            val shown = index == page
            val width by animateDpAsState(if (shown) DsSpace.space24 else DsSpace.space8, tween(Motion.SHORT), label = "dot")
            Box(
                Modifier
                    .size(width, DsSpace.space8)
                    .background(if (shown) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun WelcomePreview() {
    ListAnythingTheme { Welcome(onDone = {}) }
}
