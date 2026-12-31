package io.github.chayanforyou.rescanner.domain.repository

import io.github.chayanforyou.rescanner.domain.model.AppSettings
import io.github.chayanforyou.rescanner.domain.model.Document
import io.github.chayanforyou.rescanner.domain.model.Folder
import io.github.chayanforyou.rescanner.domain.model.Page
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface DocumentRepository {
    fun observeDocuments(): Flow<List<Document>>
    fun observeDocument(id: String): Flow<Document?>
    fun observePages(documentId: String): Flow<List<Page>>

    suspend fun document(id: String): Document?
    suspend fun pages(documentId: String): List<Page>
    suspend fun page(id: String): Page?

    suspend fun createDocument(title: String, folderId: String?): String
    suspend fun rename(id: String, title: String)
    suspend fun moveToFolder(ids: Set<String>, folderId: String?)
    suspend fun setTags(id: String, tags: List<String>)

    suspend fun delete(ids: Set<String>)

    suspend fun appendPage(page: Page)

    /** Stores the page and removes the rendered files it replaces. */
    suspend fun updatePage(page: Page)
    suspend fun reorderPages(documentId: String, orderedIds: List<String>)
    suspend fun deletePage(id: String)
}

interface FolderRepository {
    fun observeFolders(): Flow<List<Folder>>
    suspend fun create(name: String): String
    suspend fun rename(id: String, name: String)

    suspend fun delete(id: String)
}

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun update(transform: (AppSettings) -> AppSettings)
}

interface ImageStore {
    fun newOriginalPath(documentId: String, pageId: String): String
    fun newRenderPath(documentId: String, pageId: String): String
    fun newThumbnailPath(documentId: String, pageId: String): String
    fun previewPath(name: String): String
    fun exportPath(fileName: String): String
    fun read(path: String): ByteArray
    fun write(path: String, bytes: ByteArray)
    fun size(path: String): Long
    fun delete(path: String)
    fun clearPreviews()
    fun clearExports()
}

/** Copies a picked image into [targetPath] as an upright JPEG, whatever its source format. */
interface ImageImporter {
    suspend fun import(sourceUri: String, targetPath: String)
}

interface IdGenerator {
    fun newId(): String
}

interface AppClock {
    fun now(): Long

    /** Names the app and the local time; safe for use in file names. */
    fun newDocumentTitle(): String
}
