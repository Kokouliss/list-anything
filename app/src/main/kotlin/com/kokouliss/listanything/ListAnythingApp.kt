package com.kokouliss.listanything

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.repository.AuthRepository
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.component.EmptyState
import com.kokouliss.listanything.core.ui.component.LoadingBox
import com.kokouliss.listanything.core.ui.theme.ListAnythingTheme
import com.kokouliss.listanything.core.ui.theme.Motion
import com.kokouliss.listanything.core.ui.theme.pageChange
import com.kokouliss.listanything.core.ui.theme.rememberReducedMotion
import com.kokouliss.listanything.feature.auth.AfterWelcome
import com.kokouliss.listanything.feature.auth.FirstNamePrompt
import com.kokouliss.listanything.feature.auth.RatingPrompt
import com.kokouliss.listanything.feature.auth.WhatsNewPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.kokouliss.listanything.core.domain.repository.SyncRepository
import com.kokouliss.listanything.feature.auth.ProfileKey
import com.kokouliss.listanything.feature.auth.SignInRoute
import com.kokouliss.listanything.feature.auth.profileEntries
import com.kokouliss.listanything.feature.lists.ListDetailKey
import com.kokouliss.listanything.feature.lists.ShareKey
import com.kokouliss.listanything.feature.lists.listsEntries
import com.kokouliss.listanything.feature.spaces.DrawingKey
import com.kokouliss.listanything.feature.spaces.SearchKey
import com.kokouliss.listanything.feature.spaces.SpaceDetailKey
import com.kokouliss.listanything.feature.spaces.SpacesKey
import com.kokouliss.listanything.feature.spaces.spacesEntries
import com.kokouliss.listanything.widget.canPinListWidget
import com.kokouliss.listanything.widget.pinListWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class AuthState { Loading, SignedOut, SignedIn }

@HiltViewModel
internal class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository,
) : ViewModel() {
    val authState: StateFlow<AuthState> = authRepository.currentUser
        .map { user -> if (user == null) AuthState.SignedOut else AuthState.SignedIn }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthState.Loading)

    init {
        // On every start and after every sign-in, because the address notifications go to can change.
        viewModelScope.launch {
            authRepository.currentUser.filterNotNull().distinctUntilChangedBy { it.id }.collect { authRepository.registerDevice() }
        }
    }

    /** Each time the app comes back, for example from the mail app after tapping the confirmation link. */
    fun onAppStart() {
        viewModelScope.launch { authRepository.refreshEmailVerification() }
        // Also notes the moment, for "Last sent to the cloud" under Sync and backup.
        viewModelScope.launch { syncRepository.sendPending() }
    }
}

/** From this width on, a space and the list opened from it stand side by side. Material calls such a window "expanded". */
private const val TWO_PANE_MIN_WIDTH_DP = 840

private data class TwoPaneScene(
    override val key: Any,
    val space: NavEntry<NavKey>,
    val list: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
) : Scene<NavKey> {
    override val entries = listOf(space, list)
    override val content: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(2f)) { space.Content() }
            VerticalDivider()
            Box(Modifier.weight(3f)) { list.Content() }
        }
    }
}

/** On a wide window, a list opened from its space is shown beside the space. Everything else keeps one pane. */
private class TwoPaneStrategy(private val keys: List<NavKey>, private val wide: Boolean) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        // The entries are the screens of [keys], one for one.
        if (!wide || entries.size < 2 || entries.size != keys.size) return null
        val space = keys[keys.size - 2] as? SpaceDetailKey ?: return null
        val list = keys.last() as? ListDetailKey ?: return null
        if (list.spaceId != space.spaceId) return null
        // The key names the space alone, so another list of it swaps the right pane and leaves the left one be.
        return TwoPaneScene("two-pane" to space, entries[entries.size - 2], entries.last(), entries.dropLast(1))
    }
}

@Composable
internal fun ListAnythingApp(launch: Launch, onLaunchHandled: () -> Unit, opened: Boolean, viewModel: AppViewModel = hiltViewModel()) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(authState) { if (authState == AuthState.SignedOut) forgetListShortcuts(context) }
    LifecycleStartEffect(Unit) {
        viewModel.onAppStart()
        onStopOrDispose {}
    }
    // Just [opened], the app shows one whole loop of the loader, however fast it knows who is signed in. The
    // screen fades in over the loop's last part, where the pieces fade too. Not with animations off.
    val still = rememberReducedMotion()
    var opening by remember { mutableStateOf(opened && !still) }
    if (opening) LaunchedEffect(Unit) {
        delay((Motion.LOADER_LOOP - Motion.LONG).toLong())
        opening = false
    }
    Crossfade(if (opening) AuthState.Loading else authState, animationSpec = tween(Motion.LONG), label = "auth") { state ->
        when (state) {
            AuthState.Loading -> Surface { LoadingBox() }
            AuthState.SignedOut -> SignInRoute()
            // Until then [launch] waits, so an invite link also works for someone who signs in first.
            AuthState.SignedIn -> AfterWelcome {
                SignedInNavigation(launch, onLaunchHandled)
                FirstNamePrompt()
                WhatsNewPrompt()
                RatingPrompt()
            }
        }
    }
}

