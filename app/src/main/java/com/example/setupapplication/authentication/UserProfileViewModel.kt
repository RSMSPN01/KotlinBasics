package com.example.setupapplication.authentication

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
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

    private var bookingListener: ListenerRegistration? = null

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
            .addOnSuccessListener {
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

    // Data class to store the details of the tickets
    data class Booking(
        val bookingId: String = "",
        val userId: String = "",
        val busName: String = "",
        val busNumber: String = "",
        val source: String = "",
        val destination: String = "",
        val journeyDate: String = "",
        val status: String = ""
    )

    data class BookingUiState(
        val isLoading: Boolean = false,
        val bookings: List<Booking> = emptyList(),
        val error: String? = null
    )

    private val _bookingUiState = MutableStateFlow(BookingUiState())
    val bookingUiState: StateFlow<BookingUiState> = _bookingUiState.asStateFlow()

    //This function helps in getting multiple queries at one time i.e. multiple bus bookings for currently logged-in user
    fun loadUserBookings() {
        val currentUserUid = auth.currentUser?.uid
        if (currentUserUid == null) {
            _bookingUiState.value = BookingUiState(
                error = "No authenticated user found"
            )
            return
        }

        _bookingUiState.value = BookingUiState(
            isLoading = true
        )

        db.collection("bookings")
            .whereEqualTo("userId", currentUserUid)
            .get()
            // this will only fetch a snapshot of the data once instead of changing the data in real time
            .addOnSuccessListener { snapshot ->
                // using map here so that it will traverse on the snapshot
                val allBookings = snapshot.documents.map { document ->
                    Booking(
                        bookingId = document.id,
                        userId = document.getString("userId") ?: "",
                        busName = document.getString("busName") ?: ""
                    )
                }
                _bookingUiState.value = BookingUiState(
                    bookings = allBookings,
                    isLoading = false
                )
            }
            .addOnFailureListener { exception ->
                _bookingUiState.value = BookingUiState(
                    error = exception.message ?: "Failed to load bookings",
                    isLoading = false
                )
            }
    }

    // To live update the booking in the real time we use snapshot listener instead of just using get()
    fun observeUserBookings() {
        val currentUserUid = auth.currentUser?.uid
        if (currentUserUid == null) {
            _bookingUiState.value = BookingUiState(
                error = "No authenticated user found"
            )
            return
        }

        _bookingUiState.value = BookingUiState(
            isLoading = true
        )
//        loadUserBookings() // calling to get the data for the very first time.
// This will store the bookingListener and when not in need it will stop that.
        bookingListener = db.collection("bookings")
            // Now in here we are using double indexing here first we are filtering and then sorting
            // so for this kind of thing we have to create manual indexing.
            .whereEqualTo("userId", currentUserUid)
            .orderBy("busName", Query.Direction.ASCENDING)
            //both snapshot and error can be nullable so handle that
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    _bookingUiState.value = BookingUiState(
                        error = error.message ?: "Failed to load bookings"
                    )
                    // Exit the current callback because an error occurred.
                    Log.e("FirestoreIndex", "Query failed", error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val allBookings = snapshot.documents.map { document ->
                        Booking(
                            bookingId = document.id,
                            userId = document.getString("userId") ?: "",
                            busName = document.getString("busName") ?: ""
                        )
                    }
                    _bookingUiState.value = BookingUiState(
                        bookings = allBookings,
                        isLoading = false
                    )
                }
            }
    }
    fun stopObservingBookings() {
        bookingListener?.remove()
        bookingListener = null
    }
    // so just like activity has its own lifecycle oncreate and on stop similarly viewmodel also have its own lifecycle
    // when viewmodel created and getting cleared so we simply override this oncleared function so when the user clears it
    // then it should also stop all the unnecessary work too

    // And similarly each compose screen has its own lifecycle.
    override fun onCleared() {
        stopObservingBookings()
        super.onCleared()
    }

}