package com.example.projek_marcel.History

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.projek_marcel.Data.DateFilterHelper
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.Mood.MoodAdapterAPI
import com.example.projek_marcel.Mood.MoodFormAPIActivity
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.FragmentHistoryBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class HistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: MoodAdapterAPI

    // Semua mood pada periode terpilih (sebelum difilter chip)
    private var daftarMood: List<Mood> = emptyList()

    // Filter chip yang sedang dipilih: semua, senang, biasa, sedih, lelah, marah
    private var filterTerpilih = "semua"

    // Periode yang dipilih dari option menu, nilainya sesuai DateFilterHelper
    private var periodeTerpilih = "1_MINGGU"
    private var judulPeriode = "Minggu ini"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.title = "Riwayat $judulPeriode"

        adapter = MoodAdapterAPI(
            onEdit = { buku -> openForm(buku) },
            onLongClick = { mood -> showDeleteSnackbar(mood) }
        )
        binding.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProducts.adapter = adapter
        binding.fabAddNote.setOnClickListener { openForm() }

        // Option menu di toolbar (titik tiga)
        binding.toolbar.inflateMenu(R.menu.menu_history)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_refresh -> {
                    loadMood()
                    true
                }
                R.id.periode_1_minggu -> {
                    gantiPeriode(item, "1_MINGGU", "Minggu ini")
                    true
                }
                R.id.periode_1_bulan -> {
                    gantiPeriode(item, "1_BULAN", "1 Bulan")
                    true
                }
                R.id.periode_3_bulan -> {
                    gantiPeriode(item, "3_BULAN", "3 Bulan")
                    true
                }
                R.id.periode_6_bulan -> {
                    gantiPeriode(item, "6_BULAN", "6 Bulan")
                    true
                }
                R.id.periode_1_tahun -> {
                    gantiPeriode(item, "1_TAHUN", "1 Tahun")
                    true
                }
                else -> false
            }
        }

        // Filter mood dengan ChipGroup
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            filterTerpilih = when (checkedIds.firstOrNull()) {
                R.id.chipSenang -> "senang"
                R.id.chipBiasa -> "biasa"
                R.id.chipSedih -> "sedih"
                R.id.chipLelah -> "lelah"
                R.id.chipMarah -> "marah"
                else -> "semua"
            }
            terapkanFilter()
        }
    }

    // Dipanggil saat salah satu periode di option menu dipilih
    private fun gantiPeriode(item: android.view.MenuItem, kode: String, judul: String) {
        item.isChecked = true
        periodeTerpilih = kode
        judulPeriode = judul
        binding.toolbar.title = "Riwayat $judulPeriode"
        loadMood()
    }

    // Menampilkan data sesuai chip yang dipilih
    private fun terapkanFilter() {
        val hasil = if (filterTerpilih == "semua") {
            daftarMood
        } else {
            daftarMood.filter { cocokDenganFilter(it.title) }
        }
        adapter.updateBuku(hasil)
        binding.rvProducts.isVisible = hasil.isNotEmpty()
    }

    private fun cocokDenganFilter(title: String?): Boolean {
        val key = (title ?: "").lowercase(Locale.getDefault())
        return when (filterTerpilih) {
            "senang" -> key.contains("senang") || key.contains("bahagia")
            else -> key.contains(filterTerpilih)
        }
    }

    private fun showDeleteSnackbar(mood: Mood) {
        Snackbar.make(
            binding.root,
            "Hapus catatan \"${mood.title}\"?",
            Snackbar.LENGTH_LONG
        )
            .setAction("Hapus") {
                showDeleteConfirmDialog(mood)
            }
            .setActionTextColor(
                androidx.core.content.ContextCompat.getColor(
                    requireContext(),
                    android.R.color.holo_red_light
                )
            )
            .show()
    }

    private fun showDeleteConfirmDialog(mood: Mood) {
        AlertDialog.Builder(requireContext())
            .setTitle("Konfirmasi Hapus")
            .setMessage("Yakin ingin menghapus catatan \"${mood.title}\"? Tindakan ini tidak bisa dibatalkan.")
            .setPositiveButton("Ya, Hapus") { _, _ ->
                deleteMood(mood)
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun deleteMood(mood: Mood) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                RetrofitClient.service.deleteMood(
                    apiKey = RetrofitClient.API_KEY,
                    idFilter = "eq.${mood.id}"
                )

                if (_binding == null) return@launch

                Snackbar.make(binding.root, "Catatan berhasil dihapus", Snackbar.LENGTH_SHORT).show()
                // Muat ulang daftar agar data yang dihapus langsung hilang dari layar
                loadMood()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HISTORY_API", "Error delete mood: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal menghapus catatan: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadMood()
    }

    private fun openForm(mood: Mood? = null) {
        val intent = Intent(requireContext(), MoodFormAPIActivity::class.java)
        if (mood != null) {
            intent.putExtra("id", mood.id)
            intent.putExtra("title", mood.title)
            intent.putExtra("description", mood.description)
            intent.putExtra("img", mood.img)
            intent.putExtra("date", mood.date)
        }
        startActivity(intent)
    }

    private fun loadMood() {
        val sharedPref = requireContext().getSharedPreferences("user_pref", android.content.Context.MODE_PRIVATE)
        val userId = sharedPref.getInt("user_id", 0)

        if (userId == 0) {
            Toast.makeText(requireContext(), "Sesi user tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Ambil data dari Supabase sesuai id_user yang sedang login
                val allMoods = RetrofitClient.service.getMood(
                    apiKey = RetrofitClient.API_KEY,
                    userFilter = "eq.$userId"
                )

                if (_binding == null) return@launch

                // Batas waktu mulai sesuai periode yang dipilih di option menu
                val startTime = DateFilterHelper.getStartTimeByFilter(periodeTerpilih)

                daftarMood = allMoods.filter { mood ->
                    parseDateToMillis(mood.date) >= startTime
                }

                Log.d("HISTORY_API", "User $userId - Total: ${allMoods.size}, $judulPeriode: ${daftarMood.size}")
                terapkanFilter()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HISTORY_API", "Error load mood: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal memuat daftar mood: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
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

    override fun onDestroyView() {
        binding.rvProducts.adapter = null
        _binding = null
        super.onDestroyView()
    }
}