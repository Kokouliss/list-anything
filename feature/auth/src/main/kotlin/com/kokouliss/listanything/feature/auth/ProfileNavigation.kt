package com.kokouliss.listanything.feature.auth

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The signed-in person's account and the app settings. */
@Serializable
data object ProfileKey : NavKey

/** The common questions, opened from the settings. */
@Serializable
data object HelpKey : NavKey

/** Row height, paper, swipes and the tick sound. */
@Serializable
data object LookKey : NavKey

/** Sync with the cloud, export and backups. */
@Serializable
data object DataKey : NavKey

/** Why a reminder may not come, with a test. */
@Serializable
data object RemindersHelpKey : NavKey

/** What came with the installed version. */
@Serializable
data object WhatsNewKey : NavKey

/** The welcome pages, to read again. */
@Serializable
data object WelcomeKey : NavKey

/** [onOpen] opens one of the keys above. [onTestNotification] shows a notification the way a reminder would. */
fun EntryProviderScope<NavKey>.profileEntries(onBack: () -> Unit, onOpen: (NavKey) -> Unit, onTestNotification: () -> Unit) {
    entry<ProfileKey> {
        ProfileRoute(onBack = onBack, onOpen = onOpen)
    }
    entry<HelpKey> {
        HelpScreen(onBack = onBack, onWelcome = { onOpen(WelcomeKey) })
    }
    entry<WelcomeKey> {
        Welcome(onDone = onBack)
    }
    entry<LookKey> {
        LookScreen(onBack = onBack)
    }
    entry<DataKey> {
        DataScreen(onBack = onBack)
    }
    entry<RemindersHelpKey> {
        RemindersHelpScreen(onBack = onBack, onTestNotification = onTestNotification)
    }
    entry<WhatsNewKey> {
        WhatsNewScreen(onBack = onBack)
    }
}
