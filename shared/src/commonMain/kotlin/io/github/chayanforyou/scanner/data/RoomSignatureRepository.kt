package io.github.chayanforyou.scanner.data

import io.github.chayanforyou.scanner.data.db.SettingDao
import io.github.chayanforyou.scanner.data.db.SettingEntity
import io.github.chayanforyou.scanner.domain.model.Signature
import io.github.chayanforyou.scanner.domain.repository.SignatureRepository

private const val SIGNATURES = "signatures"

class RoomSignatureRepository(private val dao: SettingDao) : SignatureRepository {
    override suspend fun all(): List<Signature> = dao.all().firstOrNull { it.key == SIGNATURES }?.let { decodeOrNull<List<Signature>>(it.value) }.orEmpty()

    override suspend fun store(signatures: List<Signature>) = dao.put(listOf(SettingEntity(SIGNATURES, marksJson.encodeToString(signatures))))
}
