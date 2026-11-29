package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val roleId: String?,
    val team: String, // "mafia", "citizen", "independent"
    val alive: Boolean = true,
    val immunityUsed: Boolean = false,
    val delayedDeath: Int = 0,
    val sortingOrder: Int = 0,
    val votesJson: String = "{}", // Map of roundKey to vote Int
    val receivedRole: String? = null,
    val temporaryRoleModified: Boolean = false,
    val abilityUsed: Boolean = false
) {
    fun getVotesMap(): Map<String, Int> {
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val type = Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
            val adapter = moshi.adapter<Map<String, Int>>(type)
            adapter.fromJson(votesJson) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun withUpdatedVote(roundKey: String, voteCount: Int): PlayerEntity {
        val currentVotes = getVotesMap().toMutableMap()
        currentVotes[roundKey] = voteCount
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
        val adapter = moshi.adapter<Map<String, Int>>(type)
        val newJson = adapter.toJson(currentVotes)
        return this.copy(votesJson = newJson)
    }
}

@Entity(tableName = "roles")
data class CustomRoleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val team: String, // "mafia", "citizen", "independent"
    val icon: String,
    val desc: String,
    val phase: String,
    val action: String,
    val priority: Int = 5,
    val nightOrder: Int = 10,
    val targets: Int = 1,
    val limit: String = "unlimited", // "unlimited", "once_per_game", "twice_per_game", "three_per_game", "limited_charges"
    val cooldown: Int = 0,
    val immunity: String = "none", // "none", "once", "every_night"
    val isCustom: Boolean = false,
    val countSelected: Int = 0 // represents G.roleCounts[roleId]
)

@Entity(tableName = "game_config")
data class GameConfigEntity(
    @PrimaryKey val id: String = "singleton",
    val dayNumber: Int = 1,
    val currentPhase: String = "setup", // "setup", "day", "night-queue", "night-action", "morning"
    val turnTimerDuration: Int = 30,
    val challengeTimerDuration: Int = 20,
    val customTimerDuration: Int = 120,
    val isBombActive: Boolean = true,
    val isChainReactionActive: Boolean = true,
    val doesGodfatherShowInnocent: Boolean = true,
    val isLastMoveCardEnabled: Boolean = true,
    val customLastMoveCardsJson: String = "[]", // List of custom cards (title, text)
    val historyJson: String = "[]", // List of past NightReport logs
    val nightActionsJson: String = "[]", // List of NightAction occurrences for the current night
    val isWinCancelled: Boolean = false
) {
    fun getCustomLastMoveCards(): List<LastMoveCard> {
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val type = Types.newParameterizedType(List::class.java, LastMoveCard::class.java)
            val adapter = moshi.adapter<List<LastMoveCard>>(type)
            adapter.fromJson(customLastMoveCardsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getHistory(): List<NightReportRecord> {
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val type = Types.newParameterizedType(List::class.java, NightReportRecord::class.java)
            val adapter = moshi.adapter<List<NightReportRecord>>(type)
            adapter.fromJson(historyJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getNightActions(): List<NightActionLog> {
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val type = Types.newParameterizedType(List::class.java, NightActionLog::class.java)
            val adapter = moshi.adapter<List<NightActionLog>>(type)
            adapter.fromJson(nightActionsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

data class LastMoveCard(
    val id: String,
    val title: String,
    val text: String,
    val isCustom: Boolean = true
)

data class NightActionLog(
    val roleId: String,
    val playerId: String,
    val targetId: String, // Can be player ID or "skip"
    val action: String,
    val isReceivedAction: Boolean = false,
    val receivedRoleId: String? = null,
    val isInherited: Boolean = false
)

// Holds the processed reports and state results of a completed night
data class NightReportRecord(
    val night: Int,
    val actions: List<NightActionLog>,
    val report: ProcessedNightReport
)

data class ProcessedNightReport(
    val killed: List<String> = emptyList(), // playerIds killed this night
    val saved: List<String> = emptyList(), // playerIds who were targeted for kill but saved
    val shielded: List<String> = emptyList(), // playerIds shielded by inner passive
    val converted: List<String> = emptyList(), // playerIds converted to Mafia
    val roleStolen: List<String> = emptyList(), // playerIds whose roles got copied/stolen
    val disabled: List<String> = emptyList(), // playerIds blocked for the night
    val silenced: List<String> = emptyList(), // playerIds silenced for the next day
    val affectedLogMsg: List<String> = emptyList(), // diagnostic messages
    val exhausted: List<String> = emptyList(),
    val locked: List<String> = emptyList(),
    val revealedMafia: List<String> = emptyList(), // playerIds whose mafia identity was revealed by Citizen Kane
    val sixthSenseSlaughtered: List<String> = emptyList(), // playerIds slaughtered by Godfather's Sixth Sense
    val cursedTargetId: String? = null, // Jack Sparrow cursed target
    val revived: List<String> = emptyList(), // playerIds revived this night (e.g. by Constantine)
    val toughGuyShot: List<String> = emptyList(), // playerIds of tough_guy shot tonight
    val kingKillerActionHappened: Boolean = false,
    val kingKillerSuccess: Boolean = false,
    val kingKillerTargetId: String? = null,
    val graveDiggerPerformed: Boolean = false
)
