package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter

enum class TargetType {
    SINGLE_CONTACT,
    GROUP
}

enum class PingStatus {
    SENT,
    PARTIAL,
    FALLBACK_OPENED,
    FAILED
}

class KackaConverters {
    @TypeConverter
    fun fromTargetType(value: TargetType): String = value.name

    @TypeConverter
    fun toTargetType(value: String): TargetType =
        runCatching { TargetType.valueOf(value) }.getOrDefault(TargetType.SINGLE_CONTACT)

    @TypeConverter
    fun fromPingStatus(value: PingStatus): String = value.name

    @TypeConverter
    fun toPingStatus(value: String): PingStatus =
        runCatching { PingStatus.valueOf(value) }.getOrDefault(PingStatus.FAILED)
}

@Entity(tableName = "situations")
data class SituationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,
    val messageTemplate: String,
    val iconKey: String,
    val colorThemeKey: String,
    val includeLocation: Boolean = true,
    val targetType: TargetType = TargetType.SINGLE_CONTACT,
    val singleContactName: String? = null,
    val singleContactPhone: String? = null,
    val groupId: Long? = null,
    val isBuiltIn: Boolean = false,
    val builtInKey: String? = null,
    val sortOrder: Int = 0
)

@Entity(tableName = "friend_groups")
data class FriendGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String = "beer",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "group_members",
    foreignKeys = [
        ForeignKey(
            entity = FriendGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["groupId"])]
)
data class GroupMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val displayName: String,
    val phoneNumber: String
)

data class GroupWithMembers(
    @Embedded val group: FriendGroupEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val members: List<GroupMemberEntity>
)

@Entity(tableName = "ping_logs")
data class PingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val situationTitle: String,
    val recipientSummary: String,
    val recipientCount: Int,
    val messageBody: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mapsUrl: String? = null,
    val status: PingStatus,
    val statusDetail: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
