package com.example.smart_internship.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import java.util.concurrent.TimeUnit

class UpcomingDeadlineAdapter(
    private val onClick: (JobApplication) -> Unit
) : RecyclerView.Adapter<UpcomingDeadlineAdapter.UpcomingViewHolder>() {

    private val items = mutableListOf<JobApplication>()

    fun submitList(newItems: List<JobApplication>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UpcomingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_upcoming_deadline, parent, false)
        return UpcomingViewHolder(view)
    }

    override fun onBindViewHolder(holder: UpcomingViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class UpcomingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCompanyName: TextView = itemView.findViewById(R.id.tvCompanyName)
        private val tvRoleTitle: TextView = itemView.findViewById(R.id.tvRoleTitle)
        private val tvDeadlineHint: TextView = itemView.findViewById(R.id.tvDeadlineHint)

        fun bind(item: JobApplication, onClick: (JobApplication) -> Unit) {
            tvCompanyName.text = item.companyName.ifBlank { "Company" }
            tvRoleTitle.text = item.jobTitle.ifBlank { "Role update" }
            tvDeadlineHint.text = buildHint(item)
            itemView.setOnClickListener { onClick(item) }
        }

        private fun buildHint(item: JobApplication): String {
            val now = System.currentTimeMillis()
            val interview = item.interviewDate
            val followUp = item.followUpDate
            val target = interview ?: followUp
            if (target != null && target > now) {
                val days = TimeUnit.MILLISECONDS.toDays(target - now)
                return if (days <= 0) {
                    "Interview Tomorrow"
                } else {
                    "$days Days Left"
                }
            }
            return when {
                item.currentStage.equals("INTERVIEW", true) -> "Interview Soon"
                item.currentStage.equals("SHORTLISTED", true) -> "Shortlisted"
                else -> "Application Active"
            }
        }
    }
}


