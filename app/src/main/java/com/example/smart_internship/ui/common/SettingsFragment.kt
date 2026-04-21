package com.example.smart_internship.ui.common

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.smart_internship.R
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.auth.AuthActivity
import com.google.android.material.button.MaterialButton

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private val viewModel: ProfileViewModel by activityViewModels {
        SimpleViewModelFactory {
            ProfileViewModel(
                ServiceLocator.provideAuthRepository(),
                ServiceLocator.provideProfileRepository()
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnLogout = view.findViewById<MaterialButton>(R.id.btnLogout)
        val rgTheme = view.findViewById<RadioGroup>(R.id.rgTheme)
        val rbLight = view.findViewById<RadioButton>(R.id.rbThemeLight)
        val rbDark = view.findViewById<RadioButton>(R.id.rbThemeDark)
        val rbSystem = view.findViewById<RadioButton>(R.id.rbThemeSystem)

        when (ThemeManager.getSavedTheme(requireContext())) {
            ThemeManager.MODE_LIGHT -> rbLight.isChecked = true
            ThemeManager.MODE_DARK -> rbDark.isChecked = true
            else -> rbSystem.isChecked = true
        }

        rgTheme.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbThemeLight -> ThemeManager.saveAndApplyTheme(requireContext(), ThemeManager.MODE_LIGHT)
                R.id.rbThemeDark -> ThemeManager.saveAndApplyTheme(requireContext(), ThemeManager.MODE_DARK)
                R.id.rbThemeSystem -> ThemeManager.saveAndApplyTheme(requireContext(), ThemeManager.MODE_SYSTEM)
            }
        }

        btnLogout.setOnClickListener {
            viewModel.logout()
            startActivity(Intent(requireContext(), AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            activity?.finish()
        }

        // TODO: Add click listeners for other settings options
        // - Edit Profile
        // - Change Password
        // - Contact Support
        // - FAQ
    }
}

