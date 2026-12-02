package com.dlaundry.utils

import android.content.Context
import com.dlaundry.models.Order
import com.itextpdf.text.*
import com.itextpdf.text.pdf.PdfPCell
import com.itextpdf.text.pdf.PdfPTable
import com.itextpdf.text.pdf.PdfWriter
import java.io.FileOutputStream

object PDFGenerator {

    fun generateReport(context: Context, orders: List<Order>, period: String, totalRevenue: Double): String {
        val fileName = "laporan_dlaundry_${System.currentTimeMillis()}.pdf"
        val filePath = context.getExternalFilesDir(null).toString() + "/$fileName"

        val document = Document()
        PdfWriter.getInstance(document, FileOutputStream(filePath))
        document.open()

        // Title
        val titleFont = Font(Font.FontFamily.HELVETICA, 18f, Font.BOLD, BaseColor(33, 150, 243))
        val title = Paragraph("D'Laundry - Laporan Pendapatan", titleFont)
        title.alignment = Element.ALIGN_CENTER
        document.add(title)
        document.add(Paragraph(" "))

        // Period
        val periodFont = Font(Font.FontFamily.HELVETICA, 12f, Font.NORMAL)
        document.add(Paragraph("Periode: $period", periodFont))
        document.add(Paragraph(" "))

        // Summary
        val summaryFont = Font(Font.FontFamily.HELVETICA, 14f, Font.BOLD)
        document.add(Paragraph("Ringkasan:", summaryFont))
        document.add(Paragraph("Total Pesanan: ${orders.size}", periodFont))
        document.add(Paragraph("Total Pendapatan: ${PriceCalculator.formatRupiah(totalRevenue)}", periodFont))
        document.add(Paragraph(" "))

        // Table
        val table = PdfPTable(5)
        table.widthPercentage = 100f
        table.setWidths(floatArrayOf(30f, 40f, 30f, 40f, 40f))

        // Header
        val headerFont = Font(Font.FontFamily.HELVETICA, 10f, Font.BOLD, BaseColor.WHITE)
        val headerColor = BaseColor(33, 150, 243)

        arrayOf("No. Order", "Pelanggan", "Layanan", "Berat", "Total").forEach { title ->
            val cell = PdfPCell(Phrase(title, headerFont))
            cell.backgroundColor = headerColor
            cell.setPadding(8f)  // ✅ SUDAH DIPERBAIKI
            cell.horizontalAlignment = Element.ALIGN_CENTER
            table.addCell(cell)
        }

        // Data
        val dataFont = Font(Font.FontFamily.HELVETICA, 9f, Font.NORMAL)
        orders.forEach { order ->
            table.addCell(createCell(order.id.take(8), dataFont))
            table.addCell(createCell(order.customerName, dataFont))
            table.addCell(createCell(order.serviceType, dataFont))
            table.addCell(createCell("${order.actualWeight} kg", dataFont))
            table.addCell(createCell(PriceCalculator.formatRupiah(order.actualPrice), dataFont))
        }

        document.add(table)
        document.close()

        return filePath
    }

    private fun createCell(text: String, font: Font): PdfPCell {
        val cell = PdfPCell(Phrase(text, font))
        cell.setPadding(6f)
        return cell
    }
}