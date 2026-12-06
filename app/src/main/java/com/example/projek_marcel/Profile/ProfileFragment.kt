package com.example.projek_marcel.Profile

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.SimpleAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.projek_marcel.Data.entity.MoodEntity
import com.example.projek_marcel.History.TabLayout.HistoryActivity
import com.example.projek_marcel.Mood.AppDatabase
import com.example.projek_marcel.Mood.MoodAdapter
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    // TODO: Rename and change types of parameters
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var db: AppDatabase
    private lateinit var adapter: MoodAdapter
    private val moods = mutableListOf<MoodEntity>()
    private val dataList = listOf(
        "Kotlin", "Java", "Python", "C++", "JavaScript",
        "Dart", "Swift", "Go", "Ruby", "R",
        "PHP", "C#", "TypeScript", "Shell", "SQL",
        "Perl", "Rust", "Scala", "Haskell", "Lua",
        "Erlang", "Prolog", "Assembly", "Objective-C", "VBA"
    )
    private val dataListWithDesc = listOf(
        mapOf("title" to "Kotlin", "desc" to "Bahasa untuk Android modern"),
        mapOf("title" to "Java", "desc" to "Bahasa OOP yang populer"),
        mapOf("title" to "Python", "desc" to "Bahasa yang mudah dipahami")
    )
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
//        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.title = "Profile"
        db = AppDatabase.getInstance(requireContext())
        adapter = MoodAdapter(moods)


        fetchTotalMoods()




//
        val adapter = SimpleAdapter(
            requireContext(),
            dataListWithDesc,
            android.R.layout.simple_list_item_2,
            arrayOf("title", "desc"), // key yang diambil dari data
            intArrayOf(android.R.id.text1, android.R.id.text2) // tempat tampilnya
        )
//        binding.listViewItems.adapter = adapter
//        binding.listViewItems.setOnItemClickListener { _, _, position, _ ->
//            val selectedItem = dataListWithDesc[position]
//            val title = selectedItem["title"]
//            val desc = selectedItem["desc"]
//            Toast.makeText(requireContext(), "Kamu memilih: $title ($desc)",
//                Toast.LENGTH_SHORT).show()
//
//        }
//

//        val adapter = ArrayAdapter(
//            requireContext(),
//            android.R.layout.simple_list_item_1,
//            dataList
//        )
//        binding.listViewItems.adapter = adapter
//        binding.listViewItems.setOnItemClickListener { _, _, position, _ ->
//            val selectedItem = dataList[position]
//            Toast.makeText(requireContext(), "Kamu memilih: $selectedItem",
//                Toast.LENGTH_SHORT).show()
//        }
        binding.menuMoodStats.setOnClickListener {
            startActivity(Intent(requireContext(), HistoryActivity::class.java))
        }

    }
    private fun fetchTotalMoods() {
        viewLifecycleOwner.lifecycleScope.launch {
            val total = db.moodDao().getTotalMoods()
            binding.tvTotalMoodCount.text = total.toString()
        }
    }



}