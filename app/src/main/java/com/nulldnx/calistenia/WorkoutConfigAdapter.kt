package com.nulldnx.calistenia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.nulldnx.calistenia.databinding.ItemWorkoutConfigBinding

class WorkoutConfigAdapter(
    private var items: MutableList<WorkoutItem>,
    private val onRemoveItem: (Int) -> Unit
) : RecyclerView.Adapter<WorkoutConfigAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemWorkoutConfigBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemWorkoutConfigBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val binding = holder.binding
        val context = holder.itemView.context

        binding.tvOrderNumber.text = "${position + 1}"
        binding.tvExerciseName.text = item.exercise.name

        // Mode visual selection
        val selectedBg = ContextCompat.getDrawable(context, R.drawable.bg_chip_selected)
        val unselectedBg = ContextCompat.getDrawable(context, R.drawable.bg_chip)
        val selectedColor = context.getColorFromAttr(R.attr.appBackgroundColor)
        val unselectedColor = context.getColorFromAttr(R.attr.appTextPrimaryColor)

        if (item.mode == TrainingMode.SERIES) {
            binding.btnModeSeries.background = selectedBg
            binding.btnModeSeries.setTextColor(selectedColor)
            binding.btnModeEmom.background = unselectedBg
            binding.btnModeEmom.setTextColor(unselectedColor)

            binding.layoutSeriesControls.visibility = View.VISIBLE
            binding.layoutEmomControls.visibility = View.GONE
        } else {
            binding.btnModeSeries.background = unselectedBg
            binding.btnModeSeries.setTextColor(unselectedColor)
            binding.btnModeEmom.background = selectedBg
            binding.btnModeEmom.setTextColor(selectedColor)

            binding.layoutSeriesControls.visibility = View.GONE
            binding.layoutEmomControls.visibility = View.VISIBLE
        }

        // Series Values
        binding.tvSetsCount.text = "${item.targetSets}"
        binding.tvRestSeconds.text = "${item.restSeconds}s"

        // EMOM Values
        binding.tvRoundsCount.text = "${item.emomTotalRounds}"
        binding.tvIntervalSeconds.text = "${item.emomIntervalSeconds}s"

        // Mode switch listeners
        binding.btnModeSeries.setOnClickListener {
            if (item.mode != TrainingMode.SERIES) {
                item.mode = TrainingMode.SERIES
                notifyItemChanged(position)
            }
        }

        binding.btnModeEmom.setOnClickListener {
            if (item.mode != TrainingMode.EMOM) {
                item.mode = TrainingMode.EMOM
                notifyItemChanged(position)
            }
        }

        // Series Adjusters
        binding.btnMinusSets.setOnClickListener {
            if (item.targetSets > 1) {
                item.targetSets--
                binding.tvSetsCount.text = "${item.targetSets}"
            }
        }
        binding.btnPlusSets.setOnClickListener {
            if (item.targetSets < 20) {
                item.targetSets++
                binding.tvSetsCount.text = "${item.targetSets}"
            }
        }

        binding.btnMinusRest.setOnClickListener {
            if (item.restSeconds > 15) {
                item.restSeconds -= 15
                binding.tvRestSeconds.text = "${item.restSeconds}s"
            }
        }
        binding.btnPlusRest.setOnClickListener {
            if (item.restSeconds < 360) {
                item.restSeconds += 15
                binding.tvRestSeconds.text = "${item.restSeconds}s"
            }
        }

        // EMOM Adjusters
        binding.btnMinusRounds.setOnClickListener {
            if (item.emomTotalRounds > 1) {
                item.emomTotalRounds--
                binding.tvRoundsCount.text = "${item.emomTotalRounds}"
            }
        }
        binding.btnPlusRounds.setOnClickListener {
            if (item.emomTotalRounds < 60) {
                item.emomTotalRounds++
                binding.tvRoundsCount.text = "${item.emomTotalRounds}"
            }
        }

        binding.btnMinusInterval.setOnClickListener {
            if (item.emomIntervalSeconds > 30) {
                item.emomIntervalSeconds -= 15
                binding.tvIntervalSeconds.text = "${item.emomIntervalSeconds}s"
            }
        }
        binding.btnPlusInterval.setOnClickListener {
            if (item.emomIntervalSeconds < 300) {
                item.emomIntervalSeconds += 15
                binding.tvIntervalSeconds.text = "${item.emomIntervalSeconds}s"
            }
        }

        binding.btnRemove.setOnClickListener {
            onRemoveItem(position)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: MutableList<WorkoutItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
