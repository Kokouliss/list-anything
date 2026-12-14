package com.kokouliss.listanything.feature.lists

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.kokouliss.listanything.core.domain.model.ImageData
import com.kokouliss.listanything.core.domain.model.ItemLocation
import com.kokouliss.listanything.core.domain.model.JoinResult
import com.kokouliss.listanything.core.domain.model.KEEP_DELETED_FOREVER
import com.kokouliss.listanything.core.domain.model.ListFeature
import com.kokouliss.listanything.core.domain.model.ListItem
import com.kokouliss.listanything.core.domain.model.ListRef
import com.kokouliss.listanything.core.domain.model.moveReminder
import com.kokouliss.listanything.core.domain.model.SharedList
import com.kokouliss.listanything.core.domain.model.Space
import com.kokouliss.listanything.core.domain.model.User
import com.kokouliss.listanything.core.domain.repository.AuthRepository
import com.kokouliss.listanything.core.domain.repository.EmailAuthResult
import com.kokouliss.listanything.core.domain.repository.ItemRepository
import com.kokouliss.listanything.core.domain.repository.ListRepository
import com.kokouliss.listanything.core.domain.repository.ReceiptReader
import com.kokouliss.listanything.core.domain.model.Repeat
import com.kokouliss.listanything.core.domain.repository.ReminderScheduler
import com.kokouliss.listanything.core.domain.repository.SpaceRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

class ListDetailViewModelTest {

    private val lists = FakeListRepository()
    private val items = FakeItemRepository()
    private val reminders = FakeReminderScheduler()
    private val receipts = FakeReceiptReader()
    private val viewModel by lazy {
        ListDetailViewModel(ListDetailKey("s1", "l1"), lists, items, FakeAuthRepository(), FakeSpaceRepository(), reminders, receipts)
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `open items are shown before checked ones`() = runTest {
        items.items.value = listOf(item("milk", isChecked = true, createdAt = 1), item("bread", createdAt = 2))

        viewModel.uiState.test {
            val state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.items.map { it.id }).containsExactly("bread", "milk").inOrder()
        }
    }

