package com.example.game

import android.content.res.Configuration
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.VolumeMute
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AnimeBattleApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0E17))
    ) {
        AnimatedContent(
            targetState = state.gameState,
            transitionSpec = {
                fadeIn(animationSpec = tween(350)) with fadeOut(animationSpec = tween(350))
            },
            label = "ScreenNavigator"
        ) { currentScreen ->
            when (currentScreen) {
                GameState.MENU -> MainMenuScreen(viewModel, state)
                GameState.CHARACTER_SELECT -> CharacterSelectScreen(viewModel, state)
                GameState.BATTLE -> BattleArenaScreen(viewModel, state, isLandscape)
                GameState.SETTINGS -> SettingsScreen(viewModel, state)
                else -> Unit
            }
        }
    }
}

// --- SCREEN 1: MAIN MENU ---

@Composable
fun MainMenuScreen(viewModel: GameViewModel, state: GameUiState) {
    val infiniteTransition = rememberInfiniteTransition(label = "StarLight")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MenuBackdropLight"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Retro digital grid backdrop
                val gridStep = 45f
                val strokeWidth = 1.5f
                val gridColor = Color(0xFFE91E63).copy(alpha = 0.12f)
                for (x in 0 until (size.width / gridStep).toInt() + 1) {
                    drawLine(gridColor, Offset(x * gridStep, 0f), Offset(x * gridStep, size.height), strokeWidth)
                }
                for (y in 0 until (size.height / gridStep).toInt() + 1) {
                    drawLine(gridColor, Offset(0f, y * gridStep), Offset(size.width, y * gridStep), strokeWidth)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 600.dp)
        ) {
            // Neon Brand Heading
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "ANIME BATTLE",
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF00E5FF).copy(alpha = alphaAnim),
                    modifier = Modifier
                        .offset(x = (-3).dp, y = (-3).dp)
                        .blur(8.dp)
                )
                Text(
                    text = "ANIME BATTLE",
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFF1744),
                    modifier = Modifier.blur(2.dp)
                )
                Text(
                    text = "ANIME BATTLE",
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
            }
            Text(
                text = "ULTIMATE COOPERATIVE ARENA",
                fontSize = 13.sp,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                color = Color(0xFF00E5FF),
                modifier = Modifier.padding(top = 8.dp, bottom = 48.dp)
            )

            // Play Options
            MainMenuButton(
                text = "PLAYER VS COMPUTER",
                icon = Icons.Default.VideogameAsset,
                accentColor = Color(0xFFFF1744),
                onClick = {
                    viewModel.selectGameMode(GameMode.PLAYER_VS_CPU)
                    viewModel.selectGameState(GameState.CHARACTER_SELECT)
                },
                modifier = Modifier.testTag("p_vs_cpu_button")
            )
            MainMenuButton(
                text = "LOCAL 2-PLAYER VS",
                icon = Icons.Default.People,
                accentColor = Color(0xFF00E5FF),
                onClick = {
                    viewModel.selectGameMode(GameMode.LOCAL_2P)
                    viewModel.selectGameState(GameState.CHARACTER_SELECT)
                },
                modifier = Modifier.testTag("p_vs_p_button")
            )
            MainMenuButton(
                text = "SPECTATE (AI VS AI)",
                icon = Icons.Default.Visibility,
                accentColor = Color(0xFFFFC107),
                onClick = {
                    viewModel.selectGameMode(GameMode.CPU_VS_CPU)
                    viewModel.selectGameState(GameState.CHARACTER_SELECT)
                },
                modifier = Modifier.testTag("ai_vs_ai_button")
            )
            MainMenuButton(
                text = "PRACTICE ARENA",
                icon = Icons.Default.FitnessCenter,
                accentColor = Color(0xFF4CAF50),
                onClick = {
                    viewModel.selectGameMode(GameMode.PRACTICE)
                    viewModel.selectGameState(GameState.CHARACTER_SELECT)
                },
                modifier = Modifier.testTag("practice_button")
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Utility Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                IconButton(
                    onClick = { viewModel.selectGameState(GameState.SETTINGS) },
                    modifier = Modifier
                        .size(54.dp)
                        .background(Color(0xFF231F2E), CircleShape)
                        .border(1.dp, Color(0xFF413A54), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleMute() },
                    modifier = Modifier
                        .size(54.dp)
                        .background(Color(0xFF231F2E), CircleShape)
                        .border(1.dp, Color(0xFF413A54), CircleShape)
                ) {
                    Icon(
                        imageVector = if (state.isMuted) Icons.Outlined.VolumeMute else Icons.Outlined.VolumeUp,
                        contentDescription = "Mute Toggle",
                        tint = if (state.isMuted) Color(0xFFFF1744) else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun MainMenuButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = CutCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1822)),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .border(1.5.dp, Color(0xFF322C41), CutCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF6B647C),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// --- SCREEN 2: CHARACTER SELECT ---

@Composable
fun CharacterSelectScreen(viewModel: GameViewModel, state: GameUiState) {
    var selectingForP1 by remember { mutableStateOf(true) }
    val currentSelected = if (selectingForP1) state.selectedP1 else state.selectedP2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            IconButton(
                onClick = { viewModel.selectGameState(GameState.MENU) },
                modifier = Modifier.background(Color(0xFF231F2E), CircleShape)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "SELECT ARENA HERO",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            )
            Text(
                text = state.gameMode.name.replace("_", " "),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00E5FF),
                modifier = Modifier
                    .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Selection Tabs for Local 2P or AI
        if (state.gameMode == GameMode.LOCAL_2P || state.gameMode == GameMode.CPU_VS_CPU) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1B1822))
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectingForP1 = true }
                        .background(if (selectingForP1) Color(0xFFFF1744) else Color.Transparent)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.gameMode == GameMode.CPU_VS_CPU) "AI 1 FIGHTER" else "PLAYER 1",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectingForP1 = false }
                        .background(if (!selectingForP1) Color(0xFF00E5FF) else Color.Transparent)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.gameMode == GameMode.CPU_VS_CPU) "AI 2 FIGHTER" else "PLAYER 2",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Split Main Panel: Left Grid Selection, Right Detail Display Card
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Grid of characters
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(CharacterType.values()) { char ->
                    val isPickedByMe = char == currentSelected
                    val borderAccent = if (selectingForP1) Color(0xFFFF1744) else Color(0xFF00E5FF)
                    
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPickedByMe) Color(0xFF262133) else Color(0xFF1B1822)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .border(
                                width = if (isPickedByMe) 2.dp else 1.dp,
                                color = if (isPickedByMe) borderAccent else Color(0xFF322C41),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (selectingForP1) {
                                    viewModel.selectP1(char)
                                    // In Player VS CPU or Practice, auto-switch to P2 tab if first pick done
                                    if (state.gameMode == GameMode.PLAYER_VS_CPU) {
                                        selectingForP1 = false
                                    }
                                } else {
                                    viewModel.selectP2(char)
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = char.displayName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = char.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = char.primaryColor
                                )
                            }
                            
                            // Glowing indicator dot
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(char.primaryColor, CircleShape)
                                    .align(Alignment.TopEnd)
                            )
                        }
                    }
                }
            }

            // Detail Display Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1822)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .border(1.dp, Color(0xFF322C41), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = currentSelected.displayName.uppercase(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = currentSelected.primaryColor
                        )
                        Text(
                            text = currentSelected.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9E94B3),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            text = currentSelected.description,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        // Stats bar charts
                        StatRow(name = "POWER", value = currentSelected.power, max = 10f, color = Color(0xFFFF1744))
                        StatRow(name = "SPEED", value = currentSelected.speed, max = 10f, color = Color(0xFF00E5FF))
                        StatRow(name = "DEFENSE", value = currentSelected.defense, max = 10f, color = Color(0xFF4CAF50))
                        StatRow(name = "SPECIAL", value = currentSelected.specialRating, max = 10f, color = Color(0xFFFFC107))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SKILL: ${currentSelected.specialName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E5FF)
                        )
                        Text(
                            text = "ULTIMATE: ${currentSelected.ultName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF1744)
                        )
                        Text(
                            text = "SHIFT: ${currentSelected.transformName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = currentSelected.secondaryColor
                        )
                    }
                }
            }
        }

        // Battle Trigger Action Button at bottom
        Button(
            onClick = { viewModel.startBattle() },
            shape = CutCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(56.dp)
                .testTag("start_battle_button")
        ) {
            Text(
                text = "ENGAGE COMBAT",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color.White
            )
        }
    }
}

