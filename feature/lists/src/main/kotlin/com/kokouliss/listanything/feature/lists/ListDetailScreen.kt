package com.kokouliss.listanything.feature.lists

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.text.format.DateFormat
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kokouliss.listanything.core.domain.model.ImageData
import com.kokouliss.listanything.core.domain.model.ItemLocation
import com.kokouliss.listanything.core.domain.model.CheckedPlacement
import com.kokouliss.listanything.core.domain.model.KEEP_DELETED_FOREVER
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListKind
import com.kokouliss.listanything.core.domain.model.ListSort
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.domain.model.waitingSinceMillis
import com.kokouliss.listanything.core.domain.model.wear
import com.kokouliss.listanything.core.domain.model.countdownDay
import com.kokouliss.listanything.core.domain.model.withoutFolded
import com.kokouliss.listanything.core.ui.RowDensity
import com.kokouliss.listanything.core.ui.SwipeAction
import com.kokouliss.listanything.core.ui.devicePrefs
import com.kokouliss.listanything.core.ui.with
import android.content.ClipData
import android.content.ClipboardManager
import android.media.AudioManager
import com.kokouliss.listanything.core.domain.model.ListLink
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import com.kokouliss.listanything.core.domain.model.MAX_ITEM_LENGTH
import com.kokouliss.listanything.core.domain.model.MAX_LINK_LENGTH
import com.kokouliss.listanything.core.domain.model.MAX_NOTE_LENGTH
import com.kokouliss.listanything.core.domain.model.MAX_QUANTITY
import com.kokouliss.listanything.core.domain.model.Repeat
import com.kokouliss.listanything.core.domain.model.SHOPPING_QUIET_MILLIS
import com.kokouliss.listanything.core.domain.model.SharedList
import com.kokouliss.listanything.core.domain.model.Space
import com.kokouliss.listanything.core.domain.model.normalizeLink
import com.kokouliss.listanything.core.domain.model.orderAfterMove
import com.kokouliss.listanything.core.domain.model.orderInSection
import com.kokouliss.listanything.core.domain.model.parsePriceCents
import com.kokouliss.listanything.core.domain.model.pastedLines
import com.kokouliss.listanything.core.domain.model.totalCents
import com.kokouliss.listanything.core.domain.model.withFeatures
import com.kokouliss.listanything.core.ui.R as CoreR
import com.kokouliss.listanything.core.ui.component.AppIcon
import com.kokouliss.listanything.core.ui.component.AppIcons
import com.kokouliss.listanything.core.ui.component.ChoiceRow
import com.kokouliss.listanything.core.ui.component.SettingRow
import com.kokouliss.listanything.core.ui.component.BackButton
import com.kokouliss.listanything.core.ui.component.ConfirmDialog
import com.kokouliss.listanything.core.ui.component.Doodle
import com.kokouliss.listanything.core.ui.component.EmptyState
import com.kokouliss.listanything.core.ui.component.InkBurst
import com.kokouliss.listanything.core.ui.component.Paper
import com.kokouliss.listanything.core.ui.component.TornPaper
import com.kokouliss.listanything.core.ui.component.PersonStamp
import com.kokouliss.listanything.core.ui.component.PhotoDialog
import com.kokouliss.listanything.core.ui.component.rememberBitmap
import com.kokouliss.listanything.core.ui.component.PlayAudio
import com.kokouliss.listanything.core.ui.component.ListEditorDialog
import com.kokouliss.listanything.core.ui.component.label
import com.kokouliss.listanything.core.ui.component.LoadingCrossfade
import com.kokouliss.listanything.core.ui.component.TextInputDialog
import com.kokouliss.listanything.core.ui.component.UndoSnackbar
import com.kokouliss.listanything.core.ui.component.destructiveMenuItemColors
import com.kokouliss.listanything.core.ui.component.pageWidth
import com.kokouliss.listanything.core.ui.component.paper
import com.kokouliss.listanything.core.ui.component.rememberIsOffline
import com.kokouliss.listanything.core.ui.component.rememberPaperScroll
import com.kokouliss.listanything.core.ui.component.ruledLine
import com.kokouliss.listanything.core.ui.theme.ListAnythingTheme
import com.kokouliss.listanything.core.ui.theme.Motion
import com.kokouliss.listanything.core.ui.theme.tabular
import com.kokouliss.listanything.core.ui.theme.ChatColors
import com.kokouliss.listanything.core.ui.theme.ColorNames
import com.kokouliss.listanything.core.ui.theme.listPaper
import com.kokouliss.listanything.core.ui.theme.marginLineColor
import com.kokouliss.listanything.core.ui.theme.pictureVeil
import com.kokouliss.listanything.core.ui.theme.rememberEndlessMillis
import com.kokouliss.listanything.core.ui.theme.rememberReducedMotion
import ds.tokens.DsSpace
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

internal const val MAX_PLACE_NAME_LENGTH = 80
private const val MILLIS_PER_DAY = 86_400_000L

/** The longest name a list can have. firebase/firestore.rules holds the same number. */
private const val MAX_LIST_NAME = 60

/** Where the red margin line of the page runs: right after the checkboxes. */
internal val PageMargin = 52.dp

/** The room between the margin line and the writing, about what the checkbox leaves on its side. */
private val MarginGap = DsSpace.space12

/** How long the flash on a found row takes to fade. */
// shortcut: not one of the motion tokens in core/ui Motion.kt. Move it there once the design system names a flash.
private const val FLASH_MILLIS = 1_500

/** A list this long is worth a cheer when its last item is checked. A shorter one is just a tick. */
private const val WORTH_A_CHEER = 3

/** True when checking [itemId] leaves nothing to do on a list of [items] that is worth a cheer. */
internal fun finishesList(items: List<ListItem>, itemId: String): Boolean {
    val things = items.filter { !it.isHeader }
    return things.size >= WORTH_A_CHEER && things.all { it.isChecked || it.id == itemId }
}

/** The paper of each kind of list. The owner has not seen these; change freely. */
private fun ListKind.paper(): Paper = when (this) {
    ListKind.SHOPPING, ListKind.EVERYTHING -> Paper.Ruled
    ListKind.TODO -> Paper.Squared
    ListKind.PLACES -> Paper.Grid
    ListKind.WISH_LIST, ListKind.DATES -> Paper.Dotted
    ListKind.NOTES -> Paper.Plain
}

/** The drawing on an empty list of each kind. */
private fun ListKind.doodle(): Doodle = when (this) {
    ListKind.SHOPPING -> Doodle.Basket
    ListKind.PLACES -> Doodle.Pin
    ListKind.WISH_LIST -> Doodle.Gift
    else -> Doodle.Pencil
}

private fun Repeat.label(): Int = when (this) {
    Repeat.DAILY -> R.string.feature_lists_repeat_day
    Repeat.WEEKLY -> R.string.feature_lists_repeat_week
    Repeat.MONTHLY -> R.string.feature_lists_repeat_month
    Repeat.YEARLY -> R.string.feature_lists_repeat_year
}

private enum class ListDialog { None, AddSection, ClearChecked, UncheckAll, Settings, CopyTo, DeleteList, DuplicateList, ArchiveList }

@Composable
internal fun ListDetailRoute(
    viewModel: ListDetailViewModel,
    onBack: () -> Unit,
    onGone: (message: String) -> Unit,
    startAdding: Boolean = false,
    onPinToHome: (() -> Unit)? = null,
    /** The item a link to it named: its sheet opens with the list. */
    startItemId: String? = null,
    /** The list is on screen under this name and emoji, for the shortcuts on the app icon. */
    onShown: ((name: String, emoji: String) -> Unit)? = null,
    /** Puts a shortcut to the list on the home screen. Null when the launcher cannot. */
    onPinShortcut: ((name: String, emoji: String) -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shown = (uiState as? ListDetailUiState.Ready)?.list
    LaunchedEffect(shown?.name, shown?.emoji) { if (shown != null) onShown?.invoke(shown.name, shown.emoji) }
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var flashItemId by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    fun toast(message: Int) {
        scope.launch { snackbarHostState.showSnackbar(resources.getString(message)) }
    }

    if (uiState is ListDetailUiState.Gone) {
        LaunchedEffect(Unit) { onGone(resources.getString(R.string.feature_lists_list_gone)) }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ListDetailEvent.PhotoFailed -> toast(R.string.feature_lists_photo_failed)
                ListDetailEvent.PictureFailed -> toast(R.string.feature_lists_picture_failed)
                ListDetailEvent.VoiceFailed -> toast(R.string.feature_lists_voice_failed)
                ListDetailEvent.VoiceNotSynced -> toast(R.string.feature_lists_voice_not_synced)
                is ListDetailEvent.Copied -> scope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.feature_lists_copied, event.spaceName))
                }
                ListDetailEvent.Duplicated -> toast(R.string.feature_lists_duplicated)
                is ListDetailEvent.Existing -> {
                    // Nothing was added: the phone says no, the row lights up and the words say why.
                    if (!event.broughtBack) haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    flashItemId = event.itemId
                    toast(if (event.broughtBack) R.string.feature_lists_back_on_list else R.string.feature_lists_already_on_list)
                }
                ListDetailEvent.ShoppingTold -> toast(R.string.feature_lists_shopping_told)
                ListDetailEvent.ReceiptUnreadable -> toast(R.string.feature_lists_receipt_unreadable)
                is ListDetailEvent.ReceiptApplied -> scope.launch {
                    snackbarHostState.showSnackbar(resources.getQuantityString(R.plurals.feature_lists_receipt_applied, event.count, event.count))
                }
            }
        }
    }
    // The row that what was typed already is: shown, and lit for a moment.
    LaunchedEffect(flashItemId) {
        if (flashItemId != null) {
            delay(FLASH_MILLIS.toLong())
            flashItemId = null
        }
    }
    UndoSnackbar(viewModel.removals, snackbarHostState) { resources.describe(it) }

    // The item a camera or gallery request belongs to. Saved, because Android may recreate the
    // screen while the camera app is in front.
    var photoItemId by rememberSaveable { mutableStateOf<String?>(null) }
    val onPhotoResult = { uri: Uri? ->
        val itemId = photoItemId
        if (uri != null && itemId != null) viewModel.onAction(ListDetailAction.SetPhoto(itemId, uri.toString()))
        photoItemId = null
    }
    val captureUri = remember { captureUri(context) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        onPhotoResult(captureUri.takeIf { saved })
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), onPhotoResult)
    // The receipt gets a file of its own, so it never takes the place of an item's photo on its way.
    val receiptUri = remember { captureUri(context, RECEIPT_FILE) }
    val receiptCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) viewModel.onAction(ListDetailAction.ReadReceipt(receiptUri.toString()))
    }
    // Once read, the receipt photo is of no more use: it is deleted, not kept on the phone.
    val readingReceipt = (uiState as? ListDetailUiState.Ready)?.receipt == ReceiptCheck.Reading
    LaunchedEffect(readingReceipt) {
        if (!readingReceipt) withContext(Dispatchers.IO) { File(context.cacheDir, "photos/$RECEIPT_FILE").delete() }
    }
    val openInOtherApp = { uri: String ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (e: ActivityNotFoundException) {
            toast(R.string.feature_lists_no_app)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val listAsLines = {
        (uiState as? ListDetailUiState.Ready)?.let { ready ->
            ready.list.name to listAsLines(ready.list, ready.items, locale) { resources.getString(R.string.feature_lists_total, it) }
        }
    }
    val share = { send: Intent ->
        try {
            context.startActivity(Intent.createChooser(send, null))
        } catch (e: ActivityNotFoundException) {
            toast(R.string.feature_lists_no_app)
        }
    }
    val otherSpaces by viewModel.otherSpaces.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()

    // Paper mode: a photo of ticked strips, read into what each box says. The list itself is
    // looked up when the answer is shown, because the screen may have started over meanwhile.
    // shortcut: what was read is lost if the phone turns while the answer is open; keep it saveable if people hit that.
    var stripReads by remember { mutableStateOf<List<StripRead>?>(null) }
    val stripUri = remember { captureUri(context, "strip.jpg") }
    val stripCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) {
            scope.launch {
                val reads = withContext(Dispatchers.Default) { readStripPhoto(context, stripUri) }
                if (reads.isEmpty()) toast(R.string.feature_lists_scan_failed) else stripReads = reads
            }
        }
    }
    stripReads?.let { reads ->
        val ready = uiState as? ListDetailUiState.Ready ?: return@let
        val found = remember(reads) { reads.openItems(ready.list.id, ready.items) }
        LaunchedEffect(found) {
            if (found.isEmpty()) {
                stripReads = null
                toast(if (reads.none { it.listId == ready.list.id }) R.string.feature_lists_scan_other_list else R.string.feature_lists_scan_nothing_new)
            }
        }
        if (found.isNotEmpty()) {
            PaperTicksDialog(
                found = found,
                onConfirm = { ids ->
                    stripReads = null
                    ids.forEach { viewModel.onAction(ListDetailAction.SetChecked(it, true)) }
                },
                onDismiss = { stripReads = null },
            )
        }
    }

    // Android 13 and newer show reminders only after this question, so it comes with the first due
    // date rather than at the first start. Asking again after an answer shows nothing.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val onAction = { action: ListDetailAction ->
        val wantsToHear = (action is ListDetailAction.SetDueDay && action.dueDay != null) ||
            (action is ListDetailAction.SetWatched && action.watched)
        if (wantsToHear && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.onAction(action)
    }

    ListDetailScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onAction = onAction,
        startAdding = startAdding,
        onPinToHome = onPinToHome,
        startItemId = startItemId,
        onPinShortcut = if (onPinShortcut != null && shown != null) ({ onPinShortcut(shown.name, shown.emoji) }) else null,
        onCopyLink = {
            if (shown != null) {
                val link = ClipData.newPlainText(shown.name, ListLink.of(shown.spaceId, shown.id))
                context.getSystemService(ClipboardManager::class.java).setPrimaryClip(link)
                toast(R.string.feature_lists_link_copied)
            }
        },
        onTakePhoto = { itemId ->
            photoItemId = itemId
            try {
                camera.launch(captureUri)
            } catch (e: ActivityNotFoundException) {
                toast(R.string.feature_lists_no_app)
            }
        },
        onChoosePhoto = { itemId ->
            photoItemId = itemId
            gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onOpenInMaps = { item ->
            item.location?.let { location ->
                val pin = Uri.encode("${location.latitude},${location.longitude}(${location.name ?: item.text})")
                openInOtherApp("geo:0,0?q=$pin")
            }
        },
        onOpenLink = openInOtherApp,
        onCheckReceipt = {
            try {
                receiptCamera.launch(receiptUri)
            } catch (e: ActivityNotFoundException) {
                toast(R.string.feature_lists_no_app)
            }
        },
        otherSpaces = otherSpaces,
        suggestions = suggestions,
        flashItemId = flashItemId,
        onShareText = {
            listAsLines()?.let { (_, lines) ->
                share(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, lines.asText()))
            }
        },
        onSharePdf = {
            listAsLines()?.let { (name, lines) ->
                scope.launch {
                    val file = withContext(Dispatchers.IO) { writeListPdf(context, name, lines) }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    share(
                        Intent(Intent.ACTION_SEND)
                            .setType("application/pdf")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                    )
                }
            }
        },
        onPrintStrip = {
            (uiState as? ListDetailUiState.Ready)?.let { ready ->
                val strips = stripRows(ready.items)
                if (strips.isEmpty()) {
                    toast(R.string.feature_lists_strip_nothing_open)
                    return@let
                }
                val page = StripPage(
                    title = "${ready.list.emoji} ${ready.list.name}",
                    listId = ready.list.id,
                    hint = resources.getString(R.string.feature_lists_strip_hint),
                    allItems = ready.items + ready.deletedItems,
                    strips = strips,
                )
                scope.launch {
                    val file = withContext(Dispatchers.IO) { writeStripPdf(context, ready.list.name, page) }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    share(
                        Intent(Intent.ACTION_SEND)
                            .setType("application/pdf")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                    )
                }
            }
        },
        onScanStrip = {
            try {
                stripCamera.launch(stripUri)
            } catch (e: ActivityNotFoundException) {
                toast(R.string.feature_lists_no_app)
            }
        },
    )
}

