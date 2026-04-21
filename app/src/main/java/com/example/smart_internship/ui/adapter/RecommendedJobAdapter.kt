package com.example.smart_internship.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobRecommendation
import com.google.android.material.chip.Chip

class RecommendedJobAdapter(
    private val onClick: (JobRecommendation) -> Unit
) : RecyclerView.Adapter<RecommendedJobAdapter.RecommendedJobVH>() {

    private val items = mutableListOf<JobRecommendation>()

    fun submitList(newItems: List<JobRecommendation>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecommendedJobVH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recommended_job, parent, false)
        return RecommendedJobVH(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: RecommendedJobVH, position: Int) {
        holder.bind(items[position])
    }

    inner class RecommendedJobVH(view: View) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.tvRecJobTitle)
        private val company: TextView = view.findViewById(R.id.tvRecCompany)
        private val reason: TextView = view.findViewById(R.id.tvRecReason)
        private val matched: TextView = view.findViewById(R.id.tvRecMatchedSkills)
        private val scoreChip: Chip = view.findViewById(R.id.chipRecScore)

        fun bind(item: JobRecommendation) {
            title.text = item.jobTitle
            company.text = item.companyName
            reason.text = item.reason
            matched.text = if (item.matchedSkills.isEmpty()) {
                itemView.context.getString(R.string.recommendation_no_skills_matched)
            } else {
                itemView.context.getString(
                    R.string.recommendation_matched_skills_format,
                    item.matchedSkills.take(3).joinToString(", ")
                )
            }
            scoreChip.text = itemView.context.getString(R.string.recommendation_score_format, item.matchScore)
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

