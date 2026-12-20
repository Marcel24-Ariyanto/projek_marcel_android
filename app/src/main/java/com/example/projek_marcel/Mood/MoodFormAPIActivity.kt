package com.example.projek_marcel.Mood

import android.app.DatePickerDialog
import android.icu.util.Calendar
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.ActivityMoodFormApiactivityBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class MoodFormAPIActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMoodFormApiactivityBinding
    private var selectedMood: String? = null
    private var selectedMoodImg: Int = 0
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMoodFormApiactivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val isEdit = intent.hasExtra("id")
        val moodId = intent.getLongExtra("id", 0L)

        binding.toolbar.title = if (isEdit) "Edit Mood" else "Tambah Mood"
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnSimpan.text = if (isEdit) "Update" else "Simpan"

        val moodCards = mapOf(
            binding.cardSenang to Pair("Senang", R.drawable.emoji_bahagia),
            binding.cardBiasa to Pair("Biasa", R.drawable.emoji_biasa),
            binding.cardSedih to Pair("Sedih", R.drawable.emoji_sedih),
            binding.cardMenangis to Pair("Lelah", R.drawable.emoji_lelah),
            binding.cardMarah to Pair("Marah", R.drawable.emoji_marah)
        )

        moodCards.forEach { (cardView, moodData) ->
            cardView.setOnClickListener {
                moodCards.keys.forEach { it.isSelected = false }
                cardView.isSelected = true
                selectedMood = moodData.first
                selectedMoodImg = moodData.second
            }
        }

        if (isEdit) {
            val oldTitle = intent.getStringExtra("title")
            val oldDescription = intent.getStringExtra("description")
            val oldDate = intent.getStringExtra("date") ?: intent.getStringExtra("created_at")

            selectedMood = oldTitle
            moodCards.forEach { (cardView, moodData) ->
                val isMatch = (moodData.first == oldTitle)
                cardView.isSelected = isMatch
                if (isMatch) {
                    selectedMoodImg = moodData.second
                }
            }

            binding.etCerita.setText(oldDescription)

            if (!oldDate.isNullOrBlank()) {
                binding.tvTanggal.text = formatTanggalDariIso(oldDate)
            } else {
                updateTanggalText()
            }
        } else {
            updateTanggalText()
        }

        binding.layoutTanggal.setOnClickListener {
            val datePicker = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    updateTanggalText()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePicker.show()
        }

        binding.btnSimpan.setOnClickListener {
            val mood = selectedMood
            val cerita = binding.etCerita.text.toString().trim()

            if (mood.isNullOrBlank() || cerita.isBlank()) {
                Toast.makeText(
                    this,
                    "Isi semua kolom!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val apiFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
            val tanggalIso = apiFormat.format(calendar.time)
            val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
            val id = sharedPref.getInt("user_id", 0)
            if (id == 0) {
                Toast.makeText(this, "Sesi user tidak ditemukan, silakan login ulang.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val data = mapOf(
                "img" to selectedMoodImg.toString(),
                "title" to mood,
                "description" to cerita,
                "date" to tanggalIso,
                "id_user" to id.toString()
            )

            binding.btnSimpan.isEnabled = false
            lifecycleScope.launch {
                try {
                    val api = RetrofitClient.service

                    val response = if (isEdit) {
                        api.editMood(RetrofitClient.API_KEY, "eq.$moodId", data)
                    } else {
                        api.addMood(RetrofitClient.API_KEY, data)
                    }

                    if (response.isSuccessful) {
                        Toast.makeText(
                            this@MoodFormAPIActivity,
                            if (isEdit) "Mood berhasil diupdate" else "Mood berhasil disimpan",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    } else {
                        binding.btnSimpan.isEnabled = true
                        Toast.makeText(
                            this@MoodFormAPIActivity,
                            "Gagal menyimpan mood (${response.code()})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } catch (e: Exception) {
                    binding.btnSimpan.isEnabled = true
                    Toast.makeText(
                        this@MoodFormAPIActivity,
                        "Gagal menyimpan mood: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun updateTanggalText() {
        val formatIndonesia = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID"))
        binding.tvTanggal.text = formatIndonesia.format(calendar.time)
    }

    private fun formatTanggalDariIso(isoDate: String): String {
        val cleanDate = isoDate.trim()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )

        val formatIndonesia = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID"))

        for (pattern in formats) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.getDefault())
                val date = parser.parse(cleanDate)
                if (date != null) {
                    calendar.time = date
                    return formatIndonesia.format(date)
                }
            } catch (_: Exception) {
                // Lanjut coba format berikutnya
            }
        }
        return cleanDate
    }
}