/**
 * Reads the strips in a photo. The photo is shrunk to a size that keeps every box some pixels
 * wide, and each pixel counts as dark as its darkest colour, so that ink of any colour shows.
 */
private fun readStripPhoto(context: Context, uri: Uri): List<StripRead> {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_STRIP_PHOTO_SIDE) sample *= 2
    val bitmap = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return emptyList()
    val width = bitmap.width
    val height = bitmap.height
    val dark = ByteArray(width * height)
    val row = IntArray(width)
    for (y in 0 until height) {
        bitmap.getPixels(row, 0, width, 0, y, width, 1)
        for (x in 0 until width) {
            val pixel = row[x]
            dark[y * width + x] = minOf(pixel shr 16 and 0xFF, pixel shr 8 and 0xFF, pixel and 0xFF).toByte()
        }
    }
    bitmap.recycle()
    return readStrips(width, height, dark)
}

/** Long enough for a full strip across the photo to keep about two and a half pixels for each point of it. */
private const val MAX_STRIP_PHOTO_SIDE = 3000

/**
 * What the paper says, to look over before anything changes: every open item of the strips,
 * ticked where the paper is. A wrong guess is one tap away from right.
 */
@Composable
internal fun PaperTicksDialog(found: List<Pair<ListItem, Boolean>>, onConfirm: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val picked = remember(found) { mutableStateListOf(*found.filter { it.second }.map { it.first.id }.toTypedArray()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_lists_scan_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.feature_lists_scan_text), style = MaterialTheme.typography.bodyMedium)
                found.forEach { (item, _) ->
                    val checked = item.id in picked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(checked, role = Role.Checkbox) { if (it) picked += item.id else picked -= item.id },
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.minimumInteractiveComponentSize())
                        Text(item.text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked.toList()) }, enabled = picked.isNotEmpty()) {
                Text(pluralStringResource(R.plurals.feature_lists_scan_confirm, picked.size, picked.size))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.core_ui_cancel)) } },
    )
}

private fun Resources.describe(removal: Removal): String = when (removal) {
    is Removal.Items -> when {
        removal.itemIds.size > 1 -> getQuantityString(
            R.plurals.feature_lists_checked_removed,
            removal.itemIds.size,
            removal.itemIds.size,
        )
        removal.isSection -> getString(R.string.feature_lists_section_deleted)
        else -> getString(R.string.feature_lists_item_deleted)
    }
    is Removal.Photo -> getString(R.string.feature_lists_photo_removed)
    is Removal.Voice -> getString(R.string.feature_lists_voice_removed)
    is Removal.Place -> getString(R.string.feature_lists_place_removed)
    is Removal.DueDay -> getString(R.string.feature_lists_due_removed)
}

private const val RECEIPT_FILE = "receipt.jpg"

