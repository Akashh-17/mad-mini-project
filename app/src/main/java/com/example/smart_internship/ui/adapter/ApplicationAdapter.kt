package com.example.smart_internship.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import com.google.android.material.chip.Chip

class ApplicationAdapter(
    private val onClick: (JobApplication) -> Unit
) : RecyclerView.Adapter<ApplicationAdapter.ApplicationVH>() {

    private val items = mutableListOf<JobApplication>()

    fun submitList(newItems: List<JobApplication>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ApplicationVH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_application, parent, false)
        return ApplicationVH(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ApplicationVH, position: Int) {
        holder.bind(items[position])
    }

    inner class ApplicationVH(view: View) : RecyclerView.ViewHolder(view) {
        private val role: TextView = view.findViewById(R.id.tvRole)
        private val company: TextView = view.findViewById(R.id.tvCompany)
        private val stage: Chip = view.findViewById(R.id.chipStage)

        fun bind(item: JobApplication) {
            role.text = item.jobTitle
            company.text = item.companyName
            stage.text = item.currentStage.replace("_", " ")
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

