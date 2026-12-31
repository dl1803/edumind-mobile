package com.edumind.app.util

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val vietnamLocale = Locale("vi", "VN")

private val paymentDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"))

fun formatVnd(amount: Long): String = NumberFormat.getInstance(vietnamLocale).format(amount) + "đ"

fun formatPaymentDateTime(iso: String): String =
    runCatching { paymentDateTimeFormatter.format(Instant.parse(iso)) }.getOrDefault(iso)
