package com.example.projek_marcel.History.TabLayout

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.projek_marcel.Data.DateFilterHelper
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.Mood.MoodAdapterAPI
import com.example.projek_marcel.Mood.MoodFormAPIActivity
import com.example.projek_marcel.databinding.FragmentTabABinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class TabAFragment : Fragment() {

    private var _binding: FragmentTabABinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: MoodAdapterAPI

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabABinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = MoodAdapterAPI(
            onEdit = { mood -> openForm(mood) },
            onLongClick = { mood -> showDeleteSnackbar(mood) } // <-- Tambahkan baris ini
        )

        binding.rvProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), 1)
            adapter = this@TabAFragment.adapter
        }
    }
    private fun showDeleteSnackbar(mood: Mood) {
        Snackbar.make(
            binding.root,
            "Hapus catatan \"${mood.title}\"?",
            Snackbar.LENGTH_LONG
        )
            .setAction("Hapus") {
                showDeleteConfirmDialog(mood) // <-- Munculkan AlertDialog dulu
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
                loadMood() // Refresh daftar setelah data dihapus
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TAB_A_API", "Error delete mood: ${e.message}", e)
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
                val allMoods = RetrofitClient.service.getMood(
                    apiKey = RetrofitClient.API_KEY,
                    userFilter = "eq.$userId"
                )
                if (_binding == null) return@launch
                val startTime = DateFilterHelper.getStartTimeByFilter("1_BULAN")
                val filteredMoods = allMoods.filter { mood ->
                    val moodTime = parseDateToMillis(mood.date)
                    moodTime >= startTime
                }
                Log.d("TAB_A_API", "User $userId - Total: ${allMoods.size}, 1 Bulan: ${filteredMoods.size}")
                adapter.updateBuku(filteredMoods)
                binding.rvProducts.isVisible = filteredMoods.isNotEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TAB_A_API", "Error load mood: ${e.message}", e)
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

    /**
     * Mengonversi field `date` dari model Mood (Supabase) ke milidetik (Long)
     * agar bisa dibandingkan dengan DateFilterHelper.getStartTimeByFilter("1_BULAN").
     */
    private fun parseDateToMillis(dateValue: Any?): Long {
        if (dateValue == null) return 0L
        if (dateValue is Long) return dateValue

        val dateStr = dateValue.toString().trim()
        // Jika sudah berupa angka timestamp dalam bentuk String
        dateStr.toLongOrNull()?.let { return it }

        // Coba beberapa format tanggal umum dari Supabase / form input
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
                // Lanjut ke format berikutnya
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