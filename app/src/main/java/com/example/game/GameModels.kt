package com.example.game

import androidx.compose.ui.graphics.Color

enum class CharacterType(
    val id: String,
    val displayName: String,
    val title: String,
    val description: String,
    val baseHp: Float = 100f,
    val speed: Float,        // 1-10
    val power: Float,        // 1-10
    val defense: Float,      // 1-10
    val specialRating: Float, // 1-10
    val specialName: String,
    val transformName: String,
    val ultName: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    EREN(
        id = "eren",
        displayName = "Eren Yeager",
        title = "Attack Titan",
        description = "Strikes with scout swords and grappling hooks. Shifts into the Colossal Attack Titan to deliver earth-shattering shockwaves and rain falling boulders.",
        speed = 6.5f,
        power = 8.5f,
        defense = 7.0f,
        specialRating = 7.5f,
        specialName = "Omni Grapple Hook",
        transformName = "TITAN SHIFT",
        ultName = "Tectonic Fissure",
        primaryColor = Color(0xFF4CAF50), // Scout Green
        secondaryColor = Color(0xFF8D6E63) // Titan Skin Brown
    ),
    GOKU(
        id = "goku",
        displayName = "Son Goku",
        title = "Saiyan Legend",
        description = "Combats with rapid martial arts strikes and explosive energy blasts. Transcends to Super Saiyan to unleash the screen-vaporizing Kamehameha wave.",
        speed = 8.5f,
        power = 9.0f,
        defense = 5.5f,
        specialRating = 8.5f,
        specialName = "Ki Blast Barrage",
        transformName = "SUPER SAIYAN",
        ultName = "KAMEHAMEHA",
        primaryColor = Color(0xFFFF5722), // Goku Orange
        secondaryColor = Color(0xFF00E5FF) // Ki Blue
    ),
    NARUTO(
        id = "naruto",
        displayName = "Naruto Uzumaki",
        title = "Hero of the Leaf",
        description = "Attacks with wind-infused slashes and shadow clone distractions. Enters Kurama Link Mode to throw a massive vortex-creating Rasenshuriken.",
        speed = 7.5f,
        power = 8.0f,
        defense = 7.5f,
        specialRating = 9.0f,
        specialName = "Shadow Clone Strike",
        transformName = "KURAMA MODE",
        ultName = "Rasenshuriken",
        primaryColor = Color(0xFFFF9800), // Chakra Orange
        secondaryColor = Color(0xFFFFEA00) // Golden Kurama Yellow
    ),
    KAWAKI(
        id = "kawaki",
        displayName = "Kawaki",
        title = "Karma Vessel",
        description = "Fights with modular shape-shifting hand strikes and a dark staff. Activates Karma Stage 2 to pierce the arena with spikes and sweep palm laser beams.",
        speed = 7.0f,
        power = 9.5f,
        defense = 8.0f,
        specialRating = 8.0f,
        specialName = "Karma Spike Thrust",
        transformName = "KARMA STAGE 2",
        ultName = "Karma Ruination",
        primaryColor = Color(0xFF3F51B5), // Indigo Vest
        secondaryColor = Color(0xFFE91E63) // Karma Crimson Red
    ),
    LUFFY(
        id = "luffy",
        displayName = "Monkey D. Luffy",
        title = "Straw Hat Captain",
        description = "Strikes with stretching rubber fists and high-speed Gatling attacks. Enters Gear 5 to unleash cartoon giant punches and bounce with chaotic white lightning.",
        speed = 8.0f,
        power = 8.0f,
        defense = 7.0f,
        specialRating = 8.5f,
        specialName = "Gum Gum Gatling",
        transformName = "GEAR FIFTH",
        ultName = "Gum Gum Giant Fist",
        primaryColor = Color(0xFFE53935), // Straw Hat Red
        secondaryColor = Color(0xFFFFFF8D) // Gear 5 Aura White/Yellow
    ),
    ICHIGO(
        id = "ichigo",
        displayName = "Ichigo Kurosaki",
        title = "Soul Reaper Legend",
        description = "Cuts down enemies with broadsword slashes and explosive dark getsuga pulses. Unlocks Bankai to warp across the arena with lightning getsuga beams.",
        speed = 9.0f,
        power = 8.5f,
        defense = 6.0f,
        specialRating = 8.0f,
        specialName = "Getsuga Tensho",
        transformName = "BANKAI RELEASE",
        ultName = "Mugetsu Final Getsuga",
        primaryColor = Color(0xFF000000), // Shinigami Black
        secondaryColor = Color(0xFFFF3D00) // Hollow Mask Orange
    )
}

enum class FighterState {
    NORMAL,
    TRANSFORMING,
    TRANSFORMED
}

enum class ActionState {
    IDLE,
    MOVING,
    JUMPING,
    CROUCHING,
    CHARGING,
    ATTACK_LIGHT,
    ATTACK_SPECIAL,
    ATTACK_ULTIMATE,
    HIT_STUN,
    KNOCKDOWN,
    DEAD
}

enum class ParticleType {
    SPARK,
    DUST,
    SHOCKWAVE,
    AURA_ORB,
    STEAM,
    BOULDER,
    BEAM_CHARGE,
    LIGHTNING,
    SPIKE,
    ENERGY_VORTEX
}

data class Particle(
    val type: ParticleType,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var maxLife: Int,
    var life: Int,
    val color: Color,
    var alpha: Float = 1.0f,
    var rotation: Float = 0f,
    var extraData: Float = 0f // Generic float for custom logic
)

data class DamagePopup(
    val text: String,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Int,
    val isCritical: Boolean = false
)

enum class GameMode {
    PLAYER_VS_CPU,
    CPU_VS_CPU,
    LOCAL_2P,
    PRACTICE
}

enum class GameState {
    MENU,
    CHARACTER_SELECT,
    BATTLE,
    GAME_OVER,
    SETTINGS
}

data class Fighter(
    val isPlayer1: Boolean,
    val type: CharacterType,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Float = 100f,
    var maxHp: Float = 100f,
    var energy: Float = 0f, // Max 300 (3 Bars)
    var maxEnergy: Float = 300f,
    var direction: Int = 1, // 1 for Right, -1 for Left
    var state: FighterState = FighterState.NORMAL,
    var action: ActionState = ActionState.IDLE,
    var actionTimer: Int = 0,
    var isBlocking: Boolean = false,
    var isInvulnerable: Boolean = false,
    var comboCount: Int = 0,
    var lastHitTime: Long = 0L,
    var transformationRemaining: Float = 0f // Depletes when transformed
) {
    fun isTransformed(): Boolean = state == FighterState.TRANSFORMED
    fun isBusy(): Boolean = action != ActionState.IDLE && action != ActionState.MOVING && action != ActionState.CROUCHING
}
