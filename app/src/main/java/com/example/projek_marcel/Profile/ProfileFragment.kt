package com.example.projek_marcel.Profile

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.History.TabLayout.HistoryActivity
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (requireActivity() as AppCompatActivity).supportActionBar?.title = "Profile"

        binding.menuMoodStats.setOnClickListener {
            startActivity(Intent(requireContext(), HistoryActivity::class.java))
        }
    }
    override fun onResume() {
        super.onResume()
        if (_binding != null) loadStatistikMood()
    }
    private fun loadStatistikMood() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val moodList = RetrofitClient.service.getMood(
                    apiKey = RetrofitClient.API_KEY
                )
                if (_binding == null) return@launch
                binding.tvTotalMoodCount.text = moodList.size.toString()
                val moodTerbanyak = moodList
                    .mapNotNull { it.title?.trim() }
                    .filter { it.isNotEmpty() }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                if (moodTerbanyak != null) {
                    val namaMood = moodTerbanyak.key
                    binding.tvDominantMood.text = namaMood
                    val iconRes = when (namaMood) {
                        "Senang" -> R.drawable.emoji_bahagia
                        "Biasa" -> R.drawable.emoji_biasa
                        "Sedih" -> R.drawable.emoji_sedih
                        "Lelah" -> R.drawable.emoji_lelah
                        "Marah" -> R.drawable.emoji_marah
                        else -> R.drawable.emoji_bahagia
                    }
                    binding.ivProfileAvatar.setImageResource(iconRes)
                } else {
                    binding.tvDominantMood.text = "-"
                }
                updateMonthlyCategoryBarChart(moodList)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PROFILE_API", "Gagal memuat statistik mood: ${e.message}", e)
            }
        }
    }

    private fun updateMonthlyCategoryBarChart(moodList: List<Mood>) {
        val now = Calendar.getInstance()
        val currentMonth = now.get(Calendar.MONTH)
        val currentYear = now.get(Calendar.YEAR)
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale("id", "ID"))
        val bulanTahunText = monthFormat.format(now.time)
        binding.tvChartMonthLabel.text = bulanTahunText
        binding.tvChartSubtitle.text = "Total tiap mood pada bulan $bulanTahunText"
        val itemCal = Calendar.getInstance()
        val countsThisMonth = moodList
            .filter { mood ->
                val millis = parseDateToMillis(mood.date)
                if (millis <= 0L) return@filter false
                itemCal.timeInMillis = millis
                itemCal.get(Calendar.YEAR) == currentYear &&
                        itemCal.get(Calendar.MONTH) == currentMonth
            }
            .mapNotNull { it.title?.trim() }
            .groupingBy { it }
            .eachCount()
        val categoryBars = listOf(
            MoodCategoryBar("Senang", countsThisMonth["Senang"] ?: 0, "#22C55E"),
            MoodCategoryBar("Biasa", countsThisMonth["Biasa"] ?: 0, "#5C73DB"),
            MoodCategoryBar("Sedih", countsThisMonth["Sedih"] ?: 0, "#38BDF8"),
            MoodCategoryBar("Lelah", countsThisMonth["Lelah"] ?: 0, "#F59E0B"),
            MoodCategoryBar("Marah", countsThisMonth["Marah"] ?: 0, "#EF4444")
        )
        binding.barChartMonthlyMood.setData(categoryBars)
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
                val parsed: Date? = sdf.parse(dateStr)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}