package com.example.data.repository

import com.example.data.local.FriendGroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.GroupWithMembers
import com.example.data.local.KackaDao
import com.example.data.local.PingLogEntity
import com.example.data.local.SituationEntity
import com.example.data.local.TargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class KackaRepository(private val dao: KackaDao) {

    private val seedMutex = Mutex()

    val situations: Flow<List<SituationEntity>> = dao.observeSituations()
    val groupsWithMembers: Flow<List<GroupWithMembers>> = dao.observeGroupsWithMembers()
    val pingLogs: Flow<List<PingLogEntity>> = dao.observePingLogs()

    suspend fun ensureStarterDataSeeded() {
        seedMutex.withLock {
            val isFreshInstall = dao.countSituations() == 0
            var beerCrewId: Long? = null

            if (isFreshInstall) {
                beerCrewId = dao.insertGroup(
                    FriendGroupEntity(
                        name = "Bier-Crew",
                        iconKey = "beer"
                    )
                )
            }

            if (dao.countByBuiltInKey(BUILTIN_DOG_POOP) == 0) {
                dao.insertSituation(
                    SituationEntity(
                        title = "Mein Hund hat Häufchen gemacht.",
                        subtitle = "Standort (Google Maps) per SMS an deine Kontaktperson",
                        messageTemplate = "Mein Hund hat gerade ein Häufchen gemacht! Hier ist der Standort: {standort}",
                        iconKey = "dog",
                        colorThemeKey = "meadow",
                        includeLocation = true,
                        targetType = TargetType.SINGLE_CONTACT,
                        singleContactName = null,
                        singleContactPhone = null,
                        groupId = null,
                        isBuiltIn = true,
                        builtInKey = BUILTIN_DOG_POOP,
                        sortOrder = 0
                    )
                )
            }

            if (dao.countByBuiltInKey(BUILTIN_SELF_POOP) == 0) {
                dao.insertSituation(
                    SituationEntity(
                        title = "Ich habe Häufchen gemacht.",
                        subtitle = "Standort (Google Maps) per SMS an deine Kontaktperson",
                        messageTemplate = "Ich habe gerade ein Häufchen gemacht! Hier ist der Standort: {standort}",
                        iconKey = "poop",
                        colorThemeKey = "earth",
                        includeLocation = true,
                        targetType = TargetType.SINGLE_CONTACT,
                        singleContactName = null,
                        singleContactPhone = null,
                        groupId = null,
                        isBuiltIn = true,
                        builtInKey = BUILTIN_SELF_POOP,
                        sortOrder = 1
                    )
                )
            }

            if (dao.countByBuiltInKey(BUILTIN_BEER_ME) == 0) {
                dao.insertSituation(
                    SituationEntity(
                        title = "Beer Me!",
                        subtitle = "Standort & Bier-Einladung per SMS an deine Bier-Crew",
                        messageTemplate = "Beer Me! Zeit für ein kaltes Bier – komm vorbei, ich bin hier: {standort}",
                        iconKey = "beer",
                        colorThemeKey = "amber",
                        includeLocation = true,
                        targetType = TargetType.GROUP,
                        singleContactName = null,
                        singleContactPhone = null,
                        groupId = beerCrewId,
                        isBuiltIn = true,
                        builtInKey = BUILTIN_BEER_ME,
                        sortOrder = 2
                    )
                )
            }
        }
    }

    suspend fun saveSituation(situation: SituationEntity): Long {
        return if (situation.id == 0L) {
            val nextOrder = dao.maxSortOrder() + 1
            dao.insertSituation(situation.copy(sortOrder = nextOrder))
        } else {
            dao.updateSituation(situation)
            situation.id
        }
    }

    suspend fun deleteSituation(situation: SituationEntity) {
        dao.deleteSituation(situation)
    }

    suspend fun createGroup(name: String, iconKey: String = "group"): Long {
        return dao.insertGroup(
            FriendGroupEntity(
                name = name.trim(),
                iconKey = iconKey
            )
        )
    }

    suspend fun renameGroup(group: FriendGroupEntity, newName: String) {
        dao.updateGroup(group.copy(name = newName.trim()))
    }

    suspend fun deleteGroup(group: FriendGroupEntity) {
        dao.detachGroupFromSituations(group.id)
        dao.deleteGroup(group)
    }

    suspend fun getGroupWithMembers(groupId: Long): GroupWithMembers? {
        return dao.getGroupWithMembers(groupId)
    }

    suspend fun addGroupMember(groupId: Long, displayName: String, phoneNumber: String): Long {
        return dao.insertGroupMember(
            GroupMemberEntity(
                groupId = groupId,
                displayName = displayName.trim().ifBlank { phoneNumber.trim() },
                phoneNumber = normalizePhoneNumber(phoneNumber)
            )
        )
    }

    suspend fun removeGroupMember(member: GroupMemberEntity) {
        dao.deleteGroupMember(member)
    }

    suspend fun recordPingLog(log: PingLogEntity): Long {
        return dao.insertPingLog(log)
    }

    suspend fun deletePingLog(id: Long) {
        dao.deletePingLogById(id)
    }

    suspend fun clearPingLogs() {
        dao.clearPingLogs()
    }

    companion object {
        const val BUILTIN_DOG_POOP = "dog_poop"
        const val BUILTIN_SELF_POOP = "self_poop"
        const val BUILTIN_BEER_ME = "beer_me"

        fun normalizePhoneNumber(raw: String): String {
            return raw.trim().replace(Regex("[^+0-9]"), "")
        }
    }
}
