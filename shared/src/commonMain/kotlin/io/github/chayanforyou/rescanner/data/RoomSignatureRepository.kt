package io.github.chayanforyou.rescanner.data

import io.github.chayanforyou.rescanner.data.db.SettingDao
import io.github.chayanforyou.rescanner.data.db.SettingEntity
import io.github.chayanforyou.rescanner.domain.model.Signature
import io.github.chayanforyou.rescanner.domain.repository.SignatureRepository

private const val SIGNATURES = "signatures"

class RoomSignatureRepository(private val dao: SettingDao) : SignatureRepository {
    override suspend fun all(): List<Signature> = dao.all().firstOrNull { it.key == SIGNATURES }?.let { decodeOrNull<List<Signature>>(it.value) }.orEmpty()

    override suspend fun store(signatures: List<Signature>) = dao.put(listOf(SettingEntity(SIGNATURES, marksJson.encodeToString(signatures))))
}