@Composable
private fun SignedInNavigation(launch: Launch, onLaunchHandled: () -> Unit) {
    val backStack = rememberNavBackStack(SpacesKey)
    val context = LocalContext.current
    val canPin = remember { canPinListWidget(context) }
    val canPinShortcut = remember { canPinShortcut(context) }
    val goBack: () -> Unit = { backStack.removeLastOrNull() }
    // A screen that closes itself because its list or space is gone says so on the screen below it.
    var notice by remember { mutableStateOf<String?>(null) }
    val onGone = { message: String ->
        goBack()
        notice = message
    }

    // Everyone in a space hears about its lists, so the question comes right after sign-in, not
    // first with a due date. Android shows it at most twice; after an answer it shows nothing.
    var askedForNotifications by rememberSaveable { mutableStateOf(false) }
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (!askedForNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askedForNotifications = true
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(launch) {
        val screen = launch.list
            ?: launch.chatSpaceId?.let { SpaceDetailKey(it, chat = true) }
            ?: launch.shared?.let { ShareKey(it.text, it.link) }
            ?: SearchKey.takeIf { launch.search }
        if (screen != null) {
            // A second tap on a notification about the screen on top opens nothing new.
            if (backStack.lastOrNull() != screen) backStack.add(screen)
            onLaunchHandled()
        }
    }

    // Deeper comes in from the right, back from the left, also under a back swipe.
    val slide = !rememberReducedMotion()
    NavDisplay(
        backStack = backStack,
        onBack = goBack,
        transitionSpec = { pageChange(forward = true, slide) },
        sceneStrategies = listOf(TwoPaneStrategy(backStack, LocalWindowInfo.current.containerSize.width / LocalDensity.current.density >= TWO_PANE_MIN_WIDTH_DP)),
        popTransitionSpec = { pageChange(forward = false, slide) },
        predictivePopTransitionSpec = { pageChange(forward = false, slide) },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            spacesEntries(
                onOpenSpace = { spaceId -> backStack.add(SpaceDetailKey(spaceId)) },
                onOpenList = { spaceId, listId ->
                    // Beside its space on a wide window, the next list takes the place of the one that is open.
                    if (backStack.lastOrNull() is ListDetailKey) backStack.removeLastOrNull()
                    backStack.add(ListDetailKey(spaceId, listId))
                },
                onOpenDrawing = { spaceId, drawingId -> backStack.add(DrawingKey(spaceId, drawingId)) },
                onOpenProfile = { backStack.add(ProfileKey) },
                onOpenSearch = { backStack.add(SearchKey) },
                onBack = goBack,
                onGone = onGone,
                notice = notice,
                onNoticeShown = { notice = null },
                inviteCode = launch.inviteCode,
                onInviteHandled = onLaunchHandled,
            )
            listsEntries(
                onBack = goBack,
                onGone = onGone,
                onSharedItemAdded = { spaceId, listId ->
                    // The list takes the place of the "which list?" screen.
                    backStack.removeLastOrNull()
                    backStack.add(ListDetailKey(spaceId, listId))
                },
                onPinToHome = if (canPin) { spaceId, listId -> pinListWidget(context, ListRef(spaceId, listId)) } else null,
                onListShown = { spaceId, listId, name, emoji -> noteListShown(context, ListRef(spaceId, listId), name, emoji) },
                onPinShortcut = if (canPinShortcut) {
                    { spaceId, listId, name, emoji -> pinListShortcut(context, ListRef(spaceId, listId), name, emoji) }
                } else {
                    null
                },
            )
            profileEntries(
                onBack = goBack,
                onOpen = { backStack.add(it) },
                onTestNotification = { DueReminderWorker.showTest(context) },
            )
        },
    )
}

/** Shown by builds made without `app/google-services.json`, instead of crashing on the first Firebase call. */
@Composable
internal fun SetupNeededScreen() {
    Surface {
        EmptyState(
            icon = AppIcons.Refresh,
            title = stringResource(R.string.setup_needed_title),
            body = stringResource(R.string.setup_needed_body),
        )
    }
}

@PreviewLightDark
@Composable
private fun SetupNeededScreenPreview() {
    ListAnythingTheme { SetupNeededScreen() }
}
