package io.github.chayanforyou.openscanner.data

import io.github.chayanforyou.openscanner.data.db.FolderDao
import io.github.chayanforyou.openscanner.data.db.FolderEntity
import io.github.chayanforyou.openscanner.domain.model.Folder
import io.github.chayanforyou.openscanner.domain.repository.AppClock
import io.github.chayanforyou.openscanner.domain.repository.FolderRepository
import io.github.chayanforyou.openscanner.domain.repository.IdGenerator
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
