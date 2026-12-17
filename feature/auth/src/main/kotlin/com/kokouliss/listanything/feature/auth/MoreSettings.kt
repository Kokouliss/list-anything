package com.kokouliss.listanything.feature.auth

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kokouliss.listanything.core.domain.model.BackupSpace
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.model.exportJson
import com.kokouliss.listanything.core.domain.model.photoPath
import com.kokouliss.listanything.core.domain.model.readAll
import com.kokouliss.listanything.core.domain.model.voicePath
import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import com.kokouliss.listanything.core.domain.repository.SyncRepository
import com.kokouliss.listanything.core.ui.PaperTone
import com.kokouliss.listanything.core.ui.R as CoreR
import com.kokouliss.listanything.core.ui.RowDensity
import com.kokouliss.listanything.core.ui.SwipeAction
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.component.BackButton
import com.kokouliss.listanything.core.ui.component.ChoiceRow
import com.kokouliss.listanything.core.ui.component.ConfirmDialog
import com.kokouliss.listanything.core.ui.component.SettingRow
import com.kokouliss.listanything.core.ui.component.ToggleRow
import com.kokouliss.listanything.core.ui.component.pageWidth
import com.kokouliss.listanything.core.ui.devicePrefs
import com.kokouliss.listanything.core.ui.label
import dagger.hilt.android.lifecycle.HiltViewModel
import ds.tokens.DsSpace
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDate
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where the feedback mail goes. The same address the help page names. */
private const val FEEDBACK_ADDRESS = "info@anykind-apps.com"

/** How many times the app is opened before it asks, once, for a rating. */
private const val RATING_AFTER_OPENS = 7

/** The build number and the version name of the installed app. */
internal fun appVersion(context: Context): Pair<Int, String> =
    context.packageManager.getPackageInfo(context.packageName, 0).let { it.longVersionCode.toInt() to it.versionName.orEmpty() }

internal fun storePage(context: Context) = "https://play.google.com/store/apps/details?id=${context.packageName}"

/** False when no app on the phone takes [intent]. */
internal fun Context.open(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (e: ActivityNotFoundException) {
    false
}

/** A mail to the makers that already says which app, phone and Android it comes from. */
internal fun feedbackMail(context: Context, subject: String, ask: String): Intent {
    val (build, version) = appVersion(context)
    val about = "List Anything $version ($build)\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
        "${Build.MANUFACTURER} ${Build.MODEL}\n${context.resources.configuration.locales[0].toLanguageTag()}"
    return Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_ADDRESS))
        .putExtra(Intent.EXTRA_SUBJECT, subject)
        .putExtra(Intent.EXTRA_TEXT, "$ask\n\n\n---\n$about")
}

@Composable
private fun SettingsPage(
    @StringRes title: Int,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val name = stringResource(title)
    Scaffold(
        modifier = Modifier.semantics { paneTitle = name },
        topBar = { TopAppBar(title = { Text(name) }, navigationIcon = { BackButton(onBack) }) },
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
    ) { padding ->
        Column(Modifier.padding(padding).pageWidth().verticalScroll(rememberScrollState()), content = content)
    }
}

/** The labels of [com.kokouliss.listanything.core.ui.TextScales], in the same order. */
internal val TextSizeLabels = listOf(
    R.string.feature_auth_text_size_small,
    R.string.feature_auth_text_size_normal,
    R.string.feature_auth_text_size_large,
    R.string.feature_auth_text_size_larger,
    R.string.feature_auth_text_size_largest,
)

private val RowDensity.label
    get() = when (this) {
        RowDensity.COMPACT -> R.string.feature_auth_row_compact
        RowDensity.NORMAL -> R.string.feature_auth_row_normal
        RowDensity.ROOMY -> R.string.feature_auth_row_roomy
    }

private val SwipeAction.label
    get() = when (this) {
        SwipeAction.NONE -> R.string.feature_auth_swipe_none
        SwipeAction.DELETE -> R.string.feature_auth_swipe_delete
        SwipeAction.CHECK -> R.string.feature_auth_swipe_check
        SwipeAction.PIN -> R.string.feature_auth_swipe_pin
        SwipeAction.EDIT -> R.string.feature_auth_swipe_edit
    }

