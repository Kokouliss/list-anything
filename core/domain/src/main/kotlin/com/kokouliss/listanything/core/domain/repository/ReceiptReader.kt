package com.kokouliss.listanything.core.domain.repository

/** Reads till receipts on this phone. Nothing is sent anywhere. */
interface ReceiptReader {
    /**
     * The text on the receipt in the picture at [photoUri], line by line, for `parseReceipt`. Slow:
     * a second or more. Throws an exception when the picture cannot be read.
     */
    suspend fun read(photoUri: String): String

    /** Receipt lines the user paired with an item by hand: a line's `receiptKey` to the item's folded name. */
    fun corrections(): Map<String, String>

    /** Adds to [corrections], replacing what a key was paired with before. */
    fun remember(corrections: Map<String, String>)
}
