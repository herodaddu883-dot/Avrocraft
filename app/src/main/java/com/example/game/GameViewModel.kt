package com.example.game

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class GameUiState(
    val gameState: GameState = GameState.MENU,
    val gameMode: GameMode = GameMode.PLAYER_VS_CPU,
    val selectedP1: CharacterType = CharacterType.EREN,
    val selectedP2: CharacterType = CharacterType.GOKU,
    val player1: Fighter? = null,
    val player2: Fighter? = null,
    val particles: List<Particle> = emptyList(),
    val damagePopups: List<DamagePopup> = emptyList(),
    val matchTime: Int = 99,
    val winner: Int = 0, // 1 for P1, 2 for P2, 3 for Draw
    val isPaused: Boolean = false,
    val screenShakeIntensity: Float = 0f,
    val aiDifficulty: String = "Medium", // Easy, Medium, Hard
    val isMuted: Boolean = false
)

class GameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null
    
    // Physical Arena Coordinates
    val arenaWidth = 1000f
    val arenaHeight = 500f
    val groundY = 410f // Baseline of ground
    val gravity = 0.8f

    // Input States (keys held down)
    private val activeInputsP1 = mutableMapOf<String, Boolean>()
    private val activeInputsP2 = mutableMapOf<String, Boolean>()

    init {
        // Load settings / initialize
        SoundSynth.setMute(false)
    }

    fun selectGameState(state: GameState) {
        _uiState.update { it.copy(gameState = state) }
        SoundSynth.playSelect()
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        SoundSynth.setMute(nextMuted)
        SoundSynth.playSelect()
    }

    fun setAiDifficulty(diff: String) {
        _uiState.update { it.copy(aiDifficulty = diff) }
        SoundSynth.playSelect()
    }

    fun selectP1(charType: CharacterType) {
        _uiState.update { it.copy(selectedP1 = charType) }
        SoundSynth.playSelect()
    }

    fun selectP2(charType: CharacterType) {
        _uiState.update { it.copy(selectedP2 = charType) }
        SoundSynth.playSelect()
    }

    fun selectGameMode(mode: GameMode) {
        _uiState.update { it.copy(gameMode = mode) }
        SoundSynth.playSelect()
    }

    fun startBattle() {
        stopGameLoop()
        
        val p1Type = _uiState.value.selectedP1
        var p2Type = _uiState.value.selectedP2
        
        // In Practice mode, make P2 distinct or as chosen
        val p1 = Fighter(
            isPlayer1 = true,
            type = p1Type,
            x = 250f,
            y = groundY,
            direction = 1
        )
        val p2 = Fighter(
            isPlayer1 = false,
            type = p2Type,
            x = 750f,
            y = groundY,
            direction = -1
        )

        _uiState.update {
            it.copy(
                gameState = GameState.BATTLE,
                player1 = p1,
                player2 = p2,
                particles = emptyList(),
                damagePopups = emptyList(),
                matchTime = 99,
                winner = 0,
                isPaused = false,
                screenShakeIntensity = 0f
            )
        }

        activeInputsP1.clear()
        activeInputsP2.clear()
        startGameLoop()
    }

    fun togglePause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
        SoundSynth.playSelect()
    }

    fun setInputP1(key: String, isDown: Boolean) {
        activeInputsP1[key] = isDown
    }

    fun setInputP2(key: String, isDown: Boolean) {
        activeInputsP2[key] = isDown
    }

    private fun startGameLoop() {
        gameLoopJob = viewModelScope.launch {
            var frameCounter = 0
            while (true) {
                if (!_uiState.value.isPaused && _uiState.value.winner == 0) {
                    updatePhysics()
                    updateAI()
                    updateCollisions()
                    updateParticles()
                    updateDamagePopups()
                    
                    frameCounter++
                    if (frameCounter >= 60) {
                        frameCounter = 0
                        if (_uiState.value.gameMode != GameMode.PRACTICE) {
                            _uiState.update {
                                val nextTime = it.matchTime - 1
                                if (nextTime <= 0) {
                                    // Time out, determine winner
                                    val winnerCode = determineWinnerByHp(it.player1, it.player2)
                                    if (winnerCode == 1) SoundSynth.playWin() else SoundSynth.playExplosion()
                                    it.copy(matchTime = 0, winner = winnerCode)
                                } else {
                                    it.copy(matchTime = nextTime)
                                }
                            }
                        }
                    }
                }
                delay(16L) // ~60 FPS
            }
        }
    }

    private fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    override fun onCleared() {
        stopGameLoop()
        super.onCleared()
    }

    private fun determineWinnerByHp(p1: Fighter?, p2: Fighter?): Int {
        if (p1 == null || p2 == null) return 0
        return when {
            p1.hp > p2.hp -> 1
            p2.hp > p1.hp -> 2
            else -> 3 // Draw
        }
    }

    // --- GAME ENGINE UPDATE FUNCTIONS ---

    private fun updatePhysics() {
        _uiState.update { state ->
            val p1 = state.player1 ?: return@update state
            val p2 = state.player2 ?: return@update state

            // Decay screen shake
            val nextShake = if (state.screenShakeIntensity > 0.5f) state.screenShakeIntensity * 0.9f else 0f

            // Update P1
            processFighterPhysics(p1, activeInputsP1)
            // Update P2 (If Local 2-Player, use inputs, otherwise CPU/AI handles it)
            if (state.gameMode == GameMode.LOCAL_2P) {
                processFighterPhysics(p2, activeInputsP2)
            } else {
                processFighterPhysics(p2, emptyMap()) // Physics only, inputs processed in AI
            }

            // Keep facing each other if not busy
            if (!p1.isBusy() && !p2.isBusy()) {
                if (p1.x < p2.x) {
                    p1.direction = 1
                    p2.direction = -1
                } else {
                    p1.direction = -1
                    p2.direction = 1
                }
            }

            state.copy(screenShakeIntensity = nextShake)
        }
    }

    private fun processFighterPhysics(f: Fighter, inputs: Map<String, Boolean>) {
        val walkSpeed = when (f.type) {
            CharacterType.EREN -> if (f.isTransformed()) 3.5f else 5.5f
            CharacterType.GOKU -> if (f.isTransformed()) 8.5f else 6.5f
            CharacterType.NARUTO -> if (f.isTransformed()) 8.0f else 6.0f
            CharacterType.KAWAKI -> if (f.isTransformed()) 7.5f else 5.8f
            CharacterType.LUFFY -> if (f.isTransformed()) 9.0f else 6.2f
            CharacterType.ICHIGO -> if (f.isTransformed()) 10.0f else 7.0f
        }

        // Apply input controls
        if (!f.isBusy()) {
            val left = inputs["LEFT"] == true
            val right = inputs["RIGHT"] == true
            val jump = inputs["JUMP"] == true
            val crouch = inputs["CROUCH"] == true
            val charge = inputs["CHARGE"] == true

            // Horizontal moving
            if (left && !charge) {
                f.vx = -walkSpeed
                f.action = ActionState.MOVING
                f.direction = -1
            } else if (right && !charge) {
                f.vx = walkSpeed
                f.action = ActionState.MOVING
                f.direction = 1
            } else {
                f.vx = 0f
                if (f.action == ActionState.MOVING) {
                    f.action = ActionState.IDLE
                }
            }

            // Jamping
            if (jump && f.y >= groundY) {
                val jumpImpulse = if (f.isTransformed()) -14f else -17f
                f.vy = jumpImpulse
                f.action = ActionState.JUMPING
            }

            // Crouching
            if (crouch && f.y >= groundY) {
                f.action = ActionState.CROUCHING
                f.vx = 0f
                f.isBlocking = true
            } else {
                if (f.action == ActionState.CROUCHING) {
                    f.action = ActionState.IDLE
                    f.isBlocking = false
                }
            }

            // Charging Energy
            if (charge && f.y >= groundY) {
                f.action = ActionState.CHARGING
                f.vx = 0f
                f.energy = (f.energy + 1.8f).coerceAtMost(f.maxEnergy)
                
                // Spawn charging particles
                if (Math.random() < 0.4) {
                    spawnAuraParticle(f)
                }
                if (Math.random() < 0.1) {
                    SoundSynth.playCharge()
                }
            } else {
                if (f.action == ActionState.CHARGING) {
                    f.action = ActionState.IDLE
                }
            }
        }

        // Apply Gravity
        if (f.y < groundY) {
            f.vy += gravity
        } else {
            f.vy = 0f
            f.y = groundY
            if (f.action == ActionState.JUMPING) {
                f.action = ActionState.IDLE
            }
        }

        // Apply velocity
        f.x += f.vx
        f.y += f.vy

        // Keep inside screen bounds
        val sizeOffset = if (f.isTransformed()) 90f else 35f
        f.x = f.x.coerceIn(sizeOffset, arenaWidth - sizeOffset)

        // Decrement action timers
        if (f.actionTimer > 0) {
            f.actionTimer--
            if (f.actionTimer == 0) {
                // Return to Idle or proper states
                if (f.action == ActionState.HIT_STUN || f.action == ActionState.KNOCKDOWN) {
                    f.action = ActionState.IDLE
                    f.isInvulnerable = false
                } else if (f.action == ActionState.ATTACK_LIGHT || f.action == ActionState.ATTACK_SPECIAL || f.action == ActionState.ATTACK_ULTIMATE) {
                    f.action = ActionState.IDLE
                }
            }
        }

        // Process transformation timer
        if (f.state == FighterState.TRANSFORMING) {
            f.vx = 0f
            f.vy = 0f
            // Complete transformation when action timer expires
            if (f.actionTimer == 0) {
                f.state = FighterState.TRANSFORMED
                f.transformationRemaining = 900f // 15 seconds
                triggerTransformationVisuals(f)
            }
        } else if (f.state == FighterState.TRANSFORMED) {
            f.transformationRemaining--
            // Spawn continuous aura
            if (Math.random() < 0.25) {
                spawnAuraParticle(f)
            }
            if (f.transformationRemaining <= 0) {
                // Revert
                f.state = FighterState.NORMAL
                SoundSynth.playExplosion() // low steam sound
                spawnSteamDebris(f)
            }
        }
    }

    private fun spawnAuraParticle(f: Fighter) {
        val color = when (f.type) {
            CharacterType.EREN -> Color(0x808D6E63)
            CharacterType.GOKU -> if (f.isTransformed()) Color(0xAA00E5FF) else Color(0xAAFFEB3B)
            CharacterType.NARUTO -> Color(0xAAFFC107)
            CharacterType.KAWAKI -> Color(0xAAE91E63)
            CharacterType.LUFFY -> Color(0xAAFFFFFF)
            CharacterType.ICHIGO -> if (f.isTransformed()) Color(0xAAFF3D00) else Color(0xAA00E5FF)
        }
        val size = if (f.isTransformed()) 15f + Math.random().toFloat() * 15f else 8f + Math.random().toFloat() * 10f
        
        val particle = Particle(
            type = ParticleType.AURA_ORB,
            x = f.x + (Math.random().toFloat() * 80f - 40f) * (if (f.isTransformed()) 2.5f else 1f),
            y = f.y - (Math.random().toFloat() * 100f) * (if (f.isTransformed()) 1.6f else 1f),
            vx = (Math.random().toFloat() * 2f - 1f),
            vy = -(1.5f + Math.random().toFloat() * 3f),
            size = size,
            maxLife = 30 + (Math.random() * 20).toInt(),
            life = 0,
            color = color
        )
        addParticle(particle)
    }

    private fun triggerTransformationVisuals(f: Fighter) {
        // Shockwaves, lightning, falling debris
        SoundSynth.playLightning()
        shakeScreen(15f)

        // Lightning particle
        addParticle(Particle(
            type = ParticleType.LIGHTNING,
            x = f.x,
            y = 0f,
            vx = 0f,
            vy = 0f,
            size = if (f.isTransformed() && f.type == CharacterType.EREN) 120f else 60f,
            maxLife = 20,
            life = 0,
            color = Color.White
        ))

        // Ground shockwave
        addParticle(Particle(
            type = ParticleType.SHOCKWAVE,
            x = f.x,
            y = groundY,
            vx = 0f,
            vy = 0f,
            size = 40f,
            maxLife = 25,
            life = 0,
            color = f.type.primaryColor
        ))

        // Blast debris
        for (i in 0..18) {
            val angle = Math.random() * Math.PI * 2
            val speed = 3f + Math.random().toFloat() * 8f
            addParticle(Particle(
                type = ParticleType.SPARK,
                x = f.x,
                y = f.y - 50f,
                vx = cos(angle).toFloat() * speed,
                vy = sin(angle).toFloat() * speed,
                size = 6f + Math.random().toFloat() * 10f,
                maxLife = 40 + (Math.random() * 30).toInt(),
                life = 0,
                color = f.type.secondaryColor
            ))
        }

        // Specifically for Eren (Attack Titan), spawn earth-shattering boulders
        if (f.type == CharacterType.EREN) {
            for (i in 0..5) {
                addParticle(Particle(
                    type = ParticleType.BOULDER,
                    x = f.x + (Math.random().toFloat() * 160f - 80f),
                    y = groundY,
                    vx = (Math.random().toFloat() * 6f - 3f),
                    vy = -(8f + Math.random().toFloat() * 10f),
                    size = 20f + Math.random().toFloat() * 20f,
                    maxLife = 80,
                    life = 0,
                    color = Color.Gray,
                    rotation = Math.random().toFloat() * 360f
                ))
            }
        }
    }

    private fun spawnSteamDebris(f: Fighter) {
        for (i in 0..15) {
            addParticle(Particle(
                type = ParticleType.STEAM,
                x = f.x + (Math.random().toFloat() * 60f - 30f),
                y = f.y - (Math.random().toFloat() * 80f),
                vx = (Math.random().toFloat() * 3f - 1.5f),
                vy = -(1f + Math.random().toFloat() * 3f),
                size = 15f + Math.random().toFloat() * 20f,
                maxLife = 50,
                life = 0,
                color = Color.LightGray
            ))
        }
    }

    // --- SMART COMBLAT & AI ---

    private fun updateAI() {
        val state = _uiState.value
        if (state.gameMode == GameMode.LOCAL_2P) return // Played manually

        val cpu = state.player2 ?: return
        val player = state.player1 ?: return

        if (cpu.action == ActionState.DEAD || cpu.actionTimer > 0 || cpu.state == FighterState.TRANSFORMING) return

        val diff = state.aiDifficulty
        val rxTimeMultiplier = when (diff) {
            "Easy" -> 30 // Decision every 30 frames
            "Hard" -> 6  // Decision every 6 frames
            else -> 12  // Medium (decision every 12 frames)
        }

        // Only decide periodically based on difficulty
        if (Math.random() * rxTimeMultiplier > 1.0) {
            // Continue current path or block
            return
        }

        val dist = abs(cpu.x - player.x)
        val inSameDir = (cpu.x < player.x && cpu.direction == 1) || (cpu.x > player.x && cpu.direction == -1)

        // Decide block/evade if player is attacking and close
        val playerIsAttacking = player.action == ActionState.ATTACK_LIGHT || 
                player.action == ActionState.ATTACK_SPECIAL || 
                player.action == ActionState.ATTACK_ULTIMATE

        if (playerIsAttacking && dist < 180f && Math.random() < getBlockChance(diff)) {
            // CPU decides to defend/block
            cpu.action = ActionState.CROUCHING
            cpu.vx = 0f
            cpu.isBlocking = true
            return
        } else {
            cpu.isBlocking = false
        }

        // Offense logic
        if (cpu.isTransformed()) {
            // CPU is transformed. Highly aggressive!
            if (dist < getMeleeRange(cpu)) {
                // Close range: Stomp/Slash
                cpu.direction = if (player.x > cpu.x) 1 else -1
                executeAttack(cpu, isHeavy = Math.random() < 0.4)
            } else {
                // Move towards or execute ultimate if energy is sufficient
                if (cpu.energy >= 100f && Math.random() < 0.6) {
                    executeUltimate(cpu)
                } else {
                    // Move closer
                    cpu.vx = if (player.x > cpu.x) cpu.type.speed * 0.7f else -cpu.type.speed * 0.7f
                    cpu.action = ActionState.MOVING
                }
            }
        } else {
            // Normal Form
            if (cpu.energy >= 100f && Math.random() < 0.7) {
                // Decide to transform
                cpu.vx = 0f
                cpu.state = FighterState.TRANSFORMING
                cpu.action = ActionState.IDLE
                cpu.actionTimer = 45 // 45 frames of charging transformation
                SoundSynth.playCharge()
            } else if (cpu.energy < 100f && dist > 350f && Math.random() < 0.5) {
                // Charge energy if safe distance
                cpu.action = ActionState.CHARGING
                cpu.vx = 0f
                cpu.energy = (cpu.energy + 12f).coerceAtMost(cpu.maxEnergy)
                spawnAuraParticle(cpu)
            } else if (dist < getMeleeRange(cpu)) {
                // Melee strike
                executeAttack(cpu, isHeavy = false)
            } else if (dist < 400f && Math.random() < 0.4) {
                // Range special
                executeSpecial(cpu)
            } else {
                // Track player
                cpu.vx = if (player.x > cpu.x) cpu.type.speed else -cpu.type.speed
                cpu.action = ActionState.MOVING
            }
        }
    }

    private fun getBlockChance(diff: String): Double {
        return when (diff) {
            "Easy" -> 0.15
            "Hard" -> 0.75
            else -> 0.45 // Medium
        }
    }

    private fun getMeleeRange(f: Fighter): Float {
        return if (f.isTransformed()) 160f else 75f
    }

    // --- FIGHTER ACTIONS ---

    fun executeAttackP1() {
        val p1 = _uiState.value.player1 ?: return
        if (p1.isBusy()) return
        executeAttack(p1, isHeavy = p1.isTransformed())
    }

    fun executeSpecialP1() {
        val p1 = _uiState.value.player1 ?: return
        if (p1.isBusy()) return
        executeSpecial(p1)
    }

    fun executeUltimateP1() {
        val p1 = _uiState.value.player1 ?: return
        if (p1.isBusy()) return
        if (p1.isTransformed()) {
            executeUltimate(p1)
        } else {
            // Trigger transformation if energy >= 100
            if (p1.energy >= 100f) {
                p1.vx = 0f
                p1.vy = 0f
                p1.state = FighterState.TRANSFORMING
                p1.action = ActionState.IDLE
                p1.actionTimer = 50 // 50 frames to shift
                SoundSynth.playCharge()
            } else {
                // Not enough energy floating text
                addDamagePopup("NEED 1 BAR!", p1.x, p1.y - 120f, 0f, -2f, Color.Yellow, 40)
            }
        }
    }

    private fun executeAttack(f: Fighter, isHeavy: Boolean) {
        f.vx = 0f
        f.action = ActionState.ATTACK_LIGHT
        f.actionTimer = if (isHeavy) 30 else 18
        
        // Sound & visual
        if (isHeavy) {
            SoundSynth.playHeavyHit()
            shakeScreen(6f)
        } else {
            SoundSynth.playHit()
        }

        // Spawn swipe arc particles
        val sparkDir = f.direction.toFloat()
        val arcColor = if (f.isTransformed()) f.type.secondaryColor else Color.White
        
        addParticle(Particle(
            type = ParticleType.SHOCKWAVE,
            x = f.x + sparkDir * (if (f.isTransformed()) 100f else 45f),
            y = f.y - (if (f.isTransformed()) 110f else 45f),
            vx = sparkDir * 2f,
            vy = 0f,
            size = if (f.isTransformed()) 90f else 45f,
            maxLife = 10,
            life = 0,
            color = arcColor.copy(alpha = 0.7f)
        ))
    }

    private fun executeSpecial(f: Fighter) {
        f.vx = 0f
        f.action = ActionState.ATTACK_SPECIAL
        f.actionTimer = 22
        SoundSynth.playLaser()

        val pDir = f.direction.toFloat()
        val spawnX = f.x + pDir * (if (f.isTransformed()) 110f else 45f)
        val spawnY = f.y - (if (f.isTransformed()) 120f else 45f)

        when (f.type) {
            CharacterType.EREN -> {
                // Scout Omni hook: fires line, pulls Eren on impact
                addParticle(Particle(
                    type = ParticleType.BEAM_CHARGE, // Serves as Hook
                    x = spawnX,
                    y = spawnY,
                    vx = pDir * 18f,
                    vy = 0f,
                    size = 12f,
                    maxLife = 25,
                    life = 0,
                    color = Color.LightGray,
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.GOKU -> {
                // Ki blast projectile
                addParticle(Particle(
                    type = ParticleType.BEAM_CHARGE,
                    x = spawnX,
                    y = spawnY,
                    vx = pDir * 14f,
                    vy = 0f,
                    size = 18f,
                    maxLife = 50,
                    life = 0,
                    color = Color(0xFF00E5FF),
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.NARUTO -> {
                // Shadow clone charges forward
                addParticle(Particle(
                    type = ParticleType.BEAM_CHARGE, // Clone proxy
                    x = spawnX,
                    y = f.y,
                    vx = pDir * 10f,
                    vy = 0f,
                    size = 35f,
                    maxLife = 40,
                    life = 0,
                    color = Color(0xAAFF9800),
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.KAWAKI -> {
                // Hand spike stretches out
                addParticle(Particle(
                    type = ParticleType.SPIKE,
                    x = spawnX,
                    y = spawnY,
                    vx = pDir * 4f,
                    vy = 0f,
                    size = 25f,
                    maxLife = 15,
                    life = 0,
                    color = Color.Black,
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.LUFFY -> {
                // Rubber fist projectiles
                addParticle(Particle(
                    type = ParticleType.BEAM_CHARGE,
                    x = spawnX,
                    y = spawnY,
                    vx = pDir * 15f,
                    vy = 0f,
                    size = 20f,
                    maxLife = 40,
                    life = 0,
                    color = Color(0xFFFF9800),
                    extraData = f.isPlayer1.toIdFloat()
                ))
                // Additional delayed rubber fist for a "Gatling" effect!
                viewModelScope.launch {
                    delay(100)
                    addParticle(Particle(
                        type = ParticleType.BEAM_CHARGE,
                        x = spawnX,
                        y = spawnY - 15f,
                        vx = pDir * 16f,
                        vy = 0f,
                        size = 18f,
                        maxLife = 40,
                        life = 0,
                        color = Color(0xFFFF1744),
                        extraData = f.isPlayer1.toIdFloat()
                    ))
                }
            }
            CharacterType.ICHIGO -> {
                // Getsuga Tensho blue crescent slash
                val getsugaColor = if (f.isTransformed()) Color(0xFFFF3D00) else Color(0xFF00E5FF)
                addParticle(Particle(
                    type = ParticleType.SHOCKWAVE,
                    x = spawnX,
                    y = spawnY,
                    vx = pDir * 17f,
                    vy = 0f,
                    size = 35f,
                    maxLife = 45,
                    life = 0,
                    color = getsugaColor,
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
        }
    }

    private fun executeUltimate(f: Fighter) {
        if (f.energy < 100f) {
            addDamagePopup("NEED ENERGY!", f.x, f.y - 120f, 0f, -2f, Color.Red, 40)
            return
        }

        f.energy -= 100f
        f.vx = 0f
        f.action = ActionState.ATTACK_ULTIMATE
        f.actionTimer = 85 // Extended animation duration

        shakeScreen(12f)
        SoundSynth.playExplosion()

        val pDir = f.direction.toFloat()
        val spawnX = f.x + pDir * (if (f.isTransformed()) 120f else 50f)
        val spawnY = f.y - (if (f.isTransformed()) 130f else 50f)

        when (f.type) {
            CharacterType.EREN -> {
                // Tectonic Fissure - Sequentially erupting spikes
                for (i in 1..4) {
                    viewModelScope.launch {
                        delay(i * 120L)
                        _uiState.update { state ->
                            val nextParticles = state.particles.toMutableList()
                            val spikeX = f.x + pDir * (i * 140f)
                            if (spikeX in 0f..arenaWidth) {
                                SoundSynth.playHeavyHit()
                                shakeScreen(6f)
                                nextParticles.add(Particle(
                                    type = ParticleType.SPIKE,
                                    x = spikeX,
                                    y = groundY,
                                    vx = 0f,
                                    vy = -12f,
                                    size = 50f,
                                    maxLife = 30,
                                    life = 0,
                                    color = Color(0xFF5D4037),
                                    extraData = f.isPlayer1.toIdFloat()
                                ))
                            }
                            state.copy(particles = nextParticles)
                        }
                    }
                }
            }
            CharacterType.GOKU -> {
                // Colossal Kamehameha beam across screen
                addParticle(Particle(
                    type = ParticleType.BEAM_CHARGE, // Serves as start of giant beam
                    x = f.x + pDir * 350f,
                    y = spawnY,
                    vx = pDir * 0.1f, // Slow shift
                    vy = 0f,
                    size = 140f, // Giant height!
                    maxLife = 70,
                    life = 0,
                    color = Color(0xDD00E5FF),
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.NARUTO -> {
                // Massive Golden Rasenshuriken Vortex
                addParticle(Particle(
                    type = ParticleType.ENERGY_VORTEX,
                    x = spawnX,
                    y = spawnY,
                    vx = pDir * 6f,
                    vy = 0f,
                    size = 60f,
                    maxLife = 75,
                    life = 0,
                    color = Color(0xEEFFEA00),
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.KAWAKI -> {
                // Ruination ground spike trap + direct crimson beam
                for (i in 0..6) {
                    val spikeX = f.x + pDir * (60f + i * 80f)
                    addParticle(Particle(
                        type = ParticleType.SPIKE,
                        x = spikeX,
                        y = groundY,
                        vx = 0f,
                        vy = -5f,
                        size = 35f,
                        maxLife = 40,
                        life = i * 2, // Staggered spawn
                        color = Color.Black,
                        extraData = f.isPlayer1.toIdFloat()
                    ))
                }
                
                // Red laser stream
                addParticle(Particle(
                    type = ParticleType.BEAM_CHARGE,
                    x = f.x + pDir * 400f,
                    y = spawnY,
                    vx = pDir * 0.1f,
                    vy = 0f,
                    size = 50f,
                    maxLife = 65,
                    life = 0,
                    color = Color(0xEEFF1744),
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.LUFFY -> {
                // Gum Gum Giant Fist! A colossally scaled orange/red fist projectile
                addParticle(Particle(
                    type = ParticleType.ENERGY_VORTEX,
                    x = f.x + pDir * 150f,
                    y = spawnY - 50f,
                    vx = pDir * 4f,
                    vy = 0f,
                    size = 145f,
                    maxLife = 60,
                    life = 0,
                    color = Color(0xFFFF5722),
                    extraData = f.isPlayer1.toIdFloat()
                ))
            }
            CharacterType.ICHIGO -> {
                // Mugetsu! A screen-wide dark crimson slash shockwave
                addParticle(Particle(
                    type = ParticleType.SHOCKWAVE,
                    x = f.x + pDir * 200f,
                    y = spawnY,
                    vx = pDir * 7f,
                    vy = 0f,
                    size = 180f,
                    maxLife = 60,
                    life = 0,
                    color = Color(0xFF212121), // Pure black
                    extraData = f.isPlayer1.toIdFloat()
                ))
                // Additional red lightnings
                for (i in 0..5) {
                    addParticle(Particle(
                        type = ParticleType.LIGHTNING,
                        x = f.x + pDir * (50f + i * 100f),
                        y = groundY - 200f * Math.random().toFloat(),
                        vx = 0f,
                        vy = 4f,
                        size = 15f,
                        maxLife = 20,
                        life = 0,
                        color = Color(0xFFFF3D00),
                        extraData = f.isPlayer1.toIdFloat()
                    ))
                }
            }
        }
    }

    private fun Boolean.toIdFloat(): Float = if (this) 1.0f else 2.0f

    // --- COLLISION RESOLUTION ---

    private fun updateCollisions() {
        _uiState.update { state ->
            val p1 = state.player1 ?: return@update state
            val p2 = state.player2 ?: return@update state

            if (p1.action == ActionState.DEAD || p2.action == ActionState.DEAD) return@update state

            // 1. Direct Melee Slash/Hit checks
            if (p1.action == ActionState.ATTACK_LIGHT && p1.actionTimer == (if (p1.isTransformed()) 15 else 9)) {
                checkMeleeHit(p1, p2)
            }
            if (p2.action == ActionState.ATTACK_LIGHT && p2.actionTimer == (if (p2.isTransformed()) 15 else 9)) {
                checkMeleeHit(p2, p1)
            }

            // 2. Projectile / Beam particle check
            val updatedParticles = state.particles.map { particle ->
                var hitOccurred = false
                if (particle.extraData != 0f) {
                    val fromP1 = particle.extraData == 1.0f
                    val target = if (fromP1) p2 else p1
                    val sender = if (fromP1) p1 else p2

                    if (target.action != ActionState.DEAD && !target.isInvulnerable) {
                        val targetWidth = if (target.isTransformed()) 140f else 50f
                        val targetHeight = if (target.isTransformed()) 210f else 90f
                        val targetCenterY = target.y - targetHeight / 2
                        
                        // Distance check between particle and opponent
                        val distBound = (particle.size + targetWidth) / 2
                        val dx = abs(particle.x - target.x)
                        val dy = abs(particle.y - targetCenterY)

                        if (dx < distBound && dy < targetHeight / 2 + particle.size / 2) {
                            // Resolve Hit
                            hitOccurred = resolveProjectileHit(sender, target, particle)
                        }
                    }
                }
                if (hitOccurred && (particle.type == ParticleType.BEAM_CHARGE && particle.size < 100f)) {
                    // Normal projectile expires on hit, huge beams continue
                    particle.life = particle.maxLife // Mark for deletion
                }
                particle
            }

            // Check if anyone died
            if (p1.hp <= 0f && p1.action != ActionState.DEAD) {
                p1.action = ActionState.DEAD
                p1.actionTimer = 100
                SoundSynth.playExplosion()
            }
            if (p2.hp <= 0f && p2.action != ActionState.DEAD) {
                p2.action = ActionState.DEAD
                p2.actionTimer = 100
                SoundSynth.playExplosion()
            }

            // Check Game Over
            var finalWinner = state.winner
            if (p1.action == ActionState.DEAD && p2.action == ActionState.DEAD) {
                finalWinner = 3 // Draw
                stopGameLoop()
            } else if (p2.action == ActionState.DEAD) {
                finalWinner = 1 // P1 wins
                SoundSynth.playWin()
                stopGameLoop()
            } else if (p1.action == ActionState.DEAD) {
                finalWinner = 2 // P2 wins
                stopGameLoop()
            }

            state.copy(
                player1 = p1,
                player2 = p2,
                particles = updatedParticles,
                winner = finalWinner
            )
        }
    }

    private fun checkMeleeHit(attacker: Fighter, defender: Fighter) {
        if (defender.action == ActionState.DEAD || defender.isInvulnerable) return

        val reach = getMeleeRange(attacker)
        val deltaX = defender.x - attacker.x
        
        // Attacker must face defender to land attack
        val facingCorrectly = (attacker.direction == 1 && deltaX > 0) || (attacker.direction == -1 && deltaX < 0)
        
        if (facingCorrectly && abs(deltaX) < reach) {
            // Apply Damage
            val rawDamage = when (attacker.type) {
                CharacterType.EREN -> if (attacker.isTransformed()) 24f else 10f
                CharacterType.GOKU -> if (attacker.isTransformed()) 20f else 8f
                CharacterType.NARUTO -> if (attacker.isTransformed()) 18f else 9f
                CharacterType.KAWAKI -> if (attacker.isTransformed()) 26f else 11f
                CharacterType.LUFFY -> if (attacker.isTransformed()) 22f else 9f
                CharacterType.ICHIGO -> if (attacker.isTransformed()) 25f else 11f
            }

            inflictDamage(attacker, defender, rawDamage, isHeavy = attacker.isTransformed())
        }
    }

    private fun resolveProjectileHit(attacker: Fighter, defender: Fighter, proj: Particle): Boolean {
        // Evaluate type of projectile to determine properties
        val rawDamage = when (proj.type) {
            ParticleType.BEAM_CHARGE -> {
                if (proj.size > 100f) 2.5f // Kamehameha is continuous, small damage per frame
                else if (proj.size > 40f) 3.5f // Red Laser continuous
                else 10f // Goku standard Ki blast / Naruto shadow clone proxy
            }
            ParticleType.SPIKE -> 14f
            ParticleType.ENERGY_VORTEX -> 1.8f // Continuous wind storm
            else -> 0f
        }

        if (rawDamage > 0f) {
            // Handle Eren hook pulling
            if (proj.type == ParticleType.BEAM_CHARGE && attacker.type == CharacterType.EREN && proj.size < 20f) {
                // Hook connected! Pull Eren directly to the opponent
                attacker.x = if (defender.x > attacker.x) defender.x - 70f else defender.x + 70f
                shakeScreen(4f)
                executeAttack(attacker, isHeavy = false)
            }

            inflictDamage(attacker, defender, rawDamage, isHeavy = (proj.size > 45f || proj.type == ParticleType.SPIKE))
            return true
        }
        return false
    }

    private fun inflictDamage(attacker: Fighter, defender: Fighter, rawDmg: Float, isHeavy: Boolean) {
        var finalDmg = rawDmg

        // Adjust for defense ratings
        val defenseReduction = (defender.type.defense / 20f) // e.g. 5 rating -> 25% reduction
        finalDmg *= (1f - defenseReduction)

        val isBlocked = defender.isBlocking
        val pDir = attacker.direction.toFloat()

        if (isBlocked) {
            finalDmg *= 0.15f // 85% block reduction
            SoundSynth.playHit() // Shield sound

            // Spawn shield sparkle
            addParticle(Particle(
                type = ParticleType.SPARK,
                x = defender.x - defender.direction * 30f,
                y = defender.y - 45f,
                vx = -defender.direction * 3f,
                vy = (Math.random().toFloat() * 4f - 2f),
                size = 12f,
                maxLife = 15,
                life = 0,
                color = Color.Cyan
            ))
            
            // Minimal slide-back
            defender.x += pDir * 1.5f
        } else {
            defender.hp = (defender.hp - finalDmg).coerceAtLeast(0f)
            
            // High damage triggers critical screen shake
            if (isHeavy) {
                SoundSynth.playHeavyHit()
                shakeScreen(9f)
                
                defender.action = ActionState.KNOCKDOWN
                defender.actionTimer = 40 // Stuck in knockdown state
                defender.vx = pDir * 9f // Slide back rapidly
            } else {
                SoundSynth.playHit()
                defender.action = ActionState.HIT_STUN
                defender.actionTimer = 14
                defender.vx = pDir * 4f // Pushed back slightly
            }

            // Earn energy for landing hits, and smaller amount for receiving hits
            attacker.energy = (attacker.energy + finalDmg * 1.2f).coerceAtMost(attacker.maxEnergy)
            defender.energy = (defender.energy + finalDmg * 0.4f).coerceAtMost(defender.maxEnergy)

            // Spawn hit blood/energy splatter particles
            val splashColor = if (attacker.isTransformed()) attacker.type.secondaryColor else attacker.type.primaryColor
            for (i in 0..8) {
                addParticle(Particle(
                    type = ParticleType.SPARK,
                    x = defender.x + (Math.random().toFloat() * 30f - 15f),
                    y = defender.y - 50f + (Math.random().toFloat() * 40f - 20f),
                    vx = (pDir * 3f + (Math.random().toFloat() * 6f - 3f)),
                    vy = (Math.random().toFloat() * 8f - 4f),
                    size = 4f + Math.random().toFloat() * 8f,
                    maxLife = 20 + (Math.random() * 15).toInt(),
                    life = 0,
                    color = splashColor
                ))
            }
        }

        // Hit counter combo increments
        val now = System.currentTimeMillis()
        if (now - attacker.lastHitTime < 1800) {
            attacker.comboCount++
        } else {
            attacker.comboCount = 1
        }
        attacker.lastHitTime = now

        // Create popup floating text
        val textStr = if (isBlocked) "BLOCKED!" else "-${finalDmg.toInt()}"
        val pColor = if (isBlocked) Color.Cyan else (if (isHeavy) Color.Red else Color.White)
        addDamagePopup(
            text = textStr,
            x = defender.x,
            y = defender.y - 100f,
            vx = (Math.random().toFloat() * 4f - 2f),
            vy = -(3f + Math.random().toFloat() * 4f),
            color = pColor,
            life = 45,
            isCritical = isHeavy && !isBlocked
        )
    }

    // --- PARTICLE & VISUAL AUXILIARIES ---

    private fun updateParticles() {
        _uiState.update { state ->
            val addedSparks = mutableListOf<Particle>()
            val nextParticles = state.particles.mapNotNull { p ->
                p.life++
                if (p.life >= p.maxLife) return@mapNotNull null

                // Particle physical behavior
                when (p.type) {
                    ParticleType.SPARK -> {
                        p.x += p.vx
                        p.y += p.vy
                        p.vy += 0.15f // Soft falling gravity
                        p.alpha = 1.0f - (p.life.toFloat() / p.maxLife)
                    }
                    ParticleType.DUST -> {
                        p.x += p.vx
                        p.y += p.vy
                        p.size *= 1.02f // Dissipates/expands
                        p.alpha = 1.0f - (p.life.toFloat() / p.maxLife)
                    }
                    ParticleType.SHOCKWAVE -> {
                        p.size += 8f
                        p.alpha = 1.0f - (p.life.toFloat() / p.maxLife)
                    }
                    ParticleType.AURA_ORB -> {
                        p.x += p.vx
                        p.y += p.vy
                        p.alpha = 1.0f - (p.life.toFloat() / p.maxLife)
                    }
                    ParticleType.STEAM -> {
                        p.x += p.vx
                        p.y += p.vy
                        p.size *= 1.04f
                        p.alpha = 0.6f * (1.0f - (p.life.toFloat() / p.maxLife))
                    }
                    ParticleType.BOULDER -> {
                        p.x += p.vx
                        p.y += p.vy
                        p.vy += gravity * 0.8f // Affected by gravity
                        p.rotation += p.vx * 2f
                        // Bounce on ground
                        if (p.y >= groundY && p.vy > 0) {
                            p.y = groundY
                            p.vy = -p.vy * 0.4f
                            p.vx *= 0.6f
                        }
                    }
                    ParticleType.BEAM_CHARGE -> {
                        // Giant Kamehameha beam sweeps forward, sparks generate
                        p.x += p.vx
                        p.y += p.vy
                        if (p.size > 100f && Math.random() < 0.3) {
                            // Continuously spark particles around the laser beam (added directly to list in-place)
                            addedSparks.add(Particle(
                                type = ParticleType.SPARK,
                                x = p.x + (Math.random().toFloat() * 200f - 100f),
                                y = p.y + (Math.random().toFloat() * 120f - 60f),
                                vx = (Math.random().toFloat() * 6f - 3f),
                                vy = (Math.random().toFloat() * 6f - 3f),
                                size = 5f + Math.random().toFloat() * 6f,
                                maxLife = 20,
                                life = 0,
                                color = Color.White
                            ))
                        }
                    }
                    ParticleType.SPIKE -> {
                        // Grow out of the ground
                        if (p.life < 8) {
                            p.y += p.vy // Upward impulse
                        } else {
                            p.alpha = 1.0f - ((p.life - 8).toFloat() / (p.maxLife - 8))
                        }
                    }
                    ParticleType.ENERGY_VORTEX -> {
                        p.x += p.vx
                        p.rotation += 15f
                        // Suck and trigger vortex wind particles
                        p.size = 60f + sin(p.life * 0.2f) * 15f
                    }
                    else -> {
                        p.x += p.vx
                        p.y += p.vy
                    }
                }
                p
            }
            
            val combinedList = if (addedSparks.isEmpty()) {
                nextParticles
            } else {
                nextParticles + addedSparks
            }
            
            // Cap particles to prevent memory issues
            val cappedList = if (combinedList.size > 150) {
                combinedList.takeLast(150)
            } else {
                combinedList
            }
            
            state.copy(particles = cappedList)
        }
    }

    private fun updateDamagePopups() {
        _uiState.update { state ->
            val nextPopups = state.damagePopups.mapNotNull { d ->
                d.life--
                if (d.life <= 0) return@mapNotNull null
                d.x += d.vx
                d.y += d.vy
                // De-accelerate upward drift
                d.vy *= 0.94f
                d
            }
            state.copy(damagePopups = nextPopups)
        }
    }

    private fun addParticle(p: Particle) {
        _uiState.update { state ->
            val list = state.particles.toMutableList()
            // Cap particles to prevent memory issues
            if (list.size > 150) {
                list.removeAt(0)
            }
            list.add(p)
            state.copy(particles = list)
        }
    }

    private fun addDamagePopup(text: String, x: Float, y: Float, vx: Float, vy: Float, color: Color, life: Int, isCritical: Boolean = false) {
        val dp = DamagePopup(text, x, y, vx, vy, color, life, isCritical)
        _uiState.update { state ->
            state.copy(damagePopups = state.damagePopups + dp)
        }
    }

    private fun shakeScreen(intensity: Float) {
        _uiState.update { state ->
            state.copy(screenShakeIntensity = intensity.coerceAtLeast(state.screenShakeIntensity))
        }
    }
}
