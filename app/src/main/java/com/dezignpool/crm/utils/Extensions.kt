package com.dezignpool.crm.utils

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Launch the phone dialer with the given number
 */
fun Context.dialPhone(phone: String) {
    val cleaned = phone.filter { it.isDigit() || it == '+' }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
    startActivity(intent)
}

/**
 * Open WhatsApp with a pre-filled message
 */
fun Context.openWhatsApp(phone: String, message: String = "") {
    val cleaned = phone.filter { it.isDigit() }.let {
        if (!it.startsWith("91") && it.length == 10) "91$it" else it
    }
    val encodedMessage = Uri.encode(message)
    val uri = Uri.parse("https://api.whatsapp.com/send?phone=$cleaned&text=$encodedMessage")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.whatsapp")
    }
    try {
        startActivity(intent)
    } catch (e: Exception) {
        // WhatsApp not installed, open in browser
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}

/**
 * Format large numbers for display
 */
fun Long.toReadableAmount(): String = when {
    this >= 10_000_000 -> "${this / 10_000_000}Cr"
    this >= 100_000 -> "${this / 100_000}L"
    this >= 1_000 -> "${this / 1_000}K"
    else -> this.toString()
}

/**
 * Get initials from a full name
 */
fun String.getInitials(): String = split(" ")
    .take(2)
    .mapNotNull { it.firstOrNull()?.toString() }
    .joinToString("")
    .uppercase()
    .take(2)
    .ifEmpty { "?" }