    @Test
    fun `start again unchecks every checked item and nothing else`() = runTest {
        items.items.value = listOf(item("milk", isChecked = true), item("bread"), item("eggs", isChecked = true))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.UncheckAll)
        }

        assertThat(items.checks).containsExactly("milk" to false, "eggs" to false)
    }

    @Test
    fun `a picture lies behind the list until a colour takes its place`() = runTest {
        viewModel.uiState.test {
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).picture).isNull()

            viewModel.onAction(ListDetailAction.SetBackgroundPicture("content://picture"))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).picture).isEqualTo(ImageData(byteArrayOf(1)))

            viewModel.onAction(ListDetailAction.SetBackgroundColor(7))
            val state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.picture).isNull()
            assertThat(state.list.backgroundColor).isEqualTo(7)
        }
    }

    @Test
    fun `a picture that cannot be read is reported and changes nothing`() = runTest {
        viewModel.events.test {
            viewModel.onAction(ListDetailAction.SetBackgroundPicture("unreadable"))
            assertThat(awaitItem()).isEqualTo(ListDetailEvent.PictureFailed)
        }
        assertThat(lists.list.value?.hasPicture).isFalse()
    }

    @Test
    fun `a deleted list is reported as gone`() = runTest {
        viewModel.uiState.test {
            assertThat(expectMostRecentItem()).isInstanceOf(ListDetailUiState.Ready::class.java)

            lists.list.value = null

            assertThat(expectMostRecentItem()).isEqualTo(ListDetailUiState.Gone)
        }
    }

    @Test
    fun `deleting a list moves it to the trash`() = runTest {
        viewModel.onAction(ListDetailAction.DeleteList)

        assertThat(lists.trashed).containsExactly(true)
    }

    @Test
    fun `duplicating a section copies its heading and items, open, and leaves the rest alone`() = runTest {
        items.items.value = listOf(
            item("Dairy", isHeader = true, createdAt = 1),
            item("milk", isChecked = true, createdAt = 2),
            item("Bakery", isHeader = true, createdAt = 3),
            item("bread", createdAt = 4),
        )

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.Duplicate("Dairy"))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.copies.map { it.text }).containsExactly("Dairy (2)", "milk").inOrder()
        assertThat(items.copies.none { it.isChecked }).isTrue()
        // Between the copied section and the next heading.
        assertThat(items.copies.all { it.sortKey > 2.0 && it.sortKey < 3.0 }).isTrue()
    }

    @Test
    fun `blank items are not added and text is trimmed`() = runTest {
        viewModel.onAction(ListDetailAction.AddItem("   "))
        viewModel.onAction(ListDetailAction.AddItem("  Shampoo "))

        assertThat(items.added).containsExactly("Shampoo")
    }

    @Test
    fun `clearing hides the checked items at once and deletes them once undo is over`() = runTest {
        items.items.value = listOf(item("milk", isChecked = true), item("bread"), item("eggs", isChecked = true))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.ClearChecked)
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items.map { it.id }).containsExactly("bread")
            assertThat(items.deleted).isEmpty()

            viewModel.removals.keep(viewModel.removals.pending.value!!.token)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.deleted).containsExactly("milk", "eggs")
        // A person cleared them, so the space's history tells it.
        assertThat(items.quiet).isEmpty()
        assertThat(viewModel.removals.pending.value).isNull()
    }

    @Test
    fun `undo brings a deleted item back without writing anything`() = runTest {
        items.items.value = listOf(item("milk"))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.DeleteItem("milk"))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items).isEmpty()

            viewModel.removals.undo(viewModel.removals.pending.value!!.token)
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items.map { it.id }).containsExactly("milk")
        }

        assertThat(items.deleted).isEmpty()
    }

    @Test
    fun `a second removal writes the first and a late keep for it changes nothing`() = runTest {
        items.items.value = listOf(item("milk"), item("bread"))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.DeleteItem("milk"))
            val first = viewModel.removals.pending.value!!.token
            viewModel.onAction(ListDetailAction.DeleteItem("bread"))
            assertThat(items.deleted).containsExactly("milk")

            viewModel.removals.keep(first)
            assertThat(items.deleted).containsExactly("milk")
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `removing a photo hides it until the undo is over`() = runTest {
        items.items.value = listOf(item("shampoo").copy(thumbnail = ImageData(ByteArray(1))))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.RemovePhoto("shampoo"))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items.single().thumbnail).isNull()
            assertThat(items.photosRemoved).isEmpty()

            viewModel.removals.keep(viewModel.removals.pending.value!!.token)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.photosRemoved).containsExactly("shampoo")
    }

    @Test
    fun `removing a voice note hides it until the undo is over`() = runTest {
        items.items.value = listOf(item("shampoo").copy(voiceSeconds = 12))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.RemoveVoiceNote("shampoo"))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items.single().voiceSeconds).isNull()
            assertThat(items.voiceNotesRemoved).isEmpty()

            viewModel.removals.keep(viewModel.removals.pending.value!!.token)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.voiceNotesRemoved).containsExactly("shampoo")
    }

    @Test
    fun `playing a voice note that is not on the device says so and plays nothing`() = runTest {
        items.items.value = listOf(item("shampoo").copy(voiceSeconds = 12))

        viewModel.events.test {
            viewModel.onAction(ListDetailAction.PlayVoiceNote("shampoo"))

            assertThat(awaitItem()).isEqualTo(ListDetailEvent.VoiceNotSynced)
        }
        viewModel.uiState.test {
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).voice).isNull()
        }
    }

    @Test
    fun `an unreadable photo is reported and the item stops showing progress`() = runTest {
        items.items.value = listOf(item("shampoo"))
        items.failPhoto = true

        viewModel.events.test {
            viewModel.onAction(ListDetailAction.SetPhoto("shampoo", "content://photo"))

            assertThat(awaitItem()).isEqualTo(ListDetailEvent.PhotoFailed)
        }
        viewModel.uiState.test {
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).photoBusyItemIds).isEmpty()
        }
    }

    @Test
    fun `opening a photo that is not on the device shows the viewer without an image`() = runTest {
        items.items.value = listOf(item("shampoo"))

        viewModel.uiState.test {
            viewModel.onAction(ListDetailAction.OpenPhoto("shampoo"))

            val state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.photoViewer).isEqualTo(PhotoViewer("shampoo", image = null, isLoading = false))
        }
    }

    @Test
    fun `an item added to a section lands before the next heading`() = runTest {
        items.items.value = listOf(
            item("Bakery", createdAt = 10, isHeader = true),
            item("pie", createdAt = 20),
            item("Butcher", createdAt = 30, isHeader = true),
        )

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.AddItem("bread", sectionId = "Bakery"))
            viewModel.onAction(ListDetailAction.AddItem("steak"))
            viewModel.onAction(ListDetailAction.AddSection("Pharmacy"))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.added).containsExactly("bread", "steak", "Pharmacy").inOrder()
        // "steak" has no section, so it goes above the first heading and not under the last one.
        assertThat(items.addedOrders).containsExactly(25.0, 10.0 - 1024, null).inOrder()
        assertThat(items.addedHeaders).containsExactly(false, false, true).inOrder()
    }

    @Test
    fun `who takes what is hidden only from the person the wish list is for`() = runTest {
        viewModel.uiState.test {
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).hidesClaims).isFalse()

            lists.list.value = SharedList("l1", "s1", "Wishes", "🎁", giftForId = "u2", giftForName = "Maria")
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).hidesClaims).isFalse()

            lists.list.value = SharedList("l1", "s1", "Wishes", "🎁", giftForId = "u1", giftForName = "Panos")
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).hidesClaims).isTrue()
        }
    }

    @Test
    fun `on a list that keeps deleted items, deleting moves the item to the deleted section and restore brings it back`() = runTest {
        lists.list.value = SharedList("l1", "s1", "Supermarket", "🛒", keepDeletedSeconds = 7 * 86_400)
        items.items.value = listOf(item("milk"), item("bread"))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.DeleteItem("milk"))
            var state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.items.map { it.id }).containsExactly("bread")
            assertThat(state.deletedItems.map { it.id }).containsExactly("milk")
            assertThat(items.deleted).isEmpty()
            assertThat(viewModel.removals.pending.value).isNull()

            viewModel.onAction(ListDetailAction.RestoreItem("milk"))
            state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.items.map { it.id }).containsExactly("milk", "bread")
            assertThat(state.deletedItems).isEmpty()
        }
    }

    @Test
    fun `deleting from the deleted section removes the item for good once undo is over`() = runTest {
        lists.list.value = SharedList("l1", "s1", "Supermarket", "🛒", keepDeletedSeconds = KEEP_DELETED_FOREVER)
        items.items.value = listOf(item("milk", deletedAt = 1))

        viewModel.uiState.test {
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).deletedItems.map { it.id }).containsExactly("milk")

            viewModel.onAction(ListDetailAction.DeleteItem("milk"))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).deletedItems).isEmpty()
            assertThat(items.deleted).isEmpty()

            viewModel.removals.keep(viewModel.removals.pending.value!!.token)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.deleted).containsExactly("milk")
    }

    @Test
    fun `checked items past the clearing time leave by themselves, the way the list deletes`() = runTest {
        lists.list.value = SharedList("l1", "s1", "Supermarket", "🛒", clearCheckedSeconds = 86_400)
        items.items.value = listOf(
            item("old", isChecked = true, checkedAt = 1),
            item("new", isChecked = true, checkedAt = System.currentTimeMillis()),
            item("bread"),
        )

        viewModel.uiState.test {
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).items.map { it.id }).containsExactly("bread", "new")
        }
        assertThat(items.deleted).containsExactly("old")

        viewModel.onAction(ListDetailAction.UpdateSettings(lists.list.value!!.copy(keepDeletedSeconds = 3_600)))
        items.items.value = listOf(item("older", isChecked = true, checkedAt = 1), item("bread"))
        viewModel.uiState.test {
            val state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.items.map { it.id }).containsExactly("bread")
            assertThat(state.deletedItems.map { it.id }).containsExactly("older")
        }
        assertThat(items.deleted).containsExactly("old")
        // The list's setting did it, not a person, so the space's history leaves both out.
        assertThat(items.quiet).containsExactly("old", "older")
    }

    @Test
    fun `a reminder rings on this phone, moves with the due day and goes with it`() = runTest {
        val nineOnDay100 = 100 * 86_400_000L + 9 * 3_600_000L
        items.items.value = listOf(item("milk").copy(dueDay = 100))

        viewModel.onAction(ListDetailAction.SetRemindAt("milk", nineOnDay100))
        assertThat(items.remindAt).containsExactly("milk" to nineOnDay100)
        assertThat(reminders.scheduled).containsExactly("milk" to nineOnDay100)

        items.items.value = listOf(item("milk").copy(dueDay = 100, remindAtMillis = nineOnDay100))
        viewModel.uiState.test { expectMostRecentItem() }
        viewModel.onAction(ListDetailAction.SetDueDay("milk", 103))
        val moved = moveReminder(nineOnDay100, 103)
        assertThat(items.remindAt.last()).isEqualTo("milk" to moved)
        assertThat(reminders.scheduled.last()).isEqualTo("milk" to moved)

        viewModel.onAction(ListDetailAction.SetDueDay("milk", null))
        viewModel.removals.flush()
        assertThat(reminders.cancelled).containsExactly("milk")
    }

    @Test
    fun `an item that is on the list already is opened or pointed at, not added again`() = runTest {
        items.items.value = listOf(item("Γάλα", isChecked = true), item("bread"))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.AddItem("2 γαλα"))
            viewModel.onAction(ListDetailAction.AddItem("BREAD"))
            viewModel.onAction(ListDetailAction.AddItem("3 eggs"))
            viewModel.onAction(ListDetailAction.AddItem("eggs"))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.checks).containsExactly("Γάλα" to false)
        assertThat(items.quantities).containsExactly("Γάλα" to 2)
        assertThat(items.added).containsExactly("eggs")
        assertThat(items.addedQuantities).containsExactly(3)
        viewModel.events.test {
            assertThat(awaitItem()).isEqualTo(ListDetailEvent.Existing("Γάλα", broughtBack = true))
            assertThat(awaitItem()).isEqualTo(ListDetailEvent.Existing("bread", broughtBack = false))
            assertThat(awaitItem()).isEqualTo(ListDetailEvent.Existing("eggs", broughtBack = false))
        }
    }

    @Test
    fun `pasted lines become items in their order, without the ones already there`() = runTest {
        items.items.value = listOf(item("bread"))

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.AddItems(listOf("milk", "bread", "milk", "eggs")))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.added).containsExactly("milk", "eggs").inOrder()
    }

    @Test
    fun `a checked item that repeats comes back on its day`() = runTest {
        val today = java.time.LocalDate.now().toEpochDay()
        items.items.value = listOf(
            item("weekly", isChecked = true, checkedAt = 0).copy(repeat = Repeat.WEEKLY, dueDay = today - 7),
            item("later", isChecked = true, checkedAt = System.currentTimeMillis()).copy(repeat = Repeat.WEEKLY, dueDay = today),
        )

        viewModel.uiState.test { expectMostRecentItem() }

        assertThat(items.broughtBack).containsExactly("weekly" to today)
    }

    @Test
    fun `deleted items whose time is up are removed when the list is read`() = runTest {
        lists.list.value = SharedList("l1", "s1", "Supermarket", "🛒", keepDeletedSeconds = 3_600)
        items.items.value = listOf(item("old", deletedAt = 1), item("new", deletedAt = System.currentTimeMillis()), item("bread"))

        viewModel.uiState.test {
            val state = expectMostRecentItem() as ListDetailUiState.Ready
            assertThat(state.items.map { it.id }).containsExactly("bread")
            assertThat(state.deletedItems.map { it.id }).containsExactly("new")
        }

        assertThat(items.deleted).containsExactly("old")
        assertThat(items.quiet).containsExactly("old")
    }

    @Test
    fun `a receipt checks the confirmed items with their price and remembers a pairing made by hand`() = runTest {
        items.items.value = listOf(item("Γάλα"), item("Yogurt"), item("Λεμόνια"))
        receipts.text = "ΓΑΛΑ ΦΡΕΣΚΟ 1L 1,45 B\nΓΙΑΟΥΡΤΙ ΦΑΓΕ 2% 3,89 B\nΣΥΝΟΛΟ 5,34"

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.ReadReceipt("content://receipt"))
            val review = (expectMostRecentItem() as ListDetailUiState.Ready).receipt as ReceiptCheck.Review
            // Yogurt is printed in Greek, so nothing guesses it; the user pairs it by hand.
            assertThat(review.matches.map { it.item?.id }).containsExactly("Γάλα", null).inOrder()

            viewModel.onAction(ListDetailAction.ApplyReceipt(mapOf(0 to "Γάλα", 1 to "Yogurt")))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).receipt).isNull()
        }

        viewModel.events.test { assertThat(awaitItem()).isEqualTo(ListDetailEvent.ReceiptApplied(2)) }
        assertThat(items.checks).containsExactly("Γάλα" to true, "Yogurt" to true)
        assertThat(items.prices).containsExactly("Γάλα" to 145L, "Yogurt" to 389L)
        // Lemons were not on the receipt: they stay open. Only the pairing the guess missed is learned.
        assertThat(receipts.remembered).containsExactly("γιαουρτι φαγε", "yogurt")
    }

    @Test
    fun `a list without prices gets its items checked and no prices`() = runTest {
        lists.list.value = SharedList("l1", "s1", "Supermarket", "🛒", features = setOf(ListFeature.QUANTITY))
        items.items.value = listOf(item("Γάλα"))
        receipts.text = "ΓΑΛΑ 1,45"

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.ReadReceipt("content://receipt"))
            viewModel.onAction(ListDetailAction.ApplyReceipt(mapOf(0 to "Γάλα")))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(items.checks).containsExactly("Γάλα" to true)
        assertThat(items.prices).isEmpty()
    }

    @Test
    fun `a receipt that cannot be read closes the check and says so`() = runTest {
        receipts.text = null

        viewModel.uiState.test {
            expectMostRecentItem()
            viewModel.onAction(ListDetailAction.ReadReceipt("content://receipt"))
            assertThat((expectMostRecentItem() as ListDetailUiState.Ready).receipt).isNull()
        }

        viewModel.events.test { assertThat(awaitItem()).isEqualTo(ListDetailEvent.ReceiptUnreadable) }
    }

    private fun item(
        id: String,
        isChecked: Boolean = false,
        createdAt: Long = 0,
        isHeader: Boolean = false,
        deletedAt: Long? = null,
        checkedAt: Long? = null,
    ) = ListItem(
        id, id, isChecked, null, "Panos", null, null, createdAt,
        isHeader = isHeader, deletedAtMillis = deletedAt, checkedAtMillis = checkedAt,
    )
}