/** Where the camera app writes a new picture. One file is enough: it is shrunk and stored right away. */
private fun captureUri(context: Context, name: String = "capture.jpg"): Uri {
    val file = File(context.cacheDir, "photos/$name").apply { parentFile?.mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ListDetailScreen(
    uiState: ListDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAction: (ListDetailAction) -> Unit,
    onTakePhoto: (itemId: String) -> Unit,
    onChoosePhoto: (itemId: String) -> Unit,
    onOpenInMaps: (ListItem) -> Unit,
    onOpenLink: (String) -> Unit,
    otherSpaces: List<Space> = emptyList(),
    /** Texts added to the space before; the add bar offers the ones that match what is typed. */
    suggestions: List<String> = emptyList(),
    onShareText: () -> Unit = {},
    onSharePdf: () -> Unit = {},
    /** Paper mode: print the open items as strips with boxes, and read the ticked boxes back from a photo. */
    onPrintStrip: () -> Unit = {},
    onScanStrip: () -> Unit = {},
    /** True when the plus of the home-screen widget opened the list: the add bar starts out. */
    startAdding: Boolean = false,
    /** "Add to home screen" in the menu. Null hides it. */
    onPinToHome: (() -> Unit)? = null,
    /** The row to show and light for a moment: what was typed is on the list already. */
    flashItemId: String? = null,
    /** Opens the camera for a photo of the till receipt. */
    onCheckReceipt: () -> Unit = {},
    startItemId: String? = null,
    onPinShortcut: (() -> Unit)? = null,
    onCopyLink: () -> Unit = {},
) {
    val prefs = devicePrefs()
    var dialog by rememberSaveable { mutableStateOf(ListDialog.None) }
    // The lines of a text pasted into the add bar, waiting for "as items" or "as one".
    var pasted by rememberSaveable { mutableStateOf<List<String>?>(null) }
    // In the shop: big rows, the screen stays on, a tap checks, and checked items leave.
    var shopping by rememberSaveable { mutableStateOf(false) }
    BackHandler(shopping) { shopping = false }
    val view = LocalView.current
    DisposableEffect(shopping) {
        view.keepScreenOn = shopping
        onDispose { view.keepScreenOn = false }
    }
    val offline = rememberIsOffline()
    var showMap by rememberSaveable { mutableStateOf(false) }
    // On a list that hides checked items, a tap on their count shows them until the screen is left.
    var revealChecked by rememberSaveable { mutableStateOf(false) }
    var editingItemId by rememberSaveable { mutableStateOf(startItemId) }
    var placeItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var addSectionId by rememberSaveable { mutableStateOf<String?>(null) }
    // Both outlive the map, which replaces the list and the add bar while it is open.
    var draft by rememberSaveable { mutableStateOf("") }
    // The add bar sits folded in a floating plus until it is wanted. Doing anything else folds it
    // back: an action on the list, a sheet or dialog, the map, Back, or closing the keyboard.
    var adding by rememberSaveable { mutableStateOf(false) }
    val act = { action: ListDetailAction ->
        if (action !is ListDetailAction.AddItem) adding = false
        onAction(action)
    }
    BackHandler(adding) { adding = false }
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) { if (!imeVisible && draft.isBlank()) adding = false }
    // After the effect above, which would fold the bar again while the keyboard is still on its way. Once:
    // not again after a rotation or a return to this screen.
    var openOnStart by rememberSaveable { mutableStateOf(startAdding) }
    LaunchedEffect(Unit) {
        if (openOnStart) {
            openOnStart = false
            adding = true
        }
    }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val allDone = stringResource(R.string.feature_lists_all_done)
    // Counts the finished lists of this visit; each one plays the burst of ink once.
    var cheers by remember { mutableIntStateOf(0) }
    val closeDialog = { dialog = ListDialog.None }
    val busyElsewhere = dialog != ListDialog.None || editingItemId != null || placeItemId != null || showMap
    LaunchedEffect(busyElsewhere) { if (busyElsewhere) adding = false }

    val ready = uiState as? ListDetailUiState.Ready
    val items = ready?.items.orEmpty()
    // A list that counts nothing has no shop to go to.
    val canShop = ready != null && (ListFeature.QUANTITY in ready.list.features || ListFeature.PRICE in ready.list.features)
    if (!canShop) shopping = false
    // An empty list needs no plus: its bar is the only thing to do.
    val barOpen = !shopping && (adding || items.isEmpty())
    LaunchedEffect(flashItemId) {
        val index = items.indexOfFirst { it.id == flashItemId }
        if (index >= 0) listState.reveal(index)
    }

    // Scrolls the row that the add bar just created into view once it arrives from the store.
    var knownIds by remember { mutableStateOf(emptySet<String>()) }
    var revealNew by remember { mutableStateOf(false) }
    LaunchedEffect(items) {
        val index = if (revealNew) items.indexOfFirst { it.id !in knownIds } else -1
        knownIds = items.mapTo(HashSet()) { it.id }
        if (index >= 0) {
            revealNew = false
            // Measured with the new row first, so a row already on screen stays where it is.
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it == items.size }
            listState.reveal(index)
        }
    }
    val pinned = remember(items) { items.filter { it.location != null } }
    val mapVisible = showMap && pinned.isNotEmpty()
    // Looked up on every change, so new items stop going to a section that someone deleted.
    val addSection = items.firstOrNull { it.id == addSectionId && it.isHeader }

    // Looked up on every change, so the sheet closes by itself when someone else deletes the item.
    val editingItem = items.firstOrNull { it.id == editingItemId }

    val placeItem = items.firstOrNull { it.id == placeItemId }
    if (placeItem != null) {
        LocationPicker(
            initial = placeItem.location,
            nearby = pinned.firstOrNull()?.location,
            onConfirm = { location ->
                act(ListDetailAction.SetLocation(placeItem.id, location))
                placeItemId = null
            },
            onCancel = { placeItemId = null },
        )
    } else {
        val listName = ready?.list?.name.orEmpty()
        // The colour the list chose, over the whole screen. A picture lies only behind the page.
        val paper = listPaper(ready?.list?.backgroundColor)
        Scaffold(
            modifier = Modifier.semantics { paneTitle = listName },
            containerColor = paper,
            // A tinted paper is no colour of the theme, so its writing colour is named.
            contentColor = MaterialTheme.colorScheme.onSurface,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = paper),
                    title = {
                        Text(listName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = { BackButton(onBack) },
                    actions = {
                        val shopButton = canShop && !mapVisible
                        val mapButton = pinned.isNotEmpty() && !shopping
                        // Three buttons fit beside the title. With the shop and the map both there, Share moves into the menu.
                        val shareInBar = !(shopButton && mapButton)
                        var sharing by remember { mutableStateOf(false) }
                        if (shopButton) {
                            IconButton(onClick = { shopping = !shopping }) {
                                if (shopping) {
                                    AppIcon(AppIcons.Checklist, stringResource(R.string.feature_lists_done_shopping))
                                } else {
                                    AppIcon(AppIcons.ShoppingCart, stringResource(R.string.feature_lists_shopping_mode))
                                }
                            }
                        }
                        if (mapButton) {
                            IconButton(onClick = { showMap = !mapVisible }) {
                                if (mapVisible) {
                                    AppIcon(AppIcons.Checklist, stringResource(R.string.feature_lists_show_list))
                                } else {
                                    AppIcon(AppIcons.Map, stringResource(R.string.feature_lists_show_map))
                                }
                            }
                        }
                        if (ready != null) {
                            ShareMenu(
                                expanded = sharing,
                                onExpandedChange = { sharing = it },
                                showButton = shareInBar,
                                onShareText = onShareText,
                                onSharePdf = onSharePdf,
                                onPrintStrip = onPrintStrip,
                                onScanStrip = onScanStrip,
                                onCopyTo = { dialog = ListDialog.CopyTo },
                                onCopyLink = onCopyLink,
                            )
                            ListMenu(
                                hasCheckedItems = items.any { it.isChecked },
                                // Everyone is told once per trip; the button says so by staying off.
                                canGoShopping = canShop && System.currentTimeMillis() - (ready.list.shoppingAtMillis ?: 0) >= SHOPPING_QUIET_MILLIS,
                                onGoShopping = {
                                    act(ListDetailAction.GoShopping)
                                    shopping = true
                                },
                                onShare = if (shareInBar) null else ({ sharing = true }),
                                onPinToHome = onPinToHome,
                                onCheckReceipt = if (canShop) onCheckReceipt else null,
                                onSelect = { dialog = it },
                                onPinShortcut = onPinShortcut,
                                isBoard = ready.list.id in prefs.boardLists,
                                onToggleBoard = { prefs.boardLists = prefs.boardLists.with(ready.list.id, ready.list.id !in prefs.boardLists) },
                            )
                        }
                    },
                )
            },
            // The open sheet covers this host, so it shows its own copy of the snackbar instead.
            snackbarHost = { if (editingItem == null) SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (ready != null && !mapVisible && !barOpen && !shopping) {
                    // The ink blue of every other main action, not Material's pad yellow.
                    FloatingActionButton(
                        onClick = { adding = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        AppIcon(AppIcons.Add, stringResource(R.string.feature_lists_add_item_hint))
                    }
                }
            },
            bottomBar = {
                if (ready != null && shopping) {
                    ShoppingBar(total = totalText(items, ready.list.currency), onCheckReceipt = onCheckReceipt, onDone = { shopping = false })
                } else if (ready != null && !mapVisible && barOpen) {
                    AddItemBar(
                        text = draft,
                        autoFocus = adding,
                        onTextChange = { draft = it },
                        onPaste = { pasted = it },
                        suggestions = remember(draft, suggestions, items) { suggestionsFor(draft, suggestions, items) },
                        total = totalText(items, ready.list.currency),
                        sections = remember(items) { items.filter { it.isHeader } },
                        sectionId = addSection?.id,
                        onPickSection = { addSectionId = it },
                        onAdd = {
                            revealNew = true
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            act(ListDetailAction.AddItem(it, addSection?.id))
                        },
                    )
                }
            },
        ) { padding ->
            val kind = ready?.list?.kind ?: ListKind.EVERYTHING
            // The map keeps the whole width; the rows do not stretch across a tablet.
            Column(Modifier.fillMaxSize().padding(padding).then(if (mapVisible) Modifier else Modifier.pageWidth())) {
                if (offline && ready != null) {
                    Text(
                        stringResource(R.string.feature_lists_offline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = DsSpace.space16, vertical = DsSpace.space6)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                val picture = rememberBitmap(ready?.picture).takeIf { !mapVisible }
                Box(Modifier.fillMaxSize()) {
                if (picture != null) {
                    // Under a sheet of paper thick enough that the writing reads over any picture. It stands
                    // in for the paper's lines, which would only add noise to a photo.
                    Image(picture, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(pictureVeil()))
                }
                val lines = if (mapVisible || picture != null) Modifier else Modifier.paper(kind.paper(), MaterialTheme.colorScheme.primary, rememberPaperScroll())
                Box(Modifier.fillMaxSize().then(lines)) {
                    LoadingCrossfade(ready == null) {
                        when {
                            ready == null -> Unit
                            mapVisible -> PinsMap(pinned, onPinClick = { editingItemId = it }, Modifier.fillMaxSize())
                            items.isEmpty() -> EmptyState(
                                icon = AppIcons.Checklist,
                                title = stringResource(R.string.feature_lists_empty_title),
                                body = stringResource(R.string.feature_lists_empty_body),
                                doodle = kind.doodle(),
                            )
                            ready.list.id in prefs.boardLists && !shopping -> BoardView(
                                items = items,
                                bottomSpace = if (barOpen) DsSpace.space8 else DsSpace.space96,
                                onCheck = { item, checked ->
                                    haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                    act(ListDetailAction.SetChecked(item.id, checked))
                                },
                                onEdit = { editingItemId = it },
                                onAddTo = {
                                    addSectionId = it
                                    adding = true
                                },
                                onMove = { itemId, headerId ->
                                    orderInSection(items, itemId, headerId)?.let { act(ListDetailAction.SetOrder(itemId, it)) }
                                },
                            )
                            else -> ItemList(
                                state = ready,
                                listState = listState,
                                // With the bar folded, the total moves to the foot of the list.
                                total = if (barOpen || shopping) null else totalText(items, ready.list.currency),
                                bottomSpace = if (barOpen || shopping) 8.dp else 88.dp,
                                showsChecked = !shopping && (ready.list.checkedPlacement != CheckedPlacement.HIDDEN || revealChecked),
                                onToggleChecked = { revealChecked = !revealChecked },
                                shopping = shopping,
                                offline = offline,
                                paper = kind.paper(),
                                rowPaper = paper,
                                seeThrough = picture != null,
                                showsAge = ready.list.showsAge && !shopping,
                                flashItemId = flashItemId,
                                onFinished = {
                                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                    cheers++
                                    scope.launch { snackbarHostState.showSnackbar(allDone) }
                                },
                                onAction = act,
                                onEdit = { editingItemId = it },
                                onAddToSection = {
                                    addSectionId = it
                                    adding = true
                                },
                                onOpenLink = onOpenLink,
                            )
                        }
                    }
                    InkBurst(cheers, Modifier.fillMaxSize())
                }
                }
            }
        }
    }

    pasted?.let { lines ->
        AlertDialog(
            onDismissRequest = { pasted = null },
            title = { Text(pluralStringResource(R.plurals.feature_lists_paste_title, lines.size, lines.size)) },
            text = { Text(stringResource(R.string.feature_lists_paste_text)) },
            confirmButton = {
                TextButton(onClick = {
                    pasted = null
                    draft = ""
                    revealNew = true
                    act(ListDetailAction.AddItems(lines, addSection?.id))
                }) { Text(pluralStringResource(R.plurals.feature_lists_paste_as_items, lines.size, lines.size)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    pasted = null
                    draft = lines.joinToString(" ").take(MAX_ITEM_LENGTH)
                }) { Text(stringResource(R.string.feature_lists_paste_as_one)) }
            },
        )
    }

    if (ready != null && editingItem != null) {
        ItemEditorSheet(
            item = editingItem,
            state = ready,
            snackbarHostState = snackbarHostState,
            onAction = act,
            onDismiss = { editingItemId = null },
            onTakePhoto = { onTakePhoto(editingItem.id) },
            onChoosePhoto = { onChoosePhoto(editingItem.id) },
            onPickPlace = {
                editingItemId = null
                placeItemId = editingItem.id
            },
            onOpenInMaps = { onOpenInMaps(editingItem) },
            onOpenLink = { editingItem.link?.let(onOpenLink) },
        )
    }

    ready?.photoViewer?.let { viewer ->
        PhotoDialog(
            image = viewer.image,
            isLoading = viewer.isLoading,
            description = stringResource(
                R.string.feature_lists_photo_description,
                items.firstOrNull { it.id == viewer.itemId }?.text.orEmpty(),
            ),
            onClose = { act(ListDetailAction.ClosePhoto) },
        )
    }
    ready?.receipt?.let { check ->
        ReceiptSheet(
            check = check,
            items = items,
            currency = ready.list.currency,
            onApply = { act(ListDetailAction.ApplyReceipt(it)) },
            onDismiss = { act(ListDetailAction.CloseReceipt) },
        )
    }
    ready?.voice?.audio?.let { audio ->
        PlayAudio(audio, onDone = { act(ListDetailAction.StopVoiceNote) })
    }

    when (dialog) {
        ListDialog.None -> Unit
        ListDialog.AddSection -> TextInputDialog(
            title = stringResource(R.string.feature_lists_add_section),
            label = stringResource(R.string.feature_lists_section_label),
            confirmLabel = stringResource(R.string.feature_lists_add_item),
            supportingText = stringResource(R.string.feature_lists_section_hint),
            onConfirm = {
                act(ListDetailAction.AddSection(it))
                closeDialog()
            },
            onDismiss = closeDialog,
        )
        ListDialog.ClearChecked -> ConfirmDialog(
            title = stringResource(R.string.feature_lists_clear_checked),
            text = stringResource(R.string.feature_lists_clear_checked_confirm_text),
            confirmLabel = stringResource(CoreR.string.core_ui_delete),
            onConfirm = {
                closeDialog()
                act(ListDetailAction.ClearChecked)
            },
            onDismiss = closeDialog,
        )
        ListDialog.UncheckAll -> ConfirmDialog(
            title = stringResource(R.string.feature_lists_uncheck_all),
            text = stringResource(R.string.feature_lists_uncheck_all_confirm_text),
            confirmLabel = stringResource(R.string.feature_lists_uncheck_all),
            onConfirm = {
                closeDialog()
                act(ListDetailAction.UncheckAll)
            },
            onDismiss = closeDialog,
        )
        ListDialog.Settings -> ready?.let { ListSettingsSheet(it, act, onDismiss = closeDialog) }
        ListDialog.CopyTo -> CopyToDialog(
            spaces = otherSpaces,
            onPick = { space ->
                closeDialog()
                act(ListDetailAction.CopyTo(space))
            },
            onDismiss = closeDialog,
        )
        ListDialog.DuplicateList -> ready?.let { state ->
            var keepTicks by rememberSaveable { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = closeDialog,
                title = { Text(stringResource(R.string.feature_lists_duplicate_list)) },
                text = {
                    SwitchRow(R.string.feature_lists_keep_ticks, R.string.feature_lists_keep_ticks_hint, keepTicks) { keepTicks = it }
                },
                confirmButton = {
                    TextButton(onClick = {
                        closeDialog()
                        act(ListDetailAction.DuplicateList("${state.list.name} (2)".take(MAX_LIST_NAME), keepTicks))
                    }) { Text(stringResource(R.string.feature_lists_duplicate)) }
                },
                dismissButton = { TextButton(onClick = closeDialog) { Text(stringResource(CoreR.string.core_ui_cancel)) } },
            )
        }
        ListDialog.ArchiveList -> ready?.let { state ->
            AlertDialog(
                onDismissRequest = closeDialog,
                title = { Text(stringResource(R.string.feature_lists_archive_list)) },
                text = { Text(stringResource(R.string.feature_lists_archive_list_text)) },
                confirmButton = {
                    TextButton(onClick = {
                        closeDialog()
                        act(ListDetailAction.ArchiveList)
                        onBack()
                    }) { Text(stringResource(R.string.feature_lists_archive_everyone)) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        closeDialog()
                        prefs.archivedLists = prefs.archivedLists + state.list.id
                        onBack()
                    }) { Text(stringResource(R.string.feature_lists_archive_me)) }
                },
            )
        }
        ListDialog.DeleteList -> ConfirmDialog(
            title = stringResource(R.string.feature_lists_delete_list),
            text = stringResource(R.string.feature_lists_delete_list_confirm_text),
            confirmLabel = stringResource(CoreR.string.core_ui_delete),
            onConfirm = {
                closeDialog()
                act(ListDetailAction.DeleteList)
            },
            onDismiss = closeDialog,
        )
    }
}

/** The user's other spaces, one tap each. */
@Composable
private fun CopyToDialog(spaces: List<Space>, onPick: (Space) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_lists_copy_to)) },
        text = {
            if (spaces.isEmpty()) {
                Text(stringResource(R.string.feature_lists_copy_no_spaces))
            } else {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    spaces.forEach { space ->
                        Text(
                            space.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onPick(space) }
                                .padding(vertical = DsSpace.space12),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.core_ui_cancel)) } },
    )
}

/** Scrolls just far enough for the row at [index] to be fully on screen. */
private suspend fun LazyListState.reveal(index: Int) {
    val info = layoutInfo
    val row = info.visibleItemsInfo.firstOrNull { it.index == index }
    when {
        row == null -> animateScrollToItem(index)
        row.offset + row.size > info.viewportEndOffset -> animateScrollBy((row.offset + row.size - info.viewportEndOffset).toFloat())
        row.offset < info.viewportStartOffset -> animateScrollBy((row.offset - info.viewportStartOffset).toFloat())
    }
}

@Composable
private fun totalText(items: List<ListItem>, currency: String): String? {
    val total = items.totalCents() ?: return null
    val left = items.filter { !it.isChecked }.totalCents() ?: 0
    val locale = LocalConfiguration.current.locales[0]
    return if (left == total) {
        stringResource(R.string.feature_lists_total, formatPrice(total, locale, currency))
    } else {
        stringResource(R.string.feature_lists_total_left, formatPrice(total, locale, currency), formatPrice(left, locale, currency))
    }
}

