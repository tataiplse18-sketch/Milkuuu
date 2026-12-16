package com.example.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.domain.model.Customer
import com.example.domain.model.CustomerBalance
import com.example.domain.model.Delivery
import com.example.domain.model.Payment
import java.io.File

object CsvExporter {

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun exportCustomersCsv(
        context: Context,
        customers: List<Customer>,
        balances: Map<String, CustomerBalance>,
    ): Result<Unit> = shareCsv(
        context = context,
        fileName = "dairyledger_customers.csv",
        title = "Share Customers CSV",
        content = buildString {
            appendLine("Name,Phone,Address,DailyQtyL,MilkType,Schedule,BillingModel,Status,StartDate,UdharINR,WalletINR")
            customers.filter { !it.isDeleted }.forEach { c ->
                val b = balances[c.id]
                appendLine(
                    listOf(
                        escapeCsv(c.name),
                        escapeCsv(c.phone),
                        escapeCsv(c.address),
                        c.dailyQuantity.toString(),
                        c.milkTypeEnum.label,
                        c.scheduleEnum.label,
                        c.billingEnum.label,
                        if (c.active) "Active" else "Band",
                        c.startDate,
                        (b?.totalOutstanding ?: 0.0).toString(),
                        (b?.walletBalance ?: 0.0).toString(),
                    ).joinToString(",")
                )
            }
        }
    )

    fun exportDeliveriesCsv(
        context: Context,
        deliveries: List<Delivery>,
        customersById: Map<String, Customer>,
    ): Result<Unit> = shareCsv(
        context = context,
        fileName = "dairyledger_deliveries.csv",
        title = "Share Deliveries CSV",
        content = buildString {
            appendLine("Date,Shift,Customer,MilkType,QuantityL,RateINR,TotalINR,Type,Note")
            deliveries.filter { it.delivered }.sortedByDescending { it.date }.forEach { d ->
                val custName = customersById[d.customerId]?.name ?: d.customerId
                appendLine(
                    listOf(
                        d.date,
                        d.shiftEnum.label,
                        escapeCsv(custName),
                        d.milkTypeEnum.label,
                        d.quantity.toString(),
                        d.priceAtTime.toString(),
                        (d.quantity * d.priceAtTime).toString(),
                        d.typeEnum.label,
                        escapeCsv(d.note.orEmpty()),
                    ).joinToString(",")
                )
            }
        }
    )

    fun exportPaymentsCsv(
        context: Context,
        payments: List<Payment>,
        customersById: Map<String, Customer>,
    ): Result<Unit> = shareCsv(
        context = context,
        fileName = "dairyledger_payments.csv",
        title = "Share Payments CSV",
        content = buildString {
            appendLine("Date,Customer,AmountINR,Mode,Note")
            payments.sortedByDescending { it.date }.forEach { p ->
                val custName = customersById[p.customerId]?.name ?: p.customerId
                appendLine(
                    listOf(
                        p.date,
                        escapeCsv(custName),
                        p.amount.toString(),
                        p.modeEnum.label,
                        escapeCsv(p.note.orEmpty()),
                    ).joinToString(",")
                )
            }
        }
    )

    private fun shareCsv(
        context: Context,
        fileName: String,
        title: String,
        content: String,
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
