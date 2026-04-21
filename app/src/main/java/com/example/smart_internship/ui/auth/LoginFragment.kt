package com.example.smart_internship.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.smart_internship.R
import com.example.smart_internship.data.model.RoleType
import com.example.smart_internship.di.ServiceLocator
import com.example.smart_internship.ui.common.SimpleViewModelFactory
import com.example.smart_internship.ui.recruiter.RecruiterMainActivity
import com.example.smart_internship.ui.student.StudentMainActivity
import com.example.smart_internship.util.ResultState
import com.example.smart_internship.util.ValidationUtils
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.GoogleAuthProvider

class LoginFragment : Fragment(R.layout.fragment_login) {

    private val viewModel: AuthViewModel by activityViewModels {
        SimpleViewModelFactory { AuthViewModel(ServiceLocator.provideAuthRepository()) }
    }

    private lateinit var googleSignInLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (data != null) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                try {
                    val account = task.getResult(ApiException::class.java)!!
                    viewModel.signInWithGoogle(GoogleAuthProvider.getCredential(account.idToken, null))
                } catch (e: ApiException) {
                    Toast.makeText(requireContext(), "Google sign in failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val emailEt = view.findViewById<TextInputEditText>(R.id.etEmail)
        val passwordEt = view.findViewById<TextInputEditText>(R.id.etPassword)

        view.findViewById<MaterialButton>(R.id.btnLogin).setOnClickListener {
            val email = emailEt.text.toString().trim()
            val password = passwordEt.text.toString() // Removed trim() to avoid password integrity issues
            
            if (!ValidationUtils.isEmailValid(email)) {
                emailEt.error = getString(R.string.invalid_email)
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                passwordEt.error = "Password required"
                return@setOnClickListener
            }
            
            viewModel.login(email, password)
        }

        view.findViewById<MaterialButton>(R.id.btnGoogleLogin).setOnClickListener {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build()
            val client = GoogleSignIn.getClient(requireActivity(), gso)
            googleSignInLauncher.launch(client.signInIntent)
        }

        view.findViewById<View>(R.id.tvGoSignup).setOnClickListener {
            (activity as? AuthNavigator)?.openSignup()
        }

        viewModel.authState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is ResultState.Error -> Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                ResultState.Loading -> Unit
                is ResultState.Success -> {
                    navigateToDashboard(state.data)
                }
                ResultState.Idle -> Unit
            }
        }
    }

    private fun navigateToDashboard(role: RoleType) {
        val intent = when (role) {
            RoleType.STUDENT -> Intent(requireContext(), StudentMainActivity::class.java)
            RoleType.RECRUITER -> Intent(requireContext(), RecruiterMainActivity::class.java)
        }
        startActivity(intent)
        activity?.finish()
    }
}
