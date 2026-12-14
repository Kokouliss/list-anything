package com.kokouliss.listanything.feature.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kokouliss.listanything.core.domain.model.ImageData
import com.kokouliss.listanything.core.domain.model.ItemLocation
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.domain.model.MAX_ITEM_LENGTH
import com.kokouliss.listanything.core.domain.model.copiesAfter
import com.kokouliss.listanything.core.domain.model.ordersAfterSectionMove
import com.kokouliss.listanything.core.domain.model.section
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.model.ReceiptMatch
import com.kokouliss.listanything.core.domain.model.Repeat
import com.kokouliss.listanything.core.domain.model.SHOPPING_QUIET_MILLIS
import com.kokouliss.listanything.core.domain.model.SharedList
import com.kokouliss.listanything.core.domain.model.Space
import com.kokouliss.listanything.core.domain.model.expiredDeleted
import com.kokouliss.listanything.core.domain.model.folded
import com.kokouliss.listanything.core.domain.model.matchReceipt
import com.kokouliss.listanything.core.domain.model.moveReminder
import com.kokouliss.listanything.core.domain.model.staleChecked
import com.kokouliss.listanything.core.domain.model.orderAtEndOfSection
import com.kokouliss.listanything.core.domain.model.parseQuantity
import com.kokouliss.listanything.core.domain.model.parseReceipt
import com.kokouliss.listanything.core.domain.model.receiptKey
import com.kokouliss.listanything.core.domain.model.returning
import com.kokouliss.listanything.core.domain.model.sameAs
import com.kokouliss.listanything.core.domain.model.sortedForDisplay
import com.kokouliss.listanything.core.domain.model.photos
import com.kokouliss.listanything.core.domain.model.withNames
import com.kokouliss.listanything.core.domain.repository.AuthRepository
import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.ReceiptReader
import com.kokouliss.listanything.core.domain.repository.ReminderScheduler
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import com.kokouliss.listanything.core.ui.component.Undoable
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The full-size photo of one item. [image] stays null when it could not be loaded. */
internal data class PhotoViewer(val itemId: String, val image: ImageData?, val isLoading: Boolean)

/** The voice note of one item, playing or about to. [audio] stays null while it loads. */
internal data class VoicePlayback(val itemId: String, val audio: ByteArray?)

/** A till receipt being checked against the list. */
internal sealed interface ReceiptCheck {
    /** The photo is being read; it takes a second or more. */
    data object Reading : ReceiptCheck

    /** Every thing on the receipt, each with the open item it seems to be, for the user to confirm or fix. */
    data class Review(val matches: List<ReceiptMatch>) : ReceiptCheck
}

internal sealed interface ListDetailUiState {
    data object Loading : ListDetailUiState

    /** The list was deleted, or this user lost access to its space. The screen closes itself. */
    data object Gone : ListDetailUiState

    data class Ready(
        val list: SharedList,
        val items: List<ListItem>,
        /** Items whose new photo is still being shrunk and saved. */
        val photoBusyItemIds: Set<String>,
        val photoViewer: PhotoViewer?,
        val currentUserId: String = "",
        val voice: VoicePlayback? = null,
        /** Deleted items waiting at the bottom of the list to be restored or removed, newest first. */
        val deletedItems: List<ListItem> = emptyList(),
        /** The profile photo of each member who has one, by id. */
        val memberPhotos: Map<String, ImageData> = emptyMap(),
        /** The picture behind the page, once it has reached this device. */
        val picture: ImageData? = null,
        val receipt: ReceiptCheck? = null,
        /** The rows put away with their sections: each heading with the items that were under it. */
        val archivedItems: List<ListItem> = emptyList(),
    ) : ListDetailUiState {
        /** On the user's own wish list the app keeps who takes what a surprise. */
        val hidesClaims: Boolean get() = list.giftForId == currentUserId

        /** The user wants no notifications about this list. */
        val isMuted: Boolean get() = currentUserId in list.mutedBy
    }
}