/** How lists look and answer to a finger on this phone. */
@Composable
internal fun LookScreen(onBack: () -> Unit) {
    val prefs = devicePrefs()
    SettingsPage(R.string.feature_auth_look, onBack) {
        ChoiceRow(
            title = stringResource(R.string.feature_auth_row_height),
            options = RowDensity.entries.map { it to stringResource(it.label) },
            selected = prefs.density,
            onSelect = { prefs.density = it },
            icon = AppIcons.DragHandle,
        )
        ChoiceRow(
            title = stringResource(R.string.feature_auth_paper),
            options = PaperTone.entries.map { it to stringResource(it.label()) },
            selected = prefs.paperTone,
            onSelect = { prefs.paperTone = it },
            icon = AppIcons.Palette,
            hint = stringResource(R.string.feature_auth_paper_hint),
        )
        // The phone hands out wallpaper colours from Android 12 on.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ToggleRow(
                title = stringResource(R.string.feature_auth_wallpaper_colors),
                checked = prefs.wallpaperColors,
                onChange = { prefs.wallpaperColors = it },
                icon = AppIcons.Image,
                hint = stringResource(R.string.feature_auth_wallpaper_colors_hint),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = DsSpace.space8))
        val swipes = SwipeAction.entries.map { it to stringResource(it.label) }
        ChoiceRow(
            title = stringResource(R.string.feature_auth_swipe_left),
            options = swipes,
            selected = prefs.swipeLeft,
            onSelect = { prefs.swipeLeft = it },
            icon = AppIcons.Swipe,
        )
        ChoiceRow(
            title = stringResource(R.string.feature_auth_swipe_right),
            options = swipes,
            selected = prefs.swipeRight,
            onSelect = { prefs.swipeRight = it },
            icon = AppIcons.Swipe,
        )
        ToggleRow(
            title = stringResource(R.string.feature_auth_tick_sound),
            checked = prefs.tickSound,
            onChange = { prefs.tickSound = it },
            icon = AppIcons.Sound,
        )
    }
}

/** What this phone's maker is known to do to apps in the background, or null for the others. */
private fun brandStep(): Int? = when (Build.MANUFACTURER.lowercase()) {
    "samsung" -> R.string.feature_auth_reminders_samsung
    "xiaomi", "redmi", "poco" -> R.string.feature_auth_reminders_xiaomi
    "huawei", "honor" -> R.string.feature_auth_reminders_huawei
    "oneplus", "oppo", "realme" -> R.string.feature_auth_reminders_oppo
    else -> null
}

@Composable
private fun Step(@StringRes title: Int, body: String, action: Int? = null, onAction: () -> Unit = {}) {
    Column(Modifier.padding(horizontal = DsSpace.space16)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = DsSpace.space24).semantics { heading() },
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = DsSpace.space4).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (action != null) {
            OutlinedButton(onClick = onAction, modifier = Modifier.padding(top = DsSpace.space8)) { Text(stringResource(action)) }
        }
    }
}

