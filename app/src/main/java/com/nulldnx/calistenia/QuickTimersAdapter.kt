package com.nulldnx.calistenia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.nulldnx.calistenia.databinding.ItemQuickTimerBinding

class QuickTimersAdapter(
    private var items: List<QuickTimer>,
    private var selectedTimerId: Long? = null,
    private val onSelectTimer: (QuickTimer) -> Unit,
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
        val context = holder.itemView.context
        val isSelected = (item.id == selectedTimerId)

        binding.tvTimerName.text = item.name

        val mins = item.durationSeconds / 60
        val secs = item.durationSeconds % 60
        val baseDuration = String.format("%02d:%02d", mins, secs)
        binding.tvTimerDuration.text = if (item.delaySeconds > 0) {
            "$baseDuration (+${item.delaySeconds}s)"
        } else {
            baseDuration
        }

        if (isSelected) {
            binding.cardQuickTimer.background = ContextCompat.getDrawable(context, R.drawable.bg_card_highlight)
            binding.tvSelectIndicator.text = "✓"
            binding.tvSelectIndicator.background = ContextCompat.getDrawable(context, R.drawable.bg_chip_selected)
            binding.tvSelectIndicator.setTextColor(context.getColorFromAttr(R.attr.appBackgroundColor))
            binding.tvActiveBadge.visibility = View.VISIBLE
            binding.tvActiveBadge.setTextColor(context.getColorFromAttr(R.attr.appTextPrimaryColor))
            binding.tvTimerDuration.background = ContextCompat.getDrawable(context, R.drawable.bg_chip_selected)
            binding.tvTimerDuration.setTextColor(context.getColorFromAttr(R.attr.appBackgroundColor))
        } else {
            binding.cardQuickTimer.background = ContextCompat.getDrawable(context, R.drawable.bg_card)
            binding.tvSelectIndicator.text = "○"
            binding.tvSelectIndicator.background = ContextCompat.getDrawable(context, R.drawable.bg_chip)
            binding.tvSelectIndicator.setTextColor(context.getColorFromAttr(R.attr.appTextSecondaryColor))
            binding.tvActiveBadge.visibility = View.GONE
            binding.tvTimerDuration.background = ContextCompat.getDrawable(context, R.drawable.bg_chip)
            binding.tvTimerDuration.setTextColor(context.getColorFromAttr(R.attr.appTextPrimaryColor))
        }

        binding.btnRunTimer.setOnClickListener { onSelectTimer(item) }
        binding.btnDeleteTimer.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size

    fun setSelectedId(id: Long?) {
        selectedTimerId = id
        notifyDataSetChanged()
    }

    fun getSelectedId(): Long? = selectedTimerId

    fun updateData(newItems: List<QuickTimer>) {
        items = newItems
        notifyDataSetChanged()
    }
}
