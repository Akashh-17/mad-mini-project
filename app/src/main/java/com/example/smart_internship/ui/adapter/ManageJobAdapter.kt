package com.example.smart_internship.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ManageJobAdapter(
    private val onEdit: (Job) -> Unit,
    private val onDelete: (Job) -> Unit,
    private val onToggleStatus: (Job) -> Unit,
    private val onViewApplicants: (Job) -> Unit
) : RecyclerView.Adapter<ManageJobAdapter.JobVH>() {

    private val items = mutableListOf<Job>()

    fun submitList(newItems: List<Job>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JobVH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_manage_job, parent, false)
        return JobVH(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: JobVH, position: Int) {
        holder.bind(items[position])
    }

    inner class JobVH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.tvJobTitle)
        private val subtitle: TextView = itemView.findViewById(R.id.tvJobSubtitle)
        private val applicantCount: TextView = itemView.findViewById(R.id.tvApplicantCount)
        private val postedDate: TextView = itemView.findViewById(R.id.tvPostedDate)
        private val statusChip: Chip = itemView.findViewById(R.id.chipJobStatus)
        private val btnEdit: MaterialButton = itemView.findViewById(R.id.btnEditJob)
        private val btnApplicants: MaterialButton = itemView.findViewById(R.id.btnViewApplicants)
        private val btnMore: ImageButton = itemView.findViewById(R.id.btnMoreActions)

        fun bind(job: Job) {
            title.text = job.title
            subtitle.text = listOf(job.companyName, job.location, job.mode)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { itemView.context.getString(R.string.manage_job_default_subtitle) }

            applicantCount.text = itemView.context.getString(R.string.manage_job_applicants_count, job.applicantsCount)
            postedDate.text = itemView.context.getString(R.string.manage_job_posted_date, formatDate(job.postedAt))

            val isActive = job.status.equals("active", ignoreCase = true)
            statusChip.text = if (isActive) {
                itemView.context.getString(R.string.manage_job_status_active)
            } else {
                itemView.context.getString(R.string.manage_job_status_closed)
            }
            val bgColor = if (isActive) R.color.blue_primary else R.color.text_tertiary
            val textColor = if (isActive) R.color.white else R.color.white
            statusChip.chipBackgroundColor = ContextCompat.getColorStateList(itemView.context, bgColor)
            statusChip.setTextColor(ContextCompat.getColor(itemView.context, textColor))

            btnEdit.setOnClickListener { onEdit(job) }
            btnApplicants.setOnClickListener { onViewApplicants(job) }

            btnMore.setOnClickListener { anchor ->
                PopupMenu(anchor.context, anchor).apply {
                    menuInflater.inflate(R.menu.menu_manage_job_actions, menu)
                    menu.findItem(R.id.action_toggle_status).title = if (isActive) {
                        itemView.context.getString(R.string.manage_job_close)
                    } else {
                        itemView.context.getString(R.string.manage_job_reopen)
                    }
                    setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            R.id.action_toggle_status -> {
                                onToggleStatus(job)
                                true
                            }
                            R.id.action_delete_job -> {
                                onDelete(job)
                                true
                            }
                            else -> false
                        }
                    }
                }.show()
            }
        }

        private fun formatDate(millis: Long): String {
            if (millis <= 0L) return itemView.context.getString(R.string.manage_job_recently)
            return SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(millis))
        }
    }
}

