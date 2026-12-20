package com.example.projek_marcel.Profile

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.HalamanLogin
import com.example.projek_marcel.Helper.ReminderScheduler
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

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                showTimePickerAndSchedule()
            } else {
                Toast.makeText(requireContext(), "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show()
            }
        }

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

        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)
        val fullName = sharedPref.getString("full_name", "")
        var gender = sharedPref.getString("gender", "")
        gender = if (gender.equals("Man")) "Pria" else "Wanita"

        binding.tvProfileName.text = fullName
        binding.tvProfileGender.text = gender

        binding.menuMoodStats.setOnClickListener {
            startActivity(Intent(requireContext(), HistoryActivity::class.java))
        }
        binding.btnEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), FormEditProfileActivity::class.java))
        }

        // Tampilkan status pengingat saat halaman dibuka
        updateReminderSubtitle()

        // Klik menu Pengingat Harian
        binding.menuReminder.setOnClickListener {
            val reminderPref = requireContext().getSharedPreferences("reminder_pref", MODE_PRIVATE)
            val isEnabled = reminderPref.getBoolean("enabled", false)

            if (isEnabled) {
                AlertDialog.Builder(requireContext())
                    .setTitle("Pengingat Harian")
                    .setMessage("Pilih aksi untuk pengingat harianmu:")
                    .setPositiveButton("Ubah Jam") { _, _ ->
                        checkNotificationPermissionAndOpenPicker()
                    }
                    .setNegativeButton("Matikan") { _, _ ->
                        reminderPref.edit().putBoolean("enabled", false).apply()
                        ReminderScheduler.cancelReminder(requireContext())
                        updateReminderSubtitle()
                        Toast.makeText(requireContext(), "Pengingat harian dimatikan", Toast.LENGTH_SHORT).show()
                    }
                    .setNeutralButton("Batal", null)
                    .show()
            } else {
                checkNotificationPermissionAndOpenPicker()
            }
        }

        binding.btnLogout.setOnClickListener {
            val editor = sharedPref.edit()
            AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Apakah Anda yakin ingin keluar?")
                .setPositiveButton("Ya") { dialog, _ ->
                    editor.clear()
                    editor.apply()
                    startActivity(Intent(requireContext(), HalamanLogin::class.java))
                    dialog.dismiss()
                    requireActivity().finish()
                }
                .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadStatistikMood()
            loadUserProfile()
        }
    }

    private fun checkNotificationPermissionAndOpenPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                showTimePickerAndSchedule()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            showTimePickerAndSchedule()
        }
    }

    private fun showTimePickerAndSchedule() {
        val sharedPref = requireContext().getSharedPreferences("reminder_pref", MODE_PRIVATE)
        val savedHour = sharedPref.getInt("hour", 20)
        val savedMinute = sharedPref.getInt("minute", 0)

        TimePickerDialog(
            requireContext(),
            { _, selectedHour, selectedMinute ->
                sharedPref.edit()
                    .putBoolean("enabled", true)
                    .putInt("hour", selectedHour)
                    .putInt("minute", selectedMinute)
                    .apply()

                ReminderScheduler.scheduleDailyReminder(requireContext(), selectedHour, selectedMinute)
                updateReminderSubtitle()

                val timeText = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
                Toast.makeText(requireContext(), "Pengingat diatur setiap jam $timeText", Toast.LENGTH_SHORT).show()
            },
            savedHour,
            savedMinute,
            true
        ).show()
    }

    private fun updateReminderSubtitle() {
        val sharedPref = requireContext().getSharedPreferences("reminder_pref", MODE_PRIVATE)
        val isEnabled = sharedPref.getBoolean("enabled", false)
        if (isEnabled) {
            val hour = sharedPref.getInt("hour", 20)
            val minute = sharedPref.getInt("minute", 0)
            val timeText = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
            binding.tvReminderSubtitle.text = "Aktif setiap jam $timeText"
        } else {
            binding.tvReminderSubtitle.text = "Nonaktif • Ketuk untuk mengatur jadwal"
        }
    }
    private fun loadUserProfile() {
        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)
        val fullName = sharedPref.getString("full_name", "")
        var gender = sharedPref.getString("gender", "")
        gender = if (gender.equals("Man", ignoreCase = true)) "Pria" else "Wanita"

        binding.tvProfileName.text = fullName
        binding.tvProfileGender.text = gender
    }
    private fun loadStatistikMood() {
        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)

        val userId = sharedPref.getInt("user_id", 0)
        if (userId == 0) {
            Log.w("PROFILE_API", "Sesi user tidak ditemukan (user_id = 0)")
            return
        }
        if (userId == 0) {
            Log.w("PROFILE_API", "Sesi user tidak ditemukan (user_id = 0)")
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val moodList = RetrofitClient.service.getMood(
                    apiKey = RetrofitClient.API_KEY,
                    userFilter = "eq.$userId"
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
