package com.kokouliss.listanything

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.kokouliss.listanything.core.domain.model.ListRef

/** The action of the "Search" entry in res/xml/shortcuts.xml. */
internal const val ACTION_SEARCH = "com.kokouliss.listanything.SEARCH"

// The same extras a notification about a list carries, so MainActivity opens both the same way.
private fun openList(context: Context, ref: ListRef, adding: Boolean = false) =
    Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .putExtra("spaceId", ref.spaceId)
        .putExtra("listId", ref.listId)
        .putExtra("adding", adding)

private fun listShortcut(context: Context, ref: ListRef, name: String, emoji: String) =
    ShortcutInfoCompat.Builder(context, "list-${ref.listId}")
        .setShortLabel("$emoji $name".trim())
        .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
        .setIntent(openList(context, ref))
        .build()

/**
 * A list was opened: holding the app icon now offers that list, and "Add to" it. The phone keeps
 * the few lists used last and drops the oldest by itself.
 */
internal fun noteListShown(context: Context, ref: ListRef, name: String, emoji: String) {
    ShortcutManagerCompat.pushDynamicShortcut(context, listShortcut(context, ref, name, emoji))
    ShortcutManagerCompat.pushDynamicShortcut(
        context,
        ShortcutInfoCompat.Builder(context, "add")
            .setShortLabel(context.getString(R.string.shortcut_add_to, name))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(openList(context, ref, adding = true))
            .build(),
    )
}

internal fun canPinShortcut(context: Context): Boolean = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

/** Asks the home screen to take a shortcut to the list. The home screen shows its own confirmation. */
internal fun pinListShortcut(context: Context, ref: ListRef, name: String, emoji: String) {
    ShortcutManagerCompat.requestPinShortcut(context, listShortcut(context, ref, name, emoji), null)
}

/** After signing out, the icon must not go on naming the lists of whoever was here. */
internal fun forgetListShortcuts(context: Context) = ShortcutManagerCompat.removeAllDynamicShortcuts(context)
