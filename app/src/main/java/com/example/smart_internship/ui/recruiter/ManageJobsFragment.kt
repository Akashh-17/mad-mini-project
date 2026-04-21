package com.example.smart_internship.ui.recruiter

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.adapter.ManageJobAdapter
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import kotlinx.coroutines.launch

class ManageJobsFragment : Fragment(R.layout.fragment_manage_jobs) {
    companion object {
        private const val TAG = "ManageJobs_DEBUG"
    }

    private val viewModel: RecruiterJobsViewModel by activityViewModels {
        SimpleViewModelFactory { RecruiterJobsViewModel(ServiceLocator.provideJobRepository(requireContext())) }
    }

    private lateinit var adapter: ManageJobAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        Log.d(TAG, "onViewCreated()")
        
        val emptyState = view.findViewById<TextView>(R.id.tvManageJobsEmpty)
        
        adapter = ManageJobAdapter(
            onEdit = { job ->
                Log.d(TAG, "Edit job: ${job.jobId}")
                (activity as? RecruiterMainActivity)?.openDetails(
                    EditJobFragment().apply {
                        arguments = Bundle().apply { putSerializable("job", job) }
                    }
                )
            },
            onDelete = { job ->
                Log.d(TAG, "Delete job: ${job.jobId}")
                deleteJob(job)
            },
            onToggleStatus = { job ->
                Log.d(TAG, "Toggle status for job: ${job.jobId}")
                toggleJobStatus(job)
            },
            onViewApplicants = { job ->
                Log.d(TAG, "View applicants for job: ${job.jobId}")
                (activity as? RecruiterMainActivity)?.openDetails(
                    JobApplicantsFragment().apply {
                        arguments = Bundle().apply { putString("jobId", job.jobId) }
                    }
                )
            }
        )

        view.findViewById<RecyclerView>(R.id.rvManageJobs).apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@ManageJobsFragment.adapter
        }

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        Log.d(TAG, "Loading jobs for recruiter: $uid")
        viewModel.observeJobs(uid)
        viewModel.jobs.observe(viewLifecycleOwner) { jobs ->
            Log.d(TAG, "Received ${jobs.size} jobs")
            adapter.submitList(jobs)
            emptyState.visibility = if (jobs.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun deleteJob(job: Job) {
        lifecycleScope.launch {
            ServiceLocator.provideJobRepository(requireContext())
                .deleteJob(job.jobId)
                .onSuccess {
                    runCatching {
                        ServiceLocator.provideApplicationRepository().markApplicationsForDeletedJob(job.jobId)
                    }
                    Log.d(TAG, "Job moved to deleted: ${job.jobId}")
                    Toast.makeText(requireContext(), "Job moved to deleted", Toast.LENGTH_SHORT).show()
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed to delete job: ${job.jobId}", error)
                    Toast.makeText(
                        requireContext(),
                        "Failed to delete: ${error.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    private fun toggleJobStatus(job: Job) {
        val newStatus = if (job.status == "active") "closed" else "active"
        viewModel.updateJobStatus(job.jobId, newStatus)
        Log.d(TAG, "Job status toggled to: $newStatus")
        val msg = if (newStatus == "closed") "Job closed" else "Job reopened"
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }
}