@Composable
private fun ItemList(
    state: ListDetailUiState.Ready,
    listState: LazyListState,
    showsChecked: Boolean,
    onToggleChecked: () -> Unit,
    total: String?,
    bottomSpace: Dp,
    onAction: (ListDetailAction) -> Unit,
    onEdit: (itemId: String) -> Unit,
    onAddToSection: (headerId: String) -> Unit,
    onOpenLink: (String) -> Unit,
    shopping: Boolean = false,
    offline: Boolean = false,
    paper: Paper = Paper.Ruled,
    /** The paper of the page, under each row. */
    rowPaper: Color = MaterialTheme.colorScheme.surface,
    /** A picture lies behind the page: rows let it show through, except while one is swiped away. */
    seeThrough: Boolean = false,
    /** Open items show how long they have waited. */
    showsAge: Boolean = false,
    flashItemId: String? = null,
    /** The last open item of a list worth a cheer was just checked here. */
    onFinished: () -> Unit = {},
) {
    val prefs = devicePrefs()
    val view = LocalView.current
    val folded = prefs.foldedSections
    val rows = (if (showsChecked) state.items else state.items.filter { !it.isChecked }).withoutFolded(folded)
    val countsDays = ListFeature.COUNTDOWN in state.list.features
    // The room above and below a row. The box to tick keeps its size, so a compact row is no harder to hit.
    val rowGap = when (prefs.density) {
        RowDensity.COMPACT -> DsSpace.space0
        RowDensity.NORMAL -> DsSpace.space4
        RowDensity.ROOMY -> DsSpace.space12
    }
    // Dragging only means something while the list is in the order people gave it, and not in the shop.
    val canDrag = state.list.sort == ListSort.MANUAL && !shopping
    val haptics = LocalHapticFeedback.current
    // The rows as they look during a drag. The stored order takes over once the drop is saved.
    var shown by remember(rows) { mutableStateOf(rows) }
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        // The deleted section below the rows is not a place to drop.
        if (to.index in shown.indices) {
            shown = shown.toMutableList().apply { add(to.index, removeAt(from.index)) }
            // A tick for every row the held one passes.
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
    val saveOrder = { rows: List<ListItem>, itemId: String ->
        orderAfterMove(rows, itemId)?.let { onAction(ListDetailAction.SetOrder(itemId, it)) }
    }
    val moveUpLabel = stringResource(R.string.feature_lists_move_up)
    val moveDownLabel = stringResource(R.string.feature_lists_move_down)
    val deleteLabel = stringResource(R.string.feature_lists_delete_item)

    // When the items were last looked at; a row ages no further while the screen is open.
    val now = remember(state.items) { System.currentTimeMillis() }
    // One clock for all the dust on the page. It runs only while something is old, and not on a phone with animations off.
    val still = rememberReducedMotion()
    val dusty = showsAge && rows.any { it.wear(now) > 0f }
    val dustClock = rememberEndlessMillis(moving = dusty && !still, step = Motion.DUST_FRAME)
    val dustMillis = if (still) null else { { dustClock.longValue } }
    // Plain paper has no lines under its rows either.
    val ruleColor = if (paper == Paper.Plain) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
    val marginColor = marginLineColor()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomSpace),
        // A page of ruled paper: a line on top, and the red margin from top to bottom.
        modifier = Modifier.fillMaxSize().drawBehind {
            val x = if (layoutDirection == LayoutDirection.Ltr) PageMargin.toPx() else size.width - PageMargin.toPx()
            drawLine(marginColor, Offset(x, 0f), Offset(x, size.height), DsSpace.borderWidth1.toPx())
            drawLine(ruleColor, Offset.Zero, Offset(size.width, 0f), DsSpace.borderWidth1.toPx())
        },
    ) {
        items(shown, key = { it.id }) { item ->
            ReorderableItem(reorderState, key = item.id) { isDragging ->
                val index = shown.indexOf(item)
                // Dragging needs a steady finger, so a screen reader gets the same move as two actions.
                val moveBy = { delta: Int ->
                    val to = index + delta
                    val canMove = to in shown.indices
                    if (canMove) saveOrder(shown.toMutableList().apply { add(to, removeAt(index)) }, item.id)
                    canMove
                }
                val rowModifier = Modifier
                    .ruledLine(ruleColor)
                    // A held row lifts off the page and follows the finger.
                    .then(
                        if (isDragging) {
                            Modifier.shadow(4.dp).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (canDrag) {
                            Modifier.longPressDraggableHandle(
                                // The row is in hand: a small knock says so.
                                onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onDragStopped = { saveOrder(shown, item.id) },
                            )
                        } else {
                            Modifier
                        },
                    )
                    .semantics {
                        customActions = listOfNotNull(
                            if (canDrag && index > 0) CustomAccessibilityAction(moveUpLabel) { moveBy(-1) } else null,
                            if (canDrag && index < shown.lastIndex) CustomAccessibilityAction(moveDownLabel) { moveBy(1) } else null,
                            // The swipe needs a steady finger, so a screen reader gets the delete as an action.
                            if (item.isHeader) null else CustomAccessibilityAction(deleteLabel) {
                                onAction(ListDetailAction.DeleteItem(item.id))
                                true
                            },
                        )
                    }
                if (item.isHeader) {
                    SectionRow(
                        item = item,
                        onClick = { onEdit(item.id) },
                        onAddHere = { onAddToSection(item.id) },
                        isDragging = isDragging,
                        modifier = rowModifier,
                        folded = item.id in folded,
                        onFold = { prefs.foldedSections = folded.with(item.id, item.id !in folded) },
                    )
                } else {
                    val check = { checked: Boolean ->
                        haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        // With a volume, the click also plays where the phone's touch sounds are off: the app has its own switch for it.
                        if (checked && prefs.tickSound) {
                            view.context.getSystemService(AudioManager::class.java)?.playSoundEffect(AudioManager.FX_KEY_CLICK, 1f)
                        }
                        if (checked && finishesList(state.items, item.id)) onFinished()
                        onAction(ListDetailAction.SetChecked(item.id, checked))
                    }
                    // What each swipe does is the person's choice in Settings; to the left it deletes unless they say otherwise.
                    val swipe = { action: SwipeAction ->
                        when (action) {
                            SwipeAction.DELETE -> onAction(ListDetailAction.DeleteItem(item.id))
                            SwipeAction.CHECK -> check(!item.isChecked)
                            SwipeAction.PIN -> onAction(ListDetailAction.SetPinned(item.id, !item.isPinned))
                            SwipeAction.EDIT -> onEdit(item.id)
                            SwipeAction.NONE -> Unit
                        }
                    }
                    // The box springs back while the row leaves, so a row brought back by Undo starts from rest.
                    val dismiss = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.EndToStart -> swipe(prefs.swipeLeft)
                                SwipeToDismissBoxValue.StartToEnd -> swipe(prefs.swipeRight)
                                SwipeToDismissBoxValue.Settled -> Unit
                            }
                            false
                        },
                    )
                    // A knock when the swipe has gone far enough to act on release, so the finger knows.
                    val armed = dismiss.targetValue != SwipeToDismissBoxValue.Settled
                    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
                    SwipeToDismissBox(
                        state = dismiss,
                        enableDismissFromStartToEnd = prefs.swipeRight != SwipeAction.NONE,
                        enableDismissFromEndToStart = prefs.swipeLeft != SwipeAction.NONE,
                        gesturesEnabled = !isDragging,
                        backgroundContent = {
                            when (dismiss.dismissDirection) {
                                SwipeToDismissBoxValue.EndToStart -> SwipeBackground(prefs.swipeLeft, Alignment.CenterEnd)
                                SwipeToDismissBoxValue.StartToEnd -> SwipeBackground(prefs.swipeRight, Alignment.CenterStart)
                                SwipeToDismissBoxValue.Settled -> Unit
                            }
                        },
                    ) {
                        ItemRow(
                            item = item,
                            currency = state.list.currency,
                            showsClaim = !state.hidesClaims,
                            canClaim = !state.hidesClaims && ListFeature.CLAIM in state.list.features,
                            onClaim = { onAction(ListDetailAction.SetClaimed(item.id, it)) },
                            showsVotes = ListFeature.VOTE in state.list.features,
                            onVote = { up ->
                                haptics.performHapticFeedback(if (up == null) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                                onAction(ListDetailAction.Vote(item.id, up))
                            },
                            isPhotoBusy = item.id in state.photoBusyItemIds,
                            onCheckedChange = check,
                            onClick = if (shopping) { { check(!item.isChecked) } } else { { onEdit(item.id) } },
                            onLinkClick = { item.link?.let(onOpenLink) },
                            onPhotoClick = { onAction(ListDetailAction.OpenPhoto(item.id)) },
                            isVoicePlaying = state.voice?.itemId == item.id,
                            onVoiceClick = {
                                onAction(
                                    if (state.voice?.itemId == item.id) ListDetailAction.StopVoiceNote else ListDetailAction.PlayVoiceNote(item.id),
                                )
                            },
                            isDragging = isDragging,
                            shopping = shopping,
                            showsPending = offline,
                            currentUserId = state.currentUserId,
                            memberPhotos = state.memberPhotos,
                            isFlashing = item.id == flashItemId,
                            wear = if (showsAge) item.wear(now) else 0f,
                            dustMillis = dustMillis,
                            now = now,
                            rowGap = rowGap,
                            countsDays = countsDays,
                            modifier = rowModifier.background(
                                if (seeThrough && dismiss.dismissDirection == SwipeToDismissBoxValue.Settled) Color.Transparent else rowPaper,
                            ),
                        )
                    }
                }
            }
        }
        if (total != null) {
            item(key = "total") {
                Text(
                    total,
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    modifier = Modifier
                        .padding(start = PageMargin + MarginGap, end = DsSpace.space12, top = DsSpace.space12)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        val checkedCount = state.items.count { it.isChecked }
        if (state.list.checkedPlacement == CheckedPlacement.HIDDEN && checkedCount > 0) {
            item(key = "checked") {
                Row(
                    Modifier.fillMaxWidth().padding(start = PageMargin + MarginGap, end = DsSpace.space12, top = DsSpace.space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Detail(pluralStringResource(R.plurals.feature_lists_checked_count, checkedCount, checkedCount), Modifier.weight(1f))
                    TextButton(onClick = onToggleChecked) {
                        Text(stringResource(if (showsChecked) R.string.feature_lists_hide_checked else R.string.feature_lists_show_checked))
                    }
                }
            }
        }
        if (state.deletedItems.isNotEmpty()) {
            item(key = "deleted") {
                Text(
                    stringResource(R.string.feature_lists_deleted_section),
                    modifier = Modifier
                        .padding(start = PageMargin + MarginGap, top = DsSpace.space24, end = DsSpace.space12, bottom = DsSpace.space4)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(state.deletedItems, key = { it.id }) { item ->
                DeletedRow(
                    item = item,
                    keepDeletedSeconds = state.list.keepDeletedSeconds,
                    onRestore = { onAction(ListDetailAction.RestoreItem(item.id)) },
                    onDelete = { onAction(ListDetailAction.DeleteItem(item.id)) },
                    modifier = Modifier.ruledLine(ruleColor),
                )
            }
        }
        val archived = state.archivedItems.filter { it.isHeader }.sortedBy { it.sortKey }
        if (archived.isNotEmpty()) {
            item(key = "archived") {
                Text(
                    stringResource(R.string.feature_lists_archived_sections),
                    modifier = Modifier
                        .padding(start = PageMargin + MarginGap, top = DsSpace.space24, end = DsSpace.space12, bottom = DsSpace.space4)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(archived, key = { it.id }) { header ->
                Row(
                    Modifier.ruledLine(ruleColor).fillMaxWidth().padding(start = PageMargin + MarginGap, end = DsSpace.space4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        header.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onAction(ListDetailAction.ArchiveSection(header.id, archived = false)) }) {
                        AppIcon(AppIcons.Unarchive, stringResource(R.string.feature_lists_unarchive_section, header.text))
                    }
                }
            }
        }
    }
}

/** What shows behind a row while it is swiped: the sign of what letting go will do. */
@Composable
private fun SwipeBackground(action: SwipeAction, alignment: Alignment) {
    val (icon, deletes) = when (action) {
        SwipeAction.DELETE -> AppIcons.Delete to true
        SwipeAction.CHECK -> AppIcons.Check to false
        SwipeAction.PIN -> AppIcons.Pin to false
        SwipeAction.EDIT -> AppIcons.Edit to false
        SwipeAction.NONE -> return
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(if (deletes) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = DsSpace.space20),
        contentAlignment = alignment,
    ) {
        AppIcon(icon, null, tint = if (deletes) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** A deleted item waiting at the bottom of the list, with the way back and the way out. */
@Composable
private fun DeletedRow(
    item: ListItem,
    keepDeletedSeconds: Long,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(start = PageMargin + MarginGap, top = DsSpace.space4, bottom = DsSpace.space4, end = DsSpace.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.text,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = TextDecoration.LineThrough,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            item.deletedAtMillis?.takeIf { keepDeletedSeconds > 0 }?.let { deletedAt ->
                val gone = DateUtils.getRelativeTimeSpanString(
                    deletedAt + keepDeletedSeconds * 1000,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                )
                // shortcut: "In 3 days" is lower-cased to sit mid-sentence, which is right for Greek and
                // English. Check this when a third language is added.
                Detail(stringResource(R.string.feature_lists_removed_for_good, gone.toString().replaceFirstChar { it.lowercase() }))
            }
        }
        IconButton(onClick = onRestore) {
            AppIcon(AppIcons.Restore, stringResource(R.string.feature_lists_restore_item, item.text))
        }
        IconButton(onClick = onDelete) {
            AppIcon(
                AppIcons.Delete,
                stringResource(R.string.feature_lists_delete_for_good, item.text),
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** A section heading. The plus sends new items to this section. */
@Composable
private fun SectionRow(
    item: ListItem,
    onClick: () -> Unit,
    onAddHere: () -> Unit,
    isDragging: Boolean,
    modifier: Modifier = Modifier,
    /** The items under the heading are hidden on this phone. */
    folded: Boolean = false,
    onFold: () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.feature_lists_edit_section), onClick = onClick)
            // Starts where the item texts start, right of the margin line.
            .padding(start = PageMargin + MarginGap, top = DsSpace.space8, end = DsSpace.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            item.text,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onFold) {
            AppIcon(
                if (folded) AppIcons.ExpandMore else AppIcons.ExpandLess,
                stringResource(if (folded) R.string.feature_lists_unfold_section else R.string.feature_lists_fold_section, item.text),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        IconButton(onClick = onAddHere) {
            AppIcon(
                AppIcons.Add,
                stringResource(R.string.feature_lists_add_to_section, item.text),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        DragMark(isDragging)
    }
}

/** The handle of a row, shown only while the row is held. */
@Composable
private fun DragMark(isDragging: Boolean) {
    if (isDragging) AppIcon(AppIcons.DragHandle, null, Modifier.padding(start = DsSpace.space8), MaterialTheme.colorScheme.outline)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemRow(
    item: ListItem,
    currency: String,
    showsClaim: Boolean,
    /** The list uses "I'll take this", so a free item offers it on the row. */
    canClaim: Boolean,
    onClaim: (Boolean) -> Unit,
    showsVotes: Boolean,
    onVote: (up: Boolean?) -> Unit,
    isPhotoBusy: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLinkClick: () -> Unit,
    onPhotoClick: () -> Unit,
    isVoicePlaying: Boolean,
    onVoiceClick: () -> Unit,
    isDragging: Boolean,
    modifier: Modifier = Modifier,
    /** In the shop: a taller row with bigger words, and the small print left out. */
    shopping: Boolean = false,
    /** Marks a change that waits on this phone. Only while offline: online it is on its way anyway. */
    showsPending: Boolean = false,
    currentUserId: String = "",
    memberPhotos: Map<String, ImageData> = emptyMap(),
    isFlashing: Boolean = false,
    /** How long the item has waited, from 0 (new) to 1 (as old as it gets). */
    wear: Float = 0f,
    /** The clock the dust in the air over an old item moves by. Null on a phone with animations off. */
    dustMillis: (() -> Long)? = null,
    now: Long = 0L,
    /** The room above and below the row: compact, normal or roomy. */
    rowGap: Dp = DsSpace.space4,
    /** The list counts days: a due day reads as days left or days since, and is never late. */
    countsDays: Boolean = false,
) {
    // A found row lights up and fades back to the paper.
    val flash by animateColorAsState(
        if (isFlashing) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        tween(if (isFlashing) 0 else FLASH_MILLIS),
        label = "flash",
    )
    // What the yellowing and the dust say, for a screen reader.
    val waited = ((now - item.waitingSinceMillis) / MILLIS_PER_DAY).toInt()
    val waiting = pluralStringResource(R.plurals.feature_lists_waiting, waited, waited)
    Row(
        modifier
            .fillMaxWidth()
            .aged(wear, item.id.hashCode(), MaterialTheme.colorScheme, dustMillis)
            .then(if (wear > 0f) Modifier.semantics { stateDescription = waiting } else Modifier)
            .background(flash)
            // In the shop the row itself is the box to tick; the checkbox inside says what it is.
            .clickable(onClickLabel = if (shopping) null else stringResource(R.string.feature_lists_edit_item), onClick = onClick)
            .then(if (shopping) Modifier.heightIn(min = 64.dp) else Modifier)
            .padding(start = DsSpace.space4, top = rowGap, bottom = rowGap, end = DsSpace.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.isChecked,
            onCheckedChange = onCheckedChange,
            // Without this a screen reader announces a checkbox with no name.
            modifier = Modifier.semantics { contentDescription = item.text },
        )
        Column(Modifier.weight(1f).padding(start = MarginGap, end = DsSpace.space4)) {
            StruckText(
                if (item.quantity > 1) "${item.quantity} × ${item.text}" else item.text,
                struck = item.isChecked,
                // In the shop the words are read at arm's length: the size of a heading, in the hand of the body.
                style = if (shopping) {
                    MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize)
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            if (!shopping) item.note?.let { Detail(it) }
            val locale = LocalConfiguration.current.locales[0]
            val dueDay = item.dueDay
            val today = LocalDate.now().toEpochDay()
            val isOverdue = !countsDays && !item.isChecked && dueDay != null && dueDay < today
            val progress = item.progress?.takeIf { !item.isChecked && !shopping }
            val facts = if (shopping) emptyList() else listOfNotNull(
                item.priceCents?.let { formatPrice(it * item.quantity, locale, currency) },
                if (countsDays) item.countdownDay(today)?.let { day ->
                    val days = (day - today).toInt()
                    val count = when {
                        days == 0 -> stringResource(R.string.feature_lists_count_today)
                        days > 0 -> pluralStringResource(R.plurals.feature_lists_count_left, days, days)
                        else -> pluralStringResource(R.plurals.feature_lists_count_since, -days, -days)
                    }
                    "$count · ${formatDay(day, locale)}"
                } else dueDay?.let {
                    stringResource(if (isOverdue) R.string.feature_lists_overdue else R.string.feature_lists_due, formatDay(it, locale))
                },
                item.repeat?.let { stringResource(it.label()) },
                progress?.let { stringResource(R.string.feature_lists_progress_value, it) },
            )
            if (facts.isNotEmpty()) {
                Detail(
                    facts.joinToString(" · "),
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                )
            }
            progress?.let {
                // Decoration: the words above say the same number.
                LinearProgressIndicator(progress = { it / 100f }, modifier = Modifier.padding(top = DsSpace.space4).fillMaxWidth(0.5f).clearAndSetSemantics {})
            }
            if (!shopping) item.location?.let { location ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(AppIcons.Location, null, Modifier.size(DsSpace.sizeIconSm), MaterialTheme.colorScheme.primary)
                    Detail(location.name ?: stringResource(R.string.feature_lists_pinned_place), Modifier.padding(start = DsSpace.space4))
                }
            }
            // What the members say about the item: their votes, and who takes it.
            val takenBy = item.claimedByName?.takeIf { showsClaim && !shopping }
            val votes = showsVotes && !shopping && !item.isChecked
            if (votes || takenBy != null) {
                FlowRow(Modifier.padding(top = DsSpace.space4), horizontalArrangement = Arrangement.spacedBy(DsSpace.space8)) {
                    if (votes) VoteButtons(item, currentUserId, onVote, Modifier.align(Alignment.CenterVertically))
                    takenBy?.let { name ->
                        ClaimChip(
                            name = name,
                            seed = (item.claimedById ?: name).hashCode(),
                            photo = memberPhotos[item.claimedById],
                            onFree = if (item.claimedById == currentUserId) { { onClaim(false) } } else null,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
            }
        }
        if (item.isPinned && !item.isChecked && !shopping) {
            AppIcon(AppIcons.Pin, stringResource(R.string.feature_lists_pinned), Modifier.size(DsSpace.sizeIconSm), MaterialTheme.colorScheme.primary)
        }
        if (!shopping && !item.isChecked && currentUserId in item.watchedBy) {
            AppIcon(
                AppIcons.Notifications,
                stringResource(R.string.feature_lists_watching),
                Modifier.size(DsSpace.sizeIconSm),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showsPending && item.isPending) {
            AppIcon(AppIcons.CloudOff, stringResource(R.string.feature_lists_not_sent), Modifier.size(DsSpace.sizeIconSm), MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Whose hand the row is in: the one who checked it, else the one who added it. Not one's own.
        val stampId = if (item.isChecked) item.checkedById else item.createdById
        val stampName = if (item.isChecked) item.checkedByName else item.createdByName
        if (!shopping && stampId != null && stampId != currentUserId && stampName != null) {
            PersonStamp(
                name = stampName,
                seed = stampId.hashCode(),
                description = stringResource(if (item.isChecked) R.string.feature_lists_checked_by else R.string.feature_lists_added_by, stampName),
                modifier = Modifier.padding(horizontal = DsSpace.space4),
                photo = memberPhotos[stampId],
            )
        }
        if (canClaim && !shopping && !item.isChecked && item.claimedById == null) {
            IconButton(onClick = { onClaim(true) }) {
                AppIcon(
                    AppIcons.Hand,
                    stringResource(R.string.feature_lists_take_item, item.text),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (item.link != null && !shopping) {
            IconButton(onClick = onLinkClick) {
                AppIcon(
                    AppIcons.Link,
                    stringResource(R.string.feature_lists_open_link_for, item.text),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (item.voiceSeconds != null && !shopping) {
            IconButton(onClick = onVoiceClick) {
                if (isVoicePlaying) {
                    AppIcon(AppIcons.Stop, stringResource(R.string.feature_lists_stop_voice), tint = MaterialTheme.colorScheme.primary)
                } else {
                    AppIcon(
                        AppIcons.Play,
                        stringResource(R.string.feature_lists_play_voice, item.text),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        val thumbnail = rememberBitmap(item.thumbnail)
        when {
            isPhotoBusy -> CircularProgressIndicator(Modifier.size(DsSpace.sizeIconLg), strokeWidth = DsSpace.borderWidth2)
            thumbnail != null -> Image(
                bitmap = thumbnail,
                contentDescription = stringResource(R.string.feature_lists_photo_description, item.text),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(DsSpace.sizeTargetTouch)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = stringResource(R.string.feature_lists_view_photo), onClick = onPhotoClick),
            )
            // Holds the room while the photo is decoded, so the row does not grow a moment later.
            item.thumbnail != null -> Spacer(Modifier.size(DsSpace.space48))
        }
        DragMark(isDragging)
    }
}

/** Item text that a pen strikes through when [struck], from left to right, and clears again when not. */
@Composable
private fun StruckText(text: String, struck: Boolean, style: TextStyle, color: Color) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // Quick, as a tick is made many times a day.
    val stroke by animateFloatAsState(if (struck) 1f else 0f, tween(Motion.LONG), label = "strike")
    val pen = remember { Path() }
    Text(
        text,
        style = style,
        color = color,
        onTextLayout = { layout = it },
        modifier = Modifier.drawWithContent {
            drawContent()
            val lines = layout ?: return@drawWithContent
            if (stroke == 0f) return@drawWithContent
            // One stroke per line of text, each drawn as far as the pen has got. A hand does not rule a
            // straight line: each stroke leans and bends a little, its own way for each text.
            val bend = 1.5.dp.toPx()
            for (line in 0 until lines.lineCount) {
                val y = (lines.getLineTop(line) + lines.getLineBottom(line)) / 2
                val from = lines.getLineLeft(line)
                val length = lines.getLineRight(line) - from
                val lean = if ((text.hashCode() + line) % 2 == 0) bend else -bend
                pen.rewind()
                pen.moveTo(from, y + lean)
                pen.cubicTo(from + length / 3, y - lean, from + length * 2 / 3, y + lean, from + length, y - lean / 2)
                clipRect(right = from + length * stroke + bend) { drawPath(pen, color, style = Stroke(bend, cap = StrokeCap.Round)) }
            }
        },
    )
}

/** The foot of the list in the shop: what is left to pay, the receipt at the till, and the way out. */
@Composable
private fun ShoppingBar(total: String?, onCheckReceipt: () -> Unit, onDone: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .pageWidth()
                .padding(horizontal = DsSpace.space16, vertical = DsSpace.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                total ?: stringResource(R.string.feature_lists_shopping_mode),
                style = MaterialTheme.typography.labelLarge.tabular(),
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onClick = onCheckReceipt) {
                AppIcon(AppIcons.Camera, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.feature_lists_receipt_short))
            }
            TextButton(onClick = onDone) { Text(stringResource(R.string.feature_lists_done_shopping)) }
        }
    }
}

@Composable
private fun Detail(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    style: TextStyle = MaterialTheme.typography.bodySmall,
) {
    Text(
        text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun AddItemBar(
    text: String,
    /** Puts the cursor in the field as the bar appears, so typing can start at once. */
    autoFocus: Boolean,
    onTextChange: (String) -> Unit,
    /** Several lines were pasted: these are them, as item texts. */
    onPaste: (List<String>) -> Unit,
    /** Earlier texts that match [text]. A tap adds one as an item. */
    suggestions: List<String>,
    total: String?,
    /** The headings of the list. One chip each says where the next item goes. */
    sections: List<ListItem>,
    /** The heading that takes the next item. Null puts it above the first heading, in no section. */
    sectionId: String?,
    onPickSection: (String?) -> Unit,
    onAdd: (String) -> Unit,
) {
    val sectionName = sections.firstOrNull { it.id == sectionId }?.text
    val add = {
        if (text.isNotBlank()) {
            onAdd(text)
            onTextChange("")
        }
    }
    val focusRequester = remember { FocusRequester() }
    // Choosing a section moves the focus here, which reads out the new label and opens the keyboard.
    // Not after a rotation: the section was chosen earlier.
    var focusedFor by rememberSaveable { mutableStateOf(sectionName) }
    LaunchedEffect(Unit) { if (autoFocus) focusRequester.requestFocus() }
    LaunchedEffect(sectionName) {
        if (sectionName != null && sectionName != focusedFor) focusRequester.requestFocus()
        focusedFor = sectionName
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier
                // Keeps the field above the keyboard and the gesture bar.
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .pageWidth()
                .padding(horizontal = DsSpace.space12, vertical = DsSpace.space8),
        ) {
            if (total != null) {
                Text(
                    total,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .padding(start = DsSpace.space4, bottom = DsSpace.space8)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (suggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(DsSpace.space8), modifier = Modifier.padding(bottom = DsSpace.space4)) {
                    items(suggestions, key = { it }) { suggestion ->
                        SuggestionChip(
                            onClick = {
                                onAdd(suggestion)
                                onTextChange("")
                            },
                            label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            // Material's chip border is the faint ruled-line blue; the edge of a control needs the outline.
                            border = SuggestionChipDefaults.suggestionChipBorder(enabled = true, borderColor = MaterialTheme.colorScheme.outline),
                        )
                    }
                }
            }
            if (sections.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.space8),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = DsSpace.space4),
                ) {
                    // Tells these chips from the suggestions above them, which add an item at a tap.
                    item {
                        Text(
                            stringResource(R.string.feature_lists_add_to),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = DsSpace.space4),
                        )
                    }
                    items(sections, key = { it.id }) { section ->
                        val isTarget = section.id == sectionId
                        FilterChip(
                            selected = isTarget,
                            // A second tap takes the item out of the section again.
                            onClick = { onPickSection(section.id.takeUnless { isTarget }) },
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = isTarget, borderColor = MaterialTheme.colorScheme.outline),
                            label = { Text(section.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = if (isTarget) {
                                { AppIcon(AppIcons.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { typed ->
                        // A pasted list of lines is offered as several items. One line is just text.
                        // shortcut: a single-line field may drop the line breaks before this is called; then a paste
                        // lands as one item and the question never shows. Switch to BasicTextField with an input
                        // transformation if that is what happens on a phone.
                        val lines = if ('\n' in typed) pastedLines(typed) else emptyList()
                        if (lines.size > 1) onPaste(lines) else onTextChange(typed.replace('\n', ' ').take(MAX_ITEM_LENGTH))
                    },
                    label = {
                        Text(
                            if (sectionName == null) {
                                stringResource(R.string.feature_lists_add_item_hint)
                            } else {
                                stringResource(R.string.feature_lists_add_to_section, sectionName)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    // The keyboard stays open, so a whole shopping list can be typed in one go.
                    keyboardActions = KeyboardActions(onSend = { add() }),
                    supportingText = if (text.length < MAX_ITEM_LENGTH) {
                        null
                    } else {
                        { Text(stringResource(CoreR.string.core_ui_at_limit, MAX_ITEM_LENGTH)) }
                    },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                )
                // Never greyed out: with nothing typed yet it puts the cursor in the field.
                FilledIconButton(
                    onClick = { if (text.isBlank()) focusRequester.requestFocus() else add() },
                    modifier = Modifier.padding(start = DsSpace.space8),
                ) {
                    AppIcon(AppIcons.Add, stringResource(R.string.feature_lists_add_item))
                }
            }
        }
    }
}

/** Every way to send the list somewhere else, behind one button. Without the button, the list menu opens the choices. */
@Composable
private fun ShareMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    showButton: Boolean,
    onShareText: () -> Unit,
    onSharePdf: () -> Unit,
    onPrintStrip: () -> Unit,
    onScanStrip: () -> Unit,
    onCopyTo: () -> Unit,
    onCopyLink: () -> Unit = {},
) {
    Box {
        if (showButton) {
            IconButton(onClick = { onExpandedChange(true) }) {
                AppIcon(AppIcons.Share, stringResource(R.string.feature_lists_share))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            listOf(
                Triple(R.string.feature_lists_share_text, AppIcons.Notes, onShareText),
                Triple(R.string.feature_lists_share_pdf, AppIcons.PictureAsPdf, onSharePdf),
                Triple(R.string.feature_lists_copy_to, AppIcons.ContentCopy, onCopyTo),
                Triple(R.string.feature_lists_copy_link, AppIcons.Link, onCopyLink),
                null,
                Triple(R.string.feature_lists_print_strip, AppIcons.Print, onPrintStrip),
                Triple(R.string.feature_lists_scan_strip, AppIcons.QrCodeScanner, onScanStrip),
            ).forEach { entry ->
                // Paper mode is set apart by a line: it is a round trip, not a way to send the list.
                val (label, icon, onClick) = entry ?: return@forEach HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { AppIcon(icon, null) },
                    onClick = {
                        onExpandedChange(false)
                        onClick()
                    },
                )
            }
        }
    }
}

@Composable
private fun ListMenu(
    hasCheckedItems: Boolean,
    /** False hides the trip: the list counts nothing, or the space was told not long ago. */
    canGoShopping: Boolean,
    onGoShopping: () -> Unit,
    /** Null when the top bar has room for the Share button itself. */
    onShare: (() -> Unit)?,
    onPinToHome: (() -> Unit)?,
    /** Null on a list that counts nothing: there is no till to check against. */
    onCheckReceipt: (() -> Unit)?,
    onSelect: (ListDialog) -> Unit,
    /** Null when the launcher cannot take a shortcut on request. */
    onPinShortcut: (() -> Unit)? = null,
    /** The list shows as a board, a column per section. */
    isBoard: Boolean = false,
    onToggleBoard: () -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val select = { target: ListDialog ->
        expanded = false
        onSelect(target)
    }
    Box {
        IconButton(onClick = { expanded = true }) {
            AppIcon(AppIcons.MoreVert, stringResource(CoreR.string.core_ui_more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.feature_lists_add_section)) },
                leadingIcon = { AppIcon(AppIcons.Add, null) },
                onClick = { select(ListDialog.AddSection) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (isBoard) R.string.feature_lists_show_as_list else R.string.feature_lists_show_as_board)) },
                leadingIcon = { AppIcon(if (isBoard) AppIcons.Checklist else AppIcons.Board, null) },
                onClick = {
                    expanded = false
                    onToggleBoard()
                },
            )
            // A line on each side of the middle group, but only while it has something in it.
            val hasMiddle = canGoShopping || hasCheckedItems || onCheckReceipt != null
            if (hasMiddle) HorizontalDivider()
            if (onCheckReceipt != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_check_receipt)) },
                    leadingIcon = { AppIcon(AppIcons.Camera, null) },
                    onClick = {
                        expanded = false
                        onCheckReceipt()
                    },
                )
            }
            if (canGoShopping) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_go_shopping)) },
                    leadingIcon = { AppIcon(AppIcons.ShoppingCart, null) },
                    onClick = {
                        expanded = false
                        onGoShopping()
                    },
                )
            }
            if (hasCheckedItems) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_uncheck_all)) },
                    leadingIcon = { AppIcon(AppIcons.Refresh, null) },
                    onClick = { select(ListDialog.UncheckAll) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_clear_checked)) },
                    leadingIcon = { AppIcon(AppIcons.DeleteSweep, null) },
                    onClick = { select(ListDialog.ClearChecked) },
                )
            }
            if (hasMiddle) HorizontalDivider()
            if (onShare != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_share)) },
                    leadingIcon = { AppIcon(AppIcons.Share, null) },
                    onClick = {
                        expanded = false
                        onShare()
                    },
                )
            }
            if (onPinToHome != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_add_to_home)) },
                    leadingIcon = { AppIcon(AppIcons.Widgets, null) },
                    onClick = {
                        expanded = false
                        onPinToHome()
                    },
                )
            }
            if (onPinShortcut != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_lists_add_shortcut)) },
                    leadingIcon = { AppIcon(AppIcons.OpenInNew, null) },
                    onClick = {
                        expanded = false
                        onPinShortcut()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.feature_lists_duplicate_list)) },
                leadingIcon = { AppIcon(AppIcons.ContentCopy, null) },
                onClick = { select(ListDialog.DuplicateList) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.feature_lists_archive_list)) },
                leadingIcon = { AppIcon(AppIcons.Archive, null) },
                onClick = { select(ListDialog.ArchiveList) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.feature_lists_list_settings)) },
                leadingIcon = { AppIcon(AppIcons.Settings, null) },
                onClick = { select(ListDialog.Settings) },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.feature_lists_delete_list)) },
                leadingIcon = { AppIcon(AppIcons.Delete, null) },
                colors = destructiveMenuItemColors(),
                onClick = { select(ListDialog.DeleteList) },
            )
        }
    }
}

