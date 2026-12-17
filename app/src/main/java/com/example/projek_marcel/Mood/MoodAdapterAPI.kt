package com.example.projek_marcel.Mood

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Locale

class MoodAdapterAPI(
    private val onEdit: (Mood) -> Unit,
    private val onLongClick: (Mood) -> Unit
) : RecyclerView.Adapter<MoodAdapterAPI.BukuViewHolder>() {

    private val items = mutableListOf<Mood>()

    class BukuViewHolder(val binding: ItemHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup, viewType: Int
    ): BukuViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return BukuViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BukuViewHolder, position: Int) {
        val mood = items[position]
        holder.binding.textSender.text = mood.title
        holder.binding.textMessage.text = mood.description
        holder.binding.textTanggal.text = formatTanggal(mood.date)

        val iconRes = when (mood.title) {
            "Senang" -> R.drawable.emoji_bahagia
            "Biasa" -> R.drawable.emoji_biasa
            "Sedih" -> R.drawable.emoji_sedih
            "Lelah" -> R.drawable.emoji_lelah
            "Marah" -> R.drawable.emoji_marah
            else -> R.drawable.emoji_biasa
        }
        holder.binding.emojiImg.setImageResource(iconRes)

        holder.itemView.setOnClickListener {
            onEdit(mood)
        }

        // Listener klik lama untuk memunculkan Snackbar hapus
        holder.itemView.setOnLongClickListener {
            onLongClick(mood)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateBuku(newBuku: List<Mood>) {
        items.clear()
        items.addAll(newBuku)
        notifyDataSetChanged()
    }

    private fun formatTanggal(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return "-"

        // Format hasil yang diinginkan: tanggal-bulan,tahun (contoh: 12-12,2026)
        // Ganti ke "dd-MMMM,yyyy" jika ingin nama bulan lengkap (contoh: 12-Desember,2026)
        val outputFormat = SimpleDateFormat("dd-MM,yyyy", Locale("id", "ID"))

        // Jika rawDate berupa timestamp milidetik (angka)
        rawDate.trim().toLongOrNull()?.let { millis ->
            return outputFormat.format(java.util.Date(millis))
        }

        val inputFormats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "dd-MM-yyyy",
            "dd/MM/yyyy"
        )

        for (pattern in inputFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.getDefault())
                val parsed = sdf.parse(rawDate.trim())
                if (parsed != null) {
                    return outputFormat.format(parsed)
                }
            } catch (_: Exception) {
                // Coba format berikutnya
            }
        }

        return rawDate
    }
}