internal sealed interface ListDetailAction {
    /** [sectionId] is the heading the item goes under. Null adds it above the first heading, in no section. */
    data class AddItem(val text: String, val sectionId: String? = null) : ListDetailAction

    /** The lines of a pasted text, each as an item of its own, in their order. */
    data class AddItems(val texts: List<String>, val sectionId: String? = null) : ListDetailAction
    data class AddSection(val name: String) : ListDetailAction
    data class SetChecked(val itemId: String, val checked: Boolean) : ListDetailAction
    data class UpdateText(val itemId: String, val text: String) : ListDetailAction
    /** Moves the item to the deleted section, or removes it for good when it is there already. */
    data class DeleteItem(val itemId: String) : ListDetailAction
    data class RestoreItem(val itemId: String) : ListDetailAction
    data class SetPhoto(val itemId: String, val photoUri: String) : ListDetailAction
    data class RemovePhoto(val itemId: String) : ListDetailAction

    /** [audioPath] is the file the recorder wrote. */
    data class SetVoiceNote(val itemId: String, val audioPath: String, val seconds: Int) : ListDetailAction
    data class RemoveVoiceNote(val itemId: String) : ListDetailAction
    data class PlayVoiceNote(val itemId: String) : ListDetailAction
    data object StopVoiceNote : ListDetailAction
    data class SetLocation(val itemId: String, val location: ItemLocation?) : ListDetailAction

    /** [link] is already checked with `normalizeLink`. Null removes the link. */
    data class SetLink(val itemId: String, val link: String?) : ListDetailAction
    data class SetNote(val itemId: String, val note: String?) : ListDetailAction
    data class SetQuantity(val itemId: String, val quantity: Int) : ListDetailAction
    data class SetPrice(val itemId: String, val priceCents: Long?) : ListDetailAction
    data class SetDueDay(val itemId: String, val dueDay: Long?) : ListDetailAction

    /** A moment on the item's due day when this phone rings about it. Null removes the reminder. */
    data class SetRemindAt(val itemId: String, val remindAtMillis: Long?) : ListDetailAction
    /** How often the item comes round again after it is checked. Null stops it. */
    data class SetRepeat(val itemId: String, val repeat: Repeat?) : ListDetailAction
    data class SetClaimed(val itemId: String, val claimed: Boolean) : ListDetailAction

    /** The user's vote on the item: for it when [up], against it when not, none with null. */
    data class Vote(val itemId: String, val up: Boolean?) : ListDetailAction

    /** The user hears, or stops hearing, at once when someone else checks the item. */
    data class SetWatched(val itemId: String, val watched: Boolean) : ListDetailAction

    /** Tells the others in the space that this user is off to the shop with this list. */
    data object GoShopping : ListDetailAction

    /** [order] comes from `orderAfterMove`. */
    data class SetOrder(val itemId: String, val order: Double) : ListDetailAction
    data class SetGiftForMe(val enabled: Boolean) : ListDetailAction
    data class SetPinned(val itemId: String, val pinned: Boolean) : ListDetailAction

    /** From 0 to 100, or null to take the progress away. */
    data class SetProgress(val itemId: String, val progress: Int?) : ListDetailAction

    /** An open copy right under the item. Of a section heading: a copy of the whole section under it. */
    data class Duplicate(val itemId: String) : ListDetailAction

    /** Swaps the section with the one above it, or below it. */
    data class MoveSection(val headerId: String, val up: Boolean) : ListDetailAction

    /** Puts the section away with its items, or brings it back. */
    data class ArchiveSection(val headerId: String, val archived: Boolean) : ListDetailAction

    /** A second list like this one in the same space, called [name]. */
    data class DuplicateList(val name: String, val keepTicks: Boolean) : ListDetailAction

