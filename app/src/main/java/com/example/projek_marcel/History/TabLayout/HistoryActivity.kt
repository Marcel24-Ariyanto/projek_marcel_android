package com.example.projek_marcel.History.TabLayout

import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.DateFilterHelper
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.ActivityHistoryBinding
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class HistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHistoryBinding

    // Judul, kode periode, dan ikon tiap tab, urutannya sama dengan urutan tab
    private val judulTab = listOf("1 Bulan", "3 Bulan", "6 Bulan", "1 Tahun")
    private val kodePeriode = listOf("1_BULAN", "3_BULAN", "6_BULAN", "1_TAHUN")
    private val ikonTab = listOf(
        R.drawable.ic_calendar,
        R.drawable.ic_calendar,
        R.drawable.ic_calendar,
        R.drawable.ic_calendar
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Complete History"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_back)
        }
        val tabsAdapter = HistoryTabAdapter(this)
        // 2. Pasang adapter ke ViewPager2
        binding.viewPager.adapter = tabsAdapter
        // 3. Hubungkan TabLayout dan ViewPager2
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            // Tampilan tab dibuat sendiri: ikon + judul + angka jumlah catatan
            tab.setCustomView(R.layout.item_tab_riwayat)
            tab.text = judulTab[position]
            tab.icon = ContextCompat.getDrawable(this, ikonTab[position])
        }.attach()
    }

    override fun onResume() {
        super.onResume()
        muatJumlahCatatan()
    }

    // Menghitung jumlah catatan tiap periode lalu menampilkannya di samping judul tab
    private fun muatJumlahCatatan() {
        val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
        val userId = sharedPref.getInt("user_id", 0)
        if (userId == 0) return

        lifecycleScope.launch {
            try {
                val semuaMood = RetrofitClient.service.getMood(
                    apiKey = RetrofitClient.API_KEY,
                    userFilter = "eq.$userId"
                )

                kodePeriode.forEachIndexed { index, kode ->
                    val batasWaktu = DateFilterHelper.getStartTimeByFilter(kode)
                    val jumlah = semuaMood.count { parseDateToMillis(it.date) >= batasWaktu }

                    val tvJumlah = binding.tabLayout.getTabAt(index)
                        ?.customView
                        ?.findViewById<TextView>(R.id.tvJumlah)

                    tvJumlah?.text = jumlah.toString()
                    tvJumlah?.isVisible = jumlah > 0
                }
                Log.d("HISTORY_TAB", "Jumlah catatan diperbarui untuk user $userId")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HISTORY_TAB", "Gagal memuat jumlah catatan: ${e.message}", e)
            }
        }
    }

    private fun parseDateToMillis(dateValue: Any?): Long {
        if (dateValue == null) return 0L
        if (dateValue is Long) return dateValue

        val dateStr = dateValue.toString().trim()
        dateStr.toLongOrNull()?.let { return it }

        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "dd-MM-yyyy",
            "dd/MM/yyyy"
        )

        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.getDefault())
                val parsed = sdf.parse(dateStr)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}