@Composable
fun StatRow(name: String, value: Float, max: Float, color: Color) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B647C))
            Text(text = "${(value * 10).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color(0xFF2C2738))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = value / max)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// --- SCREEN 3: COMBAT ARENA (MAIN GAMEPLAY) ---

@Composable
fun BattleArenaScreen(viewModel: GameViewModel, state: GameUiState, isLandscape: Boolean) {
    if (state.player1 == null || state.player2 == null) return

    val config = LocalContext.current.resources.configuration
    val screenWidth = config.screenWidthDp.dp
    val screenHeight = config.screenHeightDp.dp

    if (isLandscape) {
        // Landscape Mode: Full bleed battle arena canvas
        Box(modifier = Modifier.fillMaxSize()) {
            ArenaCanvasViewport(
                viewModel = viewModel,
                state = state,
                modifier = Modifier.fillMaxSize()
            )

            // Dynamic screen-overlaid HUD
            BattleHudOverlay(viewModel = viewModel, state = state, isLandscape = true)

            // Landscape transparent D-PAD and attack layout overlays
            LandscapeOverlayControls(viewModel = viewModel, state = state)
        }
    } else {
        // Portrait Mode: Clean Mobile Full-Screen Layout with Overlaid Controls
        Box(modifier = Modifier.fillMaxSize()) {
            ArenaCanvasViewport(
                viewModel = viewModel,
                state = state,
                modifier = Modifier.fillMaxSize()
            )

            // Dynamic screen-overlaid HUD
            BattleHudOverlay(viewModel = viewModel, state = state, isLandscape = false)

            // Portrait transparent D-PAD and action overlays directly on top of the main screen
            PortraitOverlayControls(viewModel = viewModel, state = state)
        }
    }

    // Modal Overlays for Pause and Game Over
    if (state.isPaused) {
        PauseMenuOverlay(viewModel = viewModel, state = state)
    }

    if (state.winner != 0) {
        GameOverOverlay(viewModel = viewModel, state = state)
    }
}

@Composable
fun Modifier.shadowCabinet() = this.drawBehind {
    drawRect(
        color = Color.Black.copy(alpha = 0.2f),
        size = size
    )
}

// --- VIEWER: CANVAS ARENA DRAW ENGINE ---

@Composable
fun ArenaCanvasViewport(viewModel: GameViewModel, state: GameUiState, modifier: Modifier = Modifier) {
    val p1 = state.player1 ?: return
    val p2 = state.player2 ?: return

    val shakeFactor = state.screenShakeIntensity
    val offsetShakeX = if (shakeFactor > 0.1f) (Math.random().toFloat() * shakeFactor - shakeFactor / 2) else 0f
    val offsetShakeY = if (shakeFactor > 0.1f) (Math.random().toFloat() * shakeFactor - shakeFactor / 2) else 0f

    BoxWithConstraints(
        modifier = modifier
            .offset(offsetShakeX.dp, offsetShakeY.dp)
            .clip(RectangleShape)
    ) {
        val widthDp = maxWidth
        val heightDp = maxHeight

        // High fidelity arena sunset backdrop drawable
        Image(
            painter = painterResource(id = R.drawable.img_anime_arena_bg_1783242571428),
            contentDescription = "Combat Arena Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Custom canvas draw engine representing fighters, moves, shockwaves
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("combat_canvas")
        ) {
            val scaleX = size.width / viewModel.arenaWidth
            val scaleY = size.height / viewModel.arenaHeight

            // Draw Ground Shadows
            drawShadows(p1, p2, scaleX, scaleY, viewModel.groundY)

            // Draw Particles (Under Players)
            state.particles.forEach { p ->
                if (p.type != ParticleType.LIGHTNING && p.type != ParticleType.BEAM_CHARGE && p.type != ParticleType.SPIKE) {
                    drawGameParticle(p, scaleX, scaleY)
                }
            }

            // Draw Fighters P1 & P2
            drawFighterOnCanvas(p1, scaleX, scaleY)
            drawFighterOnCanvas(p2, scaleX, scaleY)

            // Draw High-Impact Spikes, Laser beams, and Lightning (Over players)
            state.particles.forEach { p ->
                if (p.type == ParticleType.LIGHTNING || p.type == ParticleType.BEAM_CHARGE || p.type == ParticleType.SPIKE) {
                    drawGameParticle(p, scaleX, scaleY)
                }
            }

            // Draw Damage Popups directly on Canvas for high performance
            state.damagePopups.forEach { d ->
                val px = d.x * scaleX
                val py = d.y * scaleY
                val paint = android.graphics.Paint().apply {
                    color = d.color.toArgb()
                    textSize = (if (d.isCritical) 20f else 12f) * scaleY
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                    textAlign = android.graphics.Paint.Align.CENTER
                    // Fast shadow effect for readability
                    setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
                }
                drawContext.canvas.nativeCanvas.drawText(d.text, px, py, paint)
            }
        }
    }
}

private fun DrawScope.drawShadows(p1: Fighter, p2: Fighter, scaleX: Float, scaleY: Float, groundY: Float) {
    // Player 1 shadow
    val shadowWidthP1 = if (p1.isTransformed()) 160f else 60f
    val shadowAlphaP1 = (1f - (groundY - p1.y) / 200f).coerceIn(0.1f, 0.45f)
    drawOval(
        color = Color.Black.copy(alpha = shadowAlphaP1),
        topLeft = Offset((p1.x - shadowWidthP1 / 2) * scaleX, (groundY - 10f) * scaleY),
        size = Size(shadowWidthP1 * scaleX, 15f * scaleY)
    )

    // Player 2 shadow
    val shadowWidthP2 = if (p2.isTransformed()) 160f else 60f
    val shadowAlphaP2 = (1f - (groundY - p2.y) / 200f).coerceIn(0.1f, 0.45f)
    drawOval(
        color = Color.Black.copy(alpha = shadowAlphaP2),
        topLeft = Offset((p2.x - shadowWidthP2 / 2) * scaleX, (groundY - 10f) * scaleY),
        size = Size(shadowWidthP2 * scaleX, 15f * scaleY)
    )
}

private fun DrawScope.drawFighterOnCanvas(f: Fighter, scaleX: Float, scaleY: Float) {
    val charWidth = if (f.isTransformed()) 150f else 55f
    val charHeight = if (f.isTransformed()) 210f else 90f
    val facingDir = f.direction

    withTransform({
        // Scale and translate relative to character center
        translate(left = f.x * scaleX, top = (f.y - charHeight / 2) * scaleY)
        scale(scaleX = facingDir.toFloat(), scaleY = 1.0f, pivot = Offset.Zero)
    }) {
        // Draw character specific sprites vectors
        when (f.type) {
            CharacterType.EREN -> {
                if (f.isTransformed()) {
                    // Attack Titan
                    // Base Dark Titan skin backing
                    drawRect(
                        color = Color(0xFF3E2723),
                        topLeft = Offset(-charWidth / 2, -charHeight / 2),
                        size = Size(charWidth, charHeight)
                    )
                    // Muscle texture backdrop
                    drawRect(
                        color = Color(0xFF8D6E63),
                        topLeft = Offset(-charWidth / 2 + 6f, -charHeight / 2 + 10f),
                        size = Size(charWidth - 12f, charHeight - 20f)
                    )
                    // Muscular fibers details (Chest/Pecs)
                    drawRoundRect(
                        color = Color(0xFFB71C1C),
                        topLeft = Offset(-charWidth * 0.4f, -charHeight * 0.22f),
                        size = Size(charWidth * 0.38f, 38f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = Color(0xFFB71C1C),
                        topLeft = Offset(charWidth * 0.02f, -charHeight * 0.22f),
                        size = Size(charWidth * 0.38f, 38f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Detailed Abs blocks
                    drawRect(Color(0xFF7F0000), topLeft = Offset(-20f, -10f), size = Size(40f, 16f))
                    drawRect(Color(0xFF7F0000), topLeft = Offset(-18f, 12f), size = Size(36f, 16f))
                    drawRect(Color(0xFF7F0000), topLeft = Offset(-16f, 34f), size = Size(32f, 16f))
                    
                    // Muscle vertical cleavage lines
                    drawLine(Color(0xFF1A0000), Offset(0f, -22f), Offset(0f, 55f), strokeWidth = 3f)

                    // Glow Titan eyes
                    drawCircle(
                        color = Color(0xFF00FF66),
                        radius = 7f,
                        center = Offset(20f, -charHeight * 0.35f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5f,
                        center = Offset(20f, -charHeight * 0.35f)
                    )
                    // Wild long dark hair
                    val pathHair = Path().apply {
                        moveTo(-charWidth / 2 - 12f, -charHeight / 2 - 20f)
                        lineTo(charWidth / 2 + 12f, -charHeight / 2 - 20f)
                        lineTo(22f, 25f)
                        lineTo(-32f, 30f)
                        close()
                    }
                    drawPath(pathHair, Color(0xFF2D1500))
                    
                    // Hair details
                    drawCircle(Color(0xFF1A0B00), radius = 24f, center = Offset(-20f, -charHeight / 2))
                    drawCircle(Color(0xFF1A0B00), radius = 24f, center = Offset(20f, -charHeight / 2))
                } else {
                    // Normal Eren Scout
                    // Dark Brown Boots
                    drawRect(Color(0xFF3E2723), topLeft = Offset(-10f, 25f), size = Size(20f, 15f))
                    // Light Brown Trousers
                    drawRect(Color(0xFF8D6E63), topLeft = Offset(-12f, 10f), size = Size(24f, 18f))
                    // Leather harness leg straps
                    drawLine(Color(0xFF2E1C0C), Offset(-12f, 18f), Offset(12f, 18f), strokeWidth = 2f)

                    // Grey/White Striped Inner Shirt
                    drawRect(Color(0xFFEEEEEE), topLeft = Offset(-11f, -22f), size = Size(22f, 32f))
                    drawLine(Color(0xFFB0BEC5), Offset(0f, -22f), Offset(0f, 10f), strokeWidth = 1f)

                    // Detailed Leather Jacket Vest
                    // Left Jacket fold
                    drawRect(Color(0xFF5D4037), topLeft = Offset(-14f, -22f), size = Size(7f, 30f))
                    // Right Jacket fold
                    drawRect(Color(0xFF5D4037), topLeft = Offset(7f, -22f), size = Size(7f, 30f))
                    // Back jacket collar
                    drawRect(Color(0xFF4E342E), topLeft = Offset(-14f, -25f), size = Size(28f, 6f))

                    // Green flowing scout cape
                    val pathCape = Path().apply {
                        moveTo(-14f, -24f)
                        lineTo(-26f, 18f)
                        lineTo(-6f, 4f)
                        close()
                    }
                    drawPath(pathCape, Color(0xFF1B5E20))
                    val pathCapeBack = Path().apply {
                        moveTo(-14f, -25f)
                        lineTo(-28f, 22f)
                        lineTo(0f, 6f)
                        close()
                    }
                    drawPath(pathCapeBack, Color(0xFF2E7D32))
                    // Wings of Freedom design representation
                    drawLine(Color.White, Offset(-20f, -4f), Offset(-15f, 3f), strokeWidth = 2.5f)
                    drawLine(Color(0xFF0D47A1), Offset(-18f, -4f), Offset(-13f, 3f), strokeWidth = 1.5f)

                    // Head Skin
                    drawCircle(Color(0xFFFFD1A9), radius = 10.5f, center = Offset(0f, -31f))
                    // Green Eyes
                    drawCircle(Color(0xFF4CAF50), radius = 2f, center = Offset(5f, -32f))

                    // Hair Bun style
                    drawCircle(Color(0xFF3E2723), radius = 13f, center = Offset(-2f, -33f))
                    drawCircle(Color(0xFF1F1105), radius = 4.5f, center = Offset(-11f, -35f))

                    // Dual Cleaver Sword in hand
                    drawLine(
                        color = Color(0xFFCFD8DC),
                        start = Offset(8f, -4f),
                        end = Offset(32f, -17f),
                        strokeWidth = 2.5f
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(8f, -3f),
                        end = Offset(32f, -16f),
                        strokeWidth = 1f
                    )
                    drawCircle(Color.DarkGray, radius = 2.5f, center = Offset(8f, -4f))
                }
            }

            CharacterType.GOKU -> {
                if (f.isTransformed()) {
                    // Super Saiyan Blue & Ultra Instinct Hybrid (Cyan & Silver details)
                    // Draw outer pulsing energy core aura
                    drawCircle(
                        color = Color(0x2200E5FF),
                        radius = charWidth * 0.65f,
                        center = Offset.Zero
                    )
                    // Tiny floating lightning spikes
                    drawLine(Color.White, Offset(-45f, -40f), Offset(-30f, 10f), strokeWidth = 2f)
                    drawLine(Color(0xFF00E5FF), Offset(40f, -20f), Offset(25f, 30f), strokeWidth = 2.5f)

                    // Torn Orange Pants (detailed shading)
                    drawRect(
                        color = Color(0xFFFF5722),
                        topLeft = Offset(-charWidth * 0.35f, 15f),
                        size = Size(charWidth * 0.7f, 75f)
                    )
                    drawRect(Color(0xFFE64A19), topLeft = Offset(-charWidth * 0.35f + 5f, 30f), size = Size(15f, 40f))
                    
                    // Ripped Blue Obi Sash belt
                    drawRect(
                        color = Color(0xFF0D47A1),
                        topLeft = Offset(-charWidth * 0.38f, 5f),
                        size = Size(charWidth * 0.76f, 11f)
                    )

                    // Muscular bare chest (Skin & abs shading)
                    drawRect(
                        color = Color(0xFFFFCC80),
                        topLeft = Offset(-charWidth * 0.3f, -45f),
                        size = Size(charWidth * 0.6f, 50f)
                    )
                    // Muscular highlights
                    drawRoundRect(
                        color = Color(0xFFE64A19),
                        topLeft = Offset(-25f, -26f),
                        size = Size(50f, 14f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(Color(0xFFE64A19), Offset(0f, -10f), Offset(0f, 10f), strokeWidth = 2f)

                    // Ultra Instinct Silver / SSB Cyan Spiky Hair
                    val pathHairLeft = Path().apply {
                        moveTo(-20f, -50f)
                        lineTo(-65f, -75f)
                        lineTo(-15f, -60f)
                        close()
                    }
                    val pathHairMidL = Path().apply {
                        moveTo(-15f, -55f)
                        lineTo(-35f, -95f)
                        lineTo(0f, -70f)
                        close()
                    }
                    val pathHairMidR = Path().apply {
                        moveTo(0f, -60f)
                        lineTo(35f, -95f)
                        lineTo(15f, -55f)
                        close()
                    }
                    val pathHairRight = Path().apply {
                        moveTo(15f, -50f)
                        lineTo(65f, -70f)
                        lineTo(20f, -40f)
                        close()
                    }
                    drawPath(pathHairLeft, Color(0xFF00E5FF))
                    drawPath(pathHairMidL, Color(0xFFE0F7FA))
                    drawPath(pathHairMidR, Color(0xFFE0F7FA))
                    drawPath(pathHairRight, Color(0xFF00E5FF))
                    drawCircle(Color.White.copy(alpha = 0.5f), radius = 28f, center = Offset(0f, -65f))
                } else {
                    // Goku Normal Form
                    // Orange pants and Gi
                    drawRect(
                        color = Color(0xFFFF5722),
                        topLeft = Offset(-12f, 5f),
                        size = Size(24f, 30f)
                    )
                    // Blue Belt Obi Sash with hanging tail
                    drawRect(Color(0xFF0D47A1), topLeft = Offset(-14f, 1f), size = Size(28f, 5f))
                    drawPath(Path().apply {
                        moveTo(-5f, 6f)
                        lineTo(-12f, 22f)
                        lineTo(-2f, 11f)
                        close()
                    }, Color(0xFF1565C0))

                    // Dark Blue Boots
                    drawRect(Color(0xFF1565C0), topLeft = Offset(-12f, 30f), size = Size(8f, 8f))
                    drawRect(Color(0xFF1565C0), topLeft = Offset(4f, 30f), size = Size(8f, 8f))

                    // Blue undershirt showing at chest
                    drawRect(Color(0xFF1A237E), topLeft = Offset(-10f, -22f), size = Size(20f, 15f))
                    
                    // Orange Gi Vest shoulders
                    drawRect(Color(0xFFFF5722), topLeft = Offset(-14f, -22f), size = Size(6f, 24f))
                    drawRect(Color(0xFFFF5722), topLeft = Offset(8f, -22f), size = Size(6f, 24f))

                    // Skin Face
                    drawCircle(Color(0xFFFFCC80), radius = 10.5f, center = Offset(0f, -30f))

                    // Detailed Spiky Black Hair
                    val pathHair = Path().apply {
                        moveTo(-14f, -30f)
                        lineTo(-26f, -48f)
                        lineTo(-8f, -40f)
                        lineTo(0f, -54f)
                        lineTo(8f, -40f)
                        lineTo(22f, -45f)
                        lineTo(14f, -30f)
                        close()
                    }
                    drawPath(pathHair, Color.Black)
                    
                    // Extra spiky depth layers
                    drawCircle(Color.Black, radius = 9f, center = Offset(-8f, -36f))
                    drawCircle(Color.Black, radius = 9f, center = Offset(8f, -36f))
                    
                    // Blue Wristbands
                    drawRect(Color(0xFF0D47A1), topLeft = Offset(-15f, -4f), size = Size(3f, 8f))
                }
            }

            CharacterType.NARUTO -> {
                if (f.isTransformed()) {
                    // Kurama Link Mode (Golden flare aura)
                    drawCircle(
                        color = Color(0x33FFB300),
                        radius = charWidth * 0.6f,
                        center = Offset.Zero
                    )
                    
                    // Golden-Orange Chakra Torso
                    drawRect(
                        color = Color(0xFFFFD54F),
                        topLeft = Offset(-charWidth * 0.35f, -45f),
                        size = Size(charWidth * 0.7f, 125f)
                    )
                    
                    // Glowing Red demon eyes
                    drawCircle(Color(0xFFFF1744), radius = 5.5f, center = Offset(14f, -60f))

                    // Black Chakra Whisker lines
                    drawLine(Color.Black, Offset(-12f, -18f), Offset(-25f, -21f), strokeWidth = 3f)
                    drawLine(Color.Black, Offset(-12f, -13f), Offset(-28f, -13f), strokeWidth = 3f)

                    // Six Magatama / Seal swirls prints on chest
                    drawCircle(Color.Black, radius = 4f, center = Offset(-18f, -18f))
                    drawCircle(Color.Black, radius = 4f, center = Offset(18f, -18f))
                    drawCircle(Color.Black, radius = 7f, center = Offset(0f, 2f))
                    drawLine(Color.Black, Offset(0f, 2f), Offset(16f, 18f), strokeWidth = 3f)

                    // Golden Flame Chakra Hair
                    val pathHair = Path().apply {
                        moveTo(-30f, -50f)
                        lineTo(-55f, -85f)
                        lineTo(-10f, -70f)
                        lineTo(0f, -95f)
                        lineTo(10f, -70f)
                        lineTo(55f, -85f)
                        lineTo(30f, -50f)
                        close()
                    }
                    drawPath(pathHair, Color(0xFFFF9100))
                } else {
                    // Normal Naruto
                    // Orange Pants with leg bandage
                    drawRect(
                        color = Color(0xFFFF9800),
                        topLeft = Offset(-12f, 5f),
                        size = Size(24f, 30f)
                    )
                    drawRect(Color(0xFFCFD8DC), topLeft = Offset(4f, 13f), size = Size(8f, 6f))

                    // Orange/Black iconic jacket
                    drawRect(
                        color = Color(0xFFFF9800),
                        topLeft = Offset(-13f, -22f),
                        size = Size(26f, 27f)
                    )
                    drawRect(
                        color = Color(0xFF212121),
                        topLeft = Offset(-13f, -22f),
                        size = Size(26f, 9f)
                    )
                    // White zipper trim
                    drawLine(Color.White, Offset(0f, -22f), Offset(0f, 5f), strokeWidth = 1.5f)

                    // Head Skin
                    drawCircle(Color(0xFFFFCC80), radius = 10.5f, center = Offset(0f, -30f))
                    
                    // Whiskers on face
                    drawLine(Color.Black, Offset(-8f, -28f), Offset(-3f, -29f), strokeWidth = 1.2f)
                    drawLine(Color.Black, Offset(-8f, -30f), Offset(-3f, -30f), strokeWidth = 1.2f)
                    drawLine(Color.Black, Offset(3f, -29f), Offset(8f, -28f), strokeWidth = 1.2f)
                    drawLine(Color.Black, Offset(3f, -30f), Offset(8f, -30f), strokeWidth = 1.2f)

                    // Spiky Yellow Hair
                    val pathHair = Path().apply {
                        moveTo(-14f, -32f)
                        lineTo(-24f, -48f)
                        lineTo(-6f, -42f)
                        lineTo(0f, -54f)
                        lineTo(6f, -42f)
                        lineTo(22f, -46f)
                        lineTo(14f, -32f)
                        close()
                    }
                    drawPath(pathHair, Color(0xFFFFEA00))
                    
                    // Blue Headband Bandana with metal plate
                    drawRect(Color(0xFF0D47A1), topLeft = Offset(-10f, -35f), size = Size(20f, 5.5f))
                    drawRect(Color(0xFFCFD8DC), topLeft = Offset(-4f, -35f), size = Size(8f, 4f))
                }
            }

            CharacterType.KAWAKI -> {
                if (f.isTransformed()) {
                    // Karma Stage 2 (Horn, spiky red/black markings)
                    // Slate Vest Body
                    drawRect(
                        color = Color(0xFF37474F),
                        topLeft = Offset(-charWidth / 2 + 12f, -charHeight / 2 + 25f),
                        size = Size(charWidth - 24f, charHeight - 35f)
                    )
                    // Glowing Neon Red Karma Markings crawling
                    drawLine(Color(0xFFFF1744), Offset(-35f, -30f), Offset(20f, 60f), strokeWidth = 3.5f)
                    drawLine(Color(0xFFFF1744), Offset(-35f, -30f), Offset(-60f, 10f), strokeWidth = 4.5f)
                    
                    // Glowing Red Karma Eye
                    drawCircle(Color(0xFFFF1744), radius = 4f, center = Offset(-10f, -73f))

                    // Curved Horn on right side of head
                    val pathHorn = Path().apply {
                        moveTo(5f, -80f)
                        lineTo(32f, -112f)
                        lineTo(18f, -70f)
                        close()
                    }
                    drawPath(pathHorn, Color(0xFF3E2723))

                    // Left mutated Karma Fist
                    drawPath(Path().apply {
                        moveTo(-38f, 0f)
                        lineTo(-68f, 15f)
                        lineTo(-43f, 30f)
                        close()
                    }, Color(0xFF212121))
                    drawCircle(Color(0xFFFF1744), radius = 8f, center = Offset(-58f, 12f))

                    // Black Hair top
                    drawCircle(Color.Black, radius = 28f, center = Offset(-5f, -charHeight / 2 + 10f))
                } else {
                    // Normal Kawaki
                    // Scarf flowing turquoise
                    val pathScarf = Path().apply {
                        moveTo(-10f, -22f)
                        lineTo(-26f, -1f)
                        lineTo(-7f, -11f)
                        close()
                    }
                    drawPath(pathScarf, Color(0xFF00E5FF))

                    // Dark Slate Vest
                    drawRect(
                        color = Color(0xFF37474F),
                        topLeft = Offset(-12f, -22f),
                        size = Size(24f, 32f)
                    )
                    // Beige shirt under
                    drawRect(Color(0xFFD7CCC8), topLeft = Offset(-10f, 10f), size = Size(20f, 15f))
                    // Dark trousers
                    drawRect(Color(0xFF263238), topLeft = Offset(-11f, 25f), size = Size(22f, 15f))

                    // Skin Face
                    drawCircle(Color(0xFFFFCC80), radius = 10f, center = Offset(0f, -30f))

                    // Hair shaved sides blonde, black spiky crown
                    drawCircle(Color(0xFFFFD54F), radius = 12.5f, center = Offset(0f, -32f))
                    drawCircle(Color.Black, radius = 8.5f, center = Offset(0f, -38f))
                }
            }

            CharacterType.LUFFY -> {
                if (f.isTransformed()) {
                    // Gear 5 All-White cartoon sun god
                    // Ethereal floating cloud loops behind shoulders
                    drawCircle(Color(0xEED9F8FB), radius = 28f, center = Offset(-35f, -25f))
                    drawCircle(Color(0xEED9F8FB), radius = 28f, center = Offset(35f, -25f))
                    drawCircle(Color.White, radius = 20f, center = Offset(-35f, -25f))
                    drawCircle(Color.White, radius = 20f, center = Offset(35f, -25f))

                    // Pristine White Muscular Torso & Body
                    drawRect(
                        color = Color(0xFFF5F5F5),
                        topLeft = Offset(-charWidth * 0.3f, -45f),
                        size = Size(charWidth * 0.6f, 115f)
                    )
                    // Soft purple-grey muscle details for 3D depth
                    drawCircle(Color(0xFFE0E0E0), radius = 14f, center = Offset(-11f, -15f))
                    drawCircle(Color(0xFFE0E0E0), radius = 14f, center = Offset(11f, -15f))

                    // White Pants & Yellow Sash sash
                    drawRect(Color(0xFFFFD54F), topLeft = Offset(-charWidth * 0.33f, 30f), size = Size(charWidth * 0.66f, 10f))
                    drawRect(Color(0xFFFAFAFA), topLeft = Offset(-charWidth * 0.32f, 40f), size = Size(charWidth * 0.64f, 45f))

                    // Cloud curly white hair
                    drawCircle(Color.White, radius = 20f, center = Offset(0f, -65f))
                    drawCircle(Color.White, radius = 12f, center = Offset(-16f, -60f))
                    drawCircle(Color.White, radius = 12f, center = Offset(16f, -60f))

                    // Glowing Red cartoon eyes with curly eyebrows
                    drawCircle(Color(0xFFFF1744), radius = 5.5f, center = Offset(13f, -62f))
                    drawLine(Color.White, Offset(9f, -69f), Offset(17f, -67f), strokeWidth = 2.5f)
                } else {
                    // Normal Luffy (Red vest, yellow sash, blue shorts, straw hat)
                    // Red open vest with skin showing and X-Scar
                    drawRect(Color(0xFFD32F2F), topLeft = Offset(-12f, -22f), size = Size(24f, 26f))
                    
                    // Chest opening
                    drawPath(Path().apply {
                        moveTo(-5f, -22f)
                        lineTo(0f, -4f)
                        lineTo(5f, -22f)
                        close()
                    }, Color(0xFFFFCC80))
                    
                    // X-scar on chest
                    drawLine(Color(0xFFD32F2F), Offset(-5f, -17f), Offset(5f, -9f), strokeWidth = 2f)
                    drawLine(Color(0xFFD32F2F), Offset(5f, -17f), Offset(-5f, -9f), strokeWidth = 2f)

                    // Yellow Sash wrap
                    drawRect(Color(0xFFFFEA00), topLeft = Offset(-13f, 4f), size = Size(26f, 6f))

                    // Blue Denim Shorts with fuzzy white cuffs
                    drawRect(Color(0xFF1976D2), topLeft = Offset(-12f, 10f), size = Size(24f, 19f))
                    drawRect(Color.White, topLeft = Offset(-13f, 29f), size = Size(26f, 3f))

                    // Straw Hat and Ribbon
                    drawLine(Color(0xFFFBC02D), Offset(-24f, -35f), Offset(24f, -35f), strokeWidth = 4.5f)
                    drawLine(Color(0xFFD32F2F), Offset(-12f, -38f), Offset(12f, -38f), strokeWidth = 2.5f)
                    
                    val pathHatDome = Path().apply {
                        moveTo(-12f, -38f)
                        quadraticTo(0f, -50f, 12f, -38f)
                        close()
                    }
                    drawPath(pathHatDome, Color(0xFFFBC02D))

                    // Black messy hair
                    drawCircle(Color.Black, radius = 7.5f, center = Offset(0f, -31f))
                }
            }

            CharacterType.ICHIGO -> {
                if (f.isTransformed()) {
                    // Bankai (Sleek black coat with red inner lining)
                    // Pure Black Cloak body
                    drawRect(
                        color = Color(0xFF151515),
                        topLeft = Offset(-charWidth * 0.3f, -45f),
                        size = Size(charWidth * 0.6f, 120f)
                    )
                    
                    // Tattered coat tail flaps (red inside)
                    drawPath(Path().apply {
                        moveTo(-charWidth * 0.28f, 75f)
                        lineTo(-45f, 115f)
                        lineTo(-20f, 75f)
                        close()
                    }, Color(0xFFB71C1C))
                    drawPath(Path().apply {
                        moveTo(charWidth * 0.28f, 75f)
                        lineTo(45f, 115f)
                        lineTo(20f, 75f)
                        close()
                    }, Color(0xFF151515))

                    // Spiky orange hair
                    drawCircle(Color(0xFFFF6D00), radius = 17f, center = Offset(0f, -65f))

                    // Half-hollow mask white/red cover
                    drawRect(Color.White, topLeft = Offset(4f, -68f), size = Size(14f, 18f))
                    drawLine(Color.Red, Offset(6f, -66f), Offset(16f, -56f), strokeWidth = 2f)

                    // Black Tensa Zangetsu sword with red outline aura
                    drawLine(Color(0xFFFF3D00).copy(alpha = 0.5f), Offset(5f, 0f), Offset(85f, 25f), strokeWidth = 10f)
                    drawLine(Color.Black, Offset(5f, 0f), Offset(85f, 25f), strokeWidth = 4f)
                } else {
                    // Normal Ichigo (Black Shinigami robes + giant cleaver)
                    // Black robes
                    drawRect(Color(0xFF212121), topLeft = Offset(-13f, -22f), size = Size(26f, 52f))
                    // White undergarment V-neck
                    drawPath(Path().apply {
                        moveTo(-4f, -22f)
                        lineTo(0f, -8f)
                        lineTo(4f, -22f)
                        close()
                    }, Color.White)

                    // White Obi belt sash
                    drawRect(Color.White, topLeft = Offset(-14f, 2f), size = Size(28f, 6f))

                    // Spiky Orange Hair
                    drawCircle(Color(0xFFFF6D00), radius = 10.5f, center = Offset(0f, -34f))
                    drawCircle(Color(0xFFFFD1A9), radius = 10f, center = Offset(0f, -30f))

                    val pathHair = Path().apply {
                        moveTo(-12f, -34f)
                        lineTo(-22f, -48f)
                        lineTo(-6f, -42f)
                        lineTo(0f, -52f)
                        lineTo(6f, -42f)
                        lineTo(22f, -46f)
                        lineTo(12f, -34f)
                        close()
                    }
                    drawPath(pathHair, Color(0xFFFF6D00))

                    // Giant Cleaver Sword (Zangetsu)
                    val pathSword = Path().apply {
                        moveTo(-3f, -5f)
                        lineTo(-48f, -55f)
                        lineTo(-38f, -60f)
                        lineTo(3f, -5f)
                        close()
                    }
                    drawPath(pathSword, Color.LightGray)
                    drawLine(Color.DarkGray, Offset(-3f, -5f), Offset(-48f, -55f), strokeWidth = 2f)
                    // White wrap cloth trailing off hilt
                    drawLine(Color.White, Offset(3f, -5f), Offset(12f, 4f), strokeWidth = 3f)
                }
            }
        }

        // Draw hit/hurt state overlay flash
        if (f.action == ActionState.HIT_STUN || f.action == ActionState.KNOCKDOWN) {
            drawRect(
                color = Color.Red.copy(alpha = 0.45f),
                topLeft = Offset(-charWidth / 2, -charHeight / 2),
                size = Size(charWidth, charHeight)
            )
        }
    }
}

private fun DrawScope.drawGameParticle(p: Particle, scaleX: Float, scaleY: Float) {
    val alphaColor = p.color.copy(alpha = p.alpha)

    when (p.type) {
        ParticleType.SPARK -> {
            drawCircle(
                color = alphaColor,
                radius = p.size * scaleX,
                center = Offset(p.x * scaleX, p.y * scaleY)
            )
        }
        ParticleType.DUST, ParticleType.STEAM -> {
            drawCircle(
                color = alphaColor,
                radius = p.size * scaleX,
                center = Offset(p.x * scaleX, p.y * scaleY)
            )
        }
        ParticleType.SHOCKWAVE -> {
            drawCircle(
                color = alphaColor,
                radius = p.size * scaleX,
                center = Offset(p.x * scaleX, p.y * scaleY),
                style = Stroke(width = 6f)
            )
        }
        ParticleType.AURA_ORB -> {
            drawCircle(
                color = alphaColor,
                radius = p.size * scaleX,
                center = Offset(p.x * scaleX, p.y * scaleY)
            )
        }
        ParticleType.BOULDER -> {
            // Rotated Boulder block
            withTransform({
                translate(p.x * scaleX, p.y * scaleY)
                rotate(p.rotation)
            }) {
                drawRoundRect(
                    color = alphaColor,
                    topLeft = Offset(-p.size / 2, -p.size / 2),
                    size = Size(p.size, p.size),
                    cornerRadius = CornerRadius(5f, 5f)
                )
            }
        }
        ParticleType.BEAM_CHARGE -> {
            // Laser beam: draw horizontal core with glowing boundaries
            val beamHeight = p.size * scaleY
            drawRect(
                color = p.color.copy(alpha = 0.25f),
                topLeft = Offset(0f, p.y * scaleY - beamHeight / 2),
                size = Size(size.width, beamHeight)
            )
            drawRect(
                color = Color.White.copy(alpha = p.alpha),
                topLeft = Offset(0f, p.y * scaleY - beamHeight / 4),
                size = Size(size.width, beamHeight / 2)
            )
        }
        ParticleType.LIGHTNING -> {
            // Zig zag line
            val points = listOf(
                Offset(p.x * scaleX, 0f),
                Offset((p.x - 30f) * scaleX, size.height * 0.3f),
                Offset((p.x + 35f) * scaleX, size.height * 0.65f),
                Offset(p.x * scaleX, size.height)
            )
            for (i in 0 until points.size - 1) {
                drawLine(
                    color = alphaColor,
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = p.size * scaleX * 0.15f
                )
            }
        }
        ParticleType.SPIKE -> {
            // Triangle spike erupting from ground (extraData holds y delta)
            val path = Path().apply {
                moveTo((p.x - p.size) * scaleX, p.y * scaleY)
                lineTo((p.x + p.size) * scaleX, p.y * scaleY)
                lineTo(p.x * scaleX, (p.y - p.size * 2.2f) * scaleY)
                close()
            }
            drawPath(path, alphaColor)
        }
        ParticleType.ENERGY_VORTEX -> {
            withTransform({
                translate(p.x * scaleX, p.y * scaleY)
                rotate(p.rotation)
            }) {
                // Swirling circle
                drawCircle(
                    color = alphaColor,
                    radius = p.size * scaleX,
                    style = Stroke(width = 8f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = p.alpha),
                    radius = p.size * 0.5f * scaleX,
                    style = Stroke(width = 4f)
                )
            }
        }
    }
}

// --- CONTROLLER: MOBILE HUD OVERLAYS ---

@Composable
fun BattleHudOverlay(viewModel: GameViewModel, state: GameUiState, isLandscape: Boolean) {
    val p1 = state.player1 ?: return
    val p2 = state.player2 ?: return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isLandscape) 18.dp else 10.dp, vertical = if (isLandscape) 12.dp else 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        // Player 1 Plate (Hp bar + Profile)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar symbol
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(p1.type.primaryColor, CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = p1.type.displayName.take(1), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = p1.type.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (p1.isTransformed()) "TITAN" else "NORMAL",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = p1.type.primaryColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Health bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(13.dp)
                    .clip(CutCornerShape(bottomStart = 4.dp, topEnd = 4.dp))
                    .background(Color(0xFF2C2738))
                    .border(1.dp, Color(0xFF413A54), CutCornerShape(bottomStart = 4.dp, topEnd = 4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = p1.hp / p1.maxHp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFF1744), Color(0xFFFF9100))
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            // Special energy bar
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { barIndex ->
                    val barEnergy = (p1.energy - barIndex * 100f).coerceIn(0f, 100f)
                    Box(
                        modifier = Modifier
                            .width(45.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color(0xFF231F2D))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction = barEnergy / 100f)
                                .background(Color(0xFFFFEA00))
                        )
                    }
                }
            }
            
            // Combo Count
            if (p1.comboCount > 1) {
                Text(
                    text = "${p1.comboCount} HITS!",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFFEA00),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Versus Center (Timer)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isLandscape) 48.dp else 36.dp)
                    .background(Color(0xFF1B1822), CircleShape)
                    .border(2.dp, Color(0xFF00E5FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${state.matchTime}",
                    fontSize = if (isLandscape) 18.sp else 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
            }
            Text(
                text = "TIME",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00E5FF)
            )
        }

        // Player 2 Plate
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = p2.type.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (p2.isTransformed()) "TRANSFORMED" else "NORMAL",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = p2.type.primaryColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(p2.type.primaryColor, CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = p2.type.displayName.take(1), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Health bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(13.dp)
                    .clip(CutCornerShape(bottomEnd = 4.dp, topStart = 4.dp))
                    .background(Color(0xFF2C2738))
                    .border(1.dp, Color(0xFF413A54), CutCornerShape(bottomEnd = 4.dp, topStart = 4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(fraction = p2.hp / p2.maxHp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFF9100), Color(0xFFFF1744))
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            // Special energy bar
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { barIndex ->
                    val barEnergy = (p2.energy - barIndex * 100f).coerceIn(0f, 100f)
                    Box(
                        modifier = Modifier
                            .width(45.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color(0xFF231F2D))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction = barEnergy / 100f)
                                .background(Color(0xFFFFEA00))
                        )
                    }
                }
            }

            // Combo Count
            if (p2.comboCount > 1) {
                Text(
                    text = "${p2.comboCount} HITS!",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFFEA00),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

// --- LANDSCAPE SPECIFIC TOUCH OVERLAYS ---

@Composable
fun LandscapeOverlayControls(viewModel: GameViewModel, state: GameUiState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Top right Pause button
        IconButton(
            onClick = { viewModel.togglePause() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
        }

        // Left DPAD (Left, Right, Jump)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(200.dp, 100.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            ControllerTouchButton(
                text = "◄",
                tag = "left_btn",
                onPressedStateChanged = { isPressed -> viewModel.setInputP1("LEFT", isPressed) }
            )
            ControllerTouchButton(
                text = "▲",
                tag = "jump_btn",
                onPressedStateChanged = { isPressed -> viewModel.setInputP1("JUMP", isPressed) }
            )
            ControllerTouchButton(
                text = "►",
                tag = "right_btn",
                onPressedStateChanged = { isPressed -> viewModel.setInputP1("RIGHT", isPressed) }
            )
        }

        // Right Action Buttons (Combo A, Special B, Charge C, Transformation ULT)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .width(180.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Charge Energy
                ControllerHoldButton(
                    text = "CHARGE",
                    color = Color(0xFFFFC107),
                    onPressedStateChanged = { isPressed -> viewModel.setInputP1("CHARGE", isPressed) }
                )
                // Light Attack
                Button(
                    onClick = { viewModel.executeAttackP1() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                    modifier = Modifier.size(54.dp)
                ) {
                    Text("A", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Shift / Transformation ULT
                Button(
                    onClick = { viewModel.executeUltimateP1() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = state.player1?.type?.secondaryColor ?: Color.Gray),
                    modifier = Modifier.size(54.dp)
                ) {
                    Text("ULT", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                }
                // Special Attack
                Button(
                    onClick = { viewModel.executeSpecialP1() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.size(54.dp)
                ) {
                    Text("B", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun PortraitOverlayControls(viewModel: GameViewModel, state: GameUiState) {
    val p1 = state.player1 ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top center Pause button
        IconButton(
            onClick = { viewModel.togglePause() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
        }

        // Left DPAD (Movement) - Diamond Cross layout
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(160.dp)
                .padding(bottom = 12.dp)
        ) {
            // JUMP (▲)
            Box(modifier = Modifier.align(Alignment.TopCenter)) {
                ControllerTouchButton(
                    text = "▲",
                    tag = "portrait_jump",
                    onPressedStateChanged = { isPressed -> viewModel.setInputP1("JUMP", isPressed) }
                )
            }
            // LEFT (◄)
            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                ControllerTouchButton(
                    text = "◄",
                    tag = "portrait_left",
                    onPressedStateChanged = { isPressed -> viewModel.setInputP1("LEFT", isPressed) }
                )
            }
            // RIGHT (►)
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                ControllerTouchButton(
                    text = "►",
                    tag = "portrait_right",
                    onPressedStateChanged = { isPressed -> viewModel.setInputP1("RIGHT", isPressed) }
                )
            }
            // CROUCH (▼)
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                ControllerTouchButton(
                    text = "▼",
                    tag = "portrait_crouch",
                    onPressedStateChanged = { isPressed -> viewModel.setInputP1("CROUCH", isPressed) }
                )
            }
        }

        // Right Action Buttons (Melee A, Range B, Charge C, Ult ULT)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Charge Energy (Hold button)
                ControllerHoldButton(
                    text = "CHARGE",
                    color = Color(0xFFFFC107),
                    onPressedStateChanged = { isPressed -> viewModel.setInputP1("CHARGE", isPressed) }
                )
                // Light Attack A
                Button(
                    onClick = { viewModel.executeAttackP1() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                    modifier = Modifier.size(54.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("A", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Shift / Transformation Ultimate (ULT)
                Button(
                    onClick = { viewModel.executeUltimateP1() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = p1.type.secondaryColor),
                    modifier = Modifier.size(54.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("ULT", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                }
                // Special Attack B
                Button(
                    onClick = { viewModel.executeSpecialP1() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.size(54.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("B", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                }
            }
        }
    }
}

// --- PORTRAIT PORT ARCADE CABINET PANEL DECK ---

@Composable
fun ArcadeCabinetJoystickAndButtonPanel(viewModel: GameViewModel, state: GameUiState) {
    val p1 = state.player1 ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Cabinet top row: Pause & Instruction plates
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.togglePause() },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2738)),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.Pause, contentDescription = "Pause", tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text("PAUSE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Text(
                text = "P1: ${p1.type.displayName.uppercase()}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.LightGray,
                fontFamily = FontFamily.Monospace
            )
        }

        // Dual controls layout inside wood arcade panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Joystick simulation
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Text(
                    text = "D-PAD MOVEMENT",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF6B647C),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Classic cross pattern layout
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ControllerTouchButton(
                        text = "▲",
                        tag = "up_joystick",
                        onPressedStateChanged = { isPressed -> viewModel.setInputP1("JUMP", isPressed) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ControllerTouchButton(
                            text = "◄",
                            tag = "left_joystick",
                            onPressedStateChanged = { isPressed -> viewModel.setInputP1("LEFT", isPressed) }
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color(0xFF262133), CircleShape)
                                .border(1.5.dp, Color(0xFF413A54), CircleShape)
                        )
                        ControllerTouchButton(
                            text = "►",
                            tag = "right_joystick",
                            onPressedStateChanged = { isPressed -> viewModel.setInputP1("RIGHT", isPressed) }
                        )
                    }
                    ControllerTouchButton(
                        text = "▼",
                        tag = "down_joystick",
                        onPressedStateChanged = { isPressed -> viewModel.setInputP1("CROUCH", isPressed) }
                    )
                }
            }

            // Right Arcade illuminated action buttons
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(end = 12.dp)
            ) {
                Text(
                    text = "ACTION SWITCHES",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF6B647C),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Light punch
                        ArcadePushRoundButton(
                            label = "ATTACK",
                            letter = "A",
                            buttonColor = Color(0xFFFF1744),
                            onClick = { viewModel.executeAttackP1() }
                        )
                        
                        // Charge energy
                        ArcadeHoldRoundButton(
                            label = "CHARGE",
                            letter = "C",
                            buttonColor = Color(0xFFFFC107),
                            onPressedStateChanged = { isPressed -> viewModel.setInputP1("CHARGE", isPressed) }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Range special
                        ArcadePushRoundButton(
                            label = "RANGE",
                            letter = "B",
                            buttonColor = Color(0xFF00E5FF),
                            onClick = { viewModel.executeSpecialP1() }
                        )

                        // Transformed / Ultimate finisher
                        val ultColor = p1.type.secondaryColor
                        ArcadePushRoundButton(
                            label = if (p1.isTransformed()) "ULTIMATE" else "SHIFT",
                            letter = "ULT",
                            buttonColor = ultColor,
                            onClick = { viewModel.executeUltimateP1() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArcadePushRoundButton(
    label: String,
    letter: String,
    buttonColor: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .background(buttonColor, CircleShape)
                .border(2.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.LightGray,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun ArcadeHoldRoundButton(
    label: String,
    letter: String,
    buttonColor: Color,
    onPressedStateChanged: (Boolean) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .background(buttonColor, CircleShape)
                .border(2.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            try {
                                onPressedStateChanged(true)
                                awaitRelease()
                            } finally {
                                onPressedStateChanged(false)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.LightGray,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun ControllerTouchButton(text: String, tag: String, onPressedStateChanged: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(Color(0xFF2C2738), CircleShape)
            .border(1.5.dp, Color(0xFF413A54), CircleShape)
            .testTag(tag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        try {
                            onPressedStateChanged(true)
                            awaitRelease()
                        } finally {
                            onPressedStateChanged(false)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ControllerHoldButton(text: String, color: Color, onPressedStateChanged: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .size(70.dp, 54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        try {
                            onPressedStateChanged(true)
                            awaitRelease()
                        } finally {
                            onPressedStateChanged(false)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

// --- DIALOG MODALS: PAUSE & GAME OVER OVERLAYS ---

@Composable
fun PauseMenuOverlay(viewModel: GameViewModel, state: GameUiState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1822)),
            shape = CutCornerShape(12.dp),
            modifier = Modifier
                .width(280.dp)
                .border(2.dp, Color(0xFF00E5FF), CutCornerShape(12.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "COMBAT PAUSED",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Button(
                    onClick = { viewModel.togglePause() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    shape = CutCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text("RESUME", color = Color.Black, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.startBattle() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2738)),
                    shape = CutCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text("RESTART FIGHT", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.selectGameState(GameState.MENU) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                    shape = CutCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text("QUIT TO MENU", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(viewModel: GameViewModel, state: GameUiState) {
    val bannerText = when (state.winner) {
        1 -> "PLAYER 1 VICTORY!"
        2 -> "OPPONENT WINS!"
        else -> "DRAW MATCH!"
    }
    val bannerColor = if (state.winner == 1) Color(0xFF4CAF50) else Color(0xFFFF1744)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1822)),
            shape = CutCornerShape(16.dp),
            modifier = Modifier
                .width(320.dp)
                .border(2.dp, bannerColor, CutCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = bannerText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = bannerColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = "A arena clash has ended. Relive the saga or select another champion.",
                    fontSize = 12.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Button(
                    onClick = { viewModel.startBattle() },
                    colors = ButtonDefaults.buttonColors(containerColor = bannerColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("retry_battle_button")
                ) {
                    Text("RETRY COMBAT", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.selectGameState(GameState.CHARACTER_SELECT) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2738)),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text("SELECT CHARACTER", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.selectGameState(GameState.MENU) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text("MAIN MENU", color = Color.LightGray, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- SCREEN 4: SETTINGS ---

@Composable
fun SettingsScreen(viewModel: GameViewModel, state: GameUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = { viewModel.selectGameState(GameState.MENU) },
                modifier = Modifier.background(Color(0xFF231F2E), CircleShape)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "SETTINGS PANEL",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                modifier = Modifier.padding(start = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Sound Mute Toggle Option
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Synthesized Sound FX", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Enable procedurally generated combat audio", fontSize = 12.sp, color = Color.Gray)
            }
            Switch(
                checked = !state.isMuted,
                onCheckedChange = { viewModel.toggleMute() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF00E5FF),
                    checkedTrackColor = Color(0xFF2E7D32)
                )
            )
        }

        Divider(color = Color(0xFF2C2738), modifier = Modifier.padding(vertical = 16.dp))

        // AI Difficulty Option
        Text("AI Opponent Difficulty", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Modify opponent reactivity and combat smarts", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf("Easy", "Medium", "Hard").forEach { diff ->
                val isSelected = state.aiDifficulty == diff
                val accentColor = when (diff) {
                    "Easy" -> Color(0xFF4CAF50)
                    "Hard" -> Color(0xFFFF1744)
                    else -> Color(0xFFFFC107)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) accentColor else Color(0xFF1B1822))
                        .border(1.dp, if (isSelected) Color.White else Color(0xFF322C41), RoundedCornerShape(8.dp))
                        .clickable { viewModel.setAiDifficulty(diff) }
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = diff.uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else Color.LightGray
                    )
                }
            }
        }
    }
}