private class FakeListRepository : ListRepository {
    val list = MutableStateFlow<SharedList?>(SharedList("l1", "s1", "Supermarket", "🛒"))
    var shoppingTrips = 0

    override fun observeLists(spaceId: String): Flow<List<SharedList>> = flowOf(emptyList())
    override fun observeList(ref: ListRef): Flow<SharedList?> = list
    override suspend fun createList(spaceId: String, name: String, emoji: String, features: Set<ListFeature>) = Unit
    override suspend fun updateList(ref: ListRef, name: String, emoji: String) = Unit
    override suspend fun setGiftForMe(ref: ListRef, enabled: Boolean) = Unit
    override suspend fun updateSettings(ref: ListRef, list: SharedList) {
        this.list.value = this.list.value?.copy(
            keepDeletedSeconds = list.keepDeletedSeconds,
            features = list.features,
            checkedPlacement = list.checkedPlacement,
            clearCheckedSeconds = list.clearCheckedSeconds,
            sort = list.sort,
            currency = list.currency,
        )
    }

    override suspend fun setBackgroundColor(ref: ListRef, color: Int?) {
        list.value = list.value?.copy(backgroundColor = color, hasPicture = false)
    }

    override suspend fun setBackgroundPicture(ref: ListRef, uri: String) {
        if (uri == "unreadable") throw IOException()
        list.value = list.value?.copy(backgroundColor = null, hasPicture = true)
    }

