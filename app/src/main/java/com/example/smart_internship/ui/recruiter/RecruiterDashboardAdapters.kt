package com.example.smart_internship.ui.recruiter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.data.model.JobApplication
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardAlertItem(
    val message: String,
    val severity: AlertSeverity
)

enum class AlertSeverity {
    HIGH,
    MEDIUM,
    LOW
}

class DashboardAlertAdapter : RecyclerView.Adapter<DashboardAlertAdapter.AlertViewHolder>() {
    private val items = mutableListOf<DashboardAlertItem>()

    fun submitItems(newItems: List<DashboardAlertItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dashboard_alert, parent, false)
        return AlertViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class AlertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val severityDot = itemView.findViewById<View>(R.id.viewSeverity)
        private val message = itemView.findViewById<TextView>(R.id.tvAlertMessage)

        fun bind(item: DashboardAlertItem) {
            message.text = item.message
            val color = when (item.severity) {
                AlertSeverity.HIGH -> R.color.danger_red
                AlertSeverity.MEDIUM -> R.color.status_pending
                AlertSeverity.LOW -> R.color.info_blue
            }
            ViewCompat.setBackgroundTintList(
                severityDot,
                ColorStateList.valueOf(ContextCompat.getColor(itemView.context, color))
            )
        }
    }
}

class PipelineAdapter(
    private val onItemClick: (JobApplication) -> Unit
) : RecyclerView.Adapter<PipelineAdapter.PipelineViewHolder>() {
    private val items = mutableListOf<JobApplication>()

    fun submitItems(newItems: List<JobApplication>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PipelineViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dashboard_pipeline, parent, false)
        return PipelineViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: PipelineViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class PipelineViewHolder(
        itemView: View,
        private val onItemClick: (JobApplication) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val candidateName = itemView.findViewById<TextView>(R.id.tvCandidateName)
        private val role = itemView.findViewById<TextView>(R.id.tvCandidateRole)
        private val stage = itemView.findViewById<TextView>(R.id.tvStageChip)
        private val updated = itemView.findViewById<TextView>(R.id.tvCandidateUpdated)

        fun bind(item: JobApplication) {
            candidateName.text = item.studentName.ifBlank { itemView.context.getString(R.string.applicant_fallback_name) }
            role.text = item.jobTitle
            val stageValue = item.currentStage.ifBlank { item.status.uppercase(Locale.ROOT) }
            stage.text = stageValue
            ViewCompat.setBackgroundTintList(
                stage,
                ColorStateList.valueOf(ContextCompat.getColor(itemView.context, stageColor(stageValue)))
            )
            updated.text = itemView.context.getString(
                R.string.recruiter_dashboard_updated_format,
                formatDate(item.updatedAt)
            )

            itemView.setOnClickListener { onItemClick(item) }
        }

        private fun stageColor(stage: String): Int = when {
            stage.contains("REJECT", true) -> R.color.danger_red
            stage.contains("OFFER", true) -> R.color.success_green
            stage.contains("INTERVIEW", true) -> R.color.status_interviewing
            stage.contains("SHORTLIST", true) -> R.color.status_shortlisted
            else -> R.color.info_blue
        }

        private fun formatDate(timestamp: Long): String {
            if (timestamp <= 0L) return itemView.context.getString(R.string.applicant_recently)
            return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(timestamp))
        }
    }
}

class UpcomingInterviewAdapter(
    private val onItemClick: (JobApplication) -> Unit
) : RecyclerView.Adapter<UpcomingInterviewAdapter.InterviewViewHolder>() {
    private val items = mutableListOf<JobApplication>()

    fun submitItems(newItems: List<JobApplication>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InterviewViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dashboard_interview, parent, false)
        return InterviewViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: InterviewViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class InterviewViewHolder(
        itemView: View,
        private val onItemClick: (JobApplication) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val candidate = itemView.findViewById<TextView>(R.id.tvInterviewCandidate)
        private val role = itemView.findViewById<TextView>(R.id.tvInterviewRole)
        private val meta = itemView.findViewById<TextView>(R.id.tvInterviewMeta)

        fun bind(item: JobApplication) {
            candidate.text = item.studentName.ifBlank { itemView.context.getString(R.string.applicant_fallback_name) }
            role.text = item.jobTitle
            val dateText = if (item.interviewDate != null && item.interviewDate > 0L) {
                SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(item.interviewDate))
            } else {
                itemView.context.getString(R.string.not_scheduled)
            }
            val mode = item.interviewMode.ifBlank { itemView.context.getString(R.string.interview) }
            meta.text = itemView.context.getString(R.string.recruiter_dashboard_interview_meta_format, dateText, mode)
            itemView.setOnClickListener { onItemClick(item) }
        }
    }
}

class JobsSnapshotAdapter(
    private val onItemClick: (Job) -> Unit
) : RecyclerView.Adapter<JobsSnapshotAdapter.JobViewHolder>() {
    private val items = mutableListOf<JobSnapshotItem>()

    fun submitItems(newItems: List<JobSnapshotItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JobViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_dashboard_job_snapshot, parent, false)
        return JobViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: JobViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class JobViewHolder(
        itemView: View,
        private val onItemClick: (Job) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        private val title = itemView.findViewById<TextView>(R.id.tvJobTitle)
        private val applicants = itemView.findViewById<TextView>(R.id.tvJobApplicants)
        private val status = itemView.findViewById<TextView>(R.id.tvJobStatus)

        fun bind(item: JobSnapshotItem) {
            title.text = item.job.title
            applicants.text = itemView.context.getString(
                R.string.manage_job_applicants_count,
                item.applicantsCount
            )
            status.text = if (item.closingSoon) {
                itemView.context.getString(R.string.recruiter_dashboard_job_closing_soon)
            } else {
                itemView.context.getString(R.string.recruiter_dashboard_job_active)
            }
            status.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    if (item.closingSoon) R.color.status_pending else R.color.success_green
                )
            )
            itemView.setOnClickListener { onItemClick(item.job) }
        }
    }
}

data class JobSnapshotItem(
    val job: Job,
    val applicantsCount: Int,
    val closingSoon: Boolean
)