/** How long deleted items stay, as the choices in the list settings, in seconds. */
private val KeepDeletedChoices = listOf(
    0L to R.string.feature_lists_keep_none,
    3_600L to R.string.feature_lists_keep_hour,
    86_400L to R.string.feature_lists_keep_day,
    7 * 86_400L to R.string.feature_lists_keep_week,
    30 * 86_400L to R.string.feature_lists_keep_month,
    KEEP_DELETED_FOREVER to R.string.feature_lists_keep_forever,
)

private val ClearCheckedChoices = listOf(
    0L to R.string.feature_lists_clear_never,
    86_400L to R.string.feature_lists_clear_day,
    7 * 86_400L to R.string.feature_lists_clear_week,
)

private val CheckedChoices = listOf(
    CheckedPlacement.BOTTOM to R.string.feature_lists_checked_bottom,
    CheckedPlacement.IN_PLACE to R.string.feature_lists_checked_in_place,
    CheckedPlacement.HIDDEN to R.string.feature_lists_checked_hidden,
)

private val SortChoices = listOf(
    ListSort.MANUAL to R.string.feature_lists_sort_manual,
    ListSort.ALPHABETICAL to R.string.feature_lists_sort_alpha,
    ListSort.DUE_DATE to R.string.feature_lists_sort_due,
    ListSort.VOTES to R.string.feature_lists_sort_votes,
    ListSort.NEWEST to R.string.feature_lists_sort_newest,
    ListSort.PERSON to R.string.feature_lists_sort_person,
)

