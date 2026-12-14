package com.kokouliss.listanything.core.domain.model

import com.google.common.truth.Truth.assertThat
import java.time.ZoneId
import org.junit.Test

class ModelTest {

    @Test
    fun `a long stroke is thinned to about the limit and keeps both ends`() {
        val points = (0 until 1000).toList()
        val thinned = points.thinnedTo(400)

        assertThat(thinned.size).isAtMost(401)
        assertThat(thinned.first()).isEqualTo(0)
        assertThat(thinned.last()).isEqualTo(999)
        assertThat((0 until 10).toList().thinnedTo(400)).hasSize(10)
    }

    @Test
    fun `generated invite codes are valid`() {
        repeat(50) { assertThat(InviteCode.isValid(InviteCode.generate())).isTrue() }
    }

    @Test
    fun `invite codes are normalized the way people type them`() {
        assertThat(InviteCode.normalize(" abcd-2345 ")).isEqualTo("ABCD2345")
        assertThat(InviteCode.isValid("ABCD2345")).isTrue()
    }

    @Test
    fun `invite codes with look-alike characters or a wrong length are rejected`() {
        assertThat(InviteCode.isValid("ABCD234")).isFalse()
        assertThat(InviteCode.isValid("ABCD2340")).isFalse() // 0 is not in the alphabet
        assertThat(InviteCode.isValid("abcd2345")).isFalse()
    }

    @Test
    fun `emails are trimmed and lower-cased, and non-emails are rejected`() {
        assertThat(normalizeEmail("  Maria@Gmail.com ")).isEqualTo("maria@gmail.com")
        assertThat(normalizeEmail("maria")).isNull()
        assertThat(normalizeEmail("maria@gmail")).isNull()
        assertThat(normalizeEmail("a b@gmail.com")).isNull()
    }

    @Test
    fun `links get https in front and the scheme in lower case`() {
        assertThat(normalizeLink(" shop.gr/gift?id=1 ")).isEqualTo("https://shop.gr/gift?id=1")
        assertThat(normalizeLink("HTTP://shop.gr:8080/a|b")).isEqualTo("http://shop.gr:8080/a|b")
    }

    @Test
    fun `text that is not a web address is not a link`() {
        assertThat(normalizeLink("")).isNull()
        assertThat(normalizeLink("just some words")).isNull()
        assertThat(normalizeLink("https://shop.gr/" + "x".repeat(MAX_LINK_LENGTH))).isNull()
    }

    @Test
    fun `links that could do more than open a web page are refused`() {
        assertThat(normalizeLink("javascript:alert(1)")).isNull()
        assertThat(normalizeLink("intent://scan/#Intent;scheme=zxing;end")).isNull()
        assertThat(normalizeLink("file:///sdcard/secret.txt")).isNull()
        // Shows a trusted name but opens evil.example.
        assertThat(normalizeLink("https://bank.com@evil.example")).isNull()
    }

    @Test
    fun `open items come first, each group in the order it was added`() {
        val items = listOf(
            item("checked-early", isChecked = true, createdAt = 1),
            item("open-late", isChecked = false, createdAt = 4),
            item("checked-late", isChecked = true, createdAt = 3),
            item("open-early", isChecked = false, createdAt = 2),
        )

        assertThat(items.sortedForDisplay().map { it.id })
            .containsExactly("open-early", "open-late", "checked-early", "checked-late")
            .inOrder()
    }

    @Test
    fun `an invite link gives back its code and other text gives none`() {
        assertThat(InviteCode.fromLink(InviteCode.link("ABCD2345"))).isEqualTo("ABCD2345")
        assertThat(InviteCode.fromLink("https://evil.example/join/ABCD2345")).isNull()
        assertThat(InviteCode.fromLink(InviteCode.link("ABC"))).isNull()
    }

    @Test
    fun `inside a section open items come before checked ones`() {
        val items = listOf(
            item("milk", isChecked = true, createdAt = 1),
            item("bread", isChecked = false, createdAt = 2),
            item("Bakery", isChecked = false, createdAt = 3, isHeader = true),
            item("cake", isChecked = true, createdAt = 4),
            item("pie", isChecked = false, createdAt = 5),
        )

        assertThat(items.sortedForDisplay().map { it.id })
            .containsExactly("bread", "milk", "Bakery", "pie", "cake").inOrder()
    }