    override fun observeBackgroundPicture(ref: ListRef): Flow<ImageData?> = flowOf(ImageData(byteArrayOf(1)))
    override suspend fun setShowsAge(ref: ListRef, showsAge: Boolean) {
        list.value = list.value?.copy(showsAge = showsAge)
    }

    override suspend fun setMuted(ref: ListRef, muted: Boolean) = Unit
    val trashed = mutableListOf<Boolean>()

    override suspend fun copyList(from: ListRef, toSpaceId: String, keepTicks: Boolean, name: String?) = Unit
    override fun observeTrash(spaceId: String): Flow<List<SharedList>> = flowOf(emptyList())
    override suspend fun setTrashed(ref: ListRef, trashed: Boolean) {
        this.trashed += trashed
    }

    override suspend fun setArchived(ref: ListRef, archived: Boolean) = Unit
    override suspend fun deleteList(ref: ListRef) = Unit
    override suspend fun announceShopping(ref: ListRef) {
        shoppingTrips++
    }
}

private class FakeItemRepository : ItemRepository {
    val items = MutableStateFlow(emptyList<ListItem>())
    val added = mutableListOf<String>()
    val addedOrders = mutableListOf<Double?>()
    val addedQuantities = mutableListOf<Int>()
    val quantities = mutableListOf<Pair<String, Int>>()
    val broughtBack = mutableListOf<Pair<String, Long>>()
    val addedHeaders = mutableListOf<Boolean>()
    val deleted = mutableListOf<String>()

