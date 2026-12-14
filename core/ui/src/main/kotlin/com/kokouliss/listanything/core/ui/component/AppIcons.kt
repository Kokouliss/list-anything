package com.kokouliss.listanything.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.kokouliss.listanything.core.ui.R

/** Material Symbols (outlined) shipped as vector drawables in this module. */
object AppIcons {
    val Add = R.drawable.core_ui_ic_add
    val Alarm = R.drawable.core_ui_ic_alarm
    val ArrowDropDown = R.drawable.core_ui_ic_arrow_drop_down
    val ArrowBack = R.drawable.core_ui_ic_arrow_back
    val Camera = R.drawable.core_ui_ic_photo_camera
    val Chat = R.drawable.core_ui_ic_chat
    val Check = R.drawable.core_ui_ic_check
    val Checklist = R.drawable.core_ui_ic_checklist
    val Close = R.drawable.core_ui_ic_close
    val CloudOff = R.drawable.core_ui_ic_cloud_off
    val ContentCopy = R.drawable.core_ui_ic_content_copy
    val Delete = R.drawable.core_ui_ic_delete
    val DeleteSweep = R.drawable.core_ui_ic_delete_sweep
    val DragHandle = R.drawable.core_ui_ic_drag_handle
    val Draw = R.drawable.core_ui_ic_draw
    val Edit = R.drawable.core_ui_ic_edit
    val Event = R.drawable.core_ui_ic_event
    val Gift = R.drawable.core_ui_ic_gift
    val Hand = R.drawable.core_ui_ic_back_hand
    val Group = R.drawable.core_ui_ic_group
    val GroupAdd = R.drawable.core_ui_ic_group_add
    val Description = R.drawable.core_ui_ic_description
    val Help = R.drawable.core_ui_ic_help
    val History = R.drawable.core_ui_ic_history
    val Policy = R.drawable.core_ui_ic_policy
    val Star = R.drawable.core_ui_ic_star
    val Image = R.drawable.core_ui_ic_image
    val Language = R.drawable.core_ui_ic_language
    val Link = R.drawable.core_ui_ic_link
    val Location = R.drawable.core_ui_ic_location_on
    val Logout = R.drawable.core_ui_ic_logout
    val Mail = R.drawable.core_ui_ic_mail
    val Map = R.drawable.core_ui_ic_map
    val Mic = R.drawable.core_ui_ic_mic
    val MoreVert = R.drawable.core_ui_ic_more_vert
    val Notes = R.drawable.core_ui_ic_notes
    val Notifications = R.drawable.core_ui_ic_notifications
    val NotificationsOff = R.drawable.core_ui_ic_notifications_off
    val OpenInNew = R.drawable.core_ui_ic_open_in_new
    val Palette = R.drawable.core_ui_ic_palette
    val PersonAdd = R.drawable.core_ui_ic_person_add
    val Play = R.drawable.core_ui_ic_play_arrow
    val QrCodeScanner = R.drawable.core_ui_ic_qr_code_scanner
    val Refresh = R.drawable.core_ui_ic_refresh
    val Remove = R.drawable.core_ui_ic_remove
    val Repeat = R.drawable.core_ui_ic_repeat
    val Restore = R.drawable.core_ui_ic_restore_from_trash
    val Search = R.drawable.core_ui_ic_search
    val Send = R.drawable.core_ui_ic_send
    val Settings = R.drawable.core_ui_ic_settings
    val Widgets = R.drawable.core_ui_ic_widgets
    val PictureAsPdf = R.drawable.core_ui_ic_picture_as_pdf
    val Print = R.drawable.core_ui_ic_print
    val Share = R.drawable.core_ui_ic_share
    val ShoppingCart = R.drawable.core_ui_ic_shopping_cart
    val Stop = R.drawable.core_ui_ic_stop
    val ThumbDown = R.drawable.core_ui_ic_thumb_down
    val ThumbUp = R.drawable.core_ui_ic_thumb_up
    val Undo = R.drawable.core_ui_ic_undo
    val Pin = R.drawable.core_ui_ic_keep
    val Archive = R.drawable.core_ui_ic_archive
    val Unarchive = R.drawable.core_ui_ic_unarchive
    val Board = R.drawable.core_ui_ic_view_column
    val Sync = R.drawable.core_ui_ic_sync
    val Lock = R.drawable.core_ui_ic_lock
    val TextSize = R.drawable.core_ui_ic_format_size
    val ExpandMore = R.drawable.core_ui_ic_expand_more
    val ExpandLess = R.drawable.core_ui_ic_expand_less
    val Download = R.drawable.core_ui_ic_download
    val New = R.drawable.core_ui_ic_new_releases
    val Feedback = R.drawable.core_ui_ic_feedback
    val Sound = R.drawable.core_ui_ic_volume_up
    val Swipe = R.drawable.core_ui_ic_swipe

    // The icons a list can take, beside Notes, ShoppingCart, Gift and Checklist above.
    val Restaurant = R.drawable.core_ui_ic_restaurant
    val Flight = R.drawable.core_ui_ic_flight
    val Home = R.drawable.core_ui_ic_home
    val Movie = R.drawable.core_ui_ic_movie
    val Book = R.drawable.core_ui_ic_menu_book
    val Pharmacy = R.drawable.core_ui_ic_local_pharmacy
    val Pets = R.drawable.core_ui_ic_pets
    val Lightbulb = R.drawable.core_ui_ic_lightbulb
}

/**
 * The drawn icon and its name for each emoji a list can store, in the order the picker shows them.
 * The first one is the default.
 */
val ListIcons: Map<String, Pair<Int, Int>> = linkedMapOf(
    "📝" to (AppIcons.Notes to R.string.core_ui_list_icon_note),
    "🛒" to (AppIcons.ShoppingCart to R.string.core_ui_list_icon_cart),
    "🍽️" to (AppIcons.Restaurant to R.string.core_ui_list_icon_food),
    "🎁" to (AppIcons.Gift to R.string.core_ui_list_icon_gift),
    "✅" to (AppIcons.Checklist to R.string.core_ui_list_icon_checklist),
    "✈️" to (AppIcons.Flight to R.string.core_ui_list_icon_travel),
    "🏠" to (AppIcons.Home to R.string.core_ui_list_icon_home),
    "🎬" to (AppIcons.Movie to R.string.core_ui_list_icon_film),
    "📚" to (AppIcons.Book to R.string.core_ui_list_icon_books),
    "💊" to (AppIcons.Pharmacy to R.string.core_ui_list_icon_pharmacy),
    "🐾" to (AppIcons.Pets to R.string.core_ui_list_icon_pets),
    "💡" to (AppIcons.Lightbulb to R.string.core_ui_list_icon_idea),
)

/**
 * The icon of a list, drawn in the pen's blue like the app's other icons. A list still stores the
 * emoji, so shared text, the widget and older copies of the app keep one to show. Decoration: it
 * sits next to the list's name. An emoji outside the set gets the note.
 */
@Composable
fun ListIcon(emoji: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    AppIcon(ListIcons[emoji]?.first ?: AppIcons.Notes, null, modifier, tint)
}

/** Pass null as [contentDescription] only when the icon sits next to text that says the same. */
@Composable
fun AppIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(painter = painterResource(icon), contentDescription = contentDescription, modifier = modifier, tint = tint)
}
