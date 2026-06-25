package com.openclaw.brain.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "boxes")
data class BoxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: String,
    val description: String = "",
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

@Entity(
    tableName = "items",
    indices = [
        Index(value = ["box_id", "capture_fingerprint"], unique = true),
        Index(value = ["box_id", "sort_order"]),
    ],
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "box_id") val boxId: Long,
    val kind: String,
    val title: String,
    val content: String,
    @ColumnInfo(name = "source_url") val sourceUrl: String = "",
    @ColumnInfo(name = "source_path") val sourcePath: String = "",
    @ColumnInfo(name = "capture_fingerprint") val captureFingerprint: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
) {
    val itemKind: ItemKind
        get() = ItemKind.fromStorageValue(kind)
}