// shortcut: the currencies people here pay in. Add a code when someone asks for another one.
private val Currencies = listOf("EUR", "USD", "GBP", "CHF")

private fun ListFeature.label(): Int = when (this) {
    ListFeature.QUANTITY -> R.string.feature_lists_feature_quantity
    ListFeature.PRICE -> R.string.feature_lists_feature_price
    ListFeature.LINK -> R.string.feature_lists_feature_link
    ListFeature.DUE_DATE -> R.string.feature_lists_feature_due
    ListFeature.PLACE -> R.string.feature_lists_feature_place
    ListFeature.PHOTO -> R.string.feature_lists_feature_photo
    ListFeature.VOICE -> R.string.feature_lists_feature_voice
    ListFeature.CLAIM -> R.string.feature_lists_feature_claim
    ListFeature.VOTE -> R.string.feature_lists_feature_vote
    ListFeature.COUNTDOWN -> R.string.feature_lists_feature_countdown
}

/** Each choice is saved as soon as it is tapped, so the sheet needs no Save button. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListSettingsSheet(state: ListDetailUiState.Ready, onAction: (ListDetailAction) -> Unit, onDismiss: () -> Unit) {
    val list = state.list
    val locale = LocalConfiguration.current.locales[0]
    val save = { changed: SharedList -> onAction(ListDetailAction.UpdateSettings(changed)) }
    ModalBottomSheet(onDismissRequest = onDismiss, shape = TornPaper, containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = DsSpace.space16)) {
            Text(
                stringResource(R.string.feature_lists_list_settings),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = DsSpace.space24).semantics { heading() },
            )
            var renaming by rememberSaveable { mutableStateOf(false) }
            SettingRow(
                title = stringResource(R.string.feature_lists_name_and_icon),
                value = list.name,
                trailingIcon = AppIcons.Edit,
                onClick = { renaming = true },
                contentPadding = PaddingValues(horizontal = DsSpace.space24, vertical = DsSpace.space12),
            )
            if (renaming) {
                ListEditorDialog(
                    title = stringResource(R.string.feature_lists_edit_list),
                    confirmLabel = stringResource(CoreR.string.core_ui_save),
                    initialName = list.name,
                    initialEmoji = list.emoji,
                    onConfirm = { name, emoji, _ ->
                        onAction(ListDetailAction.UpdateList(name, emoji))
                        renaming = false
                    },
                    onDismiss = { renaming = false },
                )
            }
            SettingTitle(stringResource(R.string.feature_lists_background))
            Detail(stringResource(R.string.feature_lists_background_hint), Modifier.padding(start = DsSpace.space24, end = DsSpace.space24, bottom = DsSpace.space8))
            val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) onAction(ListDetailAction.SetBackgroundPicture(uri.toString()))
            }
            FlowRow(
                Modifier.padding(horizontal = DsSpace.space24).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.space8),
                verticalArrangement = Arrangement.spacedBy(DsSpace.space8),
            ) {
                PageSwatch(null, stringResource(R.string.feature_lists_background_paper), list.backgroundColor == null && !list.hasPicture) {
                    onAction(ListDetailAction.SetBackgroundColor(null))
                }
                ChatColors.forEachIndexed { index, color ->
                    PageSwatch(color, stringResource(ColorNames[index]), list.backgroundColor == color && !list.hasPicture) {
                        onAction(ListDetailAction.SetBackgroundColor(color))
                    }
                }
                // Picks a new picture each time, also when the list has one.
                PageSwatch(null, stringResource(R.string.feature_lists_background_picture), list.hasPicture, icon = AppIcons.Image) {
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            SwitchRow(R.string.feature_lists_aging, R.string.feature_lists_aging_hint, list.showsAge) {
                onAction(ListDetailAction.SetShowsAge(it))
            }
            SettingTitle(stringResource(CoreR.string.core_ui_list_kind))
            FlowRow(Modifier.padding(horizontal = DsSpace.space24), horizontalArrangement = Arrangement.spacedBy(DsSpace.space8)) {
                ListKind.entries.forEach { kind ->
                    val isKind = list.features == kind.features
                    FilterChip(
                        selected = isKind,
                        onClick = { save(list.withFeatures(kind.features)) },
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = isKind, borderColor = MaterialTheme.colorScheme.outline),
                        label = { Text(stringResource(kind.label())) },
                    )
                }
            }
            SettingTitle(stringResource(R.string.feature_lists_features))
            FlowRow(Modifier.padding(horizontal = DsSpace.space24), horizontalArrangement = Arrangement.spacedBy(DsSpace.space8)) {
                ListFeature.entries.forEach { feature ->
                    val isOn = feature in list.features
                    FilterChip(
                        selected = isOn,
                        onClick = { save(list.withFeatures(if (isOn) list.features - feature else list.features + feature)) },
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = isOn, borderColor = MaterialTheme.colorScheme.outline),
                        label = { Text(stringResource(feature.label())) },
                        leadingIcon = if (isOn) {
                            { AppIcon(AppIcons.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                        } else {
                            null
                        },
                    )
                }
            }
            Choices(stringResource(R.string.feature_lists_checked_items), CheckedChoices.labelled(), list.checkedPlacement) {
                save(list.copy(checkedPlacement = it))
            }
            Choices(stringResource(R.string.feature_lists_clear_checked_auto), ClearCheckedChoices.labelled(), list.clearCheckedSeconds) {
                save(list.copy(clearCheckedSeconds = it))
            }
            // Only a list that votes can be ordered by its votes.
            val sorts = SortChoices.filter { it.first != ListSort.VOTES || ListFeature.VOTE in list.features }
            Choices(stringResource(R.string.feature_lists_sort), sorts.labelled(), list.sort) { save(list.copy(sort = it)) }
            Choices(
                stringResource(R.string.feature_lists_currency),
                Currencies.map { code -> Currency.getInstance(code).let { code to "${it.getSymbol(locale)} ${it.getDisplayName(locale)}" } },
                list.currency,
            ) { save(list.copy(currency = it)) }
            Choices(
                stringResource(R.string.feature_lists_keep_deleted),
                KeepDeletedChoices.labelled(),
                list.keepDeletedSeconds,
                hint = stringResource(R.string.feature_lists_keep_deleted_hint),
            ) { save(list.copy(keepDeletedSeconds = it)) }
            // Only one person can be the one the gifts are for, so the others do not get the switch.
            if (state.hidesClaims || (list.giftForId == null && ListFeature.CLAIM in list.features)) {
                SwitchRow(R.string.feature_lists_wish_list, R.string.feature_lists_wish_list_hint, state.hidesClaims) {
                    onAction(ListDetailAction.SetGiftForMe(it))
                }
            }
            SwitchRow(R.string.feature_lists_quiet, R.string.feature_lists_quiet_hint, state.isMuted) {
                onAction(ListDetailAction.SetMuted(it))
            }
        }
    }
}

/** A setting that is on or off. */
@Composable
private fun SwitchRow(@StringRes title: Int, @StringRes hint: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = DsSpace.space24, vertical = DsSpace.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = DsSpace.space16)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Detail(stringResource(hint))
        }
        // The whole row is the control. A second click target inside it would be read out twice.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** One look a page can have, shown as it would be. The tick, not the colour alone, says which one is chosen. */
