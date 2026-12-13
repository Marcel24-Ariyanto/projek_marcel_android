package com.example.projek_marcel.History

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.projek_marcel.Data.DateFilterHelper
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.Mood.MoodAdapterAPI
import com.example.projek_marcel.Mood.MoodFormAPIActivity
import com.example.projek_marcel.databinding.FragmentHistoryBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class HistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: MoodAdapterAPI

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
        binding.toolbar.title = "Riwayat Minggu ini"
        adapter = MoodAdapterAPI(
            onEdit = { buku -> openForm(buku) }
        )
        binding.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProducts.adapter = adapter
        binding.fabAddNote.setOnClickListener { openForm() }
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
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Ambil semua data dari Supabase
                val allMoods = RetrofitClient.service.getMood(
                    RetrofitClient.API_KEY
                )

                if (_binding == null) return@launch

                // Ambil batas waktu mulai untuk 1 minggu terakhir
                val startTime = DateFilterHelper.getStartTimeByFilter("1_MINGGU")

                // Filter data mood agar hanya menampilkan data 1 minggu terakhir
                val filteredMoods = allMoods.filter { mood ->
                    val moodTime = parseDateToMillis(mood.date)
                    moodTime >= startTime
                }

                Log.d("HISTORY_API", "Total: ${allMoods.size}, 1 Minggu: ${filteredMoods.size}")
                adapter.updateBuku(filteredMoods)
                binding.rvProducts.isVisible = filteredMoods.isNotEmpty()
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