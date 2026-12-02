package com.example.data.repository

import com.example.data.database.GameDao
import com.example.data.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class GameRepository(private val dao: GameDao) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // --- Flows ---
    val playersFlow: Flow<List<PlayerEntity>> = dao.getAllPlayersFlow()
    val rolesFlow: Flow<List<CustomRoleEntity>> = dao.getAllRolesFlow()
    val configFlow: Flow<GameConfigEntity?> = dao.getConfigFlow()

    // --- Players Operations ---
    suspend fun addPlayer(name: String) {
        val players = dao.getAllPlayers()
        val nextSorting = (players.maxOfOrNull { it.sortingOrder } ?: 0) + 1
        val newPlayer = PlayerEntity(
            id = "p_" + System.currentTimeMillis() + "_" + (1000..9999).random(),
            name = name,
            roleId = null,
            team = "citizen",
            sortingOrder = nextSorting
        )
        dao.insertPlayer(newPlayer)
    }

    suspend fun addPlayerWithRole(name: String, roleId: String) {
        val players = dao.getAllPlayers()
        val nextSorting = (players.maxOfOrNull { it.sortingOrder } ?: 0) + 1
        val r = dao.getRoleById(roleId)
        val team = r?.team ?: "citizen"
        val newPlayer = PlayerEntity(
            id = "p_" + System.currentTimeMillis() + "_" + (1000..9999).random(),
            name = name,
            roleId = roleId,
            team = team,
            sortingOrder = nextSorting
        )
        dao.insertPlayer(newPlayer)
    }

    suspend fun addPlayersBulk(count: Int) {
        val players = dao.getAllPlayers().toMutableList()
        val existing = players.size
        val persianNums = listOf(
            "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۱۰",
            "۱۱", "۱۲", "۱۳", "۱۴", "۱۵", "۱۶", "۱۷", "۱۸", "۱۹", "۲۰",
            "۲۱", "۲۲", "۲۳", "۲۴", "۲۵", "۲۶", "۲۷", "۲۸", "۲۹", "۳۰"
        )
        val newPlayers = mutableListOf<PlayerEntity>()
        var baseOrder = players.maxOfOrNull { it.sortingOrder } ?: 0
        for (i in 0 until count) {
            val numIdx = existing + i
            val numStr = if (numIdx < persianNums.size) persianNums[numIdx] else (numIdx + 1).toString()
            val pName = "بازیکن $numStr"
            baseOrder++
            newPlayers.add(
                PlayerEntity(
                    id = "p_" + System.currentTimeMillis() + "_" + i + "_" + (1000..9999).random(),
                    name = pName,
                    roleId = null,
                    team = "citizen",
                    sortingOrder = baseOrder
                )
            )
        }
        dao.insertPlayers(newPlayers)
    }

    suspend fun updatePlayerName(playerId: String, newName: String) {
        val p = dao.getPlayerById(playerId)
        if (p != null) {
            dao.insertPlayer(p.copy(name = newName))
        }
    }

    suspend fun getPlayerById(playerId: String): PlayerEntity? {
        return dao.getPlayerById(playerId)
    }

    suspend fun insertPlayer(player: PlayerEntity) {
        dao.insertPlayer(player)
    }

    suspend fun deletePlayer(playerId: String) {
        dao.deletePlayerById(playerId)
    }

    suspend fun clearAllPlayers() {
        dao.clearPlayers()
    }

    suspend fun updatePlayersOrder(reorderedList: List<PlayerEntity>) {
        val updated = reorderedList.mapIndexed { idx, p -> p.copy(sortingOrder = idx) }
        dao.insertPlayers(updated)
    }

    suspend fun manualAssignRole(playerId: String, roleId: String) {
        val p = dao.getPlayerById(playerId)
        val r = dao.getRoleById(roleId)
        if (p != null && r != null) {
            dao.insertPlayer(p.copy(roleId = r.id, team = r.team))
        }
    }

    suspend fun executeFaceOff(targetPlayerId: String, selectedRoleId: String): Boolean {
        val targetPlayer = dao.getPlayerById(targetPlayerId) ?: return false
        val allRoles = dao.getAllRoles()
        val selectedRole = allRoles.find { it.id == selectedRoleId }
            ?: when (selectedRoleId) {
                "simple_mafia" -> CustomRoleEntity(id = "simple_mafia", name = "مافیای ساده", team = "mafia", icon = "🕶️", desc = "", phase = "night", action = "None", priority = 25, nightOrder = 999, targets = 0, limit = "unlimited", cooldown = 0, immunity = "none")
                "simple_citizen" -> CustomRoleEntity(id = "simple_citizen", name = "شهروند ساده", team = "citizen", icon = "👤", desc = "", phase = "night", action = "None", priority = 0, nightOrder = 999, targets = 0, limit = "unlimited", cooldown = 0, immunity = "none")
                else -> dao.getRoleById(selectedRoleId)
            } ?: return false

        val allPlayers = dao.getAllPlayers()
        // Find if another player currently holds this selectedRoleId (prioritize alive players who will be eliminated)
        val previousHolder = allPlayers.find { it.roleId == selectedRoleId && it.id != targetPlayerId && it.alive }
            ?: allPlayers.find { it.roleId == selectedRoleId && it.id != targetPlayerId }

        val playersToUpdate = mutableListOf<PlayerEntity>()

        // 1. If a previous holder exists, they are eliminated and moved to killed/dead
        if (previousHolder != null) {
            val eliminatedHolder = previousHolder.copy(alive = false)
            playersToUpdate.add(eliminatedHolder)
        }

        // 2. Target player receives the new role & team
        val updatedTarget = targetPlayer.copy(
            roleId = selectedRole.id,
            team = selectedRole.team,
            temporaryRoleModified = false
        )
        playersToUpdate.add(updatedTarget)

        dao.insertPlayers(playersToUpdate)
        return true
    }

    // --- Role Operations & Counts ---
    suspend fun changeRoleCountSelected(roleId: String, delta: Int) {
        val r = dao.getRoleById(roleId)
        if (r != null) {
            val newCount = maxOf(0, r.countSelected + delta)
            dao.updateRoleCount(roleId, newCount)
        }
    }

    suspend fun createCustomRole(
        name: String,
        team: String,
        desc: String,
        phase: String,
        action: String,
        priority: Int,
        nightOrder: Int,
        targets: Int,
        limit: String,
        cooldown: Int,
        immunity: String
    ) {
        val newRole = CustomRoleEntity(
            id = "custom_" + System.currentTimeMillis(),
            name = name,
            team = team,
            icon = "🎭",
            desc = desc,
            phase = phase,
            action = action,
            priority = priority,
            nightOrder = nightOrder,
            targets = targets,
            limit = limit,
            cooldown = cooldown,
            immunity = immunity,
            isCustom = true
        )
        dao.insertRole(newRole)
    }

    suspend fun updateRole(role: CustomRoleEntity) {
        dao.insertRole(role)
    }

    suspend fun deleteCustomRole(roleId: String) {
        dao.deleteRoleById(roleId)
    }

    suspend fun resetRolesToDefault(defaultRoles: List<CustomRoleEntity>) {
        dao.clearRoles()
        dao.insertRoles(defaultRoles)
    }

    suspend fun applyScenarioPreset(scenarioId: String) {
        val allRoles = dao.getAllRoles()
        val targetCounts = when (scenarioId) {
            "shab_e_mafia" -> mapOf(
                "godfather" to 1,
                "king_killer" to 1,
                "night_sleep" to 1,
                "doctor" to 1,
                "detective" to 1,
                "sheriff" to 1,
                "grave_digger" to 1,
                "tough_guy" to 1,
                "johnny" to 1,
                "simple_citizen" to 1
            )
            "bazpors" -> mapOf(
                "godfather" to 1,
                "nato" to 1,
                "shayyad" to 1,
                "researcher" to 1,
                "detective" to 1,
                "doctor" to 1,
                "sniper" to 1,
                "investigator" to 1,
                "roein_tan" to 1,
                "simple_citizen" to 1
            )
            "zodiac" -> mapOf(
                "zodiac" to 1,
                "al_capone" to 1,
                "illusionist" to 1,
                "bomber" to 1,
                "detective" to 1,
                "doctor" to 1,
                "gunslinger" to 1,
                "professional" to 1,
                "ocean" to 1,
                "guardian" to 1,
                "simple_citizen" to 2
            )
            "pedarkhande" -> mapOf(
                "nostradamus" to 1,
                "godfather" to 1,
                "saul_goodman" to 1,
                "matador" to 1,
                "watson" to 1,
                "leon" to 1,
                "citizen_kane" to 1,
                "constantine" to 1,
                "simple_citizen" to 3
            )
            else -> emptyMap()
        }
        val updated = allRoles.map { role ->
            val count = targetCounts[role.id] ?: 0
            role.copy(countSelected = count)
        }
        dao.insertRoles(updated)
    }

    suspend fun getConfig(): GameConfigEntity? {
        return dao.getConfig()
    }

    suspend fun insertConfig(config: GameConfigEntity) {
        dao.insertConfig(config)
    }

    // --- Settings & Last Move Cards ---
    suspend fun addCustomLastMoveCard(title: String, text: String) {
        val config = dao.getConfig() ?: GameConfigEntity()
        val cards = config.getCustomLastMoveCards().toMutableList()
        cards.add(LastMoveCard(id = "lmc_" + System.currentTimeMillis(), title = title, text = text))
        
        val type = Types.newParameterizedType(List::class.java, LastMoveCard::class.java)
        val adapter = moshi.adapter<List<LastMoveCard>>(type)
        val json = adapter.toJson(cards)
        dao.insertConfig(config.copy(customLastMoveCardsJson = json))
    }

    suspend fun deleteCustomLastMoveCard(id: String) {
        val config = dao.getConfig() ?: GameConfigEntity()
        val cards = config.getCustomLastMoveCards().filter { it.id != id }
        
        val type = Types.newParameterizedType(List::class.java, LastMoveCard::class.java)
        val adapter = moshi.adapter<List<LastMoveCard>>(type)
        val json = adapter.toJson(cards)
        dao.insertConfig(config.copy(customLastMoveCardsJson = json))
    }

    suspend fun updateTimerSettings(t1: Int, t2: Int, t3: Int) {
        val config = dao.getConfig() ?: GameConfigEntity()
        dao.insertConfig(config.copy(turnTimerDuration = t1, challengeTimerDuration = t2, customTimerDuration = t3))
    }

    suspend fun updateRuleSettings(bomb: Boolean, chain: Boolean, godfather: Boolean, lmcEnabled: Boolean) {
        val config = dao.getConfig() ?: GameConfigEntity()
        dao.insertConfig(config.copy(
            isBombActive = bomb,
            isChainReactionActive = chain,
            doesGodfatherShowInnocent = godfather,
            isLastMoveCardEnabled = lmcEnabled
        ))
    }

    suspend fun setWinnerScreenActive(isCancelled: Boolean) {
        val config = dao.getConfig() ?: GameConfigEntity()
        dao.insertConfig(config.copy(isWinCancelled = isCancelled))
    }

    // --- Distributing Roles ---
    suspend fun randomDistributeRoles() {
        val players = dao.getAllPlayers().toMutableList()
        if (players.size < 3) return

        val roles = dao.getAllRoles()
        val selectedRoles = roles.filter { it.countSelected > 0 }
        val totalSelected = selectedRoles.sumOf { it.countSelected }

        val pool = mutableListOf<String>()
        if (totalSelected > 0) {
            selectedRoles.forEach { role ->
                for (i in 0 until role.countSelected) {
                    pool.add(role.id)
                }
            }
            while (pool.size < players.size) {
                pool.add("civilian") // Fill rest with Simple Citizen
            }
        } else {
            // Default distribution (approx 1/3 Mafia, 2/3 Citizens)
            val n = players.size
            val mafiaCount = maxOf(1, n / 3)
            val mafiaRoles = roles.filter { it.team == "mafia" }
            val citizenRoles = roles.filter { it.team == "citizen" }

            for (i in 0 until players.size) {
                if (i < mafiaCount) {
                    pool.add(mafiaRoles[i % mafiaRoles.size].id)
                } else {
                    pool.add(citizenRoles[(i - mafiaCount) % citizenRoles.size].id)
                }
            }
        }

        // Shuffle
        pool.shuffle()
        val distributed = players.mapIndexed { index, p ->
            val roleId = pool[index]
            val r = roles.find { it.id == roleId }
            p.copy(
                roleId = roleId,
                team = r?.team ?: "citizen",
                alive = true,
                votesJson = "{}",
                immunityUsed = false,
                delayedDeath = 0,
                receivedRole = null,
                temporaryRoleModified = false,
                abilityUsed = false
            )
        }
        dao.insertPlayers(distributed)
    }

    // --- GAME LIFECYCLE ---
    suspend fun resetGame() {
        val players = dao.getAllPlayers().map { 
            it.copy(
                alive = true, 
                roleId = null, 
                team = "citizen", 
                votesJson = "{}", 
                immunityUsed = false, 
                delayedDeath = 0,
                receivedRole = null,
                temporaryRoleModified = false,
                abilityUsed = false
            )
        }
        dao.insertPlayers(players)
        val currentConfig = dao.getConfig() ?: GameConfigEntity()
        dao.insertConfig(
            currentConfig.copy(
                currentPhase = "setup",
                dayNumber = 1,
                historyJson = "[]",
                nightActionsJson = "[]",
                isWinCancelled = false
            )
        )
    }

    suspend fun startVotingRound(onSuccess: () -> Unit) {
        val config = dao.getConfig() ?: GameConfigEntity()
        dao.insertConfig(config)
        onSuccess()
    }

    suspend fun submitVote(playerId: String, roundKey: String, votes: Int) {
        val p = dao.getPlayerById(playerId)
        if (p != null) {
            val updated = p.withUpdatedVote(roundKey, votes)
            dao.insertPlayer(updated)
        }
    }

    suspend fun eliminatePlayer(playerId: String, isVoteElimination: Boolean = false) {
        val p = dao.getPlayerById(playerId)
        if (p != null) {
            if (p.roleId == "jack_sparrow" && isVoteElimination) {
                // Jack Sparrow is immune to day vote elimination, only his role is revealed
                dao.insertPlayer(p.copy(temporaryRoleModified = true))
                return
            }
            dao.insertPlayer(p.copy(alive = false))

            // Check researcher chain reaction on elimination
            if (p.roleId == "researcher" && (dao.getConfig() ?: GameConfigEntity()).isChainReactionActive) {
                val config = dao.getConfig() ?: GameConfigEntity()
                val history = config.getHistory()
                val lastNight = history.lastOrNull()
                val researcherAction = lastNight?.actions?.find {
                    it.playerId == playerId && (it.roleId == "researcher" || it.action in listOf("Connect", "ResearcherConnect")) && it.targetId != "skip"
                }
                if (researcherAction != null) {
                    val targetP = dao.getPlayerById(researcherAction.targetId)
                    if (targetP != null && targetP.alive && (targetP.roleId in listOf("nato", "shayyad"))) {
                        dao.insertPlayer(targetP.copy(alive = false))
                    }
                }
            }

            // Check Jack Sparrow curse elimination
            val config = dao.getConfig() ?: GameConfigEntity()
            val history = config.getHistory()
            val jackPlayer = dao.getAllPlayers().find { it.alive && it.roleId == "jack_sparrow" }
            if (jackPlayer != null) {
                val wasCursed = history.any { record ->
                    record.report.cursedTargetId == playerId || record.actions.any { it.roleId == "jack_sparrow" && it.targetId == playerId }
                }
                if (wasCursed) {
                    dao.insertPlayer(jackPlayer.copy(alive = false))
                }
            }
        }
    }

    suspend fun restorePlayer(playerId: String) {
        val p = dao.getPlayerById(playerId)
        if (p != null) {
            dao.insertPlayer(p.copy(alive = true))
        }
    }

    // --- NIGHT LOGIC ---
    suspend fun startNight() {
        val config = dao.getConfig() ?: GameConfigEntity()
        // Reset current night actions
        dao.insertConfig(config.copy(currentPhase = "night-queue", nightActionsJson = "[]"))
    }

    suspend fun submitNightAction(action: NightActionLog) {
        val config = dao.getConfig() ?: GameConfigEntity()
        val actions = config.getNightActions().toMutableList()
        // Ensure no duplicates exist for the same player, role, received role, and inherited status
        actions.removeAll { act ->
            act.playerId == action.playerId &&
            act.roleId == action.roleId &&
            act.isReceivedAction == action.isReceivedAction &&
            act.receivedRoleId == action.receivedRoleId &&
            act.isInherited == action.isInherited
        }
        actions.add(action)

        val type = Types.newParameterizedType(List::class.java, NightActionLog::class.java)
        val adapter = moshi.adapter<List<NightActionLog>>(type)
        val newJson = adapter.toJson(actions)

        dao.insertConfig(config.copy(nightActionsJson = newJson))
    }

    suspend fun removeNightActionForPlayerRole(playerId: String, roleId: String, isReceivedAction: Boolean, receivedRoleId: String?, isInherited: Boolean = false) {
        val config = dao.getConfig() ?: GameConfigEntity()
        val actions = config.getNightActions().toMutableList()
        actions.removeAll { act ->
            act.playerId == playerId &&
            act.roleId == roleId &&
            act.isReceivedAction == isReceivedAction &&
            act.receivedRoleId == receivedRoleId &&
            act.isInherited == isInherited
        }
        val type = Types.newParameterizedType(List::class.java, NightActionLog::class.java)
        val adapter = moshi.adapter<List<NightActionLog>>(type)
        val newJson = adapter.toJson(actions)
        dao.insertConfig(config.copy(nightActionsJson = newJson))
    }

    suspend fun processNightEnd() {
        val config = dao.getConfig() ?: GameConfigEntity()
        val players = dao.getAllPlayers()
        val playersMap = players.associateBy { it.id }.toMutableMap()
        val roles = dao.getAllRoles()
        val actions = config.getNightActions()

        // Detailed simulation of modern game master logic
        val killed = mutableListOf<String>()
        val saved = mutableListOf<String>()
        val shielded = mutableListOf<String>()
        val converted = mutableListOf<String>()
        val roleStolen = mutableListOf<String>()
        val disabled = mutableListOf<String>()
        val silenced = mutableListOf<String>()
        val messages = mutableListOf<String>()
        val locked = mutableListOf<String>()
        val revealedMafia = mutableListOf<String>()
        val sixthSenseSlaughtered = mutableListOf<String>()
        var activeJackCursedTargetId: String? = null
        val revived = mutableListOf<String>()
        val toughGuyShot = mutableListOf<String>()
        var kingKillerActionHappened = false
        var kingKillerSuccess = false
        var kingKillerTargetId: String? = null

        // 0.1 Citizen Kane assassination if revealed mafia on previous night
        val prevNight = config.getHistory().lastOrNull()
        if (prevNight != null && prevNight.report.revealedMafia.isNotEmpty()) {
            val kanePlayers = playersMap.values.filter { it.alive && it.roleId == "citizen_kane" }
            kanePlayers.forEach { kaneP ->
                val killedP = kaneP.copy(alive = false)
                dao.insertPlayer(killedP)
                playersMap[kaneP.id] = killedP
                killed.add(kaneP.id)
                messages.add("💀 ترور همشهری کین: همشهری کین (${kaneP.name}) به دلیل افشاگری در شب گذشته ترور و حذف شد.")
            }
        }

        // 0.2 Wizard vs Night Sleep conflict resolution:
        val wizardTargetedSleep = actions.any { act ->
            act.roleId == "wizard" && act.targetId != "skip" && players.find { it.id == act.targetId }?.roleId == "night_sleep"
        }
        val sleepTargetedWizard = actions.any { act ->
            act.roleId == "night_sleep" && act.targetId != "skip" && players.find { it.id == act.targetId }?.roleId == "wizard"
        }
        val hasSleepConflict = wizardTargetedSleep || sleepTargetedWizard
        val effActions = if (hasSleepConflict) {
            actions.filterNot { act ->
                act.roleId == "night_sleep" && players.find { it.id == act.targetId }?.roleId == "wizard"
            }
        } else {
            actions
        }

        if (hasSleepConflict) {
            val sleepPlayers = playersMap.values.filter { it.alive && it.roleId == "night_sleep" }
            sleepPlayers.forEach { p ->
                val killedP = p.copy(alive = false)
                dao.insertPlayer(killedP)
                playersMap[p.id] = killedP
                killed.add(p.id)
                messages.add("شب‌خسب (${p.name}) به دلیل رویارویی با جادوگر حذف شد")
            }
        }

        // 1. Identify Blocks/Locks (Illusionist, Matador, Wizard)
        val blockIndices = mutableMapOf<String, Int>() // targetId to action index
        effActions.forEachIndexed { i, a ->
            if (!a.isInherited && a.targetId != "skip" && (a.action in listOf("DisableCitizenAbility", "DisableAbility", "BlockAbility") || a.roleId in listOf("illusionist", "matador", "wizard"))) {
                blockIndices[a.targetId] = i
            }
        }

        // Apply pre-process filters (locks and limits)
        val processedActions = effActions.mapIndexed { idx, act ->
            val blockedBy = blockIndices[act.playerId]
            val isBlocked = (blockedBy != null) || act.action == "Blocked"
            
            val playerObj = players.find { it.id == act.playerId }
            val roleObj = roles.find { it.id == act.roleId }
            val isSleepConflictRemoved = playerObj?.roleId == "night_sleep" && hasSleepConflict
            var isLimitExceeded = false
            if (playerObj != null && roleObj != null && roleObj.limit != "unlimited" && !isSleepConflictRemoved) {
                val limitCount = when (roleObj.limit) {
                    "once_per_game" -> 1
                    "twice_per_game" -> 2
                    else -> 3
                }
                var historicNightsSpent = 0
                config.getHistory().forEach { record ->
                    // BUGFIX: An inherited mafia shot must not consume the player's own role ability limit.
                    val executedActionInThisNight = record.actions.any { recordAct ->
                        recordAct.playerId == act.playerId && !recordAct.isInherited && recordAct.targetId != "skip"
                    }
                    if (executedActionInThisNight) {
                        historicNightsSpent++
                    }
                }
                if (historicNightsSpent >= limitCount) {
                    isLimitExceeded = true
                }
            }

            if (isBlocked || isSleepConflictRemoved) {
                locked.add(act.playerId)
                if (!isSleepConflictRemoved) {
                    messages.add("اکشن ${roles.find { it.id == act.roleId }?.name ?: act.roleId} مسدود شد")
                }
                act.copy(action = "Blocked")
            } else if (isLimitExceeded && act.targetId != "skip") {
                messages.add("قابلیت ${roleObj?.name ?: act.roleId} (${playerObj?.name}) به علت اتمام تعداد استفاده، بی‌اثر شد")
                act.copy(action = "LimitExceeded")
            } else {
                act
            }
        }.filter { it.action != "Blocked" && it.action != "LimitExceeded" }

        // Expand any comma-separated targetId values into individual action logs
        val expandedActions = processedActions.flatMap { act ->
            if (act.targetId.contains(",") && act.targetId != "skip") {
                act.targetId.split(",").map { singleId ->
                    act.copy(targetId = singleId)
                }
            } else {
                listOf(act)
            }
        }

        // Identify players targeted by Night Sleep
        val nightSleepTargetedPlayerIds = expandedActions
            .filter { it.roleId == "night_sleep" && it.targetId != "skip" && it.targetId.isNotEmpty() }
            .map { it.targetId }
            .toSet()

        // Resolve actions and apply Night Sleep effects
        val resolvedActions = expandedActions.mapNotNull { act ->
            if (nightSleepTargetedPlayerIds.contains(act.playerId)) {
                val actorPlayer = playersMap[act.playerId]
                
                // 1. Grave Digger death condition
                if (act.roleId == "grave_digger" && act.targetId == "performed") {
                    if (actorPlayer != null && actorPlayer.alive && !killed.contains(actorPlayer.id)) {
                        val killedP = actorPlayer.copy(alive = false)
                        dao.insertPlayer(killedP)
                        playersMap[actorPlayer.id] = killedP
                        killed.add(actorPlayer.id)
                        messages.add("گورکن (${actorPlayer.name}) به دلیل اقدام به گورکنی در وضعیت افسون شب‌خسب حذف شد")
                    }
                    return@mapNotNull null
                }
                
                // 2. Saba death condition
                if (act.roleId == "saba" && (act.action == "StealRole" || act.receivedRoleId == "saba") && act.targetId != "skip") {
                    if (actorPlayer != null && actorPlayer.alive && !killed.contains(actorPlayer.id)) {
                        val killedP = actorPlayer.copy(alive = false)
                        dao.insertPlayer(killedP)
                        playersMap[actorPlayer.id] = killedP
                        killed.add(actorPlayer.id)
                        messages.add("صبا (${actorPlayer.name}) به دلیل درخواست نقش در وضعیت افسون شب‌خسب حذف شد")
                    }
                    return@mapNotNull null
                }
                
                // 3. Rammal
                if (act.roleId == "fortune_teller" && act.action == "CopyRole") {
                    act
                } else {
                    val actName = roles.find { it.id == act.roleId }?.name ?: act.roleId
                    messages.add("افسون شب‌خسب: اکشن ${actName} بازیکن (${actorPlayer?.name ?: act.playerId}) به سمت خودش برگشت داده شد")
                    act.copy(targetId = act.playerId)
                }
            } else {
                act
            }
        }

        // Compile targets from resolved actions
        val protects = resolvedActions.filter { it.action in listOf("Protect", "Heal") }
        val silences = resolvedActions.filter { it.action == "Silence" }
        val converts = resolvedActions.filter { it.action in listOf("ConvertCitizenToMafia", "ConvertSimpleCitizenToMafia") }
        val steals = resolvedActions.filter { it.action in listOf("StealRole", "CopyRole") }
        val delayed = resolvedActions.filter { it.action == "DelayedDeath" }
        val redirectedTargets = resolvedActions.filter { it.action in listOf("Kill", "Shoot", "EvenNightShoot", "GuessRoleKill", "FatalShoot", "PlantBomb", "SixthSenseKill", "GodfatherSixthSense") }

        // Apply Silences (Dentist)
        silences.forEach { silenced.add(it.targetId) }

        // Apply Role Steals / copies (Fortune Teller, Saba)
        steals.forEach { st ->
            val targetPlayer = playersMap[st.targetId]
            if (targetPlayer?.roleId != null) {
                roleStolen.add(st.targetId)
                messages.add("نقش ${targetPlayer.name} متأثر از کپی نقش قرار گرفت")
            }
        }

        // Process delayed deaths
        delayed.forEach { d ->
            val target = playersMap[d.targetId]
            if (target != null) {
                val updated = target.copy(delayedDeath = target.delayedDeath + 1)
                dao.insertPlayer(updated)
                playersMap[target.id] = updated
            }
        }

        // Trigger delayed deaths from previous nights
        playersMap.values.filter { it.alive && it.delayedDeath > 0 }.forEach { p ->
            val hasActiveDelay = delayed.any { it.targetId == p.id }
            if (!hasActiveDelay) {
                val killedP = p.copy(alive = false, delayedDeath = 0)
                dao.insertPlayer(killedP)
                playersMap[p.id] = killedP
                killed.add(p.id)
                messages.add("مرگ تأخیری ${p.name} به وقوع پیوست")
            }
        }

        // 1.5. Process Bomber Bomb (Zodiac scenario)
        val bombActions = if (!config.isBombActive) emptyList() else resolvedActions.filter {
            (it.roleId == "bomber" || it.action.startsWith("PlantBomb") || it.action == "BombPlant") && it.targetId != "skip"
        }
        bombActions.forEach { bAct ->
            val target = playersMap[bAct.targetId]
            if (target != null && target.alive) {
                val wire = bAct.action.substringAfter("PlantBomb:", "").ifEmpty {
                    bAct.action.substringAfter("BombPlant:", "")
                }.ifEmpty { "1" }
                // Bomb is planted on target - Bomber does not explode anyone at night!
                messages.add("💣 بمب‌گذاری روی ${target.name} (سیم $wire)")
            }
        }

        // 0. Check if Saul Goodman performed an action tonight (trade instead of mafia shot)
        val saulAction = processedActions.find {
            (it.roleId == "saul_goodman" || it.action in listOf("ConvertCitizen", "SaulConvert", "ConvertSimpleCitizenToMafia")) && it.targetId != "skip"
        }

        // 0.0 Check if Nato performed an action tonight
        val natoAction = processedActions.find {
            it.roleId == "nato" && (it.action.startsWith("GuessRoleKill") || it.action.startsWith("NatoGuess")) && it.targetId != "skip"
        }
        val kingKillerAction = processedActions.find {
            it.roleId == "king_killer" && (it.action.startsWith("GuessRoleKill") || it.action.startsWith("NatoGuess")) && it.targetId != "skip"
        }

        // Process Attacks (Kill, Shoot, Sixth Sense, etc.)
        val attackActions = redirectedTargets.filter {
            it.action !in listOf("PlantBomb", "BombPlant") &&
            !it.action.startsWith("GuessRoleKill") &&
            !it.action.startsWith("NatoGuess")
        }
        attackActions.forEach { att ->
            val target = playersMap[att.targetId] ?: return@forEach
            if (!target.alive || killed.contains(target.id)) return@forEach

            // INHERITED SHOT FIX: If the shot is inherited (e.g., Godfather passes to Doctor),
            // it should be a plain kill without ability transfers, shields, or saves.
            if (att.isInherited) {
                val killedTarget = target.copy(alive = false)
                dao.insertPlayer(killedTarget)
                playersMap[target.id] = killedTarget
                killed.add(target.id)
                messages.add("هدف مرگ شب: ${target.name} کشته شد (شوت ارثی)")
                return@forEach
            }
            val targetRoleObj = roles.find { it.id == target.roleId }
            val attacker = playersMap[att.playerId]
            val actualAttackerRole = if (att.isReceivedAction && att.receivedRoleId != null) {
                roles.find { it.id == att.receivedRoleId }
            } else {
                roles.find { it.id == att.roleId }
            }

            // 0.0 Zodiac shooting Guardian rule: اگر زودیاک به محافظ شلیک کنه محافظ میره بیرون
            val isZodiacAttacker = actualAttackerRole?.id == "zodiac" || attacker?.roleId == "zodiac" || att.roleId == "zodiac"
            if (isZodiacAttacker && targetRoleObj?.id == "guardian") {
                val killedTarget = target.copy(alive = false)
                dao.insertPlayer(killedTarget)
                playersMap[target.id] = killedTarget
                killed.add(target.id)
                messages.add("♈ شلیک زودیاک به محافظ: زودیاک به محافظ (${target.name}) شلیک کرد و محافظ از بازی خارج شد.")
                return@forEach
            }

            // 0. Saul Goodman cancels mafia night shot (trade instead of shot)
            val isMafiaAttacker = attacker?.team == "mafia" || att.isInherited || att.roleId in listOf("godfather", "al_capone", "simple_mafia", "mistress")
            if (saulAction != null && isMafiaAttacker && !att.isInherited) {
                messages.add("💼 انصراف از شلیک شب مافیا: به دلیل اقدام ساول گودمن برای معامله، شلیک شب مافیا مصرف شد.")
                return@forEach
            }

            // 0.05 Nato cancels mafia night shot (only if Nato itself acts and this is regular mafia attack, not inherited shot)
            if (natoAction != null && isMafiaAttacker && !att.isInherited && att.roleId !in listOf("nato", "king_killer")) {
                messages.add("🎯 انصراف از شلیک شب مافیا: به دلیل انجام عملیات ناتویی، شلیک شب مافیا مصرف شد.")
                return@forEach
            }

            // 0.1 Check Godfather Sixth Sense Kill (disabled if Nato is in game)
            val hasNatoInGame = playersMap.values.any { it.roleId == "nato" }
            val isSixthSense = att.action in listOf("SixthSenseKill", "GodfatherSixthSense") && !hasNatoInGame
            if (isSixthSense) {
                val killedTarget = target.copy(alive = false)
                dao.insertPlayer(killedTarget)
                playersMap[target.id] = killedTarget
                killed.add(target.id)
                sixthSenseSlaughtered.add(target.id)
                messages.add("🔮 سلاخی با حس ششم: پدرخوانده با حس ششم ${target.name} را سلاخی کرد (بدون امکان نجات یا احیا)")
                return@forEach
            }

            // 1. Check Jack Sparrow night immunity
            if (targetRoleObj?.id == "jack_sparrow" && !target.temporaryRoleModified) {
                shielded.add(target.id)
                messages.add("🏴‍☠️ جک اسپارو (${target.name}) نامیرا است و در برابر شلیک شب مصون ماند")
                return@forEach
            }

            // 1.1. Check Sherlock Holmes night immunity: only immune in the first two nights (night 1 and night 2)
            if (targetRoleObj?.id == "sherlock_holmes" && config.dayNumber <= 2) {
                shielded.add(target.id)
                messages.add("🕵️ شرلوک هلمز (${target.name}) در دو شب اول نامیرا است و در برابر شلیک شب مصون ماند")
                return@forEach
            }

            // 2. Check Jani even-night rule
            if (att.action == "EvenNightShoot" && config.dayNumber % 2 != 0) {
                return@forEach // only fires on even nights for Johnny/Zodiac
            }

            // 3. Check Zodiac/Johnny immunity rules
            if (!target.temporaryRoleModified) {
                if (targetRoleObj?.id == "zodiac" && attacker?.team == "mafia") {
                    shielded.add(target.id)
                    messages.add("زودیاک (${target.name}) در برابر شلیک مافیا مصون ماند")
                    return@forEach
                }
                if (targetRoleObj?.id == "zodiac" && att.action == "Shoot") {
                    shielded.add(target.id)
                    messages.add("زودیاک (${target.name}) در برابر شلیک مصون ماند")
                    return@forEach
                }
                if (targetRoleObj?.id == "johnny" && config.dayNumber % 2 == 0) {
                    shielded.add(target.id)
                    messages.add("جانی (${target.name}) در شب زوج مصون ماند")
                    return@forEach
                }
            }

            // 4. Sniper, Sheriff & Leon/Professional shot logic
            val isCitizenShooter = actualAttackerRole?.id in listOf("sniper", "sheriff", "leon", "professional")
            if (att.action in listOf("Shoot", "FatalShoot") && isCitizenShooter) {
                // Roein Tan / Godfather shield immunity
                if (targetRoleObj?.id == "roein_tan" || targetRoleObj?.immunity == "every_night") {
                    shielded.add(target.id)
                    messages.add("شلیک به روئین‌تن (${target.name}) بی‌اثر بود")
                    return@forEach
                }

                // Godfather immunity with shield in Pedarkhande (unless shield pierced/spent)
                if (targetRoleObj?.id == "godfather" && !target.immunityUsed) {
                    val updatedGf = target.copy(immunityUsed = true)
                    dao.insertPlayer(updatedGf)
                    playersMap[target.id] = updatedGf
                    shielded.add(target.id)
                    messages.add("زره جلیقه پدرخوانده (${target.name}) شلیک حرفه‌ای را دفع کرد")
                    return@forEach
                }

                if (target.team == "citizen") {
                    if (attacker != null) {
                        val killedAttacker = attacker.copy(alive = false, immunityUsed = true)
                        dao.insertPlayer(killedAttacker)
                        playersMap[attacker.id] = killedAttacker
                        killed.add(attacker.id)
                        val roleName = actualAttackerRole?.name ?: "تک‌تیرانداز"
                        messages.add("شلیک اشتباه $roleName به شهروند: $roleName (${attacker.name}) قربانی شد")
                    }
                    return@forEach
                } else if (target.team == "independent") {
                    messages.add("شلیک به بازیکن مستقل (${target.name}): بی‌اثر")
                    return@forEach
                } else if (target.team == "mafia") {
                    // Check if saved by doctor/watson
                    val protectAct = protects.find { it.targetId == target.id }
                    if (protectAct != null) {
                        saved.add(target.id)
                        messages.add("شلیک به عضو مافیا (${target.name}) با تلاش پزشک نجات یافت")
                        return@forEach
                    }
                    val killedTarget = target.copy(alive = false)
                    dao.insertPlayer(killedTarget)
                    playersMap[target.id] = killedTarget
                    killed.add(target.id)
                    val roleName = actualAttackerRole?.name ?: "حرفه‌ای"
                    messages.add("شلیک موفق $roleName: عضو مافیا (${target.name}) حذف شد")
                    return@forEach
                }
            }

            // 5. Physician saves (doctor/surgeon/watson protects)
            val protectAct = protects.find { it.targetId == target.id }
            if (protectAct != null) {
                val protectorRole = if (protectAct.isReceivedAction && protectAct.receivedRoleId != null) {
                    roles.find { it.id == protectAct.receivedRoleId }
                } else {
                    roles.find { it.id == protectAct.roleId }
                }
                if (!(protectorRole?.id in listOf("doctor", "watson") && target.team == "mafia")) {
                    saved.add(target.id)
                    messages.add("${target.name} با تلاش تیم درمان زنده ماند")
                    return@forEach
                }
            }

            // 6. Native Role Shield / Roein Tan / Tough Guy / Godfather Immunity
            if (!target.temporaryRoleModified) {
                if (targetRoleObj?.immunity == "every_night" || targetRoleObj?.id == "roein_tan") {
                    shielded.add(target.id)
                    messages.add("روئین‌تن (${target.name}) در برابر شلیک شب مصون ماند")
                    return@forEach
                }
                if (targetRoleObj?.id == "tough_guy" || targetRoleObj?.immunity == "once" || targetRoleObj?.id == "godfather") {
                    if (!target.immunityUsed) {
                        val updatedTarget = target.copy(immunityUsed = true)
                        dao.insertPlayer(updatedTarget)
                        playersMap[target.id] = updatedTarget
                        shielded.add(target.id)
                        if (targetRoleObj?.id == "tough_guy") {
                            toughGuyShot.add(target.id)
                        }
                        messages.add("زره ذاتی ${target.name} فعال شد و آسیب را خنثی کرد")
                        return@forEach
                    }
                }
            }

            // 7. Natural death
            val killedTarget = target.copy(alive = false)
            dao.insertPlayer(killedTarget)
            playersMap[target.id] = killedTarget
            killed.add(target.id)
            messages.add("هدف مرگ شب: ${target.name} کشته شد")
        }

        // 0.2 Process Nato GuessRoleKill
        if (natoAction != null) {
            val target = playersMap[natoAction.targetId]
            val guessedRoleId = natoAction.action.substringAfter("GuessRoleKill:", "")
                .ifEmpty { natoAction.action.substringAfter("NatoGuess:", "") }
            val guessedRoleObj = roles.find { it.id == guessedRoleId }
            val guessedRoleName = guessedRoleObj?.name ?: guessedRoleId

            if (target != null && target.alive && !killed.contains(target.id)) {
                val targetRoleObj = roles.find { it.id == target.roleId }
                val isCorrectGuess = target.roleId == guessedRoleId ||
                        (targetRoleObj != null && (targetRoleObj.id == guessedRoleId || targetRoleObj.name.equals(guessedRoleName, ignoreCase = true)))

                if (isCorrectGuess) {
                    val killedTarget = target.copy(alive = false)
                    dao.insertPlayer(killedTarget)
                    playersMap[target.id] = killedTarget
                    killed.add(target.id)
                    messages.add("🎯 ناتویی موفق: نقش «${target.name}» به درستی ($guessedRoleName) حدس زده شد و از بازی خارج گردید.")
                } else {
                    messages.add("❌ ناتویی ناموفق: حدس نقش برای «${target.name}» ($guessedRoleName) نادرست بود.")
                }
            }
        }

        // 0.25 Process King Killer GuessRoleKill
        if (kingKillerAction != null) {
            val target = playersMap[kingKillerAction.targetId]
            val guessedRoleId = kingKillerAction.action.substringAfter("GuessRoleKill:", "")
                .ifEmpty { kingKillerAction.action.substringAfter("NatoGuess:", "") }
            val guessedRoleObj = roles.find { it.id == guessedRoleId }
            val guessedRoleName = guessedRoleObj?.name ?: guessedRoleId

            if (target != null && target.alive && !killed.contains(target.id)) {
                kingKillerActionHappened = true
                kingKillerTargetId = target.id
                val targetRoleObj = roles.find { it.id == target.roleId }
                val isCorrectGuess = target.roleId == guessedRoleId ||
                        (targetRoleObj != null && (targetRoleObj.id == guessedRoleId || targetRoleObj.name.equals(guessedRoleName, ignoreCase = true)))

                if (isCorrectGuess) {
                    kingKillerSuccess = true
                    val killedTarget = target.copy(alive = false)
                    dao.insertPlayer(killedTarget)
                    playersMap[target.id] = killedTarget
                    killed.add(target.id)
                    messages.add("👑 شاه‌کشی موفق: نقش «${target.name}» به درستی ($guessedRoleName) حدس زده شد و با شاه‌کشی از بازی حذف گردید.")
                } else {
                    kingKillerSuccess = false
                    messages.add("❌ شاه‌کشی ناموفق: حدس نقش برای «${target.name}» ($guessedRoleName) نادرست بود.")
                }
            }
        }

        // 7. Jack Sparrow Curse Action Registration
        val jackSparrowActions = processedActions.filter {
            (it.roleId == "jack_sparrow" || it.action in listOf("Curse", "JackCurse")) && it.targetId != "skip"
        }
        jackSparrowActions.forEach { jAct ->
            val target = playersMap[jAct.targetId]
            if (target != null) {
                activeJackCursedTargetId = target.id
                messages.add("🏴‍☠️ طلسم جک اسپارو: جک اسپارو بازیکن ${target.name} را طلسم کرد")
            }
        }

        // 7.1. Jack Sparrow death when cursed target dies
        val allCursedTargetIds = config.getHistory().mapNotNull { it.report.cursedTargetId }.toMutableSet()
        if (activeJackCursedTargetId != null) {
            allCursedTargetIds.add(activeJackCursedTargetId!!)
        }
        val killedCursedPlayerId = killed.firstOrNull { allCursedTargetIds.contains(it) }
        if (killedCursedPlayerId != null) {
            val jackP = playersMap.values.find { it.alive && it.roleId == "jack_sparrow" && !killed.contains(it.id) }
            if (jackP != null) {
                val killedJack = jackP.copy(alive = false)
                dao.insertPlayer(killedJack)
                playersMap[jackP.id] = killedJack
                killed.add(jackP.id)
                val deadCursedName = playersMap[killedCursedPlayerId]?.name ?: "قربانی"
                messages.add("🏴‍☠️ مرگ جک اسپارو: با کشته شدن بازیکن طلسم‌شده ($deadCursedName)، جک اسپارو (${jackP.name}) نیز از بازی حذف شد")
            }
        }

        // 8. Citizen Kane Action (AccuseMafia)
        val citizenKaneActions = processedActions.filter {
            (it.roleId == "citizen_kane" || it.action in listOf("AccuseMafia", "CitizenKaneAccuse")) && it.targetId != "skip"
        }
        citizenKaneActions.forEach { ckAct ->
            val target = playersMap[ckAct.targetId]
            if (target != null) {
                if (target.team == "mafia") {
                    revealedMafia.add(target.id)
                    val targetRoleName = roles.find { it.id == target.roleId }?.name ?: "مافیا"
                    messages.add("📰 افشاگری همشهری کین: استعلام ${target.name} مثبت بود! نقش افشا شده: $targetRoleName (${target.name})")
                } else {
                    messages.add("📰 استعلام همشهری کین: بازیکن ${target.name} مافیا نبود (استعلام منفی)")
                }
            }
        }

        // 8.5 Sherlock Holmes Action (SherlockTakeRole: Takes target's role & team, target is slaughtered)
        val sherlockAction = processedActions.find {
            (it.roleId == "sherlock_holmes" || it.action in listOf("SherlockTakeRole", "SherlockSteal", "TakeRole")) && it.targetId != "skip"
        }
        if (sherlockAction != null) {
            val target = playersMap[sherlockAction.targetId]
            val sherlock = playersMap[sherlockAction.playerId]
            if (target != null && target.alive && sherlock != null) {
                // 1. Target is slaughtered (cannot be saved by doctor or revived by Constantine)
                val killedTarget = target.copy(alive = false)
                dao.insertPlayer(killedTarget)
                playersMap[target.id] = killedTarget
                killed.add(target.id)
                sixthSenseSlaughtered.add(target.id)
                saved.remove(target.id)

                // 2. Sherlock takes the target's role and team (plays with it from tomorrow)
                val targetRoleId = target.roleId ?: "simple_citizen"
                val targetTeam = target.team
                val targetRoleObj = roles.find { it.id == targetRoleId }

                // BUGFIX: Sherlock takes a new identity; reset the flag so the newly acquired
                // role's own limited ability can still be used normally.
                val updatedSherlock = sherlock.copy(
                    roleId = targetRoleId,
                    team = targetTeam,
                    abilityUsed = false
                )
                dao.insertPlayer(updatedSherlock)
                playersMap[sherlock.id] = updatedSherlock

                val roleDisplayName = targetRoleObj?.name ?: targetRoleId
                val teamDisplayName = when (targetTeam) {
                    "mafia" -> "مافیا"
                    "citizen" -> "شهروند"
                    else -> "مستقل"
                }

                messages.add("🔪 سلاخی شرلوک هلمز: بازیکن «${target.name}» توسط شرلوک هلمز سلاخی شد و از بازی خارج گردید (غیرقابل نجات یا احیا)")
                messages.add("🕵️ تصاحب هویت شرلوک هلمز: شرلوک هلمز (${sherlock.name}) با سلاخی «${target.name}»، نقش «$roleDisplayName» و ساید «$teamDisplayName» را تصاحب کرد و از فردا با این ساید و نقش بازی می‌کند.")
            }
        } else {
            val sherlockSkipAction = processedActions.find {
                (it.roleId == "sherlock_holmes" || it.action in listOf("SherlockTakeRole", "SherlockSteal", "TakeRole")) && it.targetId == "skip"
            }
            if (sherlockSkipAction != null) {
                val sherlock = playersMap[sherlockSkipAction.playerId]
                if (sherlock != null) {
                    messages.add("🕵️ شرلوک هلمز (${sherlock.name}) امشب بازیکنی را انتخاب نکرد و در ساید مستقل باقی ماند.")
                }
            }
        }

        // 9. Constantine (Revive player from dead list)
        val constantineActions = processedActions.filter {
            (it.roleId == "constantine" || it.action in listOf("Revive", "ConstantineRevive")) && it.targetId != "skip"
        }
        constantineActions.forEach { cAct ->
            val deadTarget = playersMap[cAct.targetId]
            if (deadTarget != null && !deadTarget.alive) {
                val wasSlaughtered = config.getHistory().any { it.report.sixthSenseSlaughtered.contains(cAct.targetId) } ||
                        sixthSenseSlaughtered.contains(cAct.targetId)
                if (wasSlaughtered) {
                    messages.add("❌ احیای ناموفق کنستانتین: ${deadTarget.name} سلاخی شده و غیرقابل بازگشت است")
                } else {
                    val revivedP = deadTarget.copy(alive = true)
                    dao.insertPlayer(revivedP)
                    playersMap[deadTarget.id] = revivedP
                    revived.add(deadTarget.id)
                    killed.remove(deadTarget.id)
                    messages.add("✨ احیای کنستانتین: ${deadTarget.name} توسط کنستانتین به بازی بازگردانده شد")
                }
            }
        }

        // Researcher death chain reaction for Night phase
        val researcherActions = processedActions.filter {
            (it.roleId == "researcher" || it.action in listOf("Connect", "ResearcherConnect")) && it.targetId != "skip"
        }
        researcherActions.forEach { rAct ->
            val researcherP = playersMap[rAct.playerId]
            if (researcherP != null && killed.contains(researcherP.id)) {
                val connectedTarget = playersMap[rAct.targetId]
                val connectedTargetRole = roles.find { it.id == connectedTarget?.roleId }
                if (connectedTarget != null && connectedTarget.alive && !killed.contains(connectedTarget.id) &&
                    (connectedTarget.roleId in listOf("nato", "shayyad") || connectedTargetRole?.id in listOf("nato", "shayyad"))) {
                    val killedConnected = connectedTarget.copy(alive = false)
                    dao.insertPlayer(killedConnected)
                    playersMap[connectedTarget.id] = killedConnected
                    killed.add(connectedTarget.id)
                    messages.add("🔗 زنجیره مرگ محقق: با حذف محقق (${researcherP.name})، هدف متصل شده (${connectedTarget.name} با نقش ${connectedTargetRole?.name ?: "مافیا"}) نیز از بازی خارج شد")
                }
            }
        }

        // Investigator log (Bazpors)
        val investigatorActions = processedActions.filter {
            (it.roleId == "investigator" || it.action in listOf("Interrogate", "InvestigatorInterrogate")) && it.targetId != "skip"
        }
        investigatorActions.forEach { invAct ->
            val ids = invAct.targetId.split(",")
            val targets = ids.mapNotNull { playersMap[it] }
            if (targets.isNotEmpty()) {
                val names = targets.joinToString(" و ") { it.name }
                messages.add("⚖️ مرحله بازپرسی روز: بازیکنان $names توسط بازپرس برای بازپرسی روز بعد مشخص شدند.")
            }
        }

        // Ocean resolution (Zodiac scenario)
        // User rule:
        // اگر اوشن شهروند انتخاب کنه اتفاقی نمیوفته و لی اگر مافیا یا مستقل انتخاب کنه اوشن کشته میشه
        val oceanActions = processedActions.filter {
            (it.roleId == "ocean" || it.action in listOf("Interrogate", "OceanInterrogate", "WakeAndMeet", "OceanQuery")) && it.targetId != "skip"
        }
        oceanActions.forEach { oAct ->
            val target = playersMap[oAct.targetId]
            val oceanActor = playersMap[oAct.playerId]
            if (target != null) {
                if (target.team == "citizen") {
                    // Nothing happens
                    messages.add("🌊 استعلام اوشن: ${target.name} شهروند بود (بدون حادثه)")
                } else if (target.team in listOf("mafia", "independent")) {
                    // Ocean is killed!
                    if (oceanActor != null && oceanActor.alive) {
                        val killedOcean = oceanActor.copy(alive = false)
                        dao.insertPlayer(killedOcean)
                        playersMap[oceanActor.id] = killedOcean
                        killed.add(oceanActor.id)
                        val teamLabel = if (target.team == "mafia") "مافیا" else "مستقل"
                        messages.add("🌊 کشته شدن اوشن: به دلیل استعلام ${target.name} ($teamLabel)")
                    }
                }
            }
        }

        // Nostradamus prediction registration
        val nostradamusActions = processedActions.filter {
            (it.roleId == "nostradamus" || it.action.startsWith("PredictSide") || it.action == "PredictAlignment" || it.action == "NostradamusPredict") && it.targetId != "skip"
        }
        nostradamusActions.forEach { nAct ->
            val ids = nAct.targetId.split(",")
            val targets = ids.mapNotNull { playersMap[it] }
            if (targets.isNotEmpty()) {
                val mafiaCount = targets.count { it.team == "mafia" }
                val citizenCount = targets.count { it.team == "citizen" }
                val names = targets.joinToString("، ") { it.name }

                val nostradamusP = playersMap[nAct.playerId]
                val chosenSide = if (nAct.action.contains("mafia", ignoreCase = true)) "mafia" else "citizen"
                val sideName = if (chosenSide == "mafia") "مافیا" else "شهروند"

                if (nostradamusP != null) {
                    val updatedN = nostradamusP.copy(team = chosenSide)
                    dao.insertPlayer(updatedN)
                    playersMap[nostradamusP.id] = updatedN
                }
                messages.add("🔮 پیشگویی نوستراداموس: ۳ بازیکن ($names) - تعداد مافیا: $mafiaCount | تعداد شهروند: $citizenCount - پیشگویی و انتخاب ساید: $sideName")
            }
        }

        // Apply Saul Goodman conversion (Conditions: 1. Dead mafia member exists, 2. Target is simple citizen)
        if (saulAction != null) {
            val saulPlayer = playersMap[saulAction.playerId]
            val deadMafiaExists = playersMap.values.any { it.team == "mafia" && !it.alive && it.id != saulAction.playerId } ||
                    config.getHistory().any { record -> record.report.killed.any { kid -> playersMap[kid]?.team == "mafia" } }

            val target = playersMap[saulAction.targetId]
            val targetRoleObj = roles.find { it.id == target?.roleId }
            val isSimpleCitizen = target != null && target.alive &&
                    (target.roleId in listOf("simple_citizen", "citizen_simple", "simple") || (target.team == "citizen" && (targetRoleObj == null || targetRoleObj.id == "simple_citizen" || targetRoleObj.name == "شهروند ساده")))

            if (!deadMafiaExists) {
                messages.add("❌ اقدام ناموفق ساول گودمن: هنوز هیچ عضوی از گروه مافیا از بازی خارج نشده است (شرط خروج مافیا برقرار نبود). قابلیت معامله ساول گودمن حفظ شد.")
            } else {
                if (saulPlayer != null) {
                    val updatedSaul = saulPlayer.copy(abilityUsed = true)
                    dao.insertPlayer(updatedSaul)
                    playersMap[saulPlayer.id] = updatedSaul
                }
                if (isSimpleCitizen) {
                    val updatedTarget = target!!.copy(team = "mafia", roleId = "simple_mafia")
                    dao.insertPlayer(updatedTarget)
                    playersMap[target.id] = updatedTarget
                    converted.add(target.id)
                    messages.add("💼 معامله موفق ساول گودمن: بازیکن «${target.name}» (شهروند ساده) خریداری شد و به «مافیای ساده» تبدیل گردید! گرداننده در همان شب بازیکن را بیدار کرده و به تیم مافیا معرفی نمود.")
                } else {
                    messages.add("❌ معامله ناموفق ساول گودمن (ضربدر گرداننده): بازیکن «${target?.name ?: "انتخاب‌شده"}» شهروند ساده نبود. تبدیل انجام نشد؛ ابیلیتی ساول گودمن و شلیک شب مافیا از بین رفت.")
                }
            }
        }

        // Apply converting to Mafia by Psychologist (Psychologist can convert any citizen)
        val psychologistConverts = converts.filter { it.roleId == "psychologist" || it.action == "ConvertCitizenToMafia" }
        psychologistConverts.forEach { conv ->
            val target = playersMap[conv.targetId]
            if (target != null && target.team == "citizen") {
                val updatedTarget = target.copy(team = "mafia")
                dao.insertPlayer(updatedTarget)
                playersMap[conv.targetId] = updatedTarget
                converted.add(conv.targetId)
                messages.add("🧠 تغییر چهره و جذب به مافیا: ${target.name} توسط روانکاو به گروه مافیا ملحق شد")
            }
        }

        // Apply Crook role replacement (RemoveRoleForever)
        val crookActions = processedActions.filter { it.action == "RemoveRoleForever" }
        crookActions.forEach { cr ->
            val target = playersMap[cr.targetId]
            if (target != null && target.alive) {
                val updatedTarget = target.copy(temporaryRoleModified = true)
                dao.insertPlayer(updatedTarget)
                playersMap[cr.targetId] = updatedTarget
                messages.add("قدرت‌های ${target.name} توسط دست‌کج برای همیشه ربوده شد")
            }
        }

        val isGraveDigger = effActions.any { act ->
            (act.roleId == "grave_digger" || (act.isReceivedAction && act.receivedRoleId == "grave_digger")) && act.targetId == "performed"
        }

        // Finalize state: Save report history and increment Day
        val report = ProcessedNightReport(
            killed = killed,
            saved = saved,
            shielded = shielded,
            converted = converted,
            roleStolen = roleStolen.distinct(),
            disabled = disabled.distinct(),
            silenced = silenced.distinct(),
            affectedLogMsg = messages,
            locked = locked.distinct(),
            revealedMafia = revealedMafia.distinct(),
            sixthSenseSlaughtered = sixthSenseSlaughtered.distinct(),
            cursedTargetId = activeJackCursedTargetId,
            revived = revived.distinct(),
            toughGuyShot = toughGuyShot.distinct(),
            kingKillerActionHappened = kingKillerActionHappened,
            kingKillerSuccess = kingKillerSuccess,
            kingKillerTargetId = kingKillerTargetId,
            graveDiggerPerformed = isGraveDigger
        )

        val record = NightReportRecord(
            night = config.dayNumber,
            actions = effActions,
            report = report
        )

        val historyList = config.getHistory().toMutableList()
        historyList.add(record)

        val historyAdapter = moshi.adapter<List<NightReportRecord>>(Types.newParameterizedType(List::class.java, NightReportRecord::class.java))
        val updatedHistoryJson = historyAdapter.toJson(historyList)

        // Increment day and transit to morning report
        dao.insertConfig(config.copy(
            dayNumber = config.dayNumber + 1,
            currentPhase = "morning",
            historyJson = updatedHistoryJson,
            isWinCancelled = false
        ))
    }

    suspend fun markBombDefusedInHistory(targetId: String, logMessage: String) {
        val config = dao.getConfig() ?: return
        val historyList = config.getHistory().toMutableList()
        val last = historyList.lastOrNull() ?: return
        val updatedReport = last.report.copy(
            shielded = (last.report.shielded + targetId).distinct(),
            affectedLogMsg = last.report.affectedLogMsg + logMessage
        )
        historyList[historyList.size - 1] = last.copy(report = updatedReport)
        val historyAdapter = moshi.adapter<List<NightReportRecord>>(Types.newParameterizedType(List::class.java, NightReportRecord::class.java))
        val updatedHistoryJson = historyAdapter.toJson(historyList)
        dao.insertConfig(config.copy(historyJson = updatedHistoryJson))
    }
}
