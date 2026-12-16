package com.example.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.CustomerBalance
import com.example.domain.model.DairyProfile
import com.example.domain.model.LedgerEngine
import java.net.URLEncoder

object WhatsAppHelper {

    fun normalizeIndianPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun dialCustomer(context: Context, phone: String): Result<Unit> = runCatching {
        require(phone.isNotBlank()) { "Phone number darj nahi hai" }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}"))
        context.startActivity(intent)
    }

    fun sendBillOnWhatsApp(
        context: Context,
        customer: Customer,
        profile: DairyProfile,
        balance: CustomerBalance,
        yearMonth: String,
    ): Result<Unit> = runCatching {
        val monthLabel = LedgerEngine.formatMonthLabel(yearMonth)
        val dairyName = profile.dairyName.ifBlank { "DairyLedger" }
        val message = when (customer.billingEnum) {
            BillingModel.POSTPAID -> {
                val amtStr = LedgerEngine.formatInr(balance.totalOutstanding).removePrefix("₹")
                "Namaste ${customer.name}, $dairyName ka $monthLabel mahine ka bill taiyaar hai. Kul udhar: ₹$amtStr. Dhanyavaad!"
            }
            BillingModel.PREPAID -> {
                val walletStr = LedgerEngine.formatInr(balance.walletBalance).removePrefix("₹")
                "Namaste ${customer.name}, $dairyName ke $monthLabel mahine ka hisab: Aapka wallet balance ₹$walletStr hai. Dhanyavaad!"
            }
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val phone = normalizeIndianPhone(customer.phone)
        val url = if (phone.isNotBlank()) {
            "https://wa.me/$phone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}
