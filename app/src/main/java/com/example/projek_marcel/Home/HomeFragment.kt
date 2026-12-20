package com.example.projek_marcel.Home

import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.api.RetrofitClient
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.Mood.MoodFormAPIActivity
import com.example.projek_marcel.Profile.FormEditProfileActivity
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.FragmentHomeBinding
import com.example.projek_marcel.webview.WebViewActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    // Menyimpan 1 data mood terbaru
    private var latestMood: Mood? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)
        val fullName = sharedPref.getString("full_name", "")
        val username = sharedPref.getString("username", "")

        val namaTampil = if (!fullName.isNullOrBlank()) fullName else username
        binding.txtUsername.text = "Halo $namaTampil"

        // Tambah mood baru
        binding.btnTambahMood.setOnClickListener {
            openForm()
        }

        // Lihat / edit detail mood terbaru
        binding.btnLihatDetail.setOnClickListener {
            latestMood?.let { mood -> openForm(mood) }
        }

        // Menu cepat di beranda
        val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav_view)

        binding.menuRiwayat.setOnClickListener {
            bottomNav.selectedItemId = R.id.message
        }
        binding.menuPengingat.setOnClickListener {
            bottomNav.selectedItemId = R.id.more
        }
        binding.menuArtikel.setOnClickListener {
            startActivity(Intent(requireContext(), WebViewActivity::class.java))
        }
        binding.menuEditProfil.setOnClickListener {
            startActivity(Intent(requireContext(), FormEditProfileActivity::class.java))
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
        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)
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

                // Ambil 1 data dengan tanggal terbaru (jika tanggal sama, ambil id terbesar)
                val newestMood = allMoods.maxWithOrNull(
                    compareBy<Mood> { parseDateToMillis(it.date) }
                        .thenBy { it.id }
                )

                latestMood = newestMood

                if (newestMood != null) {
                    binding.materialCardView2.visibility = View.VISIBLE
                    binding.textView19.text = "Catatan Terakhir"

                    binding.textView20.text = newestMood.title
                    binding.textView21.text = newestMood.description
                    binding.imageView8.setImageResource(getMoodIcon(newestMood.title))
                } else {
                    binding.materialCardView2.visibility = View.GONE
                    binding.textView19.text = "Belum ada catatan mood"
                }

                Log.d("HOME_API", "User $userId - Total: ${allMoods.size}, Terbaru: ${newestMood?.title}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HOME_API", "Error load mood: ${e.message}", e)
                if (_binding != null) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal memuat catatan terakhir: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun getMoodIcon(title: String?): Int {
        val key = (title ?: "").lowercase(Locale.getDefault())
        return when {
            key.contains("senang") || key.contains("bahagia") -> R.drawable.emoji_bahagia
            key.contains("biasa") -> R.drawable.emoji_biasa
            key.contains("sedih") -> R.drawable.emoji_sedih
            key.contains("lelah") -> R.drawable.emoji_lelah
            key.contains("marah") -> R.drawable.emoji_marah
            else -> R.drawable.emoji_bahagia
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
        _binding = null
        super.onDestroyView()
    }
}