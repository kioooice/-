package com.openclaw.brain.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BrainDao {
    @Query("select * from boxes order by sort_order asc, id asc")
    fun observeBoxes(): Flow<List<BoxEntity>>

    @Query("select * from items where box_id = :boxId order by sort_order asc, id desc")
    fun observeItemsInBox(boxId: Long): Flow<List<ItemEntity>>

    @Query("select * from boxes order by sort_order asc, id asc limit 1")
    suspend fun firstBox(): BoxEntity?

    @Query("select count(*) from boxes")
    suspend fun boxCount(): Int

    @Query("select coalesce(max(sort_order), -1) + 1 from boxes")
    suspend fun nextBoxSortOrder(): Int

    @Query("select coalesce(min(sort_order), 0) - 1 from items where box_id = :boxId")
    suspend fun nextTopItemSortOrder(boxId: Long): Int

    @Query("select id from items where box_id = :boxId and capture_fingerprint = :fingerprint limit 1")
    suspend fun duplicateItemId(boxId: Long, fingerprint: String): Long?

    @Insert
    suspend fun insertBox(box: BoxEntity): Long

    @Insert
    suspend fun insertItem(item: ItemEntity): Long
}
