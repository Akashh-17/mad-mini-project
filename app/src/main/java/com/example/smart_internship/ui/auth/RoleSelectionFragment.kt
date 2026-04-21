package com.example.smart_internship.ui.auth

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.smart_internship.R
import com.example.smart_internship.data.model.RoleType
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.google.android.material.button.MaterialButton

class RoleSelectionFragment : Fragment(R.layout.fragment_role_selection) {

    private val viewModel: AuthViewModel by activityViewModels {
        SimpleViewModelFactory { AuthViewModel(ServiceLocator.provideAuthRepository()) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<MaterialButton>(R.id.btnStudent).setOnClickListener {
            viewModel.setRole(RoleType.STUDENT)
            (activity as? AuthNavigator)?.openLogin()
        }
        view.findViewById<MaterialButton>(R.id.btnRecruiter).setOnClickListener {
            viewModel.setRole(RoleType.RECRUITER)
            (activity as? AuthNavigator)?.openLogin()
        }
        view.findViewById<View>(R.id.tvGoSignup).setOnClickListener {
            (activity as? AuthNavigator)?.openSignup()
        }
    }
}

