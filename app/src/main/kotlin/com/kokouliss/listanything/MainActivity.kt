package com.kokouliss.listanything

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.res.stringResource
import com.kokouliss.listanything.core.domain.model.ListLink
import com.kokouliss.listanything.core.ui.DevicePrefs
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.component.EmptyState
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kokouliss.listanything.core.data.isBackendConfigured
import com.kokouliss.listanything.core.domain.model.InviteCode
import com.kokouliss.listanything.core.domain.model.SharedContent
import com.kokouliss.listanything.core.domain.model.parseSharedText
import com.kokouliss.listanything.core.ui.theme.ListAnythingTheme
import com.kokouliss.listanything.feature.lists.ListDetailKey
import com.kokouliss.listanything.widget.ListWidgetWorker
import dagger.hilt.android.AndroidEntryPoint

/** What the app was opened with, besides its icon. Each part is handled once and then cleared. */
internal data class Launch(
    /** Text or a link that another app shared. */
    val shared: SharedContent? = null,
    /** The code of a tapped or scanned invite link. */
    val inviteCode: String? = null,
    /** The list a tapped notification is about. */
    val list: ListDetailKey? = null,
    /** The space whose chat a tapped notification is about. */
    val chatSpaceId: String? = null,
    /** The "Search" entry under the app icon was tapped. */
    val search: Boolean = false,
)

// Both for the whole app and not for one screen of it, so turning the phone does not unlock it.
private var locked by mutableStateOf(false)

// When the app last left the screen unlocked, on the clock that runs on while the phone sleeps.
// Far in the past at first, so a fresh start locks.
private var leftAt = Long.MIN_VALUE / 2

/** A short trip out of the app, to the photo picker or another app's share sheet, does not lock it. */
private const val LOCK_AFTER_MILLIS = 60_000L

// Everything in an intent comes from outside the app. It is only ever shown, parsed into a code or
// a web link, or used to open a list, which the security rules guard.
private fun Intent.toLaunch() = Launch(
    shared = if (action == Intent.ACTION_SEND) {
        parseSharedText(getStringExtra(Intent.EXTRA_TEXT), getStringExtra(Intent.EXTRA_SUBJECT))
    } else {
        null
    },
    inviteCode = if (action == Intent.ACTION_VIEW) dataString?.let(InviteCode::fromLink) else null,
    // firebase/functions puts the first two on its notifications; the plus on the home-screen widget adds the third.
    // A link to a list comes first; its third part is an item of the list, or the word for the add bar.
    list = (if (action == Intent.ACTION_VIEW) dataString?.let(ListLink::parse) else null)?.let { parts ->
        val last = parts.getOrNull(2)
        ListDetailKey(parts[0], parts[1], adding = last == ListLink.ADD, itemId = last?.takeIf { it != ListLink.ADD })
    } ?: getStringExtra("spaceId")?.let { spaceId ->
        getStringExtra("listId")?.let { ListDetailKey(spaceId, it, adding = getBooleanExtra("adding", false)) }
    },
    // A chat notification carries the space and a mark instead of a list.
    chatSpaceId = getStringExtra("spaceId")?.takeIf { getStringExtra("chat") != null },
    search = action == ACTION_SEARCH,
)

// AppCompatActivity, because it is what applies the language chosen on the profile page on Android 9 to 12.
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private var launch by mutableStateOf(Launch())

    private val confirmLock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) locked = false
    }

    private fun unlock() {
        // shortcut: the phone's own "confirm it is you" screen, which takes the fingerprint, pattern or PIN.
        // Android calls it deprecated in favour of androidx.biometric; move there if a phone stops offering the fingerprint here.
        @Suppress("DEPRECATION")
        val ask = getSystemService(KeyguardManager::class.java)
            ?.createConfirmDeviceCredentialIntent(getString(R.string.lock_title), getString(R.string.lock_body))
        // The phone has no screen lock any more: there is nothing to ask for.
        if (ask == null) locked = false else confirmLock.launch(ask)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Not after a rotation: by then the screen it asked for is already open.
        if (savedInstanceState == null) {
            launch = intent.toLaunch()
            // Counted for the one-time question about a rating.
            DevicePrefs.of(this).apply { opens += 1 }
        }
        // Checked before any screen asks Hilt for Firebase, which would crash without a configuration.
        val isConfigured = isBackendConfigured(this)
        setContent {
            ListAnythingTheme {
                val screens = rememberSaveableStateHolder()
                when {
                    !isConfigured -> SetupNeededScreen()
                    // In place of the app, not over it, so a screen reader finds no list behind the lock.
                    locked -> LockScreen(::unlock)
                    // Under one key, so the screens that were open are there again after the lock.
                    else -> screens.SaveableStateProvider("app") {
                        // Opened, not turned or brought back from the background: the loader plays once in full.
                        ListAnythingApp(launch = launch, onLaunchHandled = { launch = Launch() }, opened = savedInstanceState == null)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val lock = DevicePrefs.of(this).appLock
        if (!lock) locked = false else if (SystemClock.elapsedRealtime() - leftAt > LOCK_AFTER_MILLIS) locked = true
        if (!locked) leftAt = SystemClock.elapsedRealtime()
        // From Android 13 the picture in the list of recent apps is blank while the lock is on.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(!lock)
    }

    override fun onStop() {
        super.onStop()
        if (!locked) leftAt = SystemClock.elapsedRealtime()
        // What was ticked or added in here goes onto the home-screen widgets.
        ListWidgetWorker.refreshSoon(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        launch = intent.toLaunch()
    }
}

/** What stands in place of the app while it is locked. It asks at once; the button is for after a cancel. */
@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Surface {
        EmptyState(
            icon = AppIcons.Lock,
            title = stringResource(R.string.lock_title),
            body = stringResource(R.string.lock_body),
        ) {
            Button(onClick = onUnlock) { Text(stringResource(R.string.lock_unlock)) }
        }
    }
}