@Composable
private fun PageSwatch(color: Int?, name: String, selected: Boolean, icon: Int? = null, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = listPaper(color),
        contentColor = MaterialTheme.colorScheme.onSurface,
        // The pale papers barely differ from the sheet, so each has an edge.
        border = BorderStroke(if (selected) DsSpace.borderWidth2 else DsSpace.borderWidth1, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .size(DsSpace.sizeTargetTouch)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                selected -> AppIcon(AppIcons.Check, null)
                icon != null -> AppIcon(icon, null)
                // The paper takes only a little of the colour, so a dot of the colour itself says which one it is.
                color != null -> Box(Modifier.size(DsSpace.sizeIconSm).background(Color(color), CircleShape))
            }
        }
    }
}

@Composable
private fun <T> List<Pair<T, Int>>.labelled(): List<Pair<T, String>> = map { (value, label) -> value to stringResource(label) }

@Composable
private fun SettingTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = DsSpace.space24, end = DsSpace.space24, top = DsSpace.space16, bottom = DsSpace.space8).semantics { heading() },
    )
}

/** One setting with one choice out of a few: a row that shows the choice, and a menu with the others. */
@Composable
private fun <T> Choices(title: String, options: List<Pair<T, String>>, selected: T, hint: String? = null, onSelect: (T) -> Unit) {
    ChoiceRow(title, options, selected, onSelect, hint = hint, contentPadding = PaddingValues(horizontal = DsSpace.space24, vertical = DsSpace.space12))
}

