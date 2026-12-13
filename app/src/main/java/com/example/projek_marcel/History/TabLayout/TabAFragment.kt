package com.example.projek_marcel.History.TabLayout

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
import androidx.recyclerview.widget.GridLayoutManager
import com.example.projek_marcel.Data.DateFilterHelper
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.Mood.MoodAdapterAPI
import com.example.projek_marcel.Mood.MoodFormAPIActivity
import com.example.projek_marcel.databinding.FragmentTabABinding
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
            onEdit = { mood -> openForm(mood) }
        )

        binding.rvProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), 1)
            adapter = this@TabAFragment.adapter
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
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val allMoods = RetrofitClient.service.getMood(
                    RetrofitClient.API_KEY
                )
                if (_binding == null) return@launch
                val startTime = DateFilterHelper.getStartTimeByFilter("1_BULAN")
                val filteredMoods = allMoods.filter { mood ->
                    val moodTime = parseDateToMillis(mood.date)
                    moodTime >= startTime
                }
                Log.d("TAB_A_API", "Total: ${allMoods.size}, 1 Bulan: ${filteredMoods.size}")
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