    /** Ids deleted or moved by the list's settings, which the space's history leaves out. */
    val quiet = mutableListOf<String>()
    val photosRemoved = mutableListOf<String>()
    val remindAt = mutableListOf<Pair<String, Long?>>()
    val checks = mutableListOf<Pair<String, Boolean>>()
    val voiceNotesRemoved = mutableListOf<String>()
    val prices = mutableListOf<Pair<String, Long?>>()
    var failPhoto = false

    override fun observeItems(list: ListRef): Flow<List<ListItem>> = items
    override fun observeSuggestions(spaceId: String): Flow<List<String>> = flowOf(emptyList())

    override suspend fun addItem(list: ListRef, text: String, link: String?, isHeader: Boolean, order: Double?, quantity: Int) {
        added += text
        addedQuantities += quantity
        // The store echoes the new item back, as Firestore does from its local copy.
        items.value += ListItem(text, text, false, null, "Panos", null, null, items.value.size.toLong(), isHeader = isHeader, order = order, quantity = quantity)
        addedOrders += order
        addedHeaders += isHeader
    }

    override suspend fun setPhoto(list: ListRef, itemId: String, photoUri: String) {
        if (failPhoto) throw IOException("cannot decode")
    }

    override suspend fun setDeleted(list: ListRef, itemIds: List<String>, deleted: Boolean, quietly: Boolean) {
        if (quietly) quiet += itemIds
        val at = if (deleted) System.currentTimeMillis() else null
        items.value = items.value.map { if (it.id in itemIds) it.copy(deletedAtMillis = at) else it }
    }

