package com.kokouliss.listanything.feature.lists

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** One list with its items. */
@Serializable
data class ListDetailKey(
    val spaceId: String,
    val listId: String,
    /** Opens with the add bar out, for the plus on the home-screen widget. */
    val adding: Boolean = false,
    /** Opens with the sheet of this item, for a link to it. */
    val itemId: String? = null,
) : NavKey

/** Asks which list gets a link that another app shared. [text] becomes the item, [link] its link. */
@Serializable
data class ShareKey(val text: String, val link: String?) : NavKey

fun EntryProviderScope<NavKey>.listsEntries(
    onBack: () -> Unit,
    onSharedItemAdded: (spaceId: String, listId: String) -> Unit,
    /** The list was deleted or access to it ended: the screen closes and [message] goes on the one below. */
    onGone: (message: String) -> Unit,
    /** Puts a widget of the list on the home screen. Null when the launcher cannot place widgets on request. */
    onPinToHome: ((spaceId: String, listId: String) -> Unit)? = null,
    /** A list is on screen: the app icon's shortcuts follow the lists that are used. */
    onListShown: ((spaceId: String, listId: String, name: String, emoji: String) -> Unit)? = null,
    /** Puts a shortcut to the list on the home screen. Null when the launcher cannot take one on request. */
    onPinShortcut: ((spaceId: String, listId: String, name: String, emoji: String) -> Unit)? = null,
) {
    entry<ShareKey> { key ->
        ShareRoute(key = key, onAdded = onSharedItemAdded, onBack = onBack)
    }
    entry<ListDetailKey> { key ->
        ListDetailRoute(
            viewModel = hiltViewModel<ListDetailViewModel, ListDetailViewModel.Factory> { it.create(key) },
            onBack = onBack,
            onGone = onGone,
            startAdding = key.adding,
            onPinToHome = onPinToHome?.let { pin -> { pin(key.spaceId, key.listId) } },
            startItemId = key.itemId,
            onShown = onListShown?.let { shown -> { name, emoji -> shown(key.spaceId, key.listId, name, emoji) } },
            onPinShortcut = onPinShortcut?.let { pin -> { name, emoji -> pin(key.spaceId, key.listId, name, emoji) } },
        )
    }
}