    @Test
    fun `deleted items expire after the keep time, right away at zero, never when kept until removed`() {
        val old = item("old", isChecked = false, createdAt = 1).copy(deletedAtMillis = 1_000)
        val fresh = old.copy(id = "fresh", deletedAtMillis = 50_000)
        val live = old.copy(id = "live", deletedAtMillis = null)
        val items = listOf(old, fresh, live)

        assertThat(items.expiredDeleted(keepDeletedSeconds = 10, nowMillis = 20_000)).containsExactly(old)
        assertThat(items.expiredDeleted(keepDeletedSeconds = 0, nowMillis = 60_000)).containsExactly(old, fresh)
        assertThat(items.expiredDeleted(keepDeletedSeconds = KEEP_DELETED_FOREVER, nowMillis = Long.MAX_VALUE)).isEmpty()
    }

    @Test
    fun `a list can keep checked items in place or sort by name or due date, with the heading on top`() {
        val items = listOf(
            item("Bakery", isChecked = false, createdAt = 1, isHeader = true),
            item("pie", isChecked = true, createdAt = 2).copy(dueDay = 5),
            item("cake", isChecked = false, createdAt = 3),
            item("Bread", isChecked = false, createdAt = 4).copy(dueDay = 3),
        )

        assertThat(items.sortedForDisplay(checked = CheckedPlacement.IN_PLACE).map { it.id })
            .containsExactly("Bakery", "pie", "cake", "Bread").inOrder()
        assertThat(items.sortedForDisplay(ListSort.ALPHABETICAL).map { it.id })
            .containsExactly("Bakery", "Bread", "cake", "pie").inOrder()
        assertThat(items.sortedForDisplay(ListSort.DUE_DATE, CheckedPlacement.IN_PLACE).map { it.id })
            .containsExactly("Bakery", "Bread", "pie", "cake").inOrder()
    }

    @Test
    fun `a list sorted by votes puts the most wanted first and keeps the dragged order between ties`() {
        val items = listOf(
            item("tacos", isChecked = false, createdAt = 1),
            item("pizza", isChecked = false, createdAt = 2).copy(votesUp = setOf("a", "b"), votesDown = setOf("c")),
            item("sushi", isChecked = false, createdAt = 3).copy(votesDown = setOf("a")),
            item("souvlaki", isChecked = false, createdAt = 4).copy(votesUp = setOf("a", "b")),
            item("burgers", isChecked = false, createdAt = 5),
        )

        assertThat(items.map { it.score }).containsExactly(0, 1, -1, 2, 0).inOrder()
        assertThat(items.sortedForDisplay(ListSort.VOTES).map { it.id })
            .containsExactly("souvlaki", "pizza", "tacos", "burgers", "sushi").inOrder()
    }

    @Test
    fun `votes are off until a list turns them on, and a list without them is not sorted by them`() {
        val list = SharedList("l", "s", "Dinner", "🍽️")
        assertThat(list.features).doesNotContain(ListFeature.VOTE)
        assertThat(list.kind).isEqualTo(ListKind.EVERYTHING)

        val voting = list.withFeatures(list.features + ListFeature.VOTE).copy(sort = ListSort.VOTES)
        assertThat(voting.withFeatures(voting.features - ListFeature.CLAIM).sort).isEqualTo(ListSort.VOTES)
        assertThat(voting.withFeatures(ListKind.SHOPPING.features).sort).isEqualTo(ListSort.MANUAL)
        assertThat(list.copy(sort = ListSort.ALPHABETICAL).withFeatures(emptySet()).sort).isEqualTo(ListSort.ALPHABETICAL)
    }

    @Test
    fun `a reminder keeps its time of day when it moves to another due day`() {
        val utc = ZoneId.of("UTC")
        val nineOnDay100 = 100 * 86_400_000L + 9 * 3_600_000L

        assertThat(moveReminder(nineOnDay100, toDay = 103, zone = utc)).isEqualTo(103 * 86_400_000L + 9 * 3_600_000L)
    }

