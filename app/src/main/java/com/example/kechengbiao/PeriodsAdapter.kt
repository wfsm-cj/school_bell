package com.example.kechengbiao

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class PeriodsAdapter(
    private val periods: MutableList<BellPeriod>,
    private val onPickTime: (periodIndex: Int, isStart: Boolean) -> Unit,
) : RecyclerView.Adapter<PeriodsAdapter.Holder>() {

    override fun getItemCount(): Int = periods.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_period_row, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val ctx = holder.itemView.context
        holder.title.text = periodTitle(ctx, position)
        val p = periods[position]
        holder.btnStart.text = "${ctx.getString(R.string.btn_class_start)} ${formatHm(p.startHour, p.startMinute)}"
        holder.btnEnd.text = "${ctx.getString(R.string.btn_class_end)} ${formatHm(p.endHour, p.endMinute)}"
        holder.btnStart.setOnClickListener { onPickTime(position, true) }
        holder.btnEnd.setOnClickListener { onPickTime(position, false) }
    }

    fun refreshIndex(index: Int) {
        notifyItemChanged(index)
    }

    fun refreshAll() {
        notifyDataSetChanged()
    }

    private fun formatHm(h: Int, m: Int): String = String.format("%02d:%02d", h, m)

    class Holder(root: View) : RecyclerView.ViewHolder(root) {
        val title: TextView = root.findViewById(R.id.tv_period_title)
        val btnStart: MaterialButton = root.findViewById(R.id.btn_start)
        val btnEnd: MaterialButton = root.findViewById(R.id.btn_end)
    }

    companion object {
        fun periodTitle(context: Context, index: Int): String =
            when {
                ScheduleSlots.isMorningIndex(index) ->
                    context.getString(R.string.period_morning_fmt, index + 1)
                ScheduleSlots.isAfternoonIndex(index) ->
                    context.getString(R.string.period_afternoon_fmt, index - 4 + 1)
                else ->
                    context.getString(R.string.period_evening_fmt, index - 8 + 1)
            }
    }
}
