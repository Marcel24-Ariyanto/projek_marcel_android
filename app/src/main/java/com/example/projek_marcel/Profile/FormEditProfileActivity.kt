package com.example.projek_marcel.Profile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.ActivityFormEditProfileBinding
import kotlinx.coroutines.launch

class FormEditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormEditProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFormEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.toolbar.title = "Edit Profile"
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
        val userId = sharedPref.getInt("user_id", 0)
        val oldFullName = sharedPref.getString("full_name", "")
        val oldUsername = sharedPref.getString("username", "")
        val oldGender = sharedPref.getString("gender", "")

        binding.etFullName.setText(oldFullName)
        binding.etUsername.setText(oldUsername)
        if (oldGender.equals("Man", ignoreCase = true)) {
            binding.rbMan.isChecked = true
        } else if (oldGender.equals("Woman", ignoreCase = true)) {
            binding.rbWoman.isChecked = true
        }

        binding.btnSimpan.setOnClickListener {
            val fullName = binding.etFullName.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val newPassword = binding.etPassword.text.toString().trim()
            val gender = when (binding.rgGender.checkedRadioButtonId) {
                R.id.rbMan -> "Man"
                R.id.rbWoman -> "Woman"
                else -> ""
            }

            if (fullName.isBlank() || username.isBlank() || gender.isBlank()) {
                Toast.makeText(this, "Nama lengkap, username, dan jenis kelamin wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (userId == 0) {
                Toast.makeText(this, "Sesi user tidak ditemukan, silakan login ulang.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val data = mutableMapOf(
                "full_name" to fullName,
                "username" to username,
                "gender" to gender
            )
            if (newPassword.isNotBlank()) {
                data["password"] = newPassword
            }

            binding.btnSimpan.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.userService.editUser(
                        apiKey = RetrofitClient.API_KEY,
                        idFilter = "eq.$userId",
                        data = data
                    )

                    if (response.isSuccessful) {
                        sharedPref.edit()
                            .putString("full_name", fullName)
                            .putString("username", username)
                            .putString("gender", gender)
                            .apply()

                        Toast.makeText(this@FormEditProfileActivity, "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        binding.btnSimpan.isEnabled = true
                        Toast.makeText(this@FormEditProfileActivity, "Gagal memperbarui profil (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    binding.btnSimpan.isEnabled = true
                    Toast.makeText(this@FormEditProfileActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}