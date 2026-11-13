package com.nulldnx.calistenia

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.nulldnx.calistenia.databinding.ItemExerciseSelectableBinding

class SelectableExercisesAdapter(
    private var items: List<Exercise>,
    private val selectedIds: MutableSet<Long>,
    private val onSelectionChanged: (Int) -> Unit
) : RecyclerView.Adapter<SelectableExercisesAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemExerciseSelectableBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemExerciseSelectableBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val binding = holder.binding
        val isSelected = selectedIds.contains(item.id)

        binding.tvExerciseName.text = item.name
        binding.tvCategoryLabel.text = "${item.category.displayName} · Descanso ${item.defaultRestSeconds}s"

        val context = holder.itemView.context
        val selColor = context.getColorFromAttr(R.attr.appBackgroundColor)
        val unselColor = context.getColorFromAttr(R.attr.appTextPrimaryColor)

        if (isSelected) {
            binding.tvCheckIndicator.text = "✓"
            binding.tvCheckIndicator.background = ContextCompat.getDrawable(context, R.drawable.bg_chip_selected)
            binding.tvCheckIndicator.setTextColor(selColor)
        } else {
            binding.tvCheckIndicator.text = "○"
            binding.tvCheckIndicator.background = ContextCompat.getDrawable(context, R.drawable.bg_chip)
            binding.tvCheckIndicator.setTextColor(unselColor)
        }

        holder.itemView.setOnClickListener {
            if (selectedIds.contains(item.id)) {
                selectedIds.remove(item.id)
            } else {
                selectedIds.add(item.id)
            }
            notifyItemChanged(position)
            onSelectionChanged(selectedIds.size)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<Exercise>) {
        items = newItems
        notifyDataSetChanged()
    }
}