    val copies = mutableListOf<ListItem>()

    override suspend fun setOrders(list: ListRef, orders: Map<String, Double>) = Unit
    override suspend fun setPinned(list: ListRef, itemId: String, pinned: Boolean) = Unit
    override suspend fun setProgress(list: ListRef, itemId: String, progress: Int?) = Unit
    override suspend fun addCopies(list: ListRef, items: List<ListItem>) {
        copies += items
    }

    override suspend fun setArchived(list: ListRef, itemIds: List<String>, archived: Boolean) = Unit

    override suspend fun deleteItems(list: ListRef, itemIds: List<String>, quietly: Boolean) {
        deleted += itemIds
        if (quietly) quiet += itemIds
        items.value = items.value.filter { it.id !in itemIds }
    }

    override suspend fun loadPhoto(list: ListRef, itemId: String): ImageData? = null
    override suspend fun updateText(list: ListRef, itemId: String, text: String) = Unit
    override suspend fun setChecked(list: ListRef, itemId: String, checked: Boolean) {
        checks += itemId to checked
    }
    override suspend fun setLocation(list: ListRef, itemId: String, location: ItemLocation?) = Unit
    override suspend fun setLink(list: ListRef, itemId: String, link: String?) = Unit
    override suspend fun setNote(list: ListRef, itemId: String, note: String?) = Unit
    override suspend fun setQuantity(list: ListRef, itemId: String, quantity: Int) {
        quantities += itemId to quantity
    }
    override suspend fun setRepeat(list: ListRef, itemId: String, repeat: Repeat?) = Unit
    override suspend fun uncheckForNextRound(list: ListRef, item: ListItem, dueDay: Long) {
        broughtBack += item.id to dueDay
    }
    override suspend fun setPrice(list: ListRef, itemId: String, priceCents: Long?) {
        prices += itemId to priceCents
    }
    override suspend fun setDueDay(list: ListRef, itemId: String, dueDay: Long?) = Unit
    override suspend fun setRemindAt(list: ListRef, itemId: String, remindAtMillis: Long?) {
        remindAt += itemId to remindAtMillis
    }
    override suspend fun loadItem(list: ListRef, itemId: String): ListItem? = items.value.find { it.id == itemId }
    override suspend fun setClaimed(list: ListRef, itemId: String, claimed: Boolean) = Unit

