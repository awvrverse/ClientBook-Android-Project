package com.example.clientbook.data.repo

import com.example.clientbook.data.db.ClientDao
import com.example.clientbook.data.db.ClientEntity
import com.example.clientbook.data.db.LapakOwner
import com.example.clientbook.data.model.Client
import com.example.clientbook.data.model.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ClientRepository(private val dao: ClientDao) {

    val clientsFlow: Flow<List<Client>> = dao.getAllSorted().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAllSnapshot(): List<Client> =
        dao.getAllSnapshot().map { it.toDomain() }

    /** Semua nomor lapak beserta nama client pemiliknya (untuk validasi duplikat). */
    suspend fun getAllLapakOwners(): List<LapakOwner> = dao.getAllLapakOwners()

    suspend fun saveClient(
        id: String?,
        nama: String,
        kontak: String?,
        jenisUsaha: String?,
        nomorLapak: List<String>
    ) {
        val now = System.currentTimeMillis()
        val existing = id?.let { dao.getById(it) }
        val entity = ClientEntity(
            id = existing?.client?.id ?: id ?: UUID.randomUUID().toString(),
            nama = nama.trim(),
            kontak = kontak?.trim()?.takeIf { it.isNotEmpty() },
            jenisUsaha = jenisUsaha?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = existing?.client?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertClientWithLapak(entity, nomorLapak)
    }

    suspend fun deleteClient(id: String) {
        dao.deleteClientById(id)
    }

    suspend fun importReplaceAll(clients: List<Client>) {
        val pairs = clients.map { it.toEntityPair() }
        dao.replaceAll(pairs)
    }

    suspend fun importMerge(clients: List<Client>) {
        val pairs = clients.map { it.toEntityPair() }
        dao.mergeAll(pairs)
    }

    private fun Client.toEntityPair(): Pair<ClientEntity, List<String>> {
        val entity = ClientEntity(
            id = id.ifBlank { UUID.randomUUID().toString() },
            nama = nama,
            kontak = kontak,
            jenisUsaha = jenisUsaha,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
        return entity to nomorLapak
    }
}
