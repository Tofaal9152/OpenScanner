package io.github.chayanforyou.scanner.data

import io.github.chayanforyou.scanner.data.db.FolderDao
import io.github.chayanforyou.scanner.data.db.FolderEntity
import io.github.chayanforyou.scanner.domain.model.Folder
import io.github.chayanforyou.scanner.domain.repository.AppClock
import io.github.chayanforyou.scanner.domain.repository.FolderRepository
import io.github.chayanforyou.scanner.domain.repository.IdGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomFolderRepository(
    private val dao: FolderDao,
    private val ids: IdGenerator,
    private val clock: AppClock,
) : FolderRepository {
    override fun observeFolders(): Flow<List<Folder>> = dao.observeFolders().map { rows ->
        rows.map { Folder(it.id, it.name, it.createdAt, it.documentCount) }
    }

    override suspend fun create(name: String): String =
        ids.newId().also { dao.insert(FolderEntity(it, name, clock.now())) }

    override suspend fun rename(id: String, name: String) = dao.rename(id, name)

    override suspend fun delete(id: String) = dao.delete(id)
}
