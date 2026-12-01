package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.*
import com.example.data.repository.GameRepository
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameRepository
    private val vibrator: Vibrator?
    private val toneGenerator: ToneGenerator?

    // --- SharedPreferences persistent states ---
    private val prefs = application.getSharedPreferences("mafia_prefs", Context.MODE_PRIVATE)

    private val _customSoundUri = MutableStateFlow<String?>(prefs.getString("custom_sound_uri", null))
    val customSoundUri = _customSoundUri.asStateFlow()

    private val _hashashActionMode = MutableStateFlow("RevealTeam")
    val hashashActionMode = _hashashActionMode.asStateFlow()

    fun setHashashActionMode(mode: String) {
        _hashashActionMode.value = mode
    }

    private val _gunslingerBulletType = MutableStateFlow("GiveWarBullet")
    val gunslingerBulletType = _gunslingerBulletType.asStateFlow()

    fun setGunslingerBulletType(type: String) {
        _gunslingerBulletType.value = type
    }

    private val _bomberSelectedWire = MutableStateFlow(1)
    val bomberSelectedWire = _bomberSelectedWire.asStateFlow()

    fun setBomberSelectedWire(wire: Int) {
        _bomberSelectedWire.value = wire
    }

    private val _rolesHidden = MutableStateFlow(false)
    val rolesHidden = _rolesHidden.asStateFlow()

    fun setRolesHidden(hidden: Boolean) {
        _rolesHidden.value = hidden
    }

    private val _namesHidden = MutableStateFlow(false)
    val namesHidden = _namesHidden.asStateFlow()

    fun setNamesHidden(hidden: Boolean) {
        _namesHidden.value = hidden
    }

    fun finishGunslingerBullets(playerId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val p = repository.getPlayerById(playerId)
            if (p != null) {
                repository.insertPlayer(p.copy(abilityUsed = true))
            }
        }
    }

    private var mediaPlayer: MediaPlayer? = null

    fun saveCustomSoundUri(uri: String) {
        _customSoundUri.value = uri
        prefs.edit().putString("custom_sound_uri", uri).apply()
    }

    fun resetCustomSoundUri() {
        _customSoundUri.value = null
        prefs.edit().remove("custom_sound_uri").apply()
    }

    fun playCustomSound(context: Context, uriStr: String) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriStr))
                setAudioStreamType(AudioManager.STREAM_MUSIC)
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_HIGH_L, 500)
        }
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = GameRepository(database.gameDao())

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        } catch (e: Exception) {
            null
        }
    }

    // --- SharedPreferences persistent states ---
    private val _isNightMode = MutableStateFlow(prefs.getBoolean("is_night_mode", false))
    val isNightMode: StateFlow<Boolean> = _isNightMode.asStateFlow()

    fun setNightMode(enabled: Boolean) {
        _isNightMode.value = enabled
        prefs.edit().putBoolean("is_night_mode", enabled).apply()
    }

    // --- Database Source States ---
    val players: StateFlow<List<PlayerEntity>> = repository.playersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roles: StateFlow<List<CustomRoleEntity>> = repository.rolesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gameConfig: StateFlow<GameConfigEntity> = repository.configFlow
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConfigEntity())

    // --- UI/ViewModel transient/temporary state ---
    private val _revealIdx = MutableStateFlow(0)
    val revealIdx: StateFlow<Int> = _revealIdx.asStateFlow()

    private val _isCardRevealed = MutableStateFlow(false)
    val isCardRevealed: StateFlow<Boolean> = _isCardRevealed.asStateFlow()

    private val _nightQueueIdx = MutableStateFlow(0)
    val nightQueueIdx: StateFlow<Int> = _nightQueueIdx.asStateFlow()

    private val _selectedNightTargetId = MutableStateFlow<String?>(null)
    val selectedNightTargetId: StateFlow<String?> = _selectedNightTargetId.asStateFlow()

    private val _sixthSenseActive = MutableStateFlow(false)
    val sixthSenseActive: StateFlow<Boolean> = _sixthSenseActive.asStateFlow()

    fun setSixthSenseActive(active: Boolean) {
        val hasNatoInGame = players.value.any { it.roleId == "nato" }
        if (hasNatoInGame) {
            _sixthSenseActive.value = false
            return
        }
        _sixthSenseActive.value = active
    }

    private val _natoGuessedRoleId = MutableStateFlow<String?>(null)
    val natoGuessedRoleId: StateFlow<String?> = _natoGuessedRoleId.asStateFlow()

    fun setNatoGuessedRoleId(roleId: String?) {
        _natoGuessedRoleId.value = roleId
    }

    private val _nostradamusChosenSide = MutableStateFlow("citizen")
    val nostradamusChosenSide: StateFlow<String> = _nostradamusChosenSide.asStateFlow()

    fun setNostradamusChosenSide(side: String) {
        _nostradamusChosenSide.value = side
    }

    private val _activeVotingRoundKey = MutableStateFlow("")
    val activeVotingRoundKey: StateFlow<String> = _activeVotingRoundKey.asStateFlow()

    private val _activeVotingPlayerIdx = MutableStateFlow(0)
    val activeVotingPlayerIdx: StateFlow<Int> = _activeVotingPlayerIdx.asStateFlow()

    private val _keypadVoteValue = MutableStateFlow("0")
    val keypadVoteValue: StateFlow<String> = _keypadVoteValue.asStateFlow()

    private val _drawnLastMoveCard = MutableStateFlow<LastMoveCard?>(null)
    val drawnLastMoveCard: StateFlow<LastMoveCard?> = _drawnLastMoveCard.asStateFlow()

    private val _pulledCardsCount = MutableStateFlow(0)
    val pulledCardsCount: StateFlow<Int> = _pulledCardsCount.asStateFlow()

    private val drawnCardIdsInCycle = mutableSetOf<String>()

    // --- TIMERS NATIVE COROUTINES SYSTEM ---
    data class TimerState(
        val valSeconds: Int,
        val origSeconds: Int,
        val isPlaying: Boolean
    )

    private val _timer1 = MutableStateFlow(TimerState(30, 30, false))
    val timer1 = _timer1.asStateFlow()

    private val _timer2 = MutableStateFlow(TimerState(20, 20, false))
    val timer2 = _timer2.asStateFlow()

    private val _timer3 = MutableStateFlow(TimerState(120, 120, false))
    val timer3 = _timer3.asStateFlow()

    private var timerJob1: Job? = null
    private var timerJob2: Job? = null
    private var timerJob3: Job? = null

    // BUGFIX: Removed the gameConfig collector that reset active timers on every config
    // change (e.g. after each night). Timer durations are set only by updateTimerSettings()
    // and preserved between nights; resetGame() is the only explicit reset point.

    // --- Player actions ---
    fun addPlayer(name: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.addPlayer(name)
    }

    fun addPlayerWithRole(name: String, roleId: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.addPlayerWithRole(name, roleId)
    }

    fun addPlayersBulk(count: Int) = viewModelScope.launch(Dispatchers.IO) {
        repository.addPlayersBulk(count)
    }

    fun updatePlayerName(playerId: String, newName: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.updatePlayerName(playerId, newName)
    }

    fun deletePlayer(playerId: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.deletePlayer(playerId)
    }

    fun eliminatePlayer(playerId: String, isVoteElimination: Boolean = false) = viewModelScope.launch(Dispatchers.IO) {
        repository.eliminatePlayer(playerId, isVoteElimination)
        vibrate(60)
    }

    fun restorePlayer(playerId: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.restorePlayer(playerId)
        vibrate(60)
    }

    fun defuseBombByGuardian(guardianId: String, targetId: String) = viewModelScope.launch(Dispatchers.IO) {
        val guardian = players.value.find { it.id == guardianId }
        val target = players.value.find { it.id == targetId }
        val guardianName = guardian?.name ?: "محافظ"
        val targetName = target?.name ?: "هدف"

        // Guardian sacrifices self: eliminated from game as city death
        repository.eliminatePlayer(guardianId)
        val msg = "🛡️ فداکاری محافظ: محافظ ($guardianName) خود را فدای $targetName کرد؛ بمب خنثی شد و محافظ کشته شهر گردید."
        repository.markBombDefusedInHistory(targetId, msg)
        vibrate(60)
    }

    fun defuseBombByWire(targetId: String, wireChosen: String, correctWire: String) = viewModelScope.launch(Dispatchers.IO) {
        val target = players.value.find { it.id == targetId }
        val targetName = target?.name ?: "هدف"
        if (wireChosen == correctWire) {
            val msg = "✂️ خنثی‌سازی بمب: سیم $wireChosen درست بود و بمب روی $targetName با موفقیت خنثی شد."
            repository.markBombDefusedInHistory(targetId, msg)
        } else {
            repository.eliminatePlayer(targetId)
            val msg = "💥 انفجار بمب: سیم $wireChosen نادرست بود، بمب منفجر شد و $targetName کشته شد."
            repository.markBombDefusedInHistory(targetId, msg)
        }
        vibrate(60)
    }

    fun clearAllPlayers() = viewModelScope.launch(Dispatchers.IO) {
        repository.clearAllPlayers()
    }

    fun updatePlayersOrder(reorderedList: List<PlayerEntity>) = viewModelScope.launch(Dispatchers.IO) {
        repository.updatePlayersOrder(reorderedList)
    }

    fun manualAssignRole(playerId: String, roleId: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.manualAssignRole(playerId, roleId)
    }

    // --- Role Configuration ---
    fun changeRoleCount(roleId: String, delta: Int) = viewModelScope.launch(Dispatchers.IO) {
        repository.changeRoleCountSelected(roleId, delta)
    }

    fun createCustomRole(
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
    ) = viewModelScope.launch(Dispatchers.IO) {
        repository.createCustomRole(name, team, desc, phase, action, priority, nightOrder, targets, limit, cooldown, immunity)
    }

    fun updateCustomRole(role: CustomRoleEntity) = viewModelScope.launch(Dispatchers.IO) {
        repository.updateRole(role)
    }

    fun deleteCustomRole(roleId: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.deleteCustomRole(roleId)
    }

    fun resetRolesToDefault(defaults: List<CustomRoleEntity>) = viewModelScope.launch(Dispatchers.IO) {
        repository.resetRolesToDefault(defaults)
    }

    fun applyScenarioPreset(scenarioId: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.applyScenarioPreset(scenarioId)
    }

    // --- Settings & Last Move Cards ---
    fun addCustomLastMoveCard(title: String, text: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.addCustomLastMoveCard(title, text)
    }

    fun deleteCustomLastMoveCard(id: String) = viewModelScope.launch(Dispatchers.IO) {
        repository.deleteCustomLastMoveCard(id)
    }

    fun updateTimerSettings(t1: Int, t2: Int, t3: Int) = viewModelScope.launch(Dispatchers.IO) {
        repository.updateTimerSettings(t1, t2, t3)
        _timer1.update { it.copy(valSeconds = t1, origSeconds = t1) }
        _timer2.update { it.copy(valSeconds = t2, origSeconds = t2) }
        _timer3.update { it.copy(valSeconds = t3, origSeconds = t3) }
    }

    fun updateRuleSettings(bomb: Boolean, chain: Boolean, godfather: Boolean, lmcEnabled: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        repository.updateRuleSettings(bomb, chain, godfather, lmcEnabled)
    }

    fun setWinnerScreenActive(isCancelled: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        repository.setWinnerScreenActive(isCancelled)
    }

    // --- Game flow methods ---
    fun randomDistributeRoles(onDone: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        repository.randomDistributeRoles()
        _revealIdx.value = 0
        _isCardRevealed.value = false
        viewModelScope.launch(Dispatchers.Main) { onDone() }
    }

    fun setCardRevealed(revealed: Boolean) {
        _isCardRevealed.value = revealed
    }

    fun nextRevealPlayer(onStartGame: () -> Unit) {
        val total = players.value.size
        if (_revealIdx.value < total - 1) {
            _revealIdx.value++
            _isCardRevealed.value = false
        } else {
            onStartGame()
        }
    }

    fun previousRevealPlayer() {
        if (_revealIdx.value > 0) {
            _revealIdx.value--
            _isCardRevealed.value = false
        }
    }

    fun startGameMain(onStarted: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val config = gameConfig.value
        // (حذف شد) این خط یک نقش کاملاً خالی با id برابر "" را در جدول نقش‌ها درج می‌کرد.
        repository.insertConfig(config.copy(currentPhase = "day", dayNumber = 1, historyJson = "[]", nightActionsJson = "[]"))
        players.value.forEach { p ->
            repository.insertPlayer(p.copy(alive = true, votesJson = "{}", immunityUsed = false, delayedDeath = 0, receivedRole = null, temporaryRoleModified = false, abilityUsed = false))
        }
        viewModelScope.launch(Dispatchers.Main) { onStarted() }
    }

    fun startVoteRoundInput() {
        val config = gameConfig.value
        val dayKey = "روز ${config.dayNumber}"
        var maxRound = 0
        players.value.forEach { p ->
            p.getVotesMap().keys.filter { it.startsWith(dayKey + "_") }.forEach { k ->
                val n = k.split("_").getOrNull(1)?.toIntOrNull() ?: 0
                if (n > maxRound) maxRound = n
            }
        }
        _activeVotingRoundKey.value = dayKey + "_" + (maxRound + 1)
        _activeVotingPlayerIdx.value = 0
        _keypadVoteValue.value = "0"
    }

    fun isVotingRoundEmpty(): Boolean {
        return players.value.filter { it.alive }.all { p ->
            p.getVotesMap()[_activeVotingRoundKey.value] == null
        }
    }

    fun editVotesKeypadNumber(n: Int) {
        vibrate(10)
        val cur = _keypadVoteValue.value
        if (cur == "0") {
            _keypadVoteValue.value = n.toString()
        } else {
            _keypadVoteValue.value = if ((cur + n).length < 4) cur + n else "999"
        }
    }

    fun clearVotesKeypad() {
        _keypadVoteValue.value = "0"
    }

    fun deleteVotesKeypadDigit() {
        val cur = _keypadVoteValue.value
        _keypadVoteValue.value = if (cur.length > 1) cur.dropLast(1) else "0"
    }

    fun submitVotesKeypadNext(onComplete: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val alive = players.value.filter { it.alive }
        val p = alive.getOrNull(_activeVotingPlayerIdx.value)
        if (p != null) {
            val vote = _keypadVoteValue.value.toIntOrNull() ?: 0
            repository.submitVote(p.id, _activeVotingRoundKey.value, vote)
            vibrate(30)
            if (_activeVotingPlayerIdx.value < alive.size - 1) {
                _activeVotingPlayerIdx.value++
                val nextP = alive.getOrNull(_activeVotingPlayerIdx.value)
                val existingVote = nextP?.getVotesMap()?.get(_activeVotingRoundKey.value)
                _keypadVoteValue.value = existingVote?.toString() ?: "0"
            } else {
                viewModelScope.launch(Dispatchers.Main) { onComplete() }
            }
        }
    }

    fun votesKeypadPrevious() {
        if (_activeVotingPlayerIdx.value > 0) {
            vibrate(20)
            _activeVotingPlayerIdx.value--
            val alive = players.value.filter { it.alive }
            val p = alive.getOrNull(_activeVotingPlayerIdx.value)
            val existingVote = p?.getVotesMap()?.get(_activeVotingRoundKey.value)
            _keypadVoteValue.value = existingVote?.toString() ?: "0"
        }
    }

    // --- Last Move Cards pulling ---
    fun drawLastMoveCard() {
        val all = G_allLastMoveCards()
        if (all.isEmpty()) return
        val available = all.filter { it.id !in drawnCardIdsInCycle }
        val pool = if (available.isEmpty()) {
            drawnCardIdsInCycle.clear()
            all
        } else {
            available
        }
        val rand = pool.random()
        drawnCardIdsInCycle.add(rand.id)
        _drawnLastMoveCard.value = rand
        _pulledCardsCount.value++
    }

    fun dismissDrawnLastMoveCard() {
        _drawnLastMoveCard.value = null
    }

    fun resetDrawnCardsCounter() {
        _pulledCardsCount.value = 0
        _drawnLastMoveCard.value = null
        drawnCardIdsInCycle.clear()
    }

    private fun G_allLastMoveCards(): List<LastMoveCard> {
        val defaultList = listOf(
            LastMoveCard("l1", "تابلو", "یک نفر را انتخاب کن. آن شخص باید نقشش را بلند اعلام کند.", false),
            LastMoveCard("l2", "سرشماری", "گرداننده تعداد نفرات مافیا، شهروندان و مستقل‌های درون بازی را اعلام می‌کند.", false),
            LastMoveCard("l3", "افشای هویت", "نقش خود را بلند اعلام کن.", false),
            LastMoveCard("l4", "بودن یا نبودن", "یک شخصیت را به دلخواه نام ببر. اگر در بازی باشد گرداننده جواب مثبت می‌دهد.", false),
            LastMoveCard("l5", "حدس آخر", "یک نفر را انتخاب کن و بلند نقشش را حدس بزن. اگر درست باشد به بازی باز می‌گردی.", false),
            LastMoveCard("l6", "فیس آف", "نقشت را به یکی از بازیکنان درون بازی بده و از این به بعد این بازیکن با نقش تو بازی میکنه", false)
        )
        return defaultList + gameConfig.value.getCustomLastMoveCards()
    }

    fun executeFaceOff(targetPlayerId: String, selectedRoleId: String, onComplete: (String, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val success = repository.executeFaceOff(targetPlayerId, selectedRoleId)
        val targetPlayer = players.value.find { it.id == targetPlayerId }
        val role = roles.value.find { it.id == selectedRoleId }
        vibrate(40)
        viewModelScope.launch(Dispatchers.Main) {
            if (success) {
                onComplete(targetPlayer?.name ?: "بازیکن", role?.name ?: "نقش")
            }
        }
    }

    // --- NIGHT TRANSITION & QUEUE HANDLING ---
    private val _inMemoryNightActions = MutableStateFlow<List<NightActionLog>>(emptyList())

    fun startNightPhase(onProgress: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        repository.startNight()
        _inMemoryNightActions.value = emptyList()
        _nightQueueIdx.value = 0
        _selectedNightTargetId.value = null
        viewModelScope.launch(Dispatchers.Main) { onProgress() }
    }

    fun selectNightTarget(targetId: String?) {
        val currentQueue = buildNightQueue()
        val q = currentQueue.getOrNull(_nightQueueIdx.value)
        if (q != null && !q.isInherited) {
            val p = players.value.find { it.id == q.playerId }
            val limitRoleId = if (q.isReceivedAction) (q.receivedRoleId ?: q.roleId) else q.roleId
            val r = roles.value.find { it.id == limitRoleId }
            if (p != null && r != null && r.limit != "unlimited") {
                val limit = when (r.limit) {
                    "once_per_game" -> 1
                    "twice_per_game" -> 2
                    else -> 3
                }
                var spent = 0
                gameConfig.value?.getHistory()?.forEach { record ->
                    val executedInThisNight = record.actions.any { act ->
                        act.playerId == p.id &&
                        act.roleId == q.roleId &&
                        act.isReceivedAction == (q.isReceivedAction ?: false) &&
                        act.isInherited == q.isInherited &&
                        act.targetId != "skip"
                    }
                    if (executedInThisNight) {
                        spent++
                    }
                }
                val remaining = maxOf(0, limit - spent)
                if (remaining == 0 && targetId != "skip" && targetId != null) {
                    // Block selecting active targets when out of capability limit
                    return
                }
            }
        }

        // An inherited shot is always a plain Kill shot, no matter which role
        // received it (kingKiller, hallaj, ...). Never use the receiver's action
        // definition for target selection in that case.
        val activeRoleId = if (q != null && q.isInherited) "godfather"
                           else if (q != null && q.isReceivedAction) q.receivedRoleId
                           else q?.roleId
        
        // Investigator, Ocean, Nostradamus cannot select themselves
        if ((activeRoleId in listOf("investigator", "ocean", "nostradamus")) && targetId != null && targetId != "skip" && targetId == q?.playerId) {
            return
        }

        val isDoubleShotActiveForShooter = if (q != null && activeRoleId == "godfather" && !q.isInherited) {
            val config = gameConfig.value ?: GameConfigEntity()
            val hist = config.getHistory()
            val pts = players.value
            wasMistressKilledPreviousNightOrDay(pts, hist, config.dayNumber)
        } else false

        val isMultiSelect = activeRoleId in listOf("hallaj", "investigator", "nostradamus") || isDoubleShotActiveForShooter

        if (q != null && isMultiSelect) {
            if (targetId == "skip") {
                _selectedNightTargetId.value = "skip"
            } else if (targetId == null) {
                _selectedNightTargetId.value = null
            } else {
                val currentSecStr = _selectedNightTargetId.value ?: ""
                val currentSecs = if (currentSecStr == "skip" || currentSecStr.isEmpty()) emptyList() else currentSecStr.split(",")
                val isSelected = currentSecs.contains(targetId)
                val maxAllowed = when {
                    activeRoleId == "nostradamus" -> 3
                    isDoubleShotActiveForShooter || activeRoleId == "investigator" -> 2
                    else -> 999
                }

                val newSecs = if (isSelected) {
                    currentSecs - targetId
                } else if (currentSecs.size < maxAllowed) {
                    currentSecs + targetId
                } else {
                    currentSecs
                }
                if (newSecs.isEmpty()) {
                    _selectedNightTargetId.value = null
                } else {
                    _selectedNightTargetId.value = newSecs.joinToString(",")
                }
            }
        } else {
            _selectedNightTargetId.value = targetId
        }
    }

    fun submitNightActionStep(onComplete: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val queue = buildNightQueue()
        val q = queue.getOrNull(_nightQueueIdx.value)
        val target = _selectedNightTargetId.value

        if (q != null) {
            val actorPlayer = players.value.find { it.id == q.playerId }
            val config = gameConfig.value ?: GameConfigEntity()
            val currentNightActions = if (_inMemoryNightActions.value.isNotEmpty()) _inMemoryNightActions.value else config.getNightActions()
            val isPlayerLocked = currentNightActions.any { act ->
                act.targetId == q.playerId && act.targetId != "skip" && (
                    act.roleId in listOf("illusionist", "matador", "wizard") ||
                    act.action.lowercase() in listOf("disablecitizenability", "blockability", "block", "disableability", "disable")
                )
            }

            if (actorPlayer != null && !actorPlayer.alive) {
                // If the player is eliminated, submit a skip action
                val actionLog = NightActionLog(
                    roleId = q.roleId,
                    playerId = q.playerId,
                    targetId = "skip",
                    action = "skip",
                    isReceivedAction = q.isReceivedAction ?: false,
                    receivedRoleId = q.receivedRoleId,
                    isInherited = q.isInherited
                )
                _inMemoryNightActions.value = _inMemoryNightActions.value.filterNot {
                    it.playerId == actionLog.playerId &&
                    it.roleId == actionLog.roleId &&
                    it.isReceivedAction == actionLog.isReceivedAction &&
                    it.receivedRoleId == actionLog.receivedRoleId &&
                    it.isInherited == actionLog.isInherited
                } + actionLog
                repository.submitNightAction(actionLog)
            } else if (isPlayerLocked) {
                // If the player's ability was blocked/locked by Matador, Illusionist, or Wizard
                val actionLog = NightActionLog(
                    roleId = q.roleId,
                    playerId = q.playerId,
                    targetId = "skip",
                    action = "Blocked",
                    isReceivedAction = q.isReceivedAction ?: false,
                    receivedRoleId = q.receivedRoleId,
                    isInherited = q.isInherited
                )
                _inMemoryNightActions.value = _inMemoryNightActions.value.filterNot {
                    it.playerId == actionLog.playerId &&
                    it.roleId == actionLog.roleId &&
                    it.isReceivedAction == actionLog.isReceivedAction &&
                    it.receivedRoleId == actionLog.receivedRoleId &&
                    it.isInherited == actionLog.isInherited
                } + actionLog
                repository.submitNightAction(actionLog)
                vibrate(40)
            } else if (target != null) {
                val r = roles.value.find { it.id == q.roleId }
                var action = if (q.isInherited) "Kill" else (q.isReceivedAction?.let { q.receivedRoleId?.let { id -> roles.value.find { it.id == id }?.action } } ?: r?.action ?: "Kill")
                // Inherited shot stays a plain Kill for all receiver roles.
                val activeRoleId = if (q.isInherited) "godfather"
                                   else if (q.isReceivedAction) q.receivedRoleId
                                   else q.roleId
                if (activeRoleId == "hashash") {
                    action = _hashashActionMode.value
                }
                if (activeRoleId == "gunslinger") {
                    action = _gunslingerBulletType.value
                }
                if ((activeRoleId == "godfather" || q.isInherited) && _sixthSenseActive.value && !players.value.any { it.roleId == "nato" }) {
                    action = "SixthSenseKill"
                }
                if (activeRoleId in listOf("nato", "king_killer") && target != "skip") {
                    val guessed = _natoGuessedRoleId.value ?: ""
                    action = "GuessRoleKill:$guessed"
                }
                if (activeRoleId == "nostradamus") {
                    action = "PredictSide:" + _nostradamusChosenSide.value
                }
                if (activeRoleId == "bomber" && target != "skip") {
                    action = "PlantBomb:" + _bomberSelectedWire.value
                }
                val actionLog = NightActionLog(
                    roleId = q.roleId,
                    playerId = q.playerId,
                    targetId = target,
                    action = action,
                    isReceivedAction = q.isReceivedAction ?: false,
                    receivedRoleId = q.receivedRoleId,
                    isInherited = q.isInherited
                )
                _inMemoryNightActions.value = _inMemoryNightActions.value.filterNot {
                    it.playerId == actionLog.playerId &&
                    it.roleId == actionLog.roleId &&
                    it.isReceivedAction == actionLog.isReceivedAction &&
                    it.receivedRoleId == actionLog.receivedRoleId &&
                    it.isInherited == actionLog.isInherited
                } + actionLog
                repository.submitNightAction(actionLog)

                vibrate(40)
            }
        }

        _sixthSenseActive.value = false
        _natoGuessedRoleId.value = null

        val updatedQueue = buildNightQueue()
        val nextItem = queue.drop(_nightQueueIdx.value + 1).firstOrNull { old -> updatedQueue.contains(old) }
        when {
            nextItem != null -> {
                _nightQueueIdx.value = updatedQueue.indexOf(nextItem)
                _selectedNightTargetId.value = null
                _natoGuessedRoleId.value = null
            }
            _nightQueueIdx.value < updatedQueue.size - 1 -> {
                _nightQueueIdx.value++
                _selectedNightTargetId.value = null
                _natoGuessedRoleId.value = null
            }
            else -> {
                // Process night final resolution in repository!
                repository.processNightEnd()
                viewModelScope.launch(Dispatchers.Main) { onComplete() }
            }
        }
    }

    fun previousNightStep() {
        if (_nightQueueIdx.value > 0) {
            _nightQueueIdx.value--
            _selectedNightTargetId.value = null
            _natoGuessedRoleId.value = null

            val queue = buildNightQueue()
            val q = queue.getOrNull(_nightQueueIdx.value)
            if (q != null) {
                _inMemoryNightActions.value = _inMemoryNightActions.value.filterNot {
                    it.playerId == q.playerId &&
                    it.roleId == q.roleId &&
                    it.isReceivedAction == (q.isReceivedAction ?: false) &&
                    it.receivedRoleId == q.receivedRoleId &&
                    it.isInherited == q.isInherited
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repository.removeNightActionForPlayerRole(
                        playerId = q.playerId,
                        roleId = q.roleId,
                        isReceivedAction = q.isReceivedAction ?: false,
                        receivedRoleId = q.receivedRoleId,
                        isInherited = q.isInherited
                    )
                }
            }
        }
    }

    // Helper data structure representing an item in night queue
    data class NightQueueItem(
        val playerId: String,
        val roleId: String,
        val isInherited: Boolean = false,
        val isReceivedAction: Boolean = false,
        val receivedRoleId: String? = null
    )

    fun buildNightQueue(): List<NightQueueItem> {
        val activePlayers = players.value.filter { it.roleId != null }
        val activeRoles = roles.value
        val config = gameConfig.value
        val SKIP_ACTIONS = listOf("None", "TakePlayerWithMe", "CancelVoting", "DoubleMafiaShotOnDeath", "ImmuneOneAttack", "OnAttackRevealAndTakeOne")
        
        // Special rule for Nostradamus: Night 1 is an intro night where only Nostradamus wakes up (unless Jack Sparrow is in play, then Jack wakes up too)
        val hasNostradamus = activePlayers.any { it.roleId == "nostradamus" && it.alive }
        val isNightOne = config.dayNumber == 1
        if (isNightOne && hasNostradamus) {
            val introQueue = mutableListOf<NightQueueItem>()
            val nostradamusPlayer = activePlayers.find { it.roleId == "nostradamus" && it.alive }
            if (nostradamusPlayer != null) {
                introQueue.add(NightQueueItem(playerId = nostradamusPlayer.id, roleId = "nostradamus"))
            }
            val jackPlayer = activePlayers.find { it.roleId == "jack_sparrow" && it.alive }
            if (jackPlayer != null) {
                introQueue.add(NightQueueItem(playerId = jackPlayer.id, roleId = "jack_sparrow"))
            }
            val sherlockPlayer = activePlayers.find { it.roleId == "sherlock_holmes" && it.alive }
            if (sherlockPlayer != null && !sherlockPlayer.abilityUsed) {
                introQueue.add(NightQueueItem(playerId = sherlockPlayer.id, roleId = "sherlock_holmes"))
            }
            return introQueue
        }

        val list = activePlayers.mapNotNull { p ->
            val r = activeRoles.find { it.id == p.roleId } ?: return@mapNotNull null
            if (!p.alive) return@mapNotNull null
            if (r.id == "nostradamus") return@mapNotNull null // Nostradamus only acts on night 1
            if (r.id == "guardian") return@mapNotNull null // Guardian does NOT wake up at night
            if (r.action in SKIP_ACTIONS) return@mapNotNull null
            if (r.phase in listOf("passive", "day") && r.id != "bomber") return@mapNotNull null
            if (r.targets == 0 && r.action != "RevealDeadTeams" && r.action != "ObserveDeaths") return@mapNotNull null
            
            if (r.id == "bomber") {
                val config = gameConfig.value ?: GameConfigEntity()
                val hasUsedBomb = p.abilityUsed || config.getHistory().any { record ->
                    record.actions.any { act -> act.playerId == p.id && (act.roleId == "bomber" || act.action in listOf("PlantBomb", "BombPlant")) && act.targetId != "skip" }
                }
                if (hasUsedBomb) {
                    return@mapNotNull null
                }
            }

            if (r.id == "constantine") {
                val config = gameConfig.value ?: GameConfigEntity()
                val deadPlayersExist = players.value.any { !it.alive }
                if (!deadPlayersExist) {
                    return@mapNotNull null
                }
                val hasUsedConstantine = p.abilityUsed || config.getHistory().any { record ->
                    record.actions.any { act -> act.playerId == p.id && (act.roleId == "constantine" || act.action in listOf("Revive", "ConstantineRevive")) && act.targetId != "skip" }
                }
                if (hasUsedConstantine) {
                    return@mapNotNull null
                }
            }

            if (r.id == "gunslinger") {
                val config = gameConfig.value ?: GameConfigEntity()
                var bulletsSpent = 0
                config.getHistory().forEach { record ->
                    val hasBulAct = record.actions.any { act -> act.playerId == p.id && act.roleId == "gunslinger" && !act.isInherited && act.targetId != "skip" }
                    if (hasBulAct) {
                        bulletsSpent++
                    }
                }
                val isFinished = p.abilityUsed
                if (bulletsSpent >= 3 || isFinished) {
                    return@mapNotNull null
                }
            }

            if (r.id == "saul_goodman") {
                val config = gameConfig.value ?: GameConfigEntity()
                val hasUsedSaul = p.abilityUsed || config.getHistory().any { record ->
                    record.actions.any { act -> act.playerId == p.id && act.roleId == "saul_goodman" && act.targetId != "skip" }
                }
                if (hasUsedSaul) {
                    return@mapNotNull null
                }
            }

            if (r.id == "ocean") {
                val config = gameConfig.value ?: GameConfigEntity()
                var uses = 0
                config.getHistory().forEach { record ->
                    val hasUsed = record.actions.any { act ->
                        act.playerId == p.id && (act.roleId == "ocean" || act.action in listOf("OceanQuery", "OceanInterrogate", "Interrogate", "WakeAndMeet")) && act.targetId != "skip"
                    }
                    if (hasUsed) uses++
                }
                if (uses >= 2 || p.abilityUsed) {
                    return@mapNotNull null
                }
            }

            if (r.id == "investigator") {
                val config = gameConfig.value ?: GameConfigEntity()
                val hasUsedInvestigator = p.abilityUsed || config.getHistory().any { record ->
                    record.actions.any { act -> act.playerId == p.id && (act.roleId == "investigator" || act.action in listOf("Interrogate", "InvestigatorInterrogate")) && act.targetId != "skip" }
                }
                if (hasUsedInvestigator) {
                    return@mapNotNull null
                }
            }

            if (r.id in listOf("nato", "king_killer")) {
                val config = gameConfig.value ?: GameConfigEntity()
                var uses = 0
                config.getHistory().forEach { record ->
                    val hasUsed = record.actions.any { act ->
                        act.playerId == p.id && (act.roleId in listOf("nato", "king_killer") || act.action.startsWith("GuessRoleKill") || act.action.startsWith("NatoGuess")) && !act.isInherited && act.targetId != "skip"
                    }
                    if (hasUsed) uses++
                }
                val maxLimit = when (r.limit) {
                    "once_per_game" -> 1
                    "twice_per_game" -> 2
                    "three_times_per_game" -> 3
                    else -> 2
                }
                if (uses >= maxLimit || p.abilityUsed) {
                    return@mapNotNull null
                }
            }

            if (r.id == "sherlock_holmes") {
                val config = gameConfig.value ?: GameConfigEntity()
                val hasUsedSherlock = p.abilityUsed || config.getHistory().any { record ->
                    record.actions.any { act -> act.playerId == p.id && (act.roleId == "sherlock_holmes" || act.action in listOf("SherlockTakeRole", "SherlockSteal", "TakeRole")) && act.targetId != "skip" }
                }
                if (hasUsedSherlock) {
                    return@mapNotNull null
                }
            }

            NightQueueItem(playerId = p.id, roleId = p.roleId!!)
        }.toMutableList()

        // Sort properly: Mafia team first (Godfather first, Bomber last in mafia), then Citizens (Researcher first among citizens), then Independents
        list.sortWith { a, b ->
            val ra = activeRoles.find { it.id == a.roleId }
            val rb = activeRoles.find { it.id == b.roleId }

            // 1. Team order (mafia first, then citizen, then independent)
            val teamOrder = mapOf("mafia" to 0, "citizen" to 1, "independent" to 2)
            val ta = teamOrder[ra?.team ?: "citizen"] ?: 1
            val tb = teamOrder[rb?.team ?: "citizen"] ?: 1
            if (ta != tb) return@sortWith ta.compareTo(tb)

            // 2. Within mafia team: Godfather/Al Capone first, Bomber strictly last in mafia
            if (ra?.team == "mafia" && rb?.team == "mafia") {
                val isGfA = ra.id in listOf("godfather", "al_capone")
                val isGfB = rb.id in listOf("godfather", "al_capone")
                if (isGfA && !isGfB) return@sortWith -1
                if (!isGfA && isGfB) return@sortWith 1

                val isBomberA = ra.id == "bomber"
                val isBomberB = rb.id == "bomber"
                if (isBomberA && !isBomberB) return@sortWith 1
                if (!isBomberA && isBomberB) return@sortWith -1
            }

            // 3. Within citizen team: Researcher acts first among citizens
            if (ra?.team == "citizen" && rb?.team == "citizen") {
                val isResA = ra.id == "researcher"
                val isResB = rb.id == "researcher"
                if (isResA && !isResB) return@sortWith -1
                if (!isResA && isResB) return@sortWith 1
            }

            // 4. Night Order
            val oa = ra?.nightOrder ?: 999
            val ob = rb?.nightOrder ?: 999
            if (oa != ob) return@sortWith oa.compareTo(ob)

            (ra?.priority ?: 5).compareTo(rb?.priority ?: 5)
        }

        // Apply inherited mafia shot logic
        val mafiaLeaderAlive = activePlayers.any { p ->
            val r = activeRoles.find { it.id == p.roleId }
            (r?.id == "godfather" || r?.id == "al_capone") && p.alive
        }
        if (!mafiaLeaderAlive) {
            val mafiaSuccessionHierarchy = listOf(
                "nato", "king_killer", "matador", "saul_goodman",
                "surgeon", "mistress", "illusionist", "night_sleep",
                "bomb_maker", "bomber", "psychologist", "shayyad",
                "simple_mafia"
            )
            val aliveMafiaPlayers = activePlayers.filter { p ->
                val r = activeRoles.find { it.id == p.roleId }
                r?.team == "mafia" && r.id != "godfather" && r.id != "al_capone" && p.alive
            }.sortedWith { p1, p2 ->
                val r1 = activeRoles.find { it.id == p1.roleId }
                val r2 = activeRoles.find { it.id == p2.roleId }
                val idx1 = mafiaSuccessionHierarchy.indexOf(r1?.id).let { if (it == -1) 999 else it }
                val idx2 = mafiaSuccessionHierarchy.indexOf(r2?.id).let { if (it == -1) 999 else it }
                if (idx1 != idx2) idx1.compareTo(idx2) else (r1?.nightOrder ?: 999).compareTo(r2?.nightOrder ?: 999)
            }
            val aliveMafiaPlayer = aliveMafiaPlayers.firstOrNull()
            if (aliveMafiaPlayer != null) {
                val firstMafiaIdx = list.indexOfFirst { item ->
                    val r = activeRoles.find { it.id == item.roleId }
                    r?.team == "mafia"
                }
                val insertIdx = if (firstMafiaIdx != -1) firstMafiaIdx else 0
                list.add(insertIdx, NightQueueItem(playerId = aliveMafiaPlayer.id, roleId = aliveMafiaPlayer.roleId!!, isInherited = true))
            }
        }

        // Apply copied/stolen roles queues dynamically
        val finalQueue = mutableListOf<NightQueueItem>()
        val currentActions = if (_inMemoryNightActions.value.isNotEmpty()) _inMemoryNightActions.value else (gameConfig.value?.getNightActions() ?: emptyList())
        
        list.forEach { item ->
            finalQueue.add(item)
            
            if ((item.roleId == "saba" || item.roleId == "fortune_teller") && !item.isReceivedAction && !item.isInherited) {
                val actionLog = currentActions.find { it.playerId == item.playerId && it.roleId == item.roleId && !it.isReceivedAction && !it.isInherited && (it.action == "StealRole" || it.action == "CopyRole") }
                if (actionLog != null && actionLog.targetId != "skip") {
                    val targetPlayer = players.value.find { it.id == actionLog.targetId }
                    val targetRoleId = targetPlayer?.roleId
                    if (targetRoleId != null) {
                        val tr = activeRoles.find { it.id == targetRoleId }
                        if (tr != null && tr.action !in listOf("None") && tr.phase !in listOf("passive", "day") && (tr.targets > 0 || tr.id == "grave_digger")) {
                            finalQueue.add(
                                NightQueueItem(
                                    playerId = item.playerId,
                                    roleId = item.roleId,
                                    isInherited = false,
                                    isReceivedAction = true,
                                    receivedRoleId = targetRoleId
                                )
                            )
                        }
                    }
                }
            }
        }
        return finalQueue
    }

    fun nextDayPhase(onStarted: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val config = gameConfig.value
        repository.insertConfig(config.copy(currentPhase = "day"))
        viewModelScope.launch(Dispatchers.Main) { onStarted() }
    }

    fun resetGame() = viewModelScope.launch(Dispatchers.IO) {
        timerJob1?.cancel()
        timerJob2?.cancel()
        timerJob3?.cancel()

        val cfgBeforeReset = gameConfig.value
        repository.resetGame()

        _revealIdx.value = 0
        _isCardRevealed.value = false
        _nightQueueIdx.value = 0
        _selectedNightTargetId.value = null
        _activeVotingRoundKey.value = ""
        _activeVotingPlayerIdx.value = 0
        _keypadVoteValue.value = "0"
        _drawnLastMoveCard.value = null
        _pulledCardsCount.value = 0

        val t1 = cfgBeforeReset.turnTimerDuration
        val t2 = cfgBeforeReset.challengeTimerDuration
        val t3 = cfgBeforeReset.customTimerDuration
        _timer1.value = TimerState(t1, t1, false)
        _timer2.value = TimerState(t2, t2, false)
        _timer3.value = TimerState(t3, t3, false)
    }

    // --- TIMERS INTERACTION ENGINE ---
    fun toggleTimer(n: Int) {
        when (n) {
            1 -> {
                if (_timer1.value.isPlaying) {
                    timerJob1?.cancel()
                    _timer1.update { it.copy(isPlaying = false) }
                } else {
                    _timer1.update { it.copy(isPlaying = true) }
                    timerJob1 = viewModelScope.launch {
                        while (_timer1.value.valSeconds > 0) {
                            delay(1000)
                            _timer1.update { it.copy(valSeconds = it.valSeconds - 1) }
                            onTimerTick(1, _timer1.value.valSeconds)
                        }
                        onTimerFinished(1)
                    }
                }
            }
            2 -> {
                if (_timer2.value.isPlaying) {
                    timerJob2?.cancel()
                    _timer2.update { it.copy(isPlaying = false) }
                } else {
                    _timer2.update { it.copy(isPlaying = true) }
                    timerJob2 = viewModelScope.launch {
                        while (_timer2.value.valSeconds > 0) {
                            delay(1000)
                            _timer2.update { it.copy(valSeconds = it.valSeconds - 1) }
                            onTimerTick(2, _timer2.value.valSeconds)
                        }
                        onTimerFinished(2)
                    }
                }
            }
            3 -> {
                if (_timer3.value.isPlaying) {
                    timerJob3?.cancel()
                    _timer3.update { it.copy(isPlaying = false) }
                } else {
                    _timer3.update { it.copy(isPlaying = true) }
                    timerJob3 = viewModelScope.launch {
                        while (_timer3.value.valSeconds > 0) {
                            delay(1000)
                            _timer3.update { it.copy(valSeconds = it.valSeconds - 1) }
                            onTimerTick(3, _timer3.value.valSeconds)
                        }
                        onTimerFinished(3)
                    }
                }
            }
        }
    }

    fun resetTimer(n: Int) {
        when (n) {
            1 -> {
                timerJob1?.cancel()
                _timer1.update { it.copy(valSeconds = it.origSeconds, isPlaying = false) }
            }
            2 -> {
                timerJob2?.cancel()
                _timer2.update { it.copy(valSeconds = it.origSeconds, isPlaying = false) }
            }
            3 -> {
                timerJob3?.cancel()
                _timer3.update { it.copy(valSeconds = it.origSeconds, isPlaying = false) }
            }
        }
        vibrate(20)
    }

    fun adjustTimerValDirect(n: Int, delta: Int) {
        when (n) {
            1 -> _timer1.update {
                val newV = maxOf(5, minOf(600, it.valSeconds + delta))
                it.copy(valSeconds = newV, origSeconds = newV)
            }
            2 -> _timer2.update {
                val newV = maxOf(5, minOf(600, it.valSeconds + delta))
                it.copy(valSeconds = newV, origSeconds = newV)
            }
            3 -> _timer3.update {
                val newV = maxOf(5, minOf(600, it.valSeconds + delta))
                it.copy(valSeconds = newV, origSeconds = newV)
            }
        }
    }

    private fun onTimerTick(n: Int, secLeft: Int) {
        if (secLeft in 1..3) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
        }
    }

    private fun onTimerFinished(n: Int) {
        resetTimer(n)
        val customUri = _customSoundUri.value
        if (customUri != null) {
            playCustomSound(getApplication(), customUri)
        } else {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_HIGH_L, 500)
        }
        vibrateLongPattern()
    }

    // --- HAPTICS VIBRATIONS ---
    fun vibrate(durationMs: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun vibrateLongPattern() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 150, 100, 150, 100, 300), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 150, 100, 150, 100, 300), -1)
            }
        } catch (e: Exception) {
            // ignore
        }
    }
}

fun wasMistressKilledPreviousNightOrDay(players: List<PlayerEntity>, history: List<NightReportRecord>, currentNightNumber: Int): Boolean {
    val mistress = players.find { it.roleId == "mistress" } ?: return false
    if (mistress.alive) return false

    // 1. Did she die in the night X-1?
    val lastNightRecord = history.find { it.night == currentNightNumber - 1 }
    val diedPreviousNight = lastNightRecord?.report?.killed?.contains(mistress.id) == true

    // 2. Did she die during the previous day?
    // If she is dead entering night X, but she didn't die in any night, she died in Day X-1.
    val diedInSomeNight = history.any { it.report.killed.contains(mistress.id) }
    val diedPreviousDay = !diedInSomeNight

    return diedPreviousNight || diedPreviousDay
}