    /** Puts the list away for everyone in the space. */
    data object ArchiveList : ListDetailAction
    data class OpenPhoto(val itemId: String) : ListDetailAction
    data object ClosePhoto : ListDetailAction
    data object ClearChecked : ListDetailAction

    /** Unchecks every item, so the same list can be used again. */
    data object UncheckAll : ListDetailAction
    data class UpdateList(val name: String, val emoji: String) : ListDetailAction
    /** [list] carries the changed settings; its name and emoji are not written. */
    data class UpdateSettings(val list: SharedList) : ListDetailAction
    data class SetMuted(val muted: Boolean) : ListDetailAction

    /** A colour (ARGB) for the page of the list, or null for its plain paper. Takes a picture away. */
    data class SetBackgroundColor(val color: Int?) : ListDetailAction

    /** [pictureUri] is a picture from the gallery to lie behind the page. */
    data class SetBackgroundPicture(val pictureUri: String) : ListDetailAction
    data class SetShowsAge(val showsAge: Boolean) : ListDetailAction
    data object DeleteList : ListDetailAction

    /** Copies the list into [space], one of [ListDetailViewModel.otherSpaces]. */
    data class CopyTo(val space: Space) : ListDetailAction

    /** Reads the receipt photographed at [photoUri] and pairs its lines with the open items. */
    data class ReadReceipt(val photoUri: String) : ListDetailAction

    /** Checks the items the user confirmed: the index of a receipt line in the review to the id of its item. */
    data class ApplyReceipt(val picks: Map<Int, String>) : ListDetailAction
    data object CloseReceipt : ListDetailAction
}

internal sealed interface ListDetailEvent {
    /** The chosen picture could not be read or shrunk. */
    data object PhotoFailed : ListDetailEvent

    /** The picture for behind the page could not be read or shrunk. */
    data object PictureFailed : ListDetailEvent

    /** The recording could not be read or is too long to store. */
    data object VoiceFailed : ListDetailEvent

    /** The voice note has not reached this device yet. */
    data object VoiceNotSynced : ListDetailEvent

    /** The list was copied into the space called [spaceName]. */
    data class Copied(val spaceName: String) : ListDetailEvent

    /** A second list like this one now stands beside it. */
    data object Duplicated : ListDetailEvent

    /**
     * What was typed is on the list already, as the item [itemId]. [broughtBack] says it was checked
     * and is open again; otherwise nothing changed.
     */
    data class Existing(val itemId: String, val broughtBack: Boolean) : ListDetailEvent

    /** The others in the space were told about the shopping trip. */
    data object ShoppingTold : ListDetailEvent

    /** Nothing bought could be read off the receipt photo. */
    data object ReceiptUnreadable : ListDetailEvent

    /** [count] items were checked from the receipt. */
    data class ReceiptApplied(val count: Int) : ListDetailEvent
}

/** A removal the screen shows at once but that is written only once its Undo snackbar is gone. */
internal sealed interface Removal {
    data class Items(val itemIds: List<String>, val isSection: Boolean) : Removal
    data class Photo(val itemId: String) : Removal
    data class Voice(val itemId: String) : Removal
    data class Place(val itemId: String) : Removal
    data class DueDay(val itemId: String) : Removal
}

private fun List<ListItem>.without(removal: Removal): List<ListItem> = when (removal) {
    is Removal.Items -> filter { it.id !in removal.itemIds }
    is Removal.Photo -> map { if (it.id == removal.itemId) it.copy(thumbnail = null) else it }
    is Removal.Voice -> map { if (it.id == removal.itemId) it.copy(voiceSeconds = null) else it }
    is Removal.Place -> map { if (it.id == removal.itemId) it.copy(location = null) else it }
    is Removal.DueDay -> map { if (it.id == removal.itemId) it.copy(dueDay = null) else it }
}

