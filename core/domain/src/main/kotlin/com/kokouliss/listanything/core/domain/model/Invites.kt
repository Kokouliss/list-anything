package com.kokouliss.listanything.core.domain.model

import java.security.SecureRandom

/** Invite codes are typed by hand, so the alphabet leaves out look-alikes (0/O, 1/I). */
object InviteCode {
    const val LENGTH = 8
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    fun generate(): String = buildString(LENGTH) {
        repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    /** Accepts what people actually paste: lower case, spaces, dashes. */
    fun normalize(input: String): String = input.uppercase().filter { it in ALPHABET }

    fun isValid(code: String): Boolean = code.length == LENGTH && code.all { it in ALPHABET }

    // Keep the host in step with the intent filter in app/src/main/AndroidManifest.xml. The page is
    // served from firebase/hosting.
    private const val LINK_PREFIX = "https://list-anything-12208.web.app/join/"

    /** A web link that opens the app and joins the space. It is also what the QR code holds. */
    fun link(code: String): String = LINK_PREFIX + code

    /** The code inside an invite link or a scanned QR code, or null when [text] is something else. */
    fun fromLink(text: String): String? =
        text.trim().takeIf { it.startsWith(LINK_PREFIX) }?.removePrefix(LINK_PREFIX)?.let(::normalize)?.takeIf(::isValid)
}

/** A web link that opens one list in the app of someone who is in its space. Anyone else gets nothing: the security rules decide. */
object ListLink {
    // Keep the host and the path in step with the intent filter in app/src/main/AndroidManifest.xml.
    private const val PREFIX = "https://list-anything-12208.web.app/list/"

    /** As the last part of a link: open the list with the add bar out. */
    const val ADD = "add"

    private val PART = Regex("[A-Za-z0-9_-]{1,64}")

    /** [last] is an item of the list to open, or [ADD]. */
    fun of(spaceId: String, listId: String, last: String? = null): String =
        PREFIX + listOfNotNull(spaceId, listId, last).joinToString("/")

    /** The space id, the list id and maybe a third part, or null when [text] is something else. */
    fun parse(text: String): List<String>? =
        text.trim().takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.split('/')?.takeIf { it.size in 2..3 && it.all(PART::matches) }
}

private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** Returns the address in the form it is stored and matched (trimmed, lower case), or null if it is not an email. */
fun normalizeEmail(input: String): String? = input.trim().lowercase().takeIf { EMAIL.matches(it) }
