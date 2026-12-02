package com.dlaundry.admin.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.dlaundry.R
import com.dlaundry.customer.activities.LoginActivity
import com.dlaundry.databinding.ActivityAdminLoginBinding
import com.dlaundry.utils.FirebaseHelper
import com.dlaundry.utils.SessionManager

class AdminLoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminLoginBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        if (sessionManager.isLoggedIn() && sessionManager.getUserType() == "admin") {
            startActivity(Intent(this, AdminMainActivity::class.java))
            finish()
        }

        binding.btnLogin.setOnClickListener { login() }
        binding.btnBackToCustomer.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun login() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Email dan password harus diisi", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnLogin.isEnabled = false

        FirebaseHelper.auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnLogin.isEnabled = true

                if (task.isSuccessful) {
                    val userId = FirebaseHelper.auth.currentUser?.uid ?: ""
                    FirebaseHelper.adminsRef.child(userId).get()
                        .addOnSuccessListener { snapshot ->
                            if (snapshot.exists()) {
                                val name = snapshot.child("name").getValue(String::class.java) ?: "Admin"
                                val phone = snapshot.child("phone").getValue(String::class.java) ?: ""

                                sessionManager.saveAdmin(userId, name, email, phone)

                                Toast.makeText(this, "Login admin berhasil!", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this, AdminMainActivity::class.java))
                                finish()
                            } else {
                                Toast.makeText(this, "Akun admin tidak ditemukan", Toast.LENGTH_SHORT).show()
                                FirebaseHelper.auth.signOut()
                            }
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(this, "Login gagal: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }
}