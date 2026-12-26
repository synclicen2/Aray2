package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val layoutType: String,
    val frameTheme: String,
    val footerTitle: String,
    val footerSubtitle: String,
    val showDate: Boolean,
    val showCornerAccent: Boolean,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventTitle: String,
    val templateId: String,
    val templateName: String,
    val layoutType: String,
    val composedPath: String,
    val rawPathsJoined: String,
    val connectionSource: String,
    val printStatus: String,
    val copiesPrinted: Int = 0,
    val exportedToGallery: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val rawPaths: List<String>
        get() = rawPathsJoined.split("|").filter { it.isNotBlank() }
}
