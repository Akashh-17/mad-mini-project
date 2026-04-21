package com.example.smart_internship.ui.student

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smart_internship.R
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.adapter.ApplicationAdapter
import com.example.smart_internship.ui.common.BundleKeys
import com.example.smart_internship.ui.common.SimpleViewModelFactory

class MyApplicationsFragment : Fragment(R.layout.fragment_my_applications) {

    private val viewModel: StudentApplicationsViewModel by activityViewModels {
        SimpleViewModelFactory { StudentApplicationsViewModel(ServiceLocator.provideApplicationRepository()) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val emptyState = view.findViewById<TextView>(R.id.tvApplicationsEmpty)
        val adapter = ApplicationAdapter { app ->
            (activity as? StudentMainActivity)?.openDetails(
                ApplicationDetailsFragment().apply {
                    arguments = Bundle().apply { putSerializable(BundleKeys.KEY_APPLICATION, app) }
                }
            )
        }

        view.findViewById<RecyclerView>(R.id.rvApplications).apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = adapter
        }

        val uid = ServiceLocator.provideAuthRepository().currentUserId() ?: return
        viewModel.observe(uid)
        viewModel.applications.observe(viewLifecycleOwner) {
            adapter.submitList(it)
            emptyState.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}

