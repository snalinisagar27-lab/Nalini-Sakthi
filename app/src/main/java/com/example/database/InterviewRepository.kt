package com.example.database

import kotlinx.coroutines.flow.Flow

class InterviewRepository(private val interviewDao: InterviewDao) {
    val allResults: Flow<List<InterviewResult>> = interviewDao.getAllResults()

    suspend fun insert(result: InterviewResult) {
        interviewDao.insertResult(result)
    }

    suspend fun deleteById(id: Int) {
        interviewDao.deleteResultById(id)
    }
}