    @Test
    fun `checked items go stale after the clearing time and never when it is off`() {
        val old = item("old", isChecked = true, createdAt = 1).copy(checkedAtMillis = 1_000)
        val items = listOf(old, old.copy(id = "fresh", checkedAtMillis = 50_000), old.copy(id = "open", isChecked = false))

        assertThat(items.staleChecked(clearCheckedSeconds = 10, nowMillis = 20_000)).containsExactly(old)
        assertThat(items.staleChecked(clearCheckedSeconds = 0, nowMillis = Long.MAX_VALUE)).isEmpty()
    }

    @Test
    fun `an open item shows its age after a few days and a checked or dated one never does`() {
        val day = 86_400_000L
        val now = 100 * day
        val added = item("milk", isChecked = false, createdAt = now - 40 * day)

        assertThat(added.wear(now)).isEqualTo(1f)
        assertThat(added.copy(createdAtMillis = now - 2 * day).wear(now)).isEqualTo(0f)
        assertThat(added.copy(createdAtMillis = now - (FRESH_DAYS + OLDEST_DAYS) * day / 2).wear(now)).isWithin(0.01f).of(0.5f)
        // Unchecked yesterday: it waits since then, however long ago it was added.
        assertThat(added.copy(checkedAtMillis = now - day).wear(now)).isEqualTo(0f)
        assertThat(added.copy(isChecked = true).wear(now)).isEqualTo(0f)
        assertThat(added.copy(dueDay = 1).wear(now)).isEqualTo(0f)
        assertThat(added.copy(isHeader = true).wear(now)).isEqualTo(0f)
    }

    @Test
    fun `a dragged item gets a position between its new neighbours`() {
        val a = item("a", isChecked = false, createdAt = 10)
        val b = item("b", isChecked = false, createdAt = 20)
        val c = item("c", isChecked = false, createdAt = 30)
        val done = item("done", isChecked = true, createdAt = 5)

        assertThat(orderAfterMove(listOf(a, c, b, done), "c")).isEqualTo(15.0)
        assertThat(orderAfterMove(listOf(c, a, b, done), "c")).isLessThan(10.0)
        // Dropped among the checked items: it stays an open item, after the last open one.
        assertThat(orderAfterMove(listOf(a, b, done, c), "c")).isGreaterThan(20.0)
        assertThat(orderAfterMove(listOf(a, b), "gone")).isNull()
    }

    @Test
    fun `a new item for a section lands before the next heading`() {
        val items = listOf(
            item("Bakery", isChecked = false, createdAt = 10, isHeader = true),
            item("pie", isChecked = false, createdAt = 20),
            item("Butcher", isChecked = false, createdAt = 30, isHeader = true),
        )

        assertThat(orderAtEndOfSection(items, "Bakery")).isEqualTo(25.0)
        assertThat(orderAtEndOfSection(items, "Butcher")).isNull()
    }

    @Test
    fun `a new item for no section lands above the first heading`() {
        val bakery = item("Bakery", isChecked = false, createdAt = 10, isHeader = true)
        val butcher = item("Butcher", isChecked = false, createdAt = 30, isHeader = true)
        val loose = item("bag", isChecked = false, createdAt = 5)

        assertThat(orderAtEndOfSection(listOf(bakery, butcher), null)).isLessThan(10.0)
        assertThat(orderAtEndOfSection(listOf(loose, bakery, butcher), null)).isEqualTo(7.5)
        // A heading that someone deleted counts as no section.
        assertThat(orderAtEndOfSection(listOf(loose, bakery, butcher), "gone")).isEqualTo(7.5)
        assertThat(orderAtEndOfSection(listOf(loose), null)).isNull()
    }

    @Test
    fun `prices are read with a comma or a point and add up with the quantity`() {
        assertThat(parsePriceCents("12")).isEqualTo(1200)
        assertThat(parsePriceCents("12,5")).isEqualTo(1250)
        assertThat(parsePriceCents(" 0.99 ")).isEqualTo(99)
        assertThat(parsePriceCents("12.999")).isNull()
        assertThat(parsePriceCents("-3")).isNull()
        assertThat(parsePriceCents("")).isNull()

        val items = listOf(
            item("a", isChecked = false, createdAt = 1).copy(priceCents = 250, quantity = 3),
            item("b", isChecked = false, createdAt = 2).copy(priceCents = 100),
            item("c", isChecked = false, createdAt = 3),
        )
        assertThat(items.totalCents()).isEqualTo(850)
        assertThat(items.takeLast(1).totalCents()).isNull()
    }

