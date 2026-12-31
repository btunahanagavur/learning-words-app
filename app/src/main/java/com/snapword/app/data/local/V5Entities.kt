package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "deleted_words")
data class DeletedWordEntity(
    @PrimaryKey
    @ColumnInfo(name = "word_lower") val wordLower: String,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long
)

@Entity(
    tableName = "lookup_events",
    indices = [
        Index(value = ["word_lower", "at"])
    ]
)
data class LookupEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "word_lower") val wordLower: String,
    @ColumnInfo(name = "at") val at: Long,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "result", defaultValue = "''") val result: String = ""
)

@Entity(
    tableName = "class_results",
    primaryKeys = ["class_id", "number"]
)
data class ClassResultEntity(
    @ColumnInfo(name = "class_id") val classId: String,
    @ColumnInfo(name = "number") val number: String,
    @ColumnInfo(name = "payload") val payload: String,
    @ColumnInfo(name = "scanned_at") val scannedAt: Long
)

/** Paket eşitleme damgaları (v6): son değişiklik ve silinme zamanı. */
@Entity(tableName = "pack_sync_marks")
data class PackSyncMarkEntity(
    @PrimaryKey
    @ColumnInfo(name = "item_key") val itemKey: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long
)
