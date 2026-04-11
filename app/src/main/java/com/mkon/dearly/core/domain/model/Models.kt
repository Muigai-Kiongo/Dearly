package com.mkon.dearly.core.domain.model

// 1. The Client Domain Model
data class Client(
    val id: Int,
    val name: String,
    val email: String? = null,
    val hourlyRate: Double? = null
)

// 2. The Project Domain Model
data class Project(
    val id: Int,
    val clientId: Int,
    val title: String,
    val deadline: Long? = null
)

// 3. The Task Domain Model
data class Task(
    val id: Int,
    val projectId: Int? = null,
    val clientId: Int? = null,
    val title: String,
    val description: String? = null,
    val isCompleted: Boolean = false,
    val isSuspended: Boolean = false,
    val deadline: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)