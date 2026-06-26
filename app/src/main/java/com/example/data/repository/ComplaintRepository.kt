package com.example.data.repository

import com.example.data.model.Complaint
import com.example.data.database.ComplaintDao
import kotlinx.coroutines.flow.Flow

class ComplaintRepository(private val complaintDao: ComplaintDao) {
    val allComplaints: Flow<List<Complaint>> = complaintDao.getAllComplaints()

    suspend fun insertComplaint(complaint: Complaint): Long {
        return complaintDao.insertComplaint(complaint)
    }

    suspend fun updateComplaint(complaint: Complaint) {
        complaintDao.updateComplaint(complaint)
    }

    suspend fun deleteComplaint(complaint: Complaint) {
        complaintDao.deleteComplaint(complaint)
    }

    suspend fun getCount(): Int {
        return complaintDao.getCount()
    }
}