@Composable
private fun ItemEditorSheet(
    item: ListItem,
    state: ListDetailUiState.Ready,
    snackbarHostState: SnackbarHostState,
    onAction: (ListDetailAction) -> Unit,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onPickPlace: () -> Unit,
    onOpenInMaps: () -> Unit,
    onOpenLink: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Half open, the sheet's lower fields sat under the navigation bar and the keyboard.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = TornPaper,
        containerColor = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Box {
            SheetContent(item, state, snackbarHostState, onAction, onTakePhoto, onChoosePhoto, onPickPlace, onOpenInMaps, onOpenLink)
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun SheetContent(
    item: ListItem,
    state: ListDetailUiState.Ready,
    snackbarHostState: SnackbarHostState,
    onAction: (ListDetailAction) -> Unit,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onPickPlace: () -> Unit,
    onOpenInMaps: () -> Unit,
    onOpenLink: () -> Unit,
) {
    Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(bottom = DsSpace.space16)) {
        val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
        var text by rememberSaveable(item.id) { mutableStateOf(item.text) }
        SheetField(
            value = text,
            onValueChange = { text = it },
            label = if (item.isHeader) R.string.feature_lists_section_label else R.string.feature_lists_item_label,
            maxLength = MAX_ITEM_LENGTH,
            canSave = text.isNotBlank() && text.trim() != item.text,
            onSave = { onAction(ListDetailAction.UpdateText(item.id, text.trim())) },
            supportingText = stringResource(R.string.feature_lists_added_by, item.createdByName),
            keyboardOptions = sentences,
            modifier = SheetFieldModifier,
        )
        if (!item.isHeader) {
            ItemDetails(
                item, state, snackbarHostState, onAction, sentences, onTakePhoto, onChoosePhoto, onPickPlace, onOpenInMaps, onOpenLink,
            )
            ProgressRow(item, onAction)
            SheetAction(AppIcons.Pin, if (item.isPinned) R.string.feature_lists_unpin else R.string.feature_lists_pin, onClick = {
                onAction(ListDetailAction.SetPinned(item.id, !item.isPinned))
            })
            SheetAction(AppIcons.ContentCopy, R.string.feature_lists_duplicate_item, onClick = { onAction(ListDetailAction.Duplicate(item.id)) })
            HorizontalDivider()
        } else {
            val headers = state.items.filter { it.isHeader }
            SheetAction(AppIcons.ExpandLess, R.string.feature_lists_section_up, enabled = headers.firstOrNull()?.id != item.id, onClick = {
                onAction(ListDetailAction.MoveSection(item.id, up = true))
            })
            SheetAction(AppIcons.ExpandMore, R.string.feature_lists_section_down, enabled = headers.lastOrNull()?.id != item.id, onClick = {
                onAction(ListDetailAction.MoveSection(item.id, up = false))
            })
            SheetAction(AppIcons.ContentCopy, R.string.feature_lists_duplicate_section, onClick = { onAction(ListDetailAction.Duplicate(item.id)) })
            SheetAction(AppIcons.Archive, R.string.feature_lists_archive_section, onClick = {
                onAction(ListDetailAction.ArchiveSection(item.id, archived = true))
            })
            HorizontalDivider()
        }
        SheetAction(
            AppIcons.Delete,
            if (item.isHeader) R.string.feature_lists_delete_section else R.string.feature_lists_delete_item,
            onClick = { onAction(ListDetailAction.DeleteItem(item.id)) },
            destructive = true,
        )
    }
}

/** How far along the item is: a slider in steps of ten. At nought the item has no progress at all. */
@Composable
private fun ProgressRow(item: ListItem, onAction: (ListDetailAction) -> Unit) {
    var value by remember(item.id, item.progress) { mutableFloatStateOf((item.progress ?: 0).toFloat()) }
    val label = stringResource(R.string.feature_lists_progress_label, value.toInt())
    Column(Modifier.padding(horizontal = DsSpace.space24, vertical = DsSpace.space8)) {
        Text(label, style = MaterialTheme.typography.bodyLarge.tabular())
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onAction(ListDetailAction.SetProgress(item.id, value.toInt().takeIf { it > 0 })) },
            valueRange = 0f..100f,
            steps = 9,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

/** Everything in the item sheet that a section heading does not have. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemDetails(
    item: ListItem,
    state: ListDetailUiState.Ready,
    snackbarHostState: SnackbarHostState,
    onAction: (ListDetailAction) -> Unit,
    sentences: KeyboardOptions,
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onPickPlace: () -> Unit,
    onOpenInMaps: () -> Unit,
    onOpenLink: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val isPhotoBusy = item.id in state.photoBusyItemIds
    // What the list is set up for, plus whatever this item already has, so nothing becomes unreachable.
    val features = state.list.features
    val hasPrices = ListFeature.PRICE in features || item.priceCents != null
    val hasQuantities = ListFeature.QUANTITY in features || item.quantity > 1

    var note by rememberSaveable(item.id) { mutableStateOf(item.note.orEmpty()) }
    val newNote = note.trim().ifEmpty { null }
    SheetField(
        value = note,
        onValueChange = { note = it },
        label = R.string.feature_lists_note_label,
        maxLength = MAX_NOTE_LENGTH,
        canSave = newNote != item.note,
        onSave = { onAction(ListDetailAction.SetNote(item.id, newNote)) },
        singleLine = false,
        keyboardOptions = sentences,
        modifier = SheetFieldModifier,
    )

    if (hasPrices || hasQuantities) Row(Modifier.padding(start = DsSpace.space24, end = DsSpace.space12, top = DsSpace.space8), verticalAlignment = Alignment.CenterVertically) {
        var price by rememberSaveable(item.id) { mutableStateOf(item.priceCents?.let { priceInput(it, locale) }.orEmpty()) }
        val newPrice = parsePriceCents(price)
        val isPriceValid = price.isBlank() || newPrice != null
        if (hasPrices) SheetField(
            value = price,
            onValueChange = { price = it },
            label = R.string.feature_lists_price_label,
            maxLength = 10,
            canSave = isPriceValid && newPrice != item.priceCents,
            onSave = { onAction(ListDetailAction.SetPrice(item.id, newPrice)) },
            isError = !isPriceValid,
            supportingText = stringResource(
                R.string.feature_lists_price_hint,
                priceInput(450, locale),
                Currency.getInstance(state.list.currency).getSymbol(locale),
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.weight(1f),
        ) else Spacer(Modifier.weight(1f))
        if (hasQuantities) IconButton(
            onClick = { onAction(ListDetailAction.SetQuantity(item.id, item.quantity - 1)) },
            enabled = item.quantity > 1,
        ) {
            AppIcon(AppIcons.Remove, stringResource(R.string.feature_lists_quantity_less))
        }
        val quantityLabel = stringResource(R.string.feature_lists_quantity, item.quantity)
        if (hasQuantities) Text(
            "× ${item.quantity}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics {
                contentDescription = quantityLabel
                liveRegion = LiveRegionMode.Polite
            },
        )
        if (hasQuantities) IconButton(
            onClick = { onAction(ListDetailAction.SetQuantity(item.id, item.quantity + 1)) },
            enabled = item.quantity < MAX_QUANTITY,
        ) {
            AppIcon(AppIcons.Add, stringResource(R.string.feature_lists_quantity_more))
        }
    }

    var link by rememberSaveable(item.id) { mutableStateOf(item.link.orEmpty()) }
    val newLink = normalizeLink(link)
    val isLinkValid = link.isBlank() || newLink != null
    if (ListFeature.LINK in features || item.link != null) SheetField(
        value = link,
        onValueChange = { link = it },
        label = R.string.feature_lists_link_label,
        maxLength = MAX_LINK_LENGTH,
        // An emptied field can be saved too: that removes the link.
        canSave = isLinkValid && newLink != item.link,
        onSave = { onAction(ListDetailAction.SetLink(item.id, newLink)) },
        isError = !isLinkValid,
        supportingText = if (isLinkValid) null else stringResource(R.string.feature_lists_link_invalid),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        modifier = SheetFieldModifier,
    )
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    var photoMenu by remember { mutableStateOf(false) }
    val dueDay = item.dueDay
    val location = item.location
    // What the item has, as chips with an x, and what it could get, as plain chips.
    FlowRow(
        Modifier.padding(horizontal = DsSpace.space24, vertical = DsSpace.space8),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.space8),
    ) {
        if (item.link != null) {
            DoChip(AppIcons.OpenInNew, stringResource(R.string.feature_lists_open_link), onOpenLink)
        }
        if (dueDay == null) {
            if (ListFeature.DUE_DATE in features) {
                DoChip(AppIcons.Event, stringResource(R.string.feature_lists_add_due), onClick = { pickingDate = true })
            }
        } else {
            val day = formatDay(dueDay, locale)
            HasChip(
                icon = AppIcons.Event,
                label = day,
                description = stringResource(R.string.feature_lists_due, day),
                onClick = { pickingDate = true },
                removeLabel = stringResource(R.string.feature_lists_remove_due),
                onRemove = { onAction(ListDetailAction.SetDueDay(item.id, null)) },
            )
            val remindAt = item.remindAtMillis
            if (remindAt == null) {
                DoChip(AppIcons.Alarm, stringResource(R.string.feature_lists_remind_me), onClick = { pickingTime = true })
            } else {
                val time = formatTime(remindAt, locale)
                HasChip(
                    icon = AppIcons.Alarm,
                    label = time,
                    description = stringResource(R.string.feature_lists_reminder_at, time),
                    onClick = { pickingTime = true },
                    removeLabel = stringResource(R.string.feature_lists_remove_reminder),
                    onRemove = { onAction(ListDetailAction.SetRemindAt(item.id, null)) },
                )
            }
            var repeatMenu by remember { mutableStateOf(false) }
            Box {
                val repeat = item.repeat
                if (repeat == null) {
                    DoChip(AppIcons.Repeat, stringResource(R.string.feature_lists_repeat), onClick = { repeatMenu = true })
                } else {
                    HasChip(
                        icon = AppIcons.Repeat,
                        label = stringResource(repeat.label()),
                        description = stringResource(R.string.feature_lists_repeats, stringResource(repeat.label())),
                        onClick = { repeatMenu = true },
                        removeLabel = stringResource(R.string.feature_lists_remove_repeat),
                        onRemove = { onAction(ListDetailAction.SetRepeat(item.id, null)) },
                    )
                }
                DropdownMenu(expanded = repeatMenu, onDismissRequest = { repeatMenu = false }) {
                    Repeat.entries.forEach { choice ->
                        DropdownMenuItem(
                            text = { Text(stringResource(choice.label())) },
                            leadingIcon = if (choice == repeat) {
                                { AppIcon(AppIcons.Check, null) }
                            } else {
                                null
                            },
                            onClick = {
                                repeatMenu = false
                                onAction(ListDetailAction.SetRepeat(item.id, choice))
                            },
                        )
                    }
                }
            }
        }
        if (location == null) {
            if (ListFeature.PLACE in features) DoChip(AppIcons.Location, stringResource(R.string.feature_lists_add_place), onPickPlace)
        } else {
            val name = location.name ?: stringResource(R.string.feature_lists_pinned_place)
            HasChip(
                icon = AppIcons.Location,
                label = name,
                description = stringResource(R.string.feature_lists_place_label, name),
                onClick = onPickPlace,
                removeLabel = stringResource(R.string.feature_lists_remove_place),
                onRemove = { onAction(ListDetailAction.SetLocation(item.id, null)) },
            )
            DoChip(AppIcons.OpenInNew, stringResource(R.string.feature_lists_open_in_maps), onOpenInMaps)
        }
        if (item.thumbnail == null) {
            if (ListFeature.PHOTO in features) Box {
                DoChip(
                    AppIcons.Camera,
                    stringResource(R.string.feature_lists_add_photo),
                    onClick = { photoMenu = true },
                    enabled = !isPhotoBusy,
                )
                DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.feature_lists_take_photo)) },
                        leadingIcon = { AppIcon(AppIcons.Camera, null) },
                        onClick = {
                            photoMenu = false
                            onTakePhoto()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.feature_lists_choose_photo)) },
                        leadingIcon = { AppIcon(AppIcons.Image, null) },
                        onClick = {
                            photoMenu = false
                            onChoosePhoto()
                        },
                    )
                }
            }
        } else {
            HasChip(
                icon = AppIcons.Image,
                label = stringResource(R.string.feature_lists_photo),
                description = stringResource(R.string.feature_lists_photo_description, item.text),
                onClick = { onAction(ListDetailAction.OpenPhoto(item.id)) },
                removeLabel = stringResource(R.string.feature_lists_remove_photo),
                onRemove = { onAction(ListDetailAction.RemovePhoto(item.id)) },
            )
        }
        if (ListFeature.VOICE in features || item.voiceSeconds != null) VoiceNoteChip(
            item = item,
            isPlaying = state.voice?.itemId == item.id,
            onAction = onAction,
            onError = { message -> scope.launch { snackbarHostState.showSnackbar(resources.getString(message)) } },
        )
    }
    if (pickingTime && dueDay != null) {
        val zone = ZoneId.systemDefault()
        val current = item.remindAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() }
        val picked = rememberTimePickerState(
            initialHour = current?.hour ?: 9,
            initialMinute = current?.minute ?: 0,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
        )
        val chosen = LocalDate.ofEpochDay(dueDay).atTime(picked.hour, picked.minute).atZone(zone).toInstant().toEpochMilli()
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text(stringResource(R.string.feature_lists_remind_me_at)) },
            text = { TimePicker(picked) },
            confirmButton = {
                // A moment that has passed cannot be set.
                TextButton(enabled = chosen > System.currentTimeMillis(), onClick = {
                    onAction(ListDetailAction.SetRemindAt(item.id, chosen))
                    pickingTime = false
                }) { Text(stringResource(CoreR.string.core_ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text(stringResource(CoreR.string.core_ui_cancel)) }
            },
        )
    }
    if (pickingDate) {
        // The picker counts in UTC days, which is also how the due day is stored.
        val picked = rememberDatePickerState((dueDay ?: LocalDate.now().toEpochDay()) * MILLIS_PER_DAY)
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picked.selectedDateMillis?.let { onAction(ListDetailAction.SetDueDay(item.id, it / MILLIS_PER_DAY)) }
                    pickingDate = false
                }) { Text(stringResource(CoreR.string.core_ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text(stringResource(CoreR.string.core_ui_cancel)) }
            },
        ) {
            DatePicker(picked)
        }
    }

    if (state.currentUserId in item.watchedBy) {
        SheetAction(AppIcons.NotificationsOff, R.string.feature_lists_unwatch, onClick = {
            onAction(ListDetailAction.SetWatched(item.id, false))
        })
    } else {
        SheetAction(AppIcons.Notifications, R.string.feature_lists_watch, onClick = {
            onAction(ListDetailAction.SetWatched(item.id, true))
        })
    }

    if (!state.hidesClaims && (ListFeature.CLAIM in features || item.claimedById != null)) {
        when (item.claimedById) {
            null -> SheetAction(AppIcons.Gift, R.string.feature_lists_take, onClick = {
                onAction(ListDetailAction.SetClaimed(item.id, true))
            })
            state.currentUserId -> SheetAction(AppIcons.Close, R.string.feature_lists_untake, onClick = {
                onAction(ListDetailAction.SetClaimed(item.id, false))
            })
            else -> SheetAction(
                AppIcons.Gift,
                stringResource(R.string.feature_lists_taken_by, item.claimedByName.orEmpty()),
                onClick = {},
                enabled = false,
            )
        }
        state.list.giftForName?.let { name ->
            Detail(stringResource(R.string.feature_lists_hidden_from, name), Modifier.padding(horizontal = DsSpace.space24))
        }
    }
}

/** Something the item could get, or something to do with it. */
@Composable
internal fun DoChip(icon: Int, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    AssistChip(
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = { AppIcon(icon, null, Modifier.size(AssistChipDefaults.IconSize)) },
        border = AssistChipDefaults.assistChipBorder(enabled, borderColor = MaterialTheme.colorScheme.outline),
    )
}

/** Something the item has: a tap changes it, the x takes it away. */
@Composable
internal fun HasChip(
    icon: Int,
    label: String,
    description: String,
    onClick: () -> Unit,
    removeLabel: String,
    onRemove: () -> Unit,
) {
    InputChip(
        selected = true,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { AppIcon(icon, null, Modifier.size(InputChipDefaults.IconSize)) },
        trailingIcon = {
            Box(Modifier.clickable(onClick = onRemove, role = Role.Button).padding(DsSpace.space8)) {
                AppIcon(AppIcons.Close, removeLabel, Modifier.size(InputChipDefaults.IconSize))
            }
        },
        modifier = Modifier.semantics {
            contentDescription = description
            // The x is small, so a screen reader also gets the removal as an action of the chip.
            customActions = listOf(
                CustomAccessibilityAction(removeLabel) {
                    onRemove()
                    true
                },
            )
        },
    )
}

private val SheetFieldModifier = Modifier.fillMaxWidth().padding(start = DsSpace.space24, end = DsSpace.space24, top = DsSpace.space8)

/** A text field of the item sheet. A check mark appears in it while there is a change to save. */
@Composable
private fun SheetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: Int,
    maxLength: Int,
    canSave: Boolean,
    onSave: () -> Unit,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
) {
    val save = { if (canSave) onSave() }
    // Closing the sheet, or a rotation, with a valid change still in the field saves it rather than dropping it.
    val saveOnClose by rememberUpdatedState(save)
    DisposableEffect(Unit) { onDispose { saveOnClose() } }
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(maxLength)) },
        label = { Text(stringResource(label)) },
        isError = isError,
        supportingText = when {
            value.length >= maxLength -> { { Text(stringResource(CoreR.string.core_ui_at_limit, maxLength)) } }
            supportingText != null -> { { Text(supportingText) } }
            else -> null
        },
        trailingIcon = {
            if (canSave) {
                IconButton(onClick = save) {
                    AppIcon(AppIcons.Check, stringResource(CoreR.string.core_ui_save))
                }
            }
        },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4,
        keyboardOptions = keyboardOptions,
        keyboardActions = KeyboardActions(onDone = { save() }),
        modifier = modifier,
    )
}

@Composable
private fun SheetAction(icon: Int, label: Int, onClick: () -> Unit, enabled: Boolean = true, destructive: Boolean = false) {
    SheetAction(icon, stringResource(label), onClick, enabled, destructive)
}

@Composable
private fun SheetAction(icon: Int, label: String, onClick: () -> Unit, enabled: Boolean = true, destructive: Boolean = false) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent, headlineColor = tint, leadingIconColor = tint),
        leadingContent = { AppIcon(icon, null) },
        headlineContent = { Text(label) },
        modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = DsSpace.space8),
    )
}

@PreviewLightDark
@Composable
private fun ListDetailScreenPreview() {
    ListAnythingTheme {
        ListDetailScreen(
            uiState = ListDetailUiState.Ready(
                list = SharedList("l1", "s1", "Supermarket", "🛒", keepDeletedSeconds = 7 * 86_400),
                items = listOf(
                    ListItem("0", "Pharmacy", false, null, "Panos", null, null, 0, isHeader = true),
                    ListItem(
                        "1", "Shampoo", false, null, "Panos", null, null, 1, "https://shop.example/shampoo",
                        note = "The green one", quantity = 2, priceCents = 450, dueDay = 20_800, claimedByName = "Maria",
                    ),
                    ListItem("2", "Taverna by the harbour", false, null, "Maria", null, ItemLocation(35.5, 24.0, "To Limani"), 2),
                    ListItem("3", "Milk", true, "Maria", "Panos", null, null, 3),
                ),
                photoBusyItemIds = emptySet(),
                photoViewer = null,
                deletedItems = listOf(ListItem("4", "Olive oil", false, null, "Panos", null, null, 4, deletedAtMillis = 0)),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onAction = {},
            onTakePhoto = {},
            onChoosePhoto = {},
            onOpenInMaps = {},
            onOpenLink = {},
        )
    }
}