/** The usual reasons a reminder does not come, each with the button that fixes it, and a test at the end. */
@Composable
internal fun RemindersHelpScreen(onBack: () -> Unit, onTestNotification: () -> Unit) {
    val context = LocalContext.current
    val prefs = devicePrefs()
    var allowed by remember { mutableStateOf(true) }
    // Read again on every return, for example from the phone's settings.
    LifecycleResumeEffect(Unit) {
        allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    SettingsPage(R.string.feature_auth_reminders_help, onBack) {
        Step(
            R.string.feature_auth_reminders_step_allow,
            stringResource(if (allowed) R.string.feature_auth_reminders_allowed else R.string.feature_auth_reminders_blocked),
            R.string.feature_auth_reminders_open_notifications,
        ) {
            context.open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
        val brand = brandStep()?.let { "\n\n" + stringResource(it) + " " + stringResource(R.string.feature_auth_reminders_names_differ) }.orEmpty()
        Step(
            R.string.feature_auth_reminders_step_battery,
            stringResource(R.string.feature_auth_reminders_battery_body) + brand,
            R.string.feature_auth_reminders_open_battery,
        ) {
            context.open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        Step(R.string.feature_auth_reminders_step_dnd, stringResource(R.string.feature_auth_reminders_dnd_body))
        Step(
            R.string.feature_auth_reminders_step_test,
            stringResource(R.string.feature_auth_reminders_test_body),
            R.string.feature_auth_reminders_test,
            onTestNotification,
        )
        HorizontalDivider(Modifier.padding(top = DsSpace.space24))
        ChoiceRow(
            title = stringResource(R.string.feature_auth_badge),
            options = listOf(
                true to stringResource(R.string.feature_auth_badge_due),
                false to stringResource(R.string.feature_auth_badge_notifications),
            ),
            selected = prefs.badgeCountsDue,
            onSelect = { prefs.badgeCountsDue = it },
            icon = AppIcons.Notifications,
            hint = stringResource(R.string.feature_auth_badge_hint),
        )
    }
}

/** What came with the newest edition of the news, to read again. */
@Composable
internal fun WhatsNewScreen(onBack: () -> Unit) {
    SettingsPage(R.string.feature_auth_whats_new, onBack) {
        Column(Modifier.padding(horizontal = DsSpace.space16, vertical = DsSpace.space8)) { WhatsNewLines() }
    }
}

@Composable
private fun WhatsNewLines() {
    stringArrayResource(R.array.feature_auth_whats_new_items).forEach { line ->
        Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = DsSpace.space8))
    }
}

/**
 * The news of an update, shown once: the first time the app opens after the list of news got a new
 * edition number. An update that changed nothing a person sees keeps the number and shows nothing.
 */
@Composable
fun WhatsNewPrompt() {
    val prefs = devicePrefs()
    val edition = integerResource(R.integer.feature_auth_whats_new_edition)
    if (prefs.seenNews >= edition) return
    AlertDialog(
        onDismissRequest = { prefs.seenNews = edition },
        title = { Text(stringResource(R.string.feature_auth_whats_new)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { WhatsNewLines() } },
        confirmButton = {
            TextButton(onClick = { prefs.seenNews = edition }) { Text(stringResource(R.string.feature_auth_got_it)) }
        },
    )
}

/** Asked once, after the app has been opened a few times. Either answer ends it. */
@Composable
fun RatingPrompt() {
    val prefs = devicePrefs()
    val context = LocalContext.current
    // Not on top of the news of an update: one question at a time.
    if (prefs.ratingAsked || prefs.opens < RATING_AFTER_OPENS || prefs.seenNews < integerResource(R.integer.feature_auth_whats_new_edition)) return
    // shortcut: opens the Play page instead of Google's in-app review sheet, which needs the Play review library. Add it if few people follow the link.
    AlertDialog(
        onDismissRequest = { prefs.ratingAsked = true },
        title = { Text(stringResource(R.string.feature_auth_rating_title)) },
        text = { Text(stringResource(R.string.feature_auth_rating_text)) },
        confirmButton = {
            TextButton(onClick = {
                prefs.ratingAsked = true
                context.open(Intent(Intent.ACTION_VIEW, Uri.parse(storePage(context))))
            }) { Text(stringResource(R.string.feature_auth_rating_yes)) }
        },
        dismissButton = {
            TextButton(onClick = { prefs.ratingAsked = true }) { Text(stringResource(R.string.feature_auth_rating_later)) }
        },
    )
}

internal enum class SyncState { Idle, Working, Sent, Failed }

@HiltViewModel
internal class DataViewModel @Inject constructor(
    private val sync: SyncRepository,
    private val spaces: SpaceRepository,
    private val lists: ListRepository,
    private val items: ItemRepository,
) : ViewModel() {

    /** When this phone last knew that everything was in the cloud. 0: never. */
    val lastSync: StateFlow<Long> = sync.lastSyncMillis.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _state = MutableStateFlow(SyncState.Idle)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    fun syncNow() {
        viewModelScope.launch {
            _state.value = SyncState.Working
            _state.value = if (sync.sendPending()) SyncState.Sent else SyncState.Failed
        }
    }

    /** Nothing is cleared while changes still wait on this phone. [onCleared]: the app must start again. */
    fun downloadAgain(onCleared: () -> Unit) {
        viewModelScope.launch {
            _state.value = SyncState.Working
            if (sync.clearLocalCopy()) onCleared() else _state.value = SyncState.Failed
        }
    }

    private val _restore = MutableStateFlow(RestoreState.Idle)
    val restore: StateFlow<RestoreState> = _restore.asStateFlow()

    private val _picked = MutableStateFlow<PickedBackup?>(null)
    val picked: StateFlow<PickedBackup?> = _picked.asStateFlow()

    /**
     * Writes every space, list and item to [out] as one zip file, with the photos and voice notes
     * this phone has. False when they could not be read or written.
     */
    suspend fun export(out: OutputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            val all = readAll(spaces, lists, items)
            ZipOutputStream(out).use { zip ->
                zip.entry(BACKUP_LISTS, exportJson(all, System.currentTimeMillis(), withMedia = true).toByteArray())
                all.forEach { (space, spaceLists) ->
                    spaceLists.forEach { (list, rows) ->
                        val ref = ListRef(space.id, list.id)
                        rows.forEach { item ->
                            // One that has not reached this phone yet is left out, though the text names it.
                            if (item.thumbnail != null) items.loadPhoto(ref, item.id)?.let { zip.entry(photoPath(item.id), it.bytes) }
                            if (item.voiceSeconds != null) items.loadVoiceNote(ref, item.id)?.let { zip.entry(voicePath(item.id), it) }
                        }
                    }
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    /** Reads the lists in the file at [uri], for the question that comes before anything is added. */
    fun pick(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _restore.value = RestoreState.Working
            val found = withContext(Dispatchers.IO) {
                try {
                    resolver.openInputStream(uri)?.use(::readListsText)?.let(::parseBackup)
                } catch (e: IOException) {
                    null
                } catch (e: SecurityException) {
                    // The file's app took the permission back.
                    null
                }
            }
            if (found == null || found.all { it.lists.isEmpty() }) {
                _restore.value = RestoreState.NoLists
            } else {
                _picked.value = PickedBackup(uri, found)
                _restore.value = RestoreState.Idle
            }
        }
    }

    fun forgetPicked() {
        _picked.value = null
    }

    /**
     * Adds the picked spaces, then their photos and voice notes, each read out of the file by
     * itself and through a file in [scratch] on its way to its item. One that cannot be read is
     * left out, and the item comes back without it.
     */
    fun restorePicked(resolver: ContentResolver, scratch: File) {
        val backup = _picked.value ?: return
        _picked.value = null
        viewModelScope.launch {
            _restore.value = RestoreState.Working
            val places = sync.restore(backup.spaces)
            val seconds = backup.spaces.flatMap { it.lists }.flatMap { it.second }.associate { it.id to it.voiceSeconds }
            withContext(Dispatchers.IO) {
                try {
                    resolver.openInputStream(backup.uri)?.use { file ->
                        eachMedia(file) { path, bytes ->
                            val id = path.substringAfter('/').substringBeforeLast('.')
                            val (list, itemId) = places[id] ?: return@eachMedia
                            val copy = File.createTempFile("restore", null, scratch)
                            try {
                                copy.writeBytes(bytes)
                                when (path) {
                                    photoPath(id) -> items.setPhoto(list, itemId, Uri.fromFile(copy).toString())
                                    voicePath(id) -> seconds[id]?.let { items.setVoiceNote(list, itemId, copy.path, it) }
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                // Not a picture, or a recording longer than the app keeps.
                            } finally {
                                copy.delete()
                            }
                        }
                    }
                } catch (e: IOException) {
                    // The file ends early. The lists are back; the photos after that point stay behind.
                } catch (e: SecurityException) {
                    // The file's app took the permission back.
                }
            }
            _restore.value = RestoreState.Done
        }
    }
}

/** What picking a backup file led to. */
internal enum class RestoreState { Idle, Working, NoLists, Done }

/** The spaces found in the picked file at [uri], waiting for a yes. */
internal class PickedBackup(val uri: Uri, val spaces: List<BackupSpace>) {
    val lists: Int get() = spaces.sumOf { it.lists.size }
}

private fun restart(context: Context) {
    val launcher = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    context.startActivity(Intent.makeRestartActivityTask(launcher.component))
    // Firestore's local copy can only be cleared while it is shut, and it opens once per process.
    Runtime.getRuntime().exit(0)
}

/** Whether this phone and the cloud agree, and copies of the lists to keep outside the app. */
@Composable
internal fun DataScreen(onBack: () -> Unit, viewModel: DataViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val prefs = devicePrefs()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val lastSync by viewModel.lastSync.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val saved = stringResource(R.string.feature_auth_export_saved)
    val failed = stringResource(R.string.feature_auth_export_failed)
    val restore by viewModel.restore.collectAsStateWithLifecycle()
    val picked by viewModel.picked.collectAsStateWithLifecycle()
    // The app's own resolver: reading a large file outlasts a turn of the phone.
    val resolver = context.applicationContext.contentResolver
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            scope.launch {
                val done = withContext(Dispatchers.IO) {
                    try {
                        resolver.openOutputStream(uri)?.use { viewModel.export(it) } == true
                    } catch (e: IOException) {
                        false
                    }
                }
                snackbarHostState.showSnackbar(if (done) saved else failed)
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.pick(resolver, uri)
    }
    val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            // Kept across restarts, so the weekly copy can write there without asking again.
            context.contentResolver.takePersistableUriPermission(uri, readWrite)
            prefs.backupFolder = uri.toString()
        }
    }
    SettingsPage(R.string.feature_auth_data, onBack, snackbarHostState) {
        SettingRow(
            title = stringResource(R.string.feature_auth_sync_now),
            value = when (state) {
                SyncState.Working -> stringResource(R.string.feature_auth_sync_working)
                SyncState.Sent -> stringResource(R.string.feature_auth_sync_sent)
                SyncState.Failed -> stringResource(R.string.feature_auth_sync_failed)
                SyncState.Idle -> if (lastSync == 0L) {
                    stringResource(R.string.feature_auth_last_sync_never)
                } else {
                    stringResource(R.string.feature_auth_last_sync, DateUtils.getRelativeTimeSpanString(lastSync).toString())
                }
            },
            trailingIcon = AppIcons.Sync,
            onClick = { if (state != SyncState.Working) viewModel.syncNow() },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        SettingRow(
            title = stringResource(R.string.feature_auth_resync),
            value = "",
            trailingIcon = AppIcons.Refresh,
            onClick = { confirmClear = true },
            hint = stringResource(R.string.feature_auth_resync_hint),
        )
        HorizontalDivider(Modifier.padding(vertical = DsSpace.space8))
        SettingRow(
            title = stringResource(R.string.feature_auth_export),
            value = "",
            trailingIcon = AppIcons.Download,
            onClick = { save.launch("list-anything-${LocalDate.now()}.zip") },
            hint = stringResource(R.string.feature_auth_export_hint),
        )
        SettingRow(
            title = stringResource(R.string.feature_auth_import),
            value = when (restore) {
                RestoreState.Working -> stringResource(R.string.feature_auth_import_working)
                RestoreState.NoLists -> stringResource(R.string.feature_auth_import_none)
                RestoreState.Done -> stringResource(R.string.feature_auth_import_done)
                RestoreState.Idle -> ""
            },
            trailingIcon = AppIcons.Unarchive,
            // Some file apps call a saved copy plain data, so that kind can be picked too.
            onClick = { if (restore != RestoreState.Working) open.launch(arrayOf("application/zip", "application/json", "application/octet-stream")) },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            hint = stringResource(R.string.feature_auth_import_hint),
        )
        val folder = prefs.backupFolder
        SettingRow(
            title = stringResource(R.string.feature_auth_backup),
            value = stringResource(if (folder == null) R.string.feature_auth_backup_off else R.string.feature_auth_backup_on),
            trailingIcon = AppIcons.Archive,
            onClick = { pickFolder.launch(null) },
        )
        if (folder != null) {
            TextButton(
                onClick = {
                    try {
                        context.contentResolver.releasePersistableUriPermission(Uri.parse(folder), readWrite)
                    } catch (e: SecurityException) {
                        // The folder was already taken away in the phone's settings.
                    }
                    prefs.backupFolder = null
                },
                modifier = Modifier.padding(horizontal = DsSpace.space8),
            ) { Text(stringResource(R.string.feature_auth_backup_stop)) }
        }
    }
    picked?.let { backup ->
        // Nothing is lost by a yes, so the button is not the red one of ConfirmDialog.
        AlertDialog(
            onDismissRequest = viewModel::forgetPicked,
            title = { Text(stringResource(R.string.feature_auth_import_confirm_title)) },
            text = { Text(stringResource(R.string.feature_auth_import_confirm, backup.lists)) },
            confirmButton = {
                TextButton(onClick = { viewModel.restorePicked(resolver, context.cacheDir) }) {
                    Text(stringResource(R.string.feature_auth_import_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::forgetPicked) { Text(stringResource(CoreR.string.core_ui_cancel)) }
            },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.feature_auth_resync),
            text = stringResource(R.string.feature_auth_resync_confirm),
            confirmLabel = stringResource(R.string.feature_auth_resync_action),
            onConfirm = {
                confirmClear = false
                viewModel.downloadAgain { restart(context) }
            },
            onDismiss = { confirmClear = false },
        )
    }
}
