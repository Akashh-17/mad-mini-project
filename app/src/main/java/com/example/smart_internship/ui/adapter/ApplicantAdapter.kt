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
import com.example.smart_internship.data.model.JobApplication
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ApplicantAdapter(
    private val onDetail: (JobApplication) -> Unit,
    private val onShortlist: (JobApplication) -> Unit,
    private val onReject: (JobApplication) -> Unit
) : RecyclerView.Adapter<ApplicantAdapter.ApplicantVH>() {

    private val items = mutableListOf<JobApplication>()

    fun submitList(newItems: List<JobApplication>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ApplicantVH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_applicant, parent, false)
        return ApplicantVH(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ApplicantVH, position: Int) {
        holder.bind(items[position])
    }

    inner class ApplicantVH(view: View) : RecyclerView.ViewHolder(view) {
        private val name: TextView = view.findViewById(R.id.tvApplicantName)
        private val role: TextView = view.findViewById(R.id.tvApplicantRole)
        private val date: TextView = view.findViewById(R.id.tvApplicantDate)
        private val meta: TextView = view.findViewById(R.id.tvApplicantMeta)
        private val avatar: TextView = view.findViewById(R.id.tvApplicantAvatar)
        private val stage: Chip = view.findViewById(R.id.chipApplicantStage)
        private val viewDetails: MaterialButton = view.findViewById(R.id.btnViewDetails)
        private val shortlist: MaterialButton = view.findViewById(R.id.btnShortlist)
        private val moreActions: ImageButton = view.findViewById(R.id.btnMoreActions)

        fun bind(item: JobApplication) {
            name.text = item.studentName.ifBlank { itemView.context.getString(R.string.applicant_fallback_name) }
            role.text = item.jobTitle
            date.text = itemView.context.getString(R.string.applicant_applied_date, formatDate(item.appliedAt))
            meta.text = listOf(
                item.studentEmail.takeIf { it.isNotBlank() },
                item.companyName.takeIf { it.isNotBlank() }
            ).joinToString(" • ")

            avatar.text = name.text.firstOrNull()?.uppercaseChar()?.toString().orEmpty()

            stage.text = item.currentStage.replace("_", " ")
            applyStageStyle(stage, item.currentStage)

            viewDetails.setOnClickListener { onDetail(item) }
            shortlist.setOnClickListener { onShortlist(item) }

            moreActions.setOnClickListener { anchor ->
                PopupMenu(anchor.context, anchor).apply {
                    menuInflater.inflate(R.menu.menu_applicant_actions, menu)
                    setOnMenuItemClickListener { menuItem ->
                        when (menuItem.itemId) {
                            R.id.action_reject -> {
                                onReject(item)
                                true
                            }
                            else -> false
                        }
                    }
                }.show()
            }

            itemView.setOnClickListener { onDetail(item) }
        }

        private fun applyStageStyle(chip: Chip, stageValue: String) {
            val stageUpper = stageValue.uppercase(Locale.getDefault())
            when {
                stageUpper.contains("REJECT") -> {
                    chip.chipBackgroundColor = ContextCompat.getColorStateList(itemView.context, R.color.stage_rejected)
                    chip.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                }
                stageUpper.contains("SHORTLIST") -> {
                    chip.chipBackgroundColor = ContextCompat.getColorStateList(itemView.context, R.color.stage_shortlisted)
                    chip.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                }
                stageUpper.contains("INTERVIEW") -> {
                    chip.chipBackgroundColor = ContextCompat.getColorStateList(itemView.context, R.color.stage_interview)
                    chip.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                }
                stageUpper.contains("OFFER") -> {
                    chip.chipBackgroundColor = ContextCompat.getColorStateList(itemView.context, R.color.stage_offer)
                    chip.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                }
                else -> {
                    chip.chipBackgroundColor = ContextCompat.getColorStateList(itemView.context, R.color.stage_applied)
                    chip.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                }
            }
        }

        private fun formatDate(millis: Long): String {
            if (millis <= 0L) return itemView.context.getString(R.string.applicant_recently)
            return SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(millis))
        }
    }
}