    override suspend fun setWatched(list: ListRef, itemId: String, watched: Boolean) = Unit
    override suspend fun setVote(list: ListRef, itemId: String, up: Boolean?) = Unit
    override suspend fun setOrder(list: ListRef, itemId: String, order: Double) = Unit
    override suspend fun loadDueItems(throughDay: Long): List<ListItem> = emptyList()
    override suspend fun removePhoto(list: ListRef, itemId: String) {
        photosRemoved += itemId
        items.value = items.value.map { if (it.id == itemId) it.copy(thumbnail = null) else it }
    }

    override suspend fun setVoiceNote(list: ListRef, itemId: String, audioPath: String, seconds: Int) = Unit
    override suspend fun loadVoiceNote(list: ListRef, itemId: String): ByteArray? = null
    override suspend fun removeVoiceNote(list: ListRef, itemId: String) {
        voiceNotesRemoved += itemId
        items.value = items.value.map { if (it.id == itemId) it.copy(voiceSeconds = null) else it }
    }
}

private class FakeReminderScheduler : ReminderScheduler {
    val scheduled = mutableListOf<Pair<String, Long>>()
    val cancelled = mutableListOf<String>()
    override fun schedule(list: ListRef, itemId: String, atMillis: Long) {
        scheduled += itemId to atMillis
    }
    override fun cancel(itemId: String) {
        cancelled += itemId
    }
    override val dailyHour = 9
    override fun setDailyHour(hour: Int) = Unit
}

private class FakeSpaceRepository : SpaceRepository {
    override fun observeSpaces(): Flow<List<Space>> = flowOf(emptyList())
    override fun observeInvitations(): Flow<List<Space>> = flowOf(emptyList())
    override fun observeSpace(spaceId: String): Flow<Space?> = flowOf(null)
    override suspend fun createSpace(name: String) = Unit
    override suspend fun renameSpace(spaceId: String, name: String) = Unit
    override suspend fun joinWithCode(code: String) = JoinResult.Unavailable
    override suspend fun acceptInvitation(spaceId: String) = Unit
    override suspend fun declineInvitation(spaceId: String) = Unit
    override suspend fun inviteEmail(spaceId: String, email: String) = Unit
    override suspend fun cancelEmailInvite(spaceId: String, email: String) = Unit
    override suspend fun removeMember(space: Space, memberId: String) = Unit
    override suspend fun resetInviteCode(space: Space) = Unit
    override suspend fun leaveSpace(spaceId: String) = Unit
    override suspend fun deleteSpace(space: Space) = Unit
}

private class FakeAuthRepository : AuthRepository {
    override val currentUser: Flow<User?> = flowOf(User("u1", "Panos", "panos@example.com"))
    override suspend fun signInWithGoogle(idToken: String) = true
    override suspend fun registerDevice() = Unit
    override suspend fun signOut() = Unit
    override suspend fun deleteAccount(idToken: String) = true
    override suspend fun signInAsGuest() = true
    override suspend fun keepGuestLists(idToken: String) = true
    override suspend fun signInWithEmail(email: String, password: String) = EmailAuthResult.Success
    override suspend fun createAccount(name: String, email: String, password: String) = EmailAuthResult.Success
    override suspend fun sendPasswordReset(email: String) = EmailAuthResult.Success
    override suspend fun sendVerificationEmail() = true
    override suspend fun refreshEmailVerification() = Unit
    override suspend fun deleteAccountWithPassword(password: String) = true
    override val asksForName: Flow<Boolean> = flowOf(false)
    override suspend fun setName(name: String) = true
    override fun keepName() = Unit
    override suspend fun setPhoto(photoUri: String?) = true
}

private class FakeReceiptReader : ReceiptReader {
    /** What the photo reads as. Null makes reading fail. */
    var text: String? = ""
    val remembered = mutableMapOf<String, String>()

    override suspend fun read(photoUri: String): String = text ?: throw IOException("blurred")
    override fun corrections(): Map<String, String> = remembered.toMap()
    override fun remember(corrections: Map<String, String>) {
        remembered += corrections
    }
}
