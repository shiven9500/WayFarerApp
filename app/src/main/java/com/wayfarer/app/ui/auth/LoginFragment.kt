package com.wayfarer.app.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.wayfarer.app.WayFarerApp
import com.wayfarer.app.data.models.User
import com.wayfarer.app.databinding.FragmentLoginBinding
import com.wayfarer.app.utils.Resource
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: AuthViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[AuthViewModel::class.java]

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            viewModel.login(email, password)
        }

        binding.tvRegister.setOnClickListener {
            (requireActivity() as AuthActivity).navigateToRegister()
        }

        binding.btnFingerprint.setOnClickListener {
            showBiometricPrompt()
        }

        viewModel.loginState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnLogin.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true
                    val auth = state.data
                    if (!auth.token.isNullOrEmpty()) {
                        val session = (requireActivity().application as WayFarerApp).sessionManager
                        session.saveToken(auth.token)
                        
                        val user = User(
                            id = auth.id ?: "",
                            name = auth.name ?: "",
                            email = auth.email ?: "",
                            role = auth.role ?: "user"
                        )
                        session.saveUser(user)
                        
                        (requireActivity() as AuthActivity).onAuthSuccess()
                    } else {
                        Toast.makeText(requireContext(), auth.message ?: "Login failed", Toast.LENGTH_SHORT).show()
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnLogin.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(requireContext())
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(requireContext(), "Authentication error: $errString", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    Toast.makeText(requireContext(), "Biometric Login Successful!", Toast.LENGTH_SHORT).show()
                    
                    // Proceed as a logged-in user for demonstration
                    val session = (requireActivity().application as WayFarerApp).sessionManager
                    session.saveToken("fake_biometric_token")
                    val user = User(id = "bio123", name = "Fast Lane User", email = "quick@wayfarer.com", role = "user")
                    session.saveUser(user)
                    (requireActivity() as AuthActivity).onAuthSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(requireContext(), "Authentication failed", Toast.LENGTH_SHORT).show()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Secure Login to WayFarer")
            .setSubtitle("Use your fingerprint or face to instantly sign in")
            .setNegativeButtonText("Use Password Instead")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }
}
