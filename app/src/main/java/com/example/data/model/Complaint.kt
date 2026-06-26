package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "complaints")
data class Complaint(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerName: String,
    val mobileNumber: String,
    val societyName: String,
    val buildingName: String,
    val wing: String,
    val flatNumber: String,
    val category: String,
    val description: String,
    val photoUri: String?,
    val priority: String, // Normal, Urgent, Emergency
    val status: String,   // Pending, Assigned, Technician On The Way, Work In Progress, Completed
    val assignedTechnician: String?,
    val estimatedArrival: String?,
    val complaintNumber: String,
    val completionDate: String?,
    val createdAt: Long = System.currentTimeMillis()
)
