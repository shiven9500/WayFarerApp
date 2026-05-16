package com.wayfarer.app.ui.bookings

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.wayfarer.app.R

class TicketActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ticket)

        val tourName = intent.getStringExtra("TOUR_NAME") ?: "Tour"
        val bookingId = intent.getStringExtra("BOOKING_ID") ?: "UNKNOWN"
        val price = intent.getDoubleExtra("PRICE", 0.0)

        findViewById<TextView>(R.id.tv_ticket_tour).text = tourName
        findViewById<TextView>(R.id.tv_ticket_id).text = "Booking ID: #$bookingId"
        findViewById<TextView>(R.id.tv_ticket_price).text = "Paid: $${price.toInt()}"

        findViewById<ImageButton>(R.id.btn_close).setOnClickListener {
            finish()
        }

        // Generate QR Code
        val qrContent = "WAYFARER-TICKET:$bookingId|TOUR:$tourName"
        val ivQrCode = findViewById<ImageView>(R.id.iv_qr_code)
        
        try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(qrContent, BarcodeFormat.QR_CODE, 512, 512)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            ivQrCode.setImageBitmap(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