    @Test
    fun `shared text becomes an item name and a link`() {
        assertThat(parseSharedText("https://shop.gr/p/1", "Blue scarf"))
            .isEqualTo(SharedContent("Blue scarf", "https://shop.gr/p/1"))
        assertThat(parseSharedText("Look at this scarf https://shop.gr/p/1", null))
            .isEqualTo(SharedContent("Look at this scarf", "https://shop.gr/p/1"))
        assertThat(parseSharedText("https://shop.gr/p/1", null))
            .isEqualTo(SharedContent("https://shop.gr/p/1", "https://shop.gr/p/1"))
        assertThat(parseSharedText("buy milk", null)).isEqualTo(SharedContent("buy milk", null))
        assertThat(parseSharedText("  ", null)).isNull()
        assertThat(parseSharedText("x".repeat(300), null)?.text).hasLength(MAX_ITEM_LENGTH)
    }

    @Test
    fun `accents, capitals and the final sigma do not tell two words apart`() {
        assertThat("Γάλα".folded()).isEqualTo("γαλα")
        assertThat("ΓΑΛΑ".folded()).isEqualTo("γαλα")
        assertThat("Πατάτες".folded()).isEqualTo("πατατεσ")
        assertThat("Crème Brûlée".folded()).isEqualTo("creme brulee")

        val items = listOf("ωμέγα", "Άλφα", "βήτα", "αλφάδι").mapIndexed { i, text ->
            item("$i", isChecked = false, createdAt = i.toLong()).copy(text = text)
        }
        assertThat(items.sortedForDisplay(ListSort.ALPHABETICAL).map { it.text })
            .containsExactly("Άλφα", "αλφάδι", "βήτα", "ωμέγα").inOrder()
        assertThat(items.sameAs("αλφα")?.text).isEqualTo("Άλφα")
        assertThat(items.sameAs("γάμμα")).isNull()
    }

    @Test
    fun `a pasted list becomes one text per line, without bullets and numbers`() {
        assertThat(pastedLines("- Milk\n• Bread\n\n1. Eggs\n2) Feta\n- [ ] Oil\n  plain  "))
            .containsExactly("Milk", "Bread", "Eggs", "Feta", "Oil", "plain").inOrder()
        assertThat(pastedLines("2 milk")).containsExactly("2 milk")
        assertThat(pastedLines("a\n".repeat(500))).hasSize(MAX_PASTED_LINES)
    }

    @Test
    fun `a number in the name of a new item says how many`() {
        assertThat(parseQuantity("2 milk")).isEqualTo(2 to "milk")
        assertThat(parseQuantity("3x γάλα")).isEqualTo(3 to "γάλα")
        assertThat(parseQuantity("milk x3")).isEqualTo(3 to "milk")
        assertThat(parseQuantity("γάλα χ2")).isEqualTo(2 to "γάλα")
        assertThat(parseQuantity("4 × eggs")).isEqualTo(4 to "eggs")
        // A weight is not a count, and neither is a year or a name with a digit in it.
        assertThat(parseQuantity("2 kg potatoes")).isEqualTo(1 to "2 kg potatoes")
        assertThat(parseQuantity("2 κιλά πατάτες")).isEqualTo(1 to "2 κιλά πατάτες")
        assertThat(parseQuantity("2027 calendar")).isEqualTo(1 to "2027 calendar")
        assertThat(parseQuantity("1 milk")).isEqualTo(1 to "1 milk")
        assertThat(parseQuantity("milk")).isEqualTo(1 to "milk")
        assertThat(parseQuantity("xbox")).isEqualTo(1 to "xbox")
        assertThat(parseQuantity("0x milk")).isEqualTo(1 to "0x milk")
    }

    @Test
    fun `a checked item that repeats comes back on the first day of its rhythm after the check`() {
        val monday = java.time.LocalDate.of(2026, 11, 23).toEpochDay()
        val utc = ZoneId.of("UTC")
        fun checkedOn(day: Long, repeat: Repeat?) = item("a", isChecked = true, createdAt = 1)
            .copy(dueDay = monday, repeat = repeat, checkedAtMillis = day * 86_400_000L + 3_600_000L)

        // Done early, on time and a week late: always the next Monday that is still ahead.
        assertThat(checkedOn(monday - 2, Repeat.WEEKLY).returnsOn(utc)).isEqualTo(monday + 7)
        assertThat(checkedOn(monday, Repeat.WEEKLY).returnsOn(utc)).isEqualTo(monday + 7)
        assertThat(checkedOn(monday + 9, Repeat.WEEKLY).returnsOn(utc)).isEqualTo(monday + 14)
        assertThat(checkedOn(monday, Repeat.DAILY).returnsOn(utc)).isEqualTo(monday + 1)
        // The 31st stays the 31st after a short month.
        val jan31 = java.time.LocalDate.of(2027, 1, 31).toEpochDay()
        assertThat(Repeat.MONTHLY.next(jan31, after = jan31)).isEqualTo(java.time.LocalDate.of(2027, 2, 28).toEpochDay())
        assertThat(Repeat.MONTHLY.next(jan31, after = jan31 + 40)).isEqualTo(java.time.LocalDate.of(2027, 3, 31).toEpochDay())
        assertThat(Repeat.YEARLY.next(monday, after = monday)).isEqualTo(java.time.LocalDate.of(2027, 11, 23).toEpochDay())

        // Open items, items without a rhythm and items without a day stay where they are.
        assertThat(checkedOn(monday, null).returnsOn(utc)).isNull()
        assertThat(checkedOn(monday, Repeat.WEEKLY).copy(isChecked = false).returnsOn(utc)).isNull()
        assertThat(checkedOn(monday, Repeat.WEEKLY).copy(dueDay = null).returnsOn(utc)).isNull()

        val items = listOf(checkedOn(monday, Repeat.WEEKLY), checkedOn(monday, Repeat.MONTHLY).copy(id = "b"))
        assertThat(items.returning(today = monday + 6, utc)).isEmpty()
        assertThat(items.returning(today = monday + 7, utc).map { (item, day) -> item.id to day }).containsExactly("a" to monday + 7)
        // It is not cleared with the other checked items while it waits.
        assertThat(items.staleChecked(clearCheckedSeconds = 1, nowMillis = Long.MAX_VALUE)).isEmpty()
    }

    @Test
    fun `progress counts open items out of all, without headings and deleted ones`() {
        val items = listOf(
            item("h", isChecked = false, createdAt = 0, isHeader = true),
            item("a", isChecked = false, createdAt = 1),
            item("b", isChecked = true, createdAt = 2),
            item("c", isChecked = false, createdAt = 3).copy(deletedAtMillis = 5),
        )
        assertThat(items.progress()).isEqualTo(ListProgress(open = 1, total = 2))
        assertThat(emptyList<ListItem>().progress()).isEqualTo(ListProgress(0, 0))
    }

    @Test
    fun `a list knows what it is set up for from its features`() {
        val list = SharedList("l", "s", "Shop", "🛒")
        assertThat(list.kind).isEqualTo(ListKind.EVERYTHING)
        assertThat(list.copy(features = ListKind.TODO.features).kind).isEqualTo(ListKind.TODO)
        assertThat(list.copy(features = emptySet()).kind).isEqualTo(ListKind.NOTES)
        assertThat(list.copy(features = setOf(ListFeature.PRICE)).kind).isEqualTo(ListKind.EVERYTHING)
    }

    @Test
    fun `items show the names their people use now, and keep the old one for someone who left`() {
        val names = mapOf("u1" to "Panos K", "u2" to "Maria")
        val item = item("milk", isChecked = true, createdAt = 1).copy(
            createdById = "u1", checkedById = "u2", checkedByName = "maria.p", claimedById = "u3", claimedByName = "Nikos",
        )

        val named = item.withNames(names)

        assertThat(named.createdByName).isEqualTo("Panos K")
        assertThat(named.checkedByName).isEqualTo("Maria")
        assertThat(named.claimedByName).isEqualTo("Nikos")
        // An unchecked item that still has a checker's id gets no name back.
        assertThat(item.copy(checkedByName = null).withNames(names).checkedByName).isNull()
        // Items from before ids were stored keep their name.
        assertThat(item.copy(createdById = null).withNames(names).createdByName).isEqualTo("Panos")
    }

    @Test
    fun `a pinned item leads the open ones and is an item like the others once it is checked`() {
        val items = listOf(item("a", false, 1), item("b", false, 2).copy(isPinned = true), item("c", true, 3).copy(isPinned = true), item("d", true, 4))

        assertThat(items.sortedForDisplay().map { it.id }).containsExactly("b", "a", "c", "d").inOrder()
    }

    @Test
    fun `newest first and by person order the items of a section`() {
        val items = listOf(item("a", false, 1), item("b", false, 2).copy(createdByName = "Anna"), item("c", false, 3))

        assertThat(items.sortedForDisplay(ListSort.NEWEST).map { it.id }).containsExactly("c", "b", "a").inOrder()
        assertThat(items.sortedForDisplay(ListSort.PERSON).map { it.id }).containsExactly("b", "a", "c").inOrder()
    }

    private val sections = listOf(
        item("x", false, 1),
        item("H1", false, 2, isHeader = true),
        item("a", false, 3),
        item("H2", false, 4, isHeader = true),
        item("b", false, 5),
        item("c", false, 6),
    )

    @Test
    fun `a section is its heading with the items down to the next heading`() {
        assertThat(sections.section("H1").map { it.id }).containsExactly("H1", "a").inOrder()
        assertThat(sections.section(null).map { it.id }).containsExactly("x")
        assertThat(sections.section("gone")).isEmpty()
    }

    @Test
    fun `a section that moves up swaps places with the one above and nothing else moves`() {
        val orders = sections.ordersAfterSectionMove("H2", up = true)

        assertThat(orders).containsExactly("H2", 2.0, "b", 3.0, "c", 4.0, "H1", 5.0, "a", 6.0)
        val moved = sections.map { it.copy(order = orders[it.id] ?: it.order) }.sortedBy { it.sortKey }
        assertThat(moved.map { it.id }).containsExactly("x", "H2", "b", "c", "H1", "a").inOrder()
        // The first section has none above it, the last none below.
        assertThat(sections.ordersAfterSectionMove("H1", up = true)).isEmpty()
        assertThat(sections.ordersAfterSectionMove("H2", up = false)).isEmpty()
    }

    @Test
    fun `a folded section hides its items and keeps its heading`() {
        assertThat(sections.withoutFolded(setOf("H1")).map { it.id }).containsExactly("x", "H1", "H2", "b", "c").inOrder()
        assertThat(sections.withoutFolded(emptySet())).isEqualTo(sections)
    }

    @Test
    fun `copies land open, in order, between the copied rows and the next row`() {
        val all = listOf(item("a", false, 1), item("b", true, 2), item("c", false, 10))

        val copies = all.copiesAfter(all.take(2))

        assertThat(copies.map { it.id }).containsExactly("a", "b").inOrder()
        assertThat(copies.none { it.isChecked }).isTrue()
        assertThat(copies[0].sortKey).isGreaterThan(2.0)
        assertThat(copies[1].sortKey).isGreaterThan(copies[0].sortKey)
        assertThat(copies[1].sortKey).isLessThan(10.0)
        // After the last row of the list there is room without end.
        assertThat(all.copiesAfter(all.takeLast(1)).single().sortKey).isGreaterThan(10.0)
    }

    @Test
    fun `a list that counts days shows the due day, and for a repeating item the coming round`() {
        val once = item("a", false, 1).copy(dueDay = 100)
        val yearly = once.copy(repeat = Repeat.YEARLY)

        assertThat(once.countdownDay(today = 150)).isEqualTo(100)
        assertThat(item("b", false, 1).countdownDay(today = 150)).isNull()
        assertThat(yearly.countdownDay(today = 50)).isEqualTo(100)
        assertThat(yearly.countdownDay(today = 150)).isEqualTo(Repeat.YEARLY.next(100, after = 149))
        assertThat(yearly.countdownDay(today = 150)).isAtLeast(150)
    }

    @Test
    fun `a list leaves the trash for good after thirty days`() {
        val day = 86_400_000L
        val lists = listOf(
            SharedList("old", "s", "Old", "x", deletedAtMillis = 0),
            SharedList("fresh", "s", "Fresh", "x", deletedAtMillis = day),
            SharedList("kept", "s", "Kept", "x"),
        )

        assertThat(lists.expiredTrash(nowMillis = TRASH_DAYS * day).map { it.id }).containsExactly("old")
    }

    @Test
    fun `a link to a list is read back, and anything else is not one`() {
        assertThat(ListLink.parse(ListLink.of("space1", "list1"))).containsExactly("space1", "list1").inOrder()
        assertThat(ListLink.parse(ListLink.of("space1", "list1", ListLink.ADD))).containsExactly("space1", "list1", "add").inOrder()
        assertThat(ListLink.parse(InviteCode.link("ABCD2345"))).isNull()
        assertThat(ListLink.parse(ListLink.of("space1", "list1") + "/a/b")).isNull()
        assertThat(ListLink.parse(ListLink.of("space 1", "../x"))).isNull()
    }

    @Test
    fun `the export holds every list and item, with quotes and new lines escaped`() {
        val space = Space("s1", "Family", "u1", "ABCD2345", emptyList(), emptyList())
        val list = SharedList("l1", "s1", "The \"big\" shop", "x")
        val items = listOf(item("Milk", true, 2).copy(note = "two\nlines", isPinned = true), item("Dairy", false, 1, isHeader = true))

        val text = exportJson(listOf(ExportedSpace(space, listOf(list to items))), exportedAtMillis = 7)

        assertThat(text).startsWith("{\"app\":\"List Anything\",\"format\":2,\"exportedAt\":7,")
        assertThat(text).contains("\"name\":\"The \\\"big\\\" shop\"")
        assertThat(text).contains("\"note\":\"two\\nlines\"")
        assertThat(text).contains("\"pinned\":true")
        // In the order of the list: the heading first.
        assertThat(text.indexOf("Dairy")).isLessThan(text.indexOf("Milk"))
    }

    @Test
    fun `an export names the photo and the voice note of an item only when it carries them`() {
        val space = Space("s1", "Home", "u1", "CODE", emptyList(), emptyList())
        val items = listOf(item("Milk", false, 1).copy(thumbnail = ImageData(byteArrayOf(1)), voiceSeconds = 4))
        val spaces = listOf(ExportedSpace(space, listOf(SharedList("l1", "s1", "Shop", "x") to items)))

        val withMedia = exportJson(spaces, exportedAtMillis = 7, withMedia = true)

        assertThat(withMedia).contains("\"photo\":\"photos/Milk.jpg\"")
        assertThat(withMedia).contains("\"voice\":\"voice/Milk.m4a\",\"voiceSeconds\":4")
        assertThat(exportJson(spaces, exportedAtMillis = 7)).doesNotContain("photos/")
    }

    @Test
    fun `a row carried to another column of the board joins the end of that section`() {
        val rows = listOf(
            item("Loose", false, 1),
            item("Dairy", false, 2, isHeader = true),
            item("Milk", false, 3),
            item("Bakery", false, 4, isHeader = true),
            item("Bread", false, 5),
        )

        // Below the milk and above the next heading.
        assertThat(orderInSection(rows, "Loose", "Dairy")).isEqualTo(3.5)
        // The last section has nothing after it.
        assertThat(orderInSection(rows, "Loose", "Bakery")).isGreaterThan(5.0)
        // Out of the sections: below the loose row and above the first heading.
        assertThat(orderInSection(rows, "Milk", null)).isEqualTo(1.5)
        // Let go over its own column, or over a heading that is gone.
        assertThat(orderInSection(rows, "Milk", "Dairy")).isNull()
        assertThat(orderInSection(rows, "Milk", "Gone")).isNull()
    }

    private fun item(id: String, isChecked: Boolean, createdAt: Long, isHeader: Boolean = false) =
        ListItem(id, id, isChecked, null, "Panos", null, null, createdAt, isHeader = isHeader)
}
