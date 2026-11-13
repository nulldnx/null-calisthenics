package com.nulldnx.calistenia

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nulldnx.calistenia.databinding.ItemQuickTimerBinding

class QuickTimersAdapter(
    private var items: List<QuickTimer>,
    private val onRunTimer: (QuickTimer) -> Unit,
    private val onDelete: (QuickTimer) -> Unit
) : RecyclerView.Adapter<QuickTimersAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemQuickTimerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemQuickTimerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val binding = holder.binding

        binding.tvTimerName.text = item.name

        val mins = item.durationSeconds / 60
        val secs = item.durationSeconds % 60
        binding.tvTimerDuration.text = String.format("%02d:%02d", mins, secs)

        binding.btnRunTimer.setOnClickListener { onRunTimer(item) }
        binding.btnDeleteTimer.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<QuickTimer>) {
        items = newItems
        notifyDataSetChanged()
    }
}
