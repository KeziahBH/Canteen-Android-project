package com.example.canteen.fragments.profile

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.example.canteen.R
import com.example.canteen.activities.SignInActivity
import com.example.canteen.databinding.FragmentProfileBinding
import com.example.canteen.fragments.ProfileScreen
import com.example.canteen.theme.ui.CanteenM3Theme
import com.example.canteen.utilities.*
import com.example.canteen.viewmodels.UserViewModel


class ProfileFragment : Fragment() {
    private lateinit var userViewModel: UserViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        userViewModel = ViewModelProvider(this)[UserViewModel::class.java]
        val argUserId = arguments?.getString("KEY_USER_ID")
        val prefUserId = requireActivity().getPreferenceManager().getString(Constants.KEY_USER_ID)
        val targetUserId = argUserId ?: prefUserId

        if (argUserId != null) {
            userViewModel.getUserById(argUserId)
        } else if (!userViewModel.isLoaded && !targetUserId.isNullOrBlank()) {
            userViewModel.isLoaded = true
            userViewModel.getUserById(targetUserId)
        }

        val binding = DataBindingUtil.inflate<FragmentProfileBinding>(
            inflater, R.layout.fragment_profile, container, false
        ).apply {
            composeView.setContent {
                val userData by userViewModel.userLiveData.observeAsState()
                val loadError by userViewModel.userLoadError.observeAsState()
                CanteenM3Theme {
                    when {
                        userData != null -> {
                            ProfileScreen(userData!!, onBackPressed = { requireActivity().onBackPressed() })
                        }
                        targetUserId.isNullOrBlank() || loadError != null -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = loadError ?: "Not signed in. Please sign in to view your profile.")
                                Spacer(modifier = Modifier.height(16.dp))
                                if (!targetUserId.isNullOrBlank()) {
                                    Button(onClick = { userViewModel.getUserById(targetUserId) }) {
                                        Text("Retry")
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Button(onClick = {
                                    requireActivity().getPreferenceManager().clear()
                                    val intent = Intent(requireContext(), SignInActivity::class.java)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    startActivity(intent)
                                }) {
                                    Text("Sign In")
                                }
                            }
                        }
                        else -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }

        }
        return binding.root
    }

    override fun onDestroy() {
//        requireActivity().window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        super.onDestroy()
    }
}