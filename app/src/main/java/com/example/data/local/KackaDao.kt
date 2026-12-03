package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KackaDao {

    // Situations
    @Query("SELECT * FROM situations ORDER BY sortOrder ASC, id ASC")
    fun observeSituations(): Flow<List<SituationEntity>>

    @Query("SELECT COUNT(*) FROM situations")
    suspend fun countSituations(): Int

    @Query("SELECT COUNT(*) FROM situations WHERE builtInKey = :builtInKey")
    suspend fun countByBuiltInKey(builtInKey: String): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM situations")
    suspend fun maxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSituation(situation: SituationEntity): Long

    @Update
    suspend fun updateSituation(situation: SituationEntity)

    @Delete
    suspend fun deleteSituation(situation: SituationEntity)

    @Query("UPDATE situations SET groupId = NULL WHERE groupId = :groupId")
    suspend fun detachGroupFromSituations(groupId: Long)

    // Friend Groups & Members
    @Transaction
    @Query("SELECT * FROM friend_groups ORDER BY createdAt ASC, id ASC")
    fun observeGroupsWithMembers(): Flow<List<GroupWithMembers>>

    @Transaction
    @Query("SELECT * FROM friend_groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupWithMembers(groupId: Long): GroupWithMembers?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: FriendGroupEntity): Long

    @Update
    suspend fun updateGroup(group: FriendGroupEntity)

    @Delete
    suspend fun deleteGroup(group: FriendGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupMember(member: GroupMemberEntity): Long

    @Delete
    suspend fun deleteGroupMember(member: GroupMemberEntity)

    // Ping History Logs
    @Query("SELECT * FROM ping_logs ORDER BY timestamp DESC")
    fun observePingLogs(): Flow<List<PingLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPingLog(log: PingLogEntity): Long

    @Query("DELETE FROM ping_logs WHERE id = :id")
    suspend fun deletePingLogById(id: Long)

    @Query("DELETE FROM ping_logs")
    suspend fun clearPingLogs()
}
