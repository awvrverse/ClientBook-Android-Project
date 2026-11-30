package com.example.clientbook.data.db

import androidx.room.*
import com.example.clientbook.data.model.ClientWithLapak
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientDao {

    @Transaction
    @Query("SELECT * FROM clients ORDER BY nama COLLATE NOCASE ASC")
    fun getAllSorted(): Flow<List<ClientWithLapak>>

    @Transaction
    @Query("SELECT * FROM clients ORDER BY nama COLLATE NOCASE ASC")
    suspend fun getAllSnapshot(): List<ClientWithLapak>

    @Transaction
    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getById(id: String): ClientWithLapak?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLapakList(lapakList: List<LapakEntity>)

    @Query("DELETE FROM lapak WHERE clientId = :clientId")
    suspend fun deleteLapakByClientId(clientId: String)

    @Query("DELETE FROM clients WHERE id = :id")
    suspend fun deleteClientById(id: String)

    /** Semua nomor lapak + nama pemiliknya, untuk cek duplikat antar client. */
    @Query(
        """
        SELECT l.nomor AS nomor, c.nama AS namaClient, c.id AS clientId
        FROM lapak l INNER JOIN clients c ON c.id = l.clientId
        """
    )
    suspend fun getAllLapakOwners(): List<LapakOwner>

    @Query("DELETE FROM clients")
    suspend fun deleteAllClients()

    @Transaction
    suspend fun upsertClientWithLapak(client: ClientEntity, nomorLapak: List<String>) {
        insertClient(client)
        deleteLapakByClientId(client.id)
        val entities = nomorLapak
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { LapakEntity(clientId = client.id, nomor = it) }
        if (entities.isNotEmpty()) {
            insertLapakList(entities)
        }
    }

    @Transaction
    suspend fun replaceAll(items: List<Pair<ClientEntity, List<String>>>) {
        deleteAllClients()
        items.forEach { (client, lapak) ->
            upsertClientWithLapak(client, lapak)
        }
    }

    @Transaction
    suspend fun mergeAll(items: List<Pair<ClientEntity, List<String>>>) {
        items.forEach { (client, lapak) ->
            upsertClientWithLapak(client, lapak)
        }
    }
}
