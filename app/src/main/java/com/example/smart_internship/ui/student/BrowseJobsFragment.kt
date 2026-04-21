package com.example.smart_internship.ui.student

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.adapter.JobAdapter
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.button.MaterialButton

class BrowseJobsFragment : Fragment(R.layout.fragment_browse_jobs) {
    companion object {
        private const val TAG = "BrowseJobsFragment_DEBUG"
    }

    private val viewModel: StudentJobsViewModel by activityViewModels {
        SimpleViewModelFactory {
            StudentJobsViewModel(
                ServiceLocator.provideJobRepository(requireContext()),
                ServiceLocator.provideApplicationRepository(),
                ServiceLocator.provideProfileRepository(),
                ServiceLocator.provideRecommendationRepository()
            )
        }
    }

    private lateinit var adapter: JobAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        Log.d(TAG, "onViewCreated() START")
        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        val search = view.findViewById<EditText>(R.id.etSearchJobs)
        val emptyStateContainer = view.findViewById<View>(R.id.emptyStateContainer)
        Log.d(TAG, "Views found: search=$search, emptyState=$emptyStateContainer")
        
        adapter = JobAdapter { job ->
            Log.d(TAG, "Job clicked: ${job.title} (${job.jobId})")
            viewModel.cacheJob(job)
            (activity as? StudentMainActivity)?.openDetails(
                JobDetailsFragment().apply {
                    arguments = Bundle().apply { putSerializable(BundleKeys.KEY_JOB, job) }
                }
            )
        }

        view.findViewById<RecyclerView>(R.id.rvJobs).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@BrowseJobsFragment.adapter
        }

        view.findViewById<MaterialButton>(R.id.btnSearchJobs).setOnClickListener {
            val query = search.text.toString().trim()
            Log.d(TAG, "Search button clicked with query: '$query'")
            viewModel.observeJobs(uid, query)
        }

        viewModel.jobs.observe(viewLifecycleOwner) { jobs ->
            Log.d(TAG, "LiveData observer got: ${jobs.size} jobs")
            jobs.forEach { job ->
                Log.d(TAG, "  -> ${job.title} (id=${job.jobId}, status=${job.status})")
            }
            adapter.submitList(jobs)
            Log.d(TAG, "Adapter submitted list, isEmpty=${jobs.isEmpty()}")
            emptyStateContainer.visibility = if (jobs.isEmpty()) View.VISIBLE else View.GONE
            Log.d(TAG, "Empty state visibility set to: ${if (jobs.isEmpty()) "VISIBLE" else "GONE"}")
        }


        Log.d(TAG, "Calling initial observeJobs()")
        viewModel.observeJobs(uid)
        Log.d(TAG, "onViewCreated() END")
    }
}

