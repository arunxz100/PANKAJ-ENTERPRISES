package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.Complaint
import com.example.data.repository.ComplaintRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class AppScreen {
    SPLASH,
    HOME,
    REGISTER_COMPLAINT,
    MY_COMPLAINTS,
    AMC_SERVICES,
    WHY_CHOOSE_US,
    ABOUT_COMPANY,
    CONTACT_US,
    FAQS,
    PRIVACY_POLICY,
    TERMS_CONDITIONS
}

class ComplaintViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ComplaintRepository

    val allComplaints: StateFlow<List<Complaint>>

    // Simple robust backstack navigation
    private val _screenHistory = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.SPLASH))
    val currentScreen: StateFlow<AppScreen> = _screenHistory
        .map { it.lastOrNull() ?: AppScreen.HOME }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppScreen.SPLASH)

    // Form states
    var formName = MutableStateFlow("")
    var formMobile = MutableStateFlow("")
    var formSociety = MutableStateFlow("")
    var formBuilding = MutableStateFlow("")
    var formWing = MutableStateFlow("")
    var formFlat = MutableStateFlow("")
    var formCategory = MutableStateFlow("")
    var formDescription = MutableStateFlow("")
    var formPhotoUri = MutableStateFlow<String?>(null)
    var formPriority = MutableStateFlow("Normal") // Normal, Urgent, Emergency

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ComplaintRepository(database.complaintDao())
        
        allComplaints = repository.allComplaints
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Prepopulate database with sample complaints if empty
        viewModelScope.launch {
            if (repository.getCount() == 0) {
                // Completed Complaint
                repository.insertComplaint(
                    Complaint(
                        customerName = "Arun Kumar",
                        mobileNumber = "9763630171",
                        societyName = "Royal Orchard Regency",
                        buildingName = "C Building",
                        wing = "A",
                        flatNumber = "402",
                        category = "Fan Repair",
                        description = "Ceiling fan regulator not working properly. Fan operates at single speed only.",
                        photoUri = null,
                        priority = "Normal",
                        status = "Completed",
                        assignedTechnician = "Ramesh Sharma",
                        estimatedArrival = "Completed",
                        complaintNumber = "PE-2026-1024",
                        completionDate = "24 June 2026"
                    )
                )

                // Live active Urgent Complaint
                repository.insertComplaint(
                    Complaint(
                        customerName = "Arun Kumar",
                        mobileNumber = "9763630171",
                        societyName = "Royal Orchid Regency",
                        buildingName = "C Building",
                        wing = "A",
                        flatNumber = "402",
                        category = "MCB Trip",
                        description = "Kitchen power outlet is causing MCB to trip instantly upon connecting any appliance.",
                        photoUri = null,
                        priority = "Urgent",
                        status = "Technician On The Way",
                        assignedTechnician = "Vijay Yadav",
                        estimatedArrival = "15 Mins",
                        complaintNumber = "PE-2026-1025",
                        completionDate = null
                    )
                )
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        val currentList = _screenHistory.value.toMutableList()
        if (screen == AppScreen.SPLASH) {
            _screenHistory.value = listOf(AppScreen.HOME)
            return
        }
        // Don't push duplicates
        if (currentList.lastOrNull() != screen) {
            currentList.add(screen)
            _screenHistory.value = currentList
        }
    }

    fun navigateBack(): Boolean {
        val currentList = _screenHistory.value.toMutableList()
        if (currentList.size > 1) {
            currentList.removeAt(currentList.size - 1)
            _screenHistory.value = currentList
            return true
        }
        return false
    }

    fun resetForm() {
        formName.value = ""
        formMobile.value = ""
        formSociety.value = ""
        formBuilding.value = ""
        formWing.value = ""
        formFlat.value = ""
        formCategory.value = ""
        formDescription.value = ""
        formPhotoUri.value = null
        formPriority.value = "Normal"
    }

    // Returns the formatted WhatsApp message and complaint number
    fun submitComplaint(onComplete: (String) -> Unit) {
        viewModelScope.launch {
            val randomNum = (1000..9999).random()
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val compNo = "PE-$year-$randomNum"
            
            val complaint = Complaint(
                customerName = formName.value.trim(),
                mobileNumber = formMobile.value.trim(),
                societyName = formSociety.value.trim(),
                buildingName = formBuilding.value.trim(),
                wing = formWing.value.trim().uppercase(),
                flatNumber = formFlat.value.trim(),
                category = formCategory.value,
                description = formDescription.value.trim(),
                photoUri = formPhotoUri.value,
                priority = formPriority.value,
                status = "Pending",
                assignedTechnician = null,
                estimatedArrival = null,
                complaintNumber = compNo,
                completionDate = null
            )

            repository.insertComplaint(complaint)

            val currentDate = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
            val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

            val message = """
*NEW ELECTRICAL COMPLAINT*
━━━━━━━━━━━━━━━━━━━━
*Complaint No:* $compNo
*Customer Name:* ${complaint.customerName}
*Phone Number:* ${complaint.mobileNumber}
*Building Name:* ${complaint.buildingName}
*Wing:* ${complaint.wing}
*Flat Number:* ${complaint.flatNumber}
*Complaint Category:* ${complaint.category}
*Complaint Details:* ${complaint.description}
*Priority:* ${complaint.priority}
*Date:* $currentDate
*Time:* $currentTime
━━━━━━━━━━━━━━━━━━━━
_Submitted via Pankaj Enterprises App_
""".trimIndent()

            onComplete(message)
        }
    }
}
