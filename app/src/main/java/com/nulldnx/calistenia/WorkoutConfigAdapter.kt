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

        val selectedBg = ContextCompat.getDrawable(context, R.drawable.bg_chip_selected)
        val unselectedBg = ContextCompat.getDrawable(context, R.drawable.bg_chip)
        val selectedColor = context.getColorFromAttr(R.attr.appBackgroundColor)
        val unselectedColor = context.getColorFromAttr(R.attr.appTextPrimaryColor)

        // Mode visual selection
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

        // Set Structure (Normal, Biserie, Triserie, Cuatriserie)
        fun updateSetTypeChips() {
            binding.btnSetTypeNormal.background = if (item.setType == SetType.NORMAL) selectedBg else unselectedBg
            binding.btnSetTypeNormal.setTextColor(if (item.setType == SetType.NORMAL) selectedColor else unselectedColor)

            binding.btnSetTypeBiserie.background = if (item.setType == SetType.BISERIE) selectedBg else unselectedBg
            binding.btnSetTypeBiserie.setTextColor(if (item.setType == SetType.BISERIE) selectedColor else unselectedColor)

            binding.btnSetTypeTriserie.background = if (item.setType == SetType.TRISERIE) selectedBg else unselectedBg
            binding.btnSetTypeTriserie.setTextColor(if (item.setType == SetType.TRISERIE) selectedColor else unselectedColor)

            binding.btnSetTypeCuatriserie.background = if (item.setType == SetType.CUATRISERIE) selectedBg else unselectedBg
            binding.btnSetTypeCuatriserie.setTextColor(if (item.setType == SetType.CUATRISERIE) selectedColor else unselectedColor)
        }
        updateSetTypeChips()

        // Configure Sub-Sets Reps Views
        val count = item.setType.subSetsCount
        binding.tvLabelSub1.text = if (count == 1) "Reps:" else "1ª:"
        binding.tvRepsSub1.text = "${item.targetRepsPerSubSet.getOrElse(0) { 10 }}"

        binding.layoutSub2.visibility = if (count >= 2) View.VISIBLE else View.GONE
        if (count >= 2) {
            binding.tvRepsSub2.text = "${item.targetRepsPerSubSet.getOrElse(1) { 8 }}"
        }

        binding.rowSub3Sub4.visibility = if (count >= 3) View.VISIBLE else View.GONE
        binding.layoutSub3.visibility = if (count >= 3) View.VISIBLE else View.GONE
        if (count >= 3) {
            binding.tvRepsSub3.text = "${item.targetRepsPerSubSet.getOrElse(2) { 6 }}"
        }

        binding.layoutSub4.visibility = if (count >= 4) View.VISIBLE else View.GONE
        if (count >= 4) {
            binding.tvRepsSub4.text = "${item.targetRepsPerSubSet.getOrElse(3) { 4 }}"
        }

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

        // Set Structure Listeners
        binding.btnSetTypeNormal.setOnClickListener {
            if (item.setType != SetType.NORMAL) {
                item.updateSetType(SetType.NORMAL)
                notifyItemChanged(position)
            }
        }
        binding.btnSetTypeBiserie.setOnClickListener {
            if (item.setType != SetType.BISERIE) {
                item.updateSetType(SetType.BISERIE)
                notifyItemChanged(position)
            }
        }
        binding.btnSetTypeTriserie.setOnClickListener {
            if (item.setType != SetType.TRISERIE) {
                item.updateSetType(SetType.TRISERIE)
                notifyItemChanged(position)
            }
        }
        binding.btnSetTypeCuatriserie.setOnClickListener {
            if (item.setType != SetType.CUATRISERIE) {
                item.updateSetType(SetType.CUATRISERIE)
                notifyItemChanged(position)
            }
        }

        // Sub-Sets Reps Adjusters
        fun adjustSubRep(subIndex: Int, delta: Int) {
            while (item.targetRepsPerSubSet.size <= subIndex) {
                item.targetRepsPerSubSet.add(10)
            }
            val currentVal = item.targetRepsPerSubSet[subIndex]
            val newVal = (currentVal + delta).coerceIn(1, 99)
            item.targetRepsPerSubSet[subIndex] = newVal
            when (subIndex) {
                0 -> binding.tvRepsSub1.text = "$newVal"
                1 -> binding.tvRepsSub2.text = "$newVal"
                2 -> binding.tvRepsSub3.text = "$newVal"
                3 -> binding.tvRepsSub4.text = "$newVal"
            }
        }

        binding.btnMinusSub1.setOnClickListener { adjustSubRep(0, -1) }
        binding.btnPlusSub1.setOnClickListener { adjustSubRep(0, 1) }

        binding.btnMinusSub2.setOnClickListener { adjustSubRep(1, -1) }
        binding.btnPlusSub2.setOnClickListener { adjustSubRep(1, 1) }

        binding.btnMinusSub3.setOnClickListener { adjustSubRep(2, -1) }
        binding.btnPlusSub3.setOnClickListener { adjustSubRep(2, 1) }

        binding.btnMinusSub4.setOnClickListener { adjustSubRep(3, -1) }
        binding.btnPlusSub4.setOnClickListener { adjustSubRep(3, 1) }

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
