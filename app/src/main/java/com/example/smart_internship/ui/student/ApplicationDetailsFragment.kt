package com.example.smart_internship.ui.student

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.smart_internship.R
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.BundleKeys
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ApplicationDetailsFragment : Fragment(R.layout.fragment_application_details) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        @Suppress("DEPRECATION")
        val initial = arguments?.getSerializable(BundleKeys.KEY_APPLICATION) as? JobApplication ?: return
        bindApplication(view, initial)

        viewLifecycleOwner.lifecycleScope.launch {
            ServiceLocator.provideApplicationRepository()
                .observeSingleApplication(initial.applicationId)
                .collectLatest { updated ->
                    bindApplication(view, updated ?: initial)
                }
        }
    }

    private fun bindApplication(view: View, app: JobApplication) {
        view.findViewById<TextView>(R.id.tvRole).text = app.jobTitle
        view.findViewById<TextView>(R.id.tvCompany).text = app.companyName
        view.findViewById<TextView>(R.id.tvStage).text = app.currentStage.replace("_", " ")
        view.findViewById<TextView>(R.id.tvStatus).text = app.status

        val recruiterNote = app.recruiterNotes.ifBlank { app.recruiterNote }
        view.findViewById<TextView>(R.id.tvNote).text = recruiterNote.ifBlank { getString(R.string.no_notes) }

        val interviewText = if (app.interviewScheduled || app.currentStage.equals("INTERVIEW", true)) {
            val date = app.interviewDate?.let { formatDate(it) } ?: getString(R.string.not_scheduled)
            val time = app.interviewTime.ifBlank {
                app.interviewDate?.let { formatTime(it) } ?: "--"
            }
            val mode = app.interviewMode.ifBlank { "--" }
            val locationOrLink = app.interviewLocationOrLink.ifBlank { "--" }
            "Scheduled: Yes\nDate: $date\nTime: $time\nMode: $mode\nLocation/Link: $locationOrLink"
        } else {
            "Scheduled: No"
        }
        view.findViewById<TextView>(R.id.tvInterview).text = interviewText
        view.findViewById<TextView>(R.id.tvTimeline).text =
            getString(R.string.timeline_text, app.currentStage.replace("_", " "))
    }

    private fun formatDate(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
    }

    private fun formatTime(millis: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
    }
}

