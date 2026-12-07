package com.example.setupapplication.authentication

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserProfile(
    val name: String = "",
    val phoneNumber: String = "",
    val city: String = ""
)

data class UserProfileUiState(
    val isLoading: Boolean = false,
    val profile: UserProfile? = null,
    val error: String? = null
)

class UserProfileViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _uiState = MutableStateFlow(UserProfileUiState())
    val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    fun loadUserProfile() {

        val currentUserUid = auth.currentUser?.uid

        // 1. Check whether a user is logged in
        if (currentUserUid == null) {
            _uiState.value = UserProfileUiState(
                error = "No authenticated user found"
            )
            return
        }

        // 2. Start loading
        _uiState.value = UserProfileUiState(isLoading = true)

        // 3. Get the user's document reference
        val documentRef = db.collection("users")
            .document(currentUserUid)

        // 4. Request the document
        documentRef.get()
            .addOnSuccessListener { document ->

                // 5. Check whether the document exists
                if (document.exists()) {

                    // 6. Convert Firestore fields into a Kotlin object
                    val profile = UserProfile(
                        name = document.getString("name") ?: "",
                        phoneNumber = document.getString("phoneNumber") ?: "",
                        city = document.getString("city") ?: ""
                    )

                    // 7. Update the UI state
                    _uiState.value = UserProfileUiState(
                        isLoading = false,
                        profile = profile
                    )

                } else {
                    _uiState.value = UserProfileUiState(
                        error = "User profile does not exist"
                    )
                }
            }
            .addOnFailureListener { exception ->

                // 8. Handle request failure
                _uiState.value = UserProfileUiState(
                    error = exception.message ?: "Failed to load profile"
                )
            }
    }

    // This is to set the user data in the database
    fun createNewUser() {
        val currentUserUid = auth.currentUser?.uid
        if (currentUserUid == null) {
            _uiState.value = UserProfileUiState(
                error = "No authenticated user found"
            )
            return
        }
        // hard coding the new user values
        val newUserProfile = UserProfile("Seema", "123456789", "Himachal Pradesh")

        _uiState.value = UserProfileUiState(isLoading = true)

        // 3. Get the user's document reference
        val documentRef = db.collection("users")
            .document(currentUserUid)
        documentRef.set(newUserProfile, SetOptions.merge())
            .addOnSuccessListener { document ->
                _uiState.value = UserProfileUiState(
                    isLoading = false,
                    profile = newUserProfile
                )
            }
            .addOnFailureListener { exception ->
                _uiState.value = UserProfileUiState(
                    isLoading = false,
                    error = exception.message ?: "Failed to Update profile"
                )
            }

    }
}