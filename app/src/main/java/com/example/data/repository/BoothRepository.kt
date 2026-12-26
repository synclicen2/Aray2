package com.example.data.repository

import com.example.data.local.AlphaBoothDatabase
import com.example.data.local.SessionDao
import com.example.data.local.SessionEntity
import com.example.data.local.TemplateDao
import com.example.data.local.TemplateEntity
import com.example.data.model.PrintStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class BoothRepository(
    private val templateDao: TemplateDao,
    private val sessionDao: SessionDao
) {
    val templates: Flow<List<TemplateEntity>> = templateDao.observeAllTemplates()
    val sessions: Flow<List<SessionEntity>> = sessionDao.observeAllSessions()

    suspend fun ensureDefaultTemplates() = withContext(Dispatchers.IO) {
        if (templateDao.countTemplates() == 0) {
            templateDao.insertAll(AlphaBoothDatabase.defaultTemplates)
        }
    }

    suspend fun getTemplate(id: String): TemplateEntity? = withContext(Dispatchers.IO) {
        templateDao.getTemplateById(id)
    }

    suspend fun saveTemplate(template: TemplateEntity) = withContext(Dispatchers.IO) {
        templateDao.upsert(template)
    }

    suspend fun saveSession(session: SessionEntity): Long = withContext(Dispatchers.IO) {
        sessionDao.insertSession(session)
    }

    suspend fun updatePrintStatus(sessionId: Long, status: PrintStatus, copies: Int) =
        withContext(Dispatchers.IO) {
            sessionDao.updatePrintStatus(sessionId, status.name, copies)
        }

    suspend fun markExportedToGallery(sessionId: Long, exported: Boolean) =
        withContext(Dispatchers.IO) {
            sessionDao.updateExportedToGallery(sessionId, exported)
        }

    suspend fun deleteSession(session: SessionEntity) = withContext(Dispatchers.IO) {
        runCatching { File(session.composedPath).delete() }
        session.rawPaths.forEach { path ->
            runCatching { File(path).delete() }
        }
        sessionDao.deleteById(session.id)
    }
}
