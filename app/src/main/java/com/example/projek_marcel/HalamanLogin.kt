package com.example.projek_marcel

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.databinding.ActivityHalamanLoginBinding
import com.google.gson.Gson
import kotlinx.coroutines.launch

class HalamanLogin : AppCompatActivity() {
    private lateinit var binding: ActivityHalamanLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)

        // Cek sesi login: jika sudah login, langsung masuk ke BaseActivity
        if (sharedPref.getBoolean("isLogin", false)) {
            startActivity(Intent(this, BaseActivity::class.java))
            finish()
            return
        }

        binding = ActivityHalamanLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnLogin.setOnClickListener {
            val username = binding.edtUsername.text.toString().trim()
            val password = binding.edtPassword.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                tampilkanDialog("Input Kosong", "Username dan password wajib diisi.")
                return@setOnClickListener
            }

            prosesLogin(username, password)
        }
    }

    private fun prosesLogin(username: String, password: String) {
        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = "Memproses..."

        lifecycleScope.launch {
            try {
                val result = RetrofitClient.userService.loginUser(
                    apiKey = RetrofitClient.API_KEY,
                    usernameFilter = "eq.$username",
                    passwordFilter = "eq.$password"
                )

                if (result.isNotEmpty()) {
                    val user = result.first()
                    val userJson = Gson().toJson(user)

                    val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
                    sharedPref.edit().apply {
                        putBoolean("isLogin", true)
                        putInt("user_id", user.id ?: 0)
                        putString("username", user.username ?: username)
                        putString("full_name", user.full_name ?: "")
                        putString("gender", user.gender ?: "")
                        putString("created_at", user.created_at ?: "")
                        putString("user_data", userJson)
                        apply()
                    }

                    startActivity(Intent(this@HalamanLogin, BaseActivity::class.java))
                    finish()
                } else {
                    tampilkanDialog("Login Gagal", "Username atau password salah. Silakan coba lagi.")
                }
            } catch (e: Exception) {
                tampilkanDialog("Terjadi Kesalahan", "Gagal terhubung ke server: ${e.message}")
            } finally {
                binding.btnLogin.isEnabled = true
                binding.btnLogin.text = "Login"
            }
        }
    }

    private fun tampilkanDialog(judul: String, pesan: String) {
        AlertDialog.Builder(this)
            .setTitle(judul)
            .setMessage(pesan)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}