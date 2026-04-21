package com.example.smart_internship.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.google.android.material.chip.Chip

class JobAdapter(
    private val onClick: (Job) -> Unit
) : RecyclerView.Adapter<JobAdapter.JobVH>() {

    private val items = mutableListOf<Job>()

    fun submitList(newItems: List<Job>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JobVH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_job, parent, false)
        return JobVH(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: JobVH, position: Int) {
        holder.bind(items[position])
    }

    inner class JobVH(view: View) : RecyclerView.ViewHolder(view) {
        private val title: TextView = view.findViewById(R.id.tvJobTitle)
        private val company: TextView = view.findViewById(R.id.tvCompany)
        private val location: TextView = view.findViewById(R.id.tvLocation)
        private val salary: TextView = view.findViewById(R.id.tvSalary)
        private val typeChip: Chip = view.findViewById(R.id.chipType)

        fun bind(item: Job) {
            title.text = item.title
            company.text = item.companyName
            location.text = item.location
            salary.text = item.stipendOrSalary
            typeChip.text = "${item.type} • ${item.mode}"
            itemView.setOnClickListener { onClick(item) }
        }
    }
}