private data class Overlays(val viewer: PhotoViewer?, val playing: VoicePlayback?, val picture: ImageData?, val receipt: ReceiptCheck?)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = ListDetailViewModel.Factory::class)
internal class ListDetailViewModel @AssistedInject constructor(
    @Assisted key: ListDetailKey,
    private val listRepository: ListRepository,
    private val itemRepository: ItemRepository,
    authRepository: AuthRepository,
    spaceRepository: SpaceRepository,
    private val reminders: ReminderScheduler,
    private val receiptReader: ReceiptReader,
) : ViewModel() {

    private val ref = ListRef(key.spaceId, key.listId)
    private val photoBusy = MutableStateFlow(emptySet<String>())
    private val photoViewer = MutableStateFlow<PhotoViewer?>(null)
    private val voice = MutableStateFlow<VoicePlayback?>(null)
    private val receipt = MutableStateFlow<ReceiptCheck?>(null)
    private val _events = Channel<ListDetailEvent>(Channel.BUFFERED)
    val events: Flow<ListDetailEvent> = _events.receiveAsFlow()

    /** Removals shown as done at once and written only once their Undo snackbar is gone. */
    val removals = Undoable<Removal>(viewModelScope) {
        itemRepository.write(it)
        if (it is Removal.DueDay) reminders.cancel(it.itemId)
    }

    /** Where the list can be copied to: the user's other spaces. */
    val otherSpaces: StateFlow<List<Space>> = spaceRepository.observeSpaces()
        .map { spaces -> spaces.filter { it.id != ref.spaceId } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** What members added to this space before, for the suggestions under the add field. */
    val suggestions: StateFlow<List<String>> = itemRepository.observeSuggestions(ref.spaceId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Each member's name as they last chose it, by id: items and the gift list show it, not the name they had then. */
    private val members = spaceRepository.observeSpace(ref.spaceId)
        .map { space -> space?.members.orEmpty() }
        .catch { emit(emptyList()) }

    private val memberNames = members.map { members -> members.associate { it.id to it.name } }

    private val visibleItems = combine(
        // Losing access ends this stream with an error; the list stream reports that as "gone".
        itemRepository.observeItems(ref).catch { emit(emptyList()) },
        removals.pending,
        memberNames,
    ) { items, pending, names ->
        (if (pending == null) items else items.without(pending.removal)).map { it.withNames(names) }
    }

    /** The list with its gift recipient's current name, and the members' profile photos for the stamps on its rows. */
    private val namedList = combine(listRepository.observeList(ref), members) { list, members ->
        val recipient = members.firstOrNull { it.id == list?.giftForId }?.name
        list?.copy(giftForName = recipient ?: list.giftForName) to members.photos()
    }

    // Listened to only while the list says it has a picture.
    private val picture = listRepository.observeList(ref)
        .map { it?.hasPicture == true }
        .distinctUntilChanged()
        .flatMapLatest { has -> if (has) listRepository.observeBackgroundPicture(ref) else flowOf(null) }

    // What lies over and under the list: the photo viewer, the playing voice note, the picture behind the page and the receipt check.
    private val overlays = combine(photoViewer, voice, picture, receipt, ::Overlays)

    val uiState: StateFlow<ListDetailUiState> = combine(
        namedList,
        visibleItems,
        photoBusy,
        overlays,
        authRepository.currentUser,
    ) { (list, photos), items, busy, (viewer, playing, picture, check), user ->
        // A list in the trash is gone for whoever has it open, like a deleted one.
        if (list == null || list.isDeleted) {
            ListDetailUiState.Gone
        } else {
            val (deleted, live) = items.partition { it.isDeleted }
            // shortcut: an item's time is checked when the list is opened or changes, not on a timer.
            // Add a minute ticker if an item overstaying on an open screen bothers anyone.
            val now = System.currentTimeMillis()
            val expired = deleted.expiredDeleted(list.keepDeletedSeconds, now)
            // Quietly: the list's settings do these, not whoever has it open, so the space's history leaves them out.
            if (expired.isNotEmpty()) launch { deleteItems(ref, expired.map { it.id }, quietly = true) }
            // Checked items past their time leave the way a tap on Delete would, without the Undo.
            val stale = live.staleChecked(list.clearCheckedSeconds, now)
            if (stale.isNotEmpty()) {
                val ids = stale.map { it.id }
                launch {
                    if (list.keepDeletedSeconds == 0L) deleteItems(ref, ids, quietly = true) else setDeleted(ref, ids, deleted = true, quietly = true)
                }
            }
            // A checked item that repeats comes back on its day, open and due again.
            val returning = live.returning(LocalDate.now().toEpochDay())
            if (returning.isNotEmpty()) launch { returning.forEach { (item, day) -> uncheckForNextRound(ref, item, day) } }
            val (putAway, onPage) = (live - stale.toSet()).partition { it.isArchived }
            ListDetailUiState.Ready(
                list,
                onPage.sortedForDisplay(list.sort, list.checkedPlacement),
                busy,
                viewer,
                user?.id.orEmpty(),
                playing,
                deletedItems = (deleted - expired.toSet()).sortedByDescending { it.deletedAtMillis },
                memberPhotos = photos,
                picture = picture,
                receipt = check,
                archivedItems = putAway,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListDetailUiState.Loading)

    fun onAction(action: ListDetailAction) {
        when (action) {
            is ListDetailAction.AddItem -> addItems(listOf(action.text), action.sectionId)
            is ListDetailAction.AddItems -> addItems(action.texts, action.sectionId)
            is ListDetailAction.AddSection -> action.name.trim().takeIf { it.isNotEmpty() }?.let { name ->
                // A new heading opens a section at the end of the list.
                launch { addItem(ref, name, isHeader = true) }
            }
            is ListDetailAction.SetChecked -> launch { setChecked(ref, action.itemId, action.checked) }
            is ListDetailAction.UpdateText -> launch { updateText(ref, action.itemId, action.text) }
            is ListDetailAction.DeleteItem -> remove(listOf(action.itemId))
            is ListDetailAction.RestoreItem -> launch { setDeleted(ref, listOf(action.itemId), deleted = false) }
            is ListDetailAction.SetPhoto -> setPhoto(action.itemId, action.photoUri)
            is ListDetailAction.RemovePhoto -> removals.remove(Removal.Photo(action.itemId))
            is ListDetailAction.SetVoiceNote -> setVoiceNote(action.itemId, action.audioPath, action.seconds)
            is ListDetailAction.RemoveVoiceNote -> {
                voice.update { if (it?.itemId == action.itemId) null else it }
                removals.remove(Removal.Voice(action.itemId))
            }
            is ListDetailAction.PlayVoiceNote -> playVoiceNote(action.itemId)
            ListDetailAction.StopVoiceNote -> voice.value = null
            is ListDetailAction.SetLocation -> if (action.location == null) {
                removals.remove(Removal.Place(action.itemId))
            } else {
                launch { setLocation(ref, action.itemId, action.location) }
            }
            is ListDetailAction.SetLink -> launch { setLink(ref, action.itemId, action.link) }
            is ListDetailAction.SetNote -> launch { setNote(ref, action.itemId, action.note) }
            is ListDetailAction.SetQuantity -> launch { setQuantity(ref, action.itemId, action.quantity) }
            is ListDetailAction.SetPrice -> launch { setPrice(ref, action.itemId, action.priceCents) }
            is ListDetailAction.SetDueDay -> if (action.dueDay == null) {
                removals.remove(Removal.DueDay(action.itemId))
            } else {
                // A reminder keeps its time of day on the new day.
                val remindAt = items.find { it.id == action.itemId }?.remindAtMillis?.let { moveReminder(it, action.dueDay) }
                launch {
                    setDueDay(ref, action.itemId, action.dueDay)
                    if (remindAt != null) setRemindAt(ref, action.itemId, remindAt)
                }
                if (remindAt != null) reminders.schedule(ref, action.itemId, remindAt)
            }
            is ListDetailAction.SetRemindAt -> {
                launch { setRemindAt(ref, action.itemId, action.remindAtMillis) }
                val at = action.remindAtMillis
                if (at == null) reminders.cancel(action.itemId) else reminders.schedule(ref, action.itemId, at)
            }
            is ListDetailAction.SetRepeat -> launch { setRepeat(ref, action.itemId, action.repeat) }
            is ListDetailAction.SetClaimed -> launch { setClaimed(ref, action.itemId, action.claimed) }
            is ListDetailAction.SetWatched -> launch { setWatched(ref, action.itemId, action.watched) }
            is ListDetailAction.Vote -> launch { setVote(ref, action.itemId, action.up) }
            ListDetailAction.GoShopping -> goShopping()
            is ListDetailAction.SetOrder -> launch { setOrder(ref, action.itemId, action.order) }
            is ListDetailAction.SetGiftForMe -> viewModelScope.launch {
                listRepository.setGiftForMe(ref, action.enabled)
            }
            is ListDetailAction.OpenPhoto -> openPhoto(action.itemId)
            ListDetailAction.ClosePhoto -> photoViewer.value = null
            // An item that repeats is checked on purpose: it is waiting for its next day.
            ListDetailAction.ClearChecked -> remove(items.filter { it.isChecked && it.repeat == null }.map { it.id })
            ListDetailAction.UncheckAll -> {
                val checked = items.filter { it.isChecked }.map { it.id }
                launch { checked.forEach { setChecked(ref, it, false) } }
            }
            is ListDetailAction.UpdateList -> viewModelScope.launch {
                listRepository.updateList(ref, action.name, action.emoji)
            }
            is ListDetailAction.CopyTo -> viewModelScope.launch {
                listRepository.copyList(ref, action.space.id)
                _events.send(ListDetailEvent.Copied(action.space.name))
            }
            is ListDetailAction.UpdateSettings -> viewModelScope.launch { listRepository.updateSettings(ref, action.list) }
            is ListDetailAction.SetMuted -> viewModelScope.launch { listRepository.setMuted(ref, action.muted) }
            is ListDetailAction.SetBackgroundColor -> viewModelScope.launch { listRepository.setBackgroundColor(ref, action.color) }
            is ListDetailAction.SetBackgroundPicture -> viewModelScope.launch {
                try {
                    listRepository.setBackgroundPicture(ref, action.pictureUri)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // The picture comes from another app, so it can be unreadable in many ways.
                    _events.send(ListDetailEvent.PictureFailed)
                }
            }
            is ListDetailAction.SetShowsAge -> viewModelScope.launch { listRepository.setShowsAge(ref, action.showsAge) }
            // To the trash of the space, where it can be brought back.
            ListDetailAction.DeleteList -> viewModelScope.launch { listRepository.setTrashed(ref, true) }
            ListDetailAction.ArchiveList -> viewModelScope.launch { listRepository.setArchived(ref, true) }
            is ListDetailAction.DuplicateList -> viewModelScope.launch {
                listRepository.copyList(ref, ref.spaceId, action.keepTicks, action.name)
                _events.send(ListDetailEvent.Duplicated)
            }
            is ListDetailAction.SetPinned -> launch { setPinned(ref, action.itemId, action.pinned) }
            is ListDetailAction.SetProgress -> launch { setProgress(ref, action.itemId, action.progress) }
            is ListDetailAction.Duplicate -> items.firstOrNull { it.id == action.itemId }?.let { item ->
                val rows = if (item.isHeader) items.section(item.id) else listOf(item)
                // A second section says so in its name, or two headings would read the same.
                val copies = items.copiesAfter(rows).map { if (it.isHeader) it.copy(text = "${it.text} (2)".take(MAX_ITEM_LENGTH)) else it }
                launch { addCopies(ref, copies) }
            }
            is ListDetailAction.MoveSection -> items.ordersAfterSectionMove(action.headerId, action.up).takeIf { it.isNotEmpty() }?.let { orders ->
                launch { setOrders(ref, orders) }
            }
            is ListDetailAction.ArchiveSection -> {
                val from = if (action.archived) items else (uiState.value as? ListDetailUiState.Ready)?.archivedItems.orEmpty()
                val rows = from.section(action.headerId).map { it.id }
                launch { setArchived(ref, rows, action.archived) }
            }
            is ListDetailAction.ReadReceipt -> readReceipt(action.photoUri)
            is ListDetailAction.ApplyReceipt -> applyReceipt(action.picks)
            ListDetailAction.CloseReceipt -> receipt.value = null
        }
    }

    private fun launch(block: suspend ItemRepository.() -> Unit) {
        viewModelScope.launch { itemRepository.block() }
    }

    private val items: List<ListItem>
        get() = (uiState.value as? ListDetailUiState.Ready)?.items.orEmpty()

    /**
     * Adds each text as an item at the end of the section. A number in the name becomes the quantity
     * on a list that counts. A text that is on the list already is not added again: a checked item
     * is opened, an open one is pointed at.
     */
    private fun addItems(texts: List<String>, sectionId: String?) {
        val state = uiState.value as? ListDetailUiState.Ready
        val counts = state != null && ListFeature.QUANTITY in state.list.features
        // The list as it will be, so the lines of one paste keep their order and do not double each other.
        var known = state?.items.orEmpty()
        texts.map { it.trim() }.filter { it.isNotEmpty() }.forEach { text ->
            val (quantity, name) = if (counts) parseQuantity(text) else 1 to text
            val twin = known.sameAs(name)
            when {
                twin == null -> {
                    val order = orderAtEndOfSection(known, sectionId)
                    launch { addItem(ref, name, order = order, quantity = quantity) }
                    known = known + ListItem("", name, false, null, "", null, null, System.currentTimeMillis(), order = order)
                }
                twin.isChecked -> {
                    launch {
                        setChecked(ref, twin.id, false)
                        if (quantity > 1) setQuantity(ref, twin.id, quantity)
                    }
                    known = known.map { if (it.id == twin.id) it.copy(isChecked = false) else it }
                    if (texts.size == 1) _events.trySend(ListDetailEvent.Existing(twin.id, broughtBack = true))
                }
                texts.size == 1 -> _events.trySend(ListDetailEvent.Existing(twin.id, broughtBack = false))
            }
        }
    }

    private fun goShopping() {
        val list = (uiState.value as? ListDetailUiState.Ready)?.list ?: return
        // One trip tells the space once, however often the button is pressed.
        if (System.currentTimeMillis() - (list.shoppingAtMillis ?: 0) < SHOPPING_QUIET_MILLIS) return
        viewModelScope.launch {
            listRepository.announceShopping(ref)
            _events.send(ListDetailEvent.ShoppingTold)
        }
    }

    /**
     * Moves the items to the deleted section. When the list keeps none, or they are there already,
     * they go for good once their Undo snackbar is gone.
     */
    private fun remove(itemIds: List<String>) {
        val state = uiState.value as? ListDetailUiState.Ready ?: return
        if (itemIds.isEmpty()) return
        if (state.list.keepDeletedSeconds == 0L || state.deletedItems.any { it.id in itemIds }) {
            val isSection = (state.items + state.deletedItems).any { it.id in itemIds && it.isHeader }
            removals.remove(Removal.Items(itemIds, isSection))
        } else {
            launch { setDeleted(ref, itemIds, deleted = true) }
        }
    }

    private suspend fun ItemRepository.write(removal: Removal) = when (removal) {
        is Removal.Items -> deleteItems(ref, removal.itemIds)
        is Removal.Photo -> removePhoto(ref, removal.itemId)
        is Removal.Voice -> removeVoiceNote(ref, removal.itemId)
        is Removal.Place -> setLocation(ref, removal.itemId, null)
        is Removal.DueDay -> setDueDay(ref, removal.itemId, null)
    }

    override fun onCleared() = removals.flush()

    private fun setPhoto(itemId: String, photoUri: String) {
        viewModelScope.launch {
            photoBusy.update { it + itemId }
            try {
                itemRepository.setPhoto(ref, itemId, photoUri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The picture comes from another app, so it can be unreadable in many ways.
                _events.send(ListDetailEvent.PhotoFailed)
            } finally {
                photoBusy.update { it - itemId }
            }
        }
    }

    private fun setVoiceNote(itemId: String, audioPath: String, seconds: Int) {
        viewModelScope.launch {
            try {
                itemRepository.setVoiceNote(ref, itemId, audioPath, seconds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(ListDetailEvent.VoiceFailed)
            }
        }
    }

    private fun playVoiceNote(itemId: String) {
        voice.value = VoicePlayback(itemId, audio = null)
        viewModelScope.launch {
            val audio = itemRepository.loadVoiceNote(ref, itemId)
            if (audio == null) {
                _events.send(ListDetailEvent.VoiceNotSynced)
                voice.update { if (it?.itemId == itemId) null else it }
            } else {
                // Ignore the result when playback was stopped or moved to another item meanwhile.
                voice.update { if (it?.itemId == itemId) it.copy(audio = audio) else it }
            }
        }
    }

    private fun readReceipt(photoUri: String) {
        receipt.value = ReceiptCheck.Reading
        viewModelScope.launch {
            val lines = try {
                parseReceipt(receiptReader.read(photoUri))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The photo comes from the camera app, and text recognition can fail on any picture.
                emptyList()
            }
            // Closed while it was reading.
            if (receipt.value != ReceiptCheck.Reading) return@launch
            if (lines.isEmpty()) {
                receipt.value = null
                _events.send(ListDetailEvent.ReceiptUnreadable)
            } else {
                receipt.value = ReceiptCheck.Review(matchReceipt(lines, items, receiptReader.corrections()))
            }
        }
    }

    /**
     * Checks each picked item and, on a list with prices, gives it the price of one piece from the
     * receipt. Where the user paired a line with another item than the guess, that pairing is kept
     * for the next receipt.
     */
    private fun applyReceipt(picks: Map<Int, String>) {
        val state = uiState.value as? ListDetailUiState.Ready ?: return
        val review = receipt.value as? ReceiptCheck.Review ?: return
        receipt.value = null
        val prices = ListFeature.PRICE in state.list.features
        val learned = mutableMapOf<String, String>()
        var checked = 0
        picks.forEach { (index, itemId) ->
            val match = review.matches.getOrNull(index) ?: return@forEach
            // Gone or checked by someone else while the sheet was open.
            val item = state.items.firstOrNull { it.id == itemId && !it.isChecked } ?: return@forEach
            checked++
            launch {
                setChecked(ref, item.id, true)
                if (prices) setPrice(ref, item.id, match.line.unitCents)
            }
            val key = receiptKey(match.line)
            if (match.item?.id != item.id && key.isNotEmpty()) learned[key] = item.text.folded()
        }
        if (learned.isNotEmpty()) receiptReader.remember(learned)
        if (checked > 0) _events.trySend(ListDetailEvent.ReceiptApplied(checked))
    }

    private fun openPhoto(itemId: String) {
        photoViewer.value = PhotoViewer(itemId, image = null, isLoading = true)
        viewModelScope.launch {
            val image = itemRepository.loadPhoto(ref, itemId)
            // Ignore the result when the viewer was closed or moved to another item meanwhile.
            photoViewer.update { if (it?.itemId == itemId) it.copy(image = image, isLoading = false) else it }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(key: ListDetailKey): ListDetailViewModel
    }
}
