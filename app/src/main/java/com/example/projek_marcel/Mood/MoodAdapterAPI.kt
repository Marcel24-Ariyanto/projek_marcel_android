package com.example.projek_marcel.Mood

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.projek_marcel.Data.model.Mood
import com.example.projek_marcel.R
import com.example.projek_marcel.databinding.ItemHistoryBinding

class MoodAdapterAPI(
    private val onEdit: (Mood) -> Unit,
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

        // --- TARUH DI SINI ---
        val iconRes = when (mood.title) {
            "Senang" -> R.drawable.emoji_bahagia
            "Biasa" -> R.drawable.emoji_biasa
            "Sedih" -> R.drawable.emoji_sedih
            "Lelah" -> R.drawable.emoji_lelah
            "Marah" -> R.drawable.emoji_marah
            else -> R.drawable.emoji_biasa
        }
        holder.binding.emojiImg.setImageResource(iconRes)
        // ---------------------

        holder.itemView.setOnClickListener {
            onEdit(mood)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateBuku(newBuku: List<Mood>) {
        items.clear()
        items.addAll(newBuku)
        notifyDataSetChanged()
    }
}