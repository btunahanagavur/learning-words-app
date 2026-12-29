package com.snapword.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.snapword.app.domain.Srs

@Entity(
    tableName = "reviews",
    indices = [
        Index(value = ["word_id"]),
        Index(value = ["reviewed_at"]),
        Index(value = ["word_id", "reviewed_at"])
    ]
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0L,
    @ColumnInfo(name = "word_id") val wordId: Long,
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long,
    @ColumnInfo(name = "correct") val correct: Boolean,
    @ColumnInfo(name = "kind") val kind: String = "review",
    @ColumnInfo(name = "grade", defaultValue = "''") val grade: String = "",
    @ColumnInfo(name = "prev_interval", defaultValue = "0") val prevInterval: Int = 0,
    @ColumnInfo(name = "ease", defaultValue = "2.5") val ease: Double = Srs.DEFAULT_EASE,
    @ColumnInfo(name = "undone", defaultValue = "0") val undone: Boolean = false
)
