package com.openclaw.brain.data

import kotlinx.coroutines.flow.Flow
import java.time.Instant

class BrainRepository(private val dao: BrainDao) {
    fun observeBoxes(): Flow<List<BoxEntity>> = dao.observeBoxes()

    fun observeItemsInBox(boxId: Long): Flow<List<ItemEntity>> = dao.observeItemsInBox(boxId)

    suspend fun ensureDefaultBox(): Long {
        dao.firstBox()?.let { return it.id }
        return dao.insertBox(
            BoxEntity(
                name = "收件箱",
                color = "#f97316",
                description = "手机分享默认收集盒子",
                sortOrder = 0,
            ),
        )
    }

    suspend fun createBox(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ensureDefaultBox()
        return dao.insertBox(
            BoxEntity(
                name = trimmed,
                color = nextColor(),
                sortOrder = dao.nextBoxSortOrder(),
            ),
        )
    }

    suspend fun capture(boxId: Long, draft: CaptureDraft): Boolean {
        if (draft.content.isBlank()) return false
        if (dao.duplicateItemId(boxId, draft.fingerprint) != null) return false
        val now = Instant.now().toString()
        dao.insertItem(
            ItemEntity(
                boxId = boxId,
                kind = draft.kind.storageValue,
                title = draft.title,
                content = draft.content,
                sourceUrl = draft.sourceUrl,
                sourcePath = draft.sourcePath,
                captureFingerprint = draft.fingerprint,
                sortOrder = dao.nextTopItemSortOrder(boxId),
                createdAt = now,
                updatedAt = now,
            ),
        )
        return true
    }

    private suspend fun nextColor(): String {
        val colors = listOf("#f97316", "#2563eb", "#16a34a", "#dc2626", "#d97706", "#0891b2")
        return colors[dao.boxCount() % colors.size]
    }
}
