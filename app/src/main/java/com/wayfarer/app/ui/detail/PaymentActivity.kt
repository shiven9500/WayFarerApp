package com.wayfarer.app.ui.detail

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.wayfarer.app.R

class PaymentActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        val price = intent.getDoubleExtra("EXTRA_PRICE", 0.0)

        val tvAmount = findViewById<TextView>(R.id.tv_total_amount)
        val btnPay = findViewById<MaterialButton>(R.id.btn_pay)
        val btnBack = findViewById<ImageButton>(R.id.btn_back)
        val progressBar = findViewById<ProgressBar>(R.id.progress_bar)
        
        val etName = findViewById<EditText>(R.id.et_billing_name)
        val etEmail = findViewById<EditText>(R.id.et_billing_email)
        val etPhone = findViewById<EditText>(R.id.et_billing_phone)
        val etAddress = findViewById<EditText>(R.id.et_billing_address)

        tvAmount.text = "$${price.toInt()}"
        btnPay.text = "Confirm Booking"

        btnBack.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        btnPay.setOnClickListener {
            if (etName.text.isEmpty() || etEmail.text.isEmpty() || etPhone.text.isEmpty() || etAddress.text.isEmpty()) {
                Toast.makeText(this, "Please fill all billing details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Fake loading for 2 seconds to simulate processing
            btnPay.isEnabled = false
            btnPay.text = "Processing..."
            progressBar.visibility = View.VISIBLE

            Handler(Looper.getMainLooper()).postDelayed({
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Booking Successful!", Toast.LENGTH_SHORT).show()
                setResult(Activity.RESULT_OK)
                finish()
            }, 2000)
        }
    }
}
