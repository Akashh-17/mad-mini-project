package com.example.smart_internship.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication

class RecentActivityAdapter(
    private val onClick: (JobApplication) -> Unit
) : RecyclerView.Adapter<RecentActivityAdapter.ActivityViewHolder>() {

    private val items = mutableListOf<JobApplication>()

    fun submitList(newItems: List<JobApplication>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recent_activity, parent, false)
        return ActivityViewHolder(view)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class ActivityViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCompanyName: TextView = itemView.findViewById(R.id.tvCompanyName)
        private val tvRoleTitle: TextView = itemView.findViewById(R.id.tvRoleTitle)
        private val tvStatusChip: TextView = itemView.findViewById(R.id.tvStatusChip)

        fun bind(item: JobApplication, onClick: (JobApplication) -> Unit) {
            tvCompanyName.text = item.companyName.ifBlank { "Company" }
            tvRoleTitle.text = item.jobTitle.ifBlank { "Application update" }

            val stageText = if (item.jobDeleted || item.jobStatus.equals("deleted", ignoreCase = true)) {
                "POSTING REMOVED"
            } else {
                item.currentStage.ifBlank { item.status.ifBlank { "APPLIED" } }.uppercase()
            }
            tvStatusChip.text = stageText

            when {
                stageText.contains("OFFER") -> {
                    tvStatusChip.setBackgroundResource(R.drawable.bg_status_chip_green)
                    tvStatusChip.setTextColor(ContextCompat.getColor(itemView.context, R.color.success_green))
                }
                stageText.contains("REJECT") -> {
                    tvStatusChip.setBackgroundResource(R.drawable.bg_status_chip_red)
                    tvStatusChip.setTextColor(ContextCompat.getColor(itemView.context, R.color.danger_red))
                }
                stageText.contains("INTERVIEW") || stageText.contains("SHORTLIST") -> {
                    tvStatusChip.setBackgroundResource(R.drawable.bg_chip_status)
                    tvStatusChip.setTextColor(ContextCompat.getColor(itemView.context, R.color.blue_primary))
                }
                else -> {
                    tvStatusChip.setBackgroundResource(R.drawable.bg_status_chip_orange)
                    tvStatusChip.setTextColor(ContextCompat.getColor(itemView.context, R.color.status_pending))
                }
            }

            itemView.setOnClickListener { onClick(item) }
        }
    }
}



