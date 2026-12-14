package com.example.to_do_list

data class Task(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = "Trung bình",
    val isCompleted: Boolean = false,
    val userId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0L,
    val dateCreatedStr: String = ""
) {
    val weight: Int
        get() = when (priority) {
            "Cao" -> 3
            "Trung bình" -> 2
            else -> 1
        }
}