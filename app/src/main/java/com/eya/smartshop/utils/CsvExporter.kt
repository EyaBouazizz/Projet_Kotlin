package com.eya.smartshop.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.eya.smartshop.product.Product
import java.io.File
import java.io.FileWriter

object CsvExporter {
    fun exportProductsToCsv(context: Context, products: List<Product>) {
        try {
            val fileName = "products_inventory.csv"
            val file = File(context.cacheDir, fileName)
            val writer = FileWriter(file)

            // Header
            writer.append("ID,Name,Quantity,Price,Total Value\n")

            // Data
            for (product in products) {
                writer.append("${product.id},")
                writer.append("${product.name},")
                writer.append("${product.quantity},")
                writer.append("${product.price},")
                writer.append("${product.quantity * product.price}\n")
            }

            writer.flush()
            writer.close()

            shareFile(context, file)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun shareFile(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Share Inventory CSV"))
    }
}
