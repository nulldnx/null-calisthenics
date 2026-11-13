package com.nulldnx.calistenia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nulldnx.calistenia.databinding.ItemExerciseBinding

class ExercisesAdapter(
    private var items: List<Exercise>,
    private val onToggleFavorite: (Exercise) -> Unit,
    private val onEditRest: (Exercise) -> Unit,
    private val onDelete: (Exercise) -> Unit
) : RecyclerView.Adapter<ExercisesAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemExerciseBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemExerciseBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val binding = holder.binding

        binding.tvExerciseName.text = item.name
        binding.tvCategoryBadge.text = item.category.displayName.uppercase()
        binding.tvDefaultRest.text = "Descanso: ${item.defaultRestSeconds}s"

        binding.btnFav.text = if (item.isFavorite) "★" else "☆"

        binding.btnDelete.visibility = if (item.isCustom) View.VISIBLE else View.GONE

        binding.btnFav.setOnClickListener { onToggleFavorite(item) }
        binding.btnEditRest.setOnClickListener { onEditRest(item) }
        binding.btnDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<Exercise>) {
        items = newItems
        notifyDataSetChanged()
    }
}
