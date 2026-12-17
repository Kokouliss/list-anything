package com.kokouliss.listanything.core.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** What a swipe across an item does. [key] is what the phone stores, so renaming an entry keeps the choice. */
enum class SwipeAction(val key: String) { NONE("none"), DELETE("delete"), CHECK("check"), PIN("pin"), EDIT("edit") }

/** How much room a row of a list takes. */
enum class RowDensity(val key: String) { COMPACT("compact"), NORMAL("normal"), ROOMY("roomy") }

/** The paper the app is drawn on by day. Manila is the notepad it started with. */
enum class PaperTone(val key: String) { MANILA("manila"), WHITE("white"), SKY("sky"), ROSE("rose"), MINT("mint") }

/** The name of each paper, for the settings and the first-run questions. */
fun PaperTone.label(): Int = when (this) {
    PaperTone.MANILA -> R.string.core_ui_paper_manila
    PaperTone.WHITE -> R.string.core_ui_paper_white
    PaperTone.SKY -> R.string.core_ui_paper_sky
    PaperTone.ROSE -> R.string.core_ui_paper_rose
    PaperTone.MINT -> R.string.core_ui_paper_mint
}

/** The sizes the text size setting offers, as a factor on the phone's own font size. */
val TextScales = listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f)

/**
 * The choices that belong to this phone and not to the account: how the app looks and behaves here.
 * Each one is Compose state, so a screen that reads it redraws when it changes.
 */
class DevicePrefs private constructor(private val store: SharedPreferences) {

    var textScale by pref({ getFloat("text_scale", 1f) }) { putFloat("text_scale", it) }
    var density by keyed("density", RowDensity.entries, RowDensity.NORMAL) { it.key }
    var swipeLeft by keyed("swipe_left", SwipeAction.entries, SwipeAction.DELETE) { it.key }
    var swipeRight by keyed("swipe_right", SwipeAction.entries, SwipeAction.NONE) { it.key }
    var paperTone by keyed("paper", PaperTone.entries, PaperTone.MANILA) { it.key }
    var wallpaperColors by flag("wallpaper_colors", false)
    var tickSound by flag("tick_sound", true)
    var appLock by flag("app_lock", false)
    var hideReminderText by flag("hide_reminder_text", false)

    /** The daily reminder carries the count of due items as the number on the app icon. */
    var badgeCountsDue by flag("badge_due", true)

    /** The first-run questions were answered or skipped. */
    var onboarded by flag("onboarded", false)
    var ratingAsked by flag("rating_asked", false)
    var opens by pref({ getInt("opens", 0) }) { putInt("opens", it) }

    /** The welcome pages were read or skipped, or this phone had the app before they existed. */
    var welcomed by flag("welcomed", false)

    /** The edition of "What's new" this phone last showed. The list of news carries the number. */
    var seenNews by pref({ getInt("seen_news", 0) }) { putInt("seen_news", it) }
    var lastSyncMillis by pref({ getLong("last_sync", 0L) }) { putLong("last_sync", it) }

    /** The folder a weekly copy of all lists is written to, as the address the phone's file picker gave. Null: no backups. */
    var backupFolder by pref({ getString("backup_folder", null) }) { putString("backup_folder", it) }

    /** Ids of the section headings that are folded shut on this phone. */
    var foldedSections by ids("folded_sections")

    /** Ids of the lists shown as a board, a column per section. */
    var boardLists by ids("board_lists")

    /** Ids of the lists this person archived for themselves, on this phone. */
    var archivedLists by ids("archived_lists")

    private fun <T> pref(read: SharedPreferences.() -> T, write: SharedPreferences.Editor.(T) -> Unit) =
        object : ReadWriteProperty<Any?, T> {
            private val state = mutableStateOf(store.read())
            override fun getValue(thisRef: Any?, property: KProperty<*>): T = state.value
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
                state.value = value
                store.edit { write(value) }
            }
        }

    private fun flag(name: String, default: Boolean) = pref({ getBoolean(name, default) }) { putBoolean(name, it) }

    private fun ids(name: String) = pref({ getStringSet(name, emptySet()).orEmpty().toSet() }) { putStringSet(name, it) }

    private fun <T> keyed(name: String, entries: List<T>, default: T, key: (T) -> String) =
        pref({ getString(name, null).let { stored -> entries.firstOrNull { key(it) == stored } ?: default } }) { putString(name, key(it)) }

    companion object {
        @Volatile
        private var instance: DevicePrefs? = null

        fun of(context: Context): DevicePrefs = instance ?: synchronized(this) {
            instance ?: DevicePrefs(context.applicationContext.getSharedPreferences("device", Context.MODE_PRIVATE).also { settleWelcome(context, it) })
                .also { instance = it }
        }

        /**
         * Decided once, the first time a version with the welcome runs: a phone that got it as an
         * update already knows the app, so only a fresh install is welcomed.
         */
        private fun settleWelcome(context: Context, store: SharedPreferences) {
            if (store.contains("welcomed")) return
            val app = context.packageManager.getPackageInfo(context.packageName, 0)
            store.edit { putBoolean("welcomed", app.lastUpdateTime > app.firstInstallTime) }
        }
    }
}

@Composable
fun devicePrefs(): DevicePrefs = DevicePrefs.of(LocalContext.current)

/** This set with [id] in it when [on], and without it when not. */
fun Set<String>.with(id: String, on: Boolean): Set<String> = if (on) this + id else this - id
