package com.example.clientbook.data.model

import androidx.room.Embedded
import androidx.room.Relation
import com.example.clientbook.data.db.ClientEntity
import com.example.clientbook.data.db.LapakEntity

data class ClientWithLapak(
    @Embedded val client: ClientEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "clientId"
    )
    val lapakList: List<LapakEntity>
)

data class Client(
    val id: String,
    val nama: String,
    val kontak: String?,
    val jenisUsaha: String?,
    val nomorLapak: List<String>,
    val createdAt: Long,
    val updatedAt: Long
)

fun ClientWithLapak.toDomain(): Client = Client(
    id = client.id,
    nama = client.nama,
    kontak = client.kontak,
    jenisUsaha = client.jenisUsaha,
    nomorLapak = lapakList.map { it.nomor },
    createdAt = client.createdAt,
    updatedAt = client.updatedAt
)
