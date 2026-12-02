package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.ImeAction
import com.example.data.model.CustomRoleEntity
import com.example.data.model.DefaultLastMoveCards
import com.example.data.model.PlayerEntity
import com.example.data.model.GameConfigEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

// ==========================================
// 1. DISTRIBUTE SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistributeScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onNavigateToReveal: () -> Unit
) {
    val players by viewModel.players.collectAsState()
    val roles by viewModel.roles.collectAsState()
    var showAssignModalForPlayer by remember { mutableStateOf<PlayerEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("توزیع نقش‌ها", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.randomDistributeRoles {} }) {
                        Text("🎲 تصادفی", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            val allAssigned = players.isNotEmpty() && players.all { it.roleId != null }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Button(
                    onClick = onNavigateToReveal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BronzeGold,
                        disabledContainerColor = BronzeGold.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    enabled = allAssigned
                ) {
                    Text("پایان توزیع ✓", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DarkBg)
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(players) { p ->
                val role = findRoleById(roles, p.roleId)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left-aligned: Edit / Assign button
                        Button(
                            onClick = { showAssignModalForPlayer = p },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceLevel3),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, DarkGreyBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (role != null) "تغییر" else "انتخاب", color = OffWhiteText, fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Middle: Role Display (Center-aligned)
                        Box(
                            modifier = Modifier.weight(1.0f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = role?.let { "${it.icon} ${it.name}" } ?: "بدون نقش",
                                color = if (role != null) BronzeGold else DimMutedText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Right-aligned: Player Name
                        Text(
                            text = p.name,
                            color = OffWhiteText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.5f)
                        )
                    }
                }
            }
        }
    }

    if (showAssignModalForPlayer != null) {
        val p = showAssignModalForPlayer!!
        val teamsMap = listOf("mafia" to "🔴 مافیا", "citizen" to "🟢 شهروند", "independent" to "🔵 مستقل")

        AlertDialog(
            onDismissRequest = { showAssignModalForPlayer = null },
            containerColor = DarkSurface,
            title = { Text("انتخاب نقش برای ${p.name}", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    teamsMap.forEach { (teamKey, teamLabel) ->
                        val teamRoles = roles.filter { it.team == teamKey }
                        if (teamRoles.isNotEmpty()) {
                            item {
                                Text(
                                    text = teamLabel,
                                    color = DimMutedText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            items(teamRoles) { r ->
                                val sel = p.roleId == r.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.manualAssignRole(p.id, r.id)
                                            showAssignModalForPlayer = null
                                        }
                                        .background(
                                            if (sel) BronzeGold.copy(alpha = 0.1f) else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = if (sel) 1.dp else 0.dp,
                                            color = if (sel) BronzeGold else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${r.icon} ${r.name}", color = OffWhiteText, fontSize = 14.sp)
                                    if (sel) {
                                        Text("✓", color = BronzeGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAssignModalForPlayer = null }) {
                    Text("بستن", color = DimMutedText)
                }
            }
        )
    }
}

// ==========================================
// 2. REVEAL CARDS SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevealScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onStartGame: () -> Unit
) {
    val players by viewModel.players.collectAsState()
    val roles by viewModel.roles.collectAsState()
    val revealIdx by viewModel.revealIdx.collectAsState()
    val isRevealed by viewModel.isCardRevealed.collectAsState()

    var showBigStartButton by remember { mutableStateOf(false) }

    if (showBigStartButton) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = {
                    viewModel.startGameMain(onStartGame)
                },
                modifier = Modifier
                    .size(160.dp)
                    .border(4.dp, Color.Black, RoundedCornerShape(24.dp)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BronzeGold
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 12.dp)
            ) {
                Text(
                    text = "شروع",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                    color = Color.Black,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val p = players.getOrNull(revealIdx)
    val role = p?.let { activeP -> findRoleById(roles, activeP.roleId) }

    var inEditMode by remember(p?.id) { mutableStateOf(false) }
    var editedName by remember(p?.id) { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("نمایش کارت", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    Text(
                        text = "${revealIdx + 1} از ${players.size}",
                        color = DimMutedText,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                val isLast = revealIdx >= players.size - 1
                Button(
                    onClick = {
                        if (isLast) {
                            showBigStartButton = true
                        } else {
                            viewModel.nextRevealPlayer(onStartGame)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast) BronzeGold else CrimsonRed,
                        disabledContainerColor = (if (isLast) BronzeGold else CrimsonRed).copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    enabled = isRevealed
                ) {
                    Text(
                        text = if (isLast) "شروع بازی ▶" else "بازیکن بعدی →",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLast) DarkBg else Color.White
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (inEditMode) {
                        if (editedName.trim().isNotEmpty() && p != null) {
                            viewModel.updatePlayerName(p.id, editedName.trim())
                        }
                        inEditMode = false
                    }
                }
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (p != null) {
                if (inEditMode) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        placeholder = { Text(p.name, color = DimMutedText) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText,
                            focusedContainerColor = DarkSurfaceLevel2,
                            unfocusedContainerColor = DarkSurfaceLevel2,
                            focusedIndicatorColor = BronzeGold,
                            unfocusedIndicatorColor = DarkGreyBorder
                        ),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = {
                            if (editedName.trim().isNotEmpty()) {
                                viewModel.updatePlayerName(p.id, editedName.trim())
                            }
                            inEditMode = false
                        }),
                        modifier = Modifier.width(180.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.clickable { 
                            inEditMode = true
                            editedName = ""
                        }
                    ) {
                        Text(
                            text = p.name,
                            color = OffWhiteText,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("✏️", fontSize = 20.sp)
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                AnimatedContent(
                    targetState = isRevealed,
                    transitionSpec = {
                        slideInVertically { h -> h } + fadeIn() togetherWith
                        slideOutVertically { h -> -h } + fadeOut()
                    },
                    label = "cardFlip"
                ) { revealed ->
                    if (!revealed) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(DarkSurface, RoundedCornerShape(16.dp))
                                .border(1.5.dp, DarkGreyBorder, RoundedCornerShape(16.dp))
                                .clickable { viewModel.setCardRevealed(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🎴", fontSize = 64.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "لمس کنید تا کارت نمایش داده شود",
                                    color = DimMutedText,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkSurface, RoundedCornerShape(16.dp))
                                .border(
                                    width = if (p.team == "independent") 3.5.dp else 1.5.dp,
                                    color = if (p.team == "mafia") CrimsonRed else if (p.team == "citizen") EmeraldGreen else Color(0xFFBAB203),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(role?.icon ?: "🎭", fontSize = 72.sp)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = role?.name ?: "شهروند ساده",
                                    color = BronzeGoldBright,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                if (p.team == "independent") {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFF0EB6A), RoundedCornerShape(20.dp))
                                            .border(3.1.dp, Color(0xFFBAB203), RoundedCornerShape(20.dp))
                                            .padding(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "مستقل",
                                            color = Color.Black,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (p.team == "mafia") CrimsonRed.copy(alpha = 0.2f)
                                                else EmeraldGreen.copy(alpha = 0.15f),
                                                RoundedCornerShape(20.dp)
                                            )
                                            .padding(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (p.team == "mafia") "مافیا" else "شهروند",
                                            color = if (p.team == "mafia") CrimsonRed else EmeraldGreen,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = role?.desc ?: "",
                                    color = OffWhiteText,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. DAY MAIN BOARD SCREEN
// ==========================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeablePlayerRow(
    player: PlayerEntity,
    role: CustomRoleEntity?,
    rolesHidden: Boolean,
    namesHidden: Boolean,
    onEliminate: () -> Unit,
    onEdit: () -> Unit,
    onRestore: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onVibrate: () -> Unit,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onStartDrag: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onStopDrag: () -> Unit = {},
    modifier: Modifier = Modifier,
    isGrayedOut: Boolean = false,
    statusSuffix: String? = null,
    hasGun: Boolean = false
) {
    val scope = rememberCoroutineScope()
    var offsetX by remember { mutableFloatStateOf(0f) }
    // Max slide of -240.dp translates to room for 3 buttons
    val maxSlide = (-210).dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxSlidePx = with(density) { maxSlide.toPx() }

    val animatedOffset by androidx.compose.animation.core.animateFloatAsState(targetValue = offsetX, label = "swipe")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 100f else 0f)
            .let { m ->
                if (isDragging) m else m.clip(RoundedCornerShape(10.dp))
            }
            .background(DarkSurfaceLevel2)
            .height(58.dp)
    ) {
        // Underlay: Action buttons on the right side
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Restore (Green) - Only show if player is dead
            if (!player.alive) {
                Button(
                    onClick = {
                        onRestore()
                        offsetX = 0f
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.width(85.dp).fillMaxHeight(0.85f)
                ) {
                    Text("بازگشت", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Edit (Yellow)
            Button(
                onClick = {
                    onEdit()
                    offsetX = 0f
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBAB203)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.width(60.dp).fillMaxHeight(0.85f)
            ) {
                Text("ادیت", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            // Eliminate (Red) - Only show if player is alive
            if (player.alive) {
                Button(
                    onClick = {
                        onEliminate()
                        offsetX = 0f
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.width(60.dp).fillMaxHeight(0.85f)
                ) {
                    Text("حذف", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Foreground player container
        val displayName = if (namesHidden && player.alive) "* * *" else player.name
        
        val state = rememberDraggableState { delta ->
            val newOffset = offsetX + delta
            offsetX = newOffset.coerceIn(maxSlidePx, 0f)
        }

        Row(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(animatedOffset.toInt(), 0) }
                .zIndex(if (isDragging) 100f else 0f)
                .graphicsLayer {
                    translationY = dragOffsetY
                    if (isDragging) {
                        scaleX = 1.08f
                        scaleY = 1.08f
                        shadowElevation = 16.dp.toPx()
                        clip = true
                        shape = RoundedCornerShape(10.dp)
                    }
                }
                .fillMaxWidth()
                .fillMaxHeight()
                .background(
                    if (!player.alive) Color(0xFF161517)
                    else if (hasGun) Color(0xFF332A0F)
                    else if (isGrayedOut) Color(0xFF2C2C30)
                    else DarkSurface
                )
                .border(
                    1.dp,
                    if (!player.alive) CrimsonRed.copy(0.25f)
                    else if (hasGun) BronzeGold
                    else if (isGrayedOut) Color.Gray.copy(0.35f)
                    else if (isDragging) BronzeGold else DarkGreyBorder,
                    RoundedCornerShape(10.dp)
                )
                .draggable(
                    state = state,
                    orientation = Orientation.Horizontal,
                    enabled = !isDragging,
                    onDragStopped = { velocity ->
                        offsetX = if (offsetX < maxSlidePx / 2) maxSlidePx else 0f
                    }
                )
                .clickable(enabled = !isDragging) {
                    if (offsetX != 0f) {
                        offsetX = 0f
                    } else {
                        onVibrate()
                    }
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drag and Reorder handle with vertical drag detection after long press
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .pointerInput(player.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val downEvent = awaitPointerEvent()
                                val down = downEvent.changes.firstOrNull { it.pressed } ?: continue
                                
                                val activePointerId = down.id
                                onVibrate()
                                onStartDrag()
                                
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pointer = event.changes.firstOrNull { it.id == activePointerId }
                                    if (pointer == null || !pointer.pressed) {
                                        break
                                    }
                                    
                                    pointer.consume()
                                    val deltaY = pointer.position.y - pointer.previousPosition.y
                                    onDrag(deltaY)
                                }
                                
                                onStopDrag()
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("☰", color = if (isDragging) CrimsonRed else BronzeGold, fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: Role Display
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (!rolesHidden && role != null) {
                    if (player.team == "independent") {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFF0EB6A), RoundedCornerShape(6.dp))
                                .border(2.5.dp, Color(0xFFBAB203), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${role.icon} ${role.name}",
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Text(
                            text = "${role.icon} ${role.name}",
                            color = if (isGrayedOut) Color(0xFFA9D2D3)
                                    else if (player.team == "mafia") CrimsonRed 
                                    else if (player.team == "citizen") EmeraldGreen 
                                    else AccentBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Text("—", color = DimMutedText, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Name field
            Text(
                text = "$displayName${statusSuffix ?: ""}",
                color = if (player.alive) {
                    if (isGrayedOut) Color(0xFFA9D2D3) else OffWhiteText
                } else DimMutedText.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                textDecoration = if (player.alive) null else TextDecoration.LineThrough,
                modifier = Modifier.weight(1.5f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Far Right: Small badge
            Box(
                modifier = Modifier
                    .background(
                        if (player.alive) EmeraldGreen.copy(0.12f) else CrimsonRed.copy(0.12f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (player.alive) "زنده" else "کشته",
                    color = if (player.alive) EmeraldGreen else CrimsonRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun DayMainScreen(
    viewModel: GameViewModel,
    onNavigateBackToMenu: () -> Unit,
    onNavigateToVote: () -> Unit,
    onNavigateToTimers: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToNightQueue: () -> Unit
) {
    val players by viewModel.players.collectAsState()
    val roles by viewModel.roles.collectAsState()
    val config by viewModel.gameConfig.collectAsState()

    var showInGameAddRoleDialog by remember { mutableStateOf(false) }
    var showNightReportsDialog by remember { mutableStateOf(false) }
    var showEliminateConfirmDialog by remember { mutableStateOf<PlayerEntity?>(null) }
    var editingPlayerNameModel by remember { mutableStateOf<PlayerEntity?>(null) }
    var bombSacrificeTarget by remember { mutableStateOf<Pair<PlayerEntity, PlayerEntity>?>(null) }
    var wireCutTarget by remember { mutableStateOf<Triple<PlayerEntity, String, String>?>(null) }
    val rolesHidden by viewModel.rolesHidden.collectAsState()
    val namesHidden by viewModel.namesHidden.collectAsState()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    
    var draggingPlayerId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var localList by remember { mutableStateOf<List<PlayerEntity>>(emptyList()) }
    var isUpdatingDb by remember { mutableStateOf(false) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val slotHeightPx = with(density) { 66.dp.toPx() }

    val alive = players.filter { it.alive }
    val dead = players.filter { !it.alive }
    val sortedPlayers = alive + dead

    LaunchedEffect(sortedPlayers) {
        if (draggingPlayerId == null) {
            if (isUpdatingDb) {
                val sortedIds = sortedPlayers.map { it.id }
                val localIds = localList.map { it.id }
                if (sortedIds == localIds) {
                    isUpdatingDb = false
                }
            } else {
                localList = sortedPlayers
            }
        }
    }

    // BUGFIX: do not force localList from Room on a fixed 1s delay. That overwrote the
    // user's local ordering mid-drag and caused visible jumps. Only release the guard
    // once Room has actually emitted a list matching our local order.
    LaunchedEffect(isUpdatingDb, sortedPlayers) {
        if (!isUpdatingDb) return@LaunchedEffect
        val sortedIds = sortedPlayers.map { it.id }
        val localIds = localList.map { it.id }
        if (sortedIds == localIds || draggingPlayerId == null) {
            isUpdatingDb = false
            if (draggingPlayerId == null) localList = sortedPlayers
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("☀️ روز ${config.dayNumber}", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBackToMenu) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { showNightReportsDialog = true }) {
                        Text("📋", color = OffWhiteText, fontSize = 16.sp)
                    }
                    IconButton(onClick = { viewModel.setRolesHidden(!rolesHidden) }) {
                        Text("🎭", color = if (rolesHidden) DimMutedText else BronzeGold, fontSize = 16.sp)
                    }
                    IconButton(onClick = { viewModel.setNamesHidden(!namesHidden) }) {
                        Text("👁", color = if (namesHidden) DimMutedText else OffWhiteText, fontSize = 16.sp)
                    }
                    IconButton(onClick = { showInGameAddRoleDialog = true }) {
                        Text("+", color = BronzeGold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Vote Button
                    Button(
                        onClick = onNavigateToVote,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkGreyBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🗳 رای‌گیری", color = OffWhiteText, fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Middle: Night Mode Button (Larger, central, no text)
                    FloatingActionButton(
                        onClick = onNavigateToNightQueue,
                        modifier = Modifier.size(68.dp),
                        containerColor = CrimsonRed,
                        contentColor = Color.White,
                        shape = CircleShape
                    ) {
                        Text("🌙", fontSize = 28.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Right: Timers Button
                    Button(
                        onClick = onNavigateToTimers,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkGreyBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("⏱ تایمرها", color = OffWhiteText, fontSize = 14.sp)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
        ) {
            // Stats Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                StatItem(label = "زنده", value = alive.size.toString(), color = OffWhiteText)
                if (!rolesHidden) {
                    StatItem(label = "مافیا", value = alive.filter { it.team == "mafia" }.size.toString(), color = CrimsonRed)
                    StatItem(label = "شهروند", value = alive.filter { it.team == "citizen" }.size.toString(), color = EmeraldGreen)
                    StatItem(label = "مستقل", value = alive.filter { it.team == "independent" }.size.toString(), color = Color(0xFFBAB203))
                }
            }

            val displayedPlayers = if (localList.isNotEmpty()) localList else sortedPlayers

            val lastRecord = config.getHistory().lastOrNull()
            val isDayOrMorning = config.currentPhase == "day" || config.currentPhase == "morning"
            val isCurrentNightActive = lastRecord != null && lastRecord.night == config.dayNumber - 1 && isDayOrMorning

            val livingGuardian = players.find { it.roleId == "guardian" && it.alive && !it.temporaryRoleModified }

            val activeBombedPlayers = displayedPlayers.filter { p ->
                val bombAct = if (isCurrentNightActive) lastRecord?.actions?.find {
                    (it.roleId == "bomber" || it.action.startsWith("PlantBomb") || it.action == "BombPlant") &&
                    it.targetId == p.id && it.targetId != "skip"
                } else null
                val bombWire = if (bombAct != null) {
                    bombAct.action.substringAfter("PlantBomb:", "").ifEmpty {
                        bombAct.action.substringAfter("BombPlant:", "")
                    }.ifEmpty { "1" }
                } else null
                val isDefused = isCurrentNightActive && (lastRecord?.report?.shielded?.contains(p.id) == true ||
                        lastRecord?.report?.affectedLogMsg?.any { it.contains("خنثی") && it.contains(p.name) } == true)
                p.alive && bombWire != null && !isDefused
            }

            // Players List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeBombedPlayers.isNotEmpty()) {
                    item(key = "active_bombs_banner") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeBombedPlayers.forEach { bombedPlayer ->
                                val bombAct = lastRecord?.actions?.find {
                                    (it.roleId == "bomber" || it.action.startsWith("PlantBomb") || it.action == "BombPlant") &&
                                    it.targetId == bombedPlayer.id && it.targetId != "skip"
                                }
                                val bombWire = bombAct?.action?.substringAfter("PlantBomb:", "")?.ifEmpty {
                                    bombAct.action.substringAfter("BombPlant:", "")
                                }?.ifEmpty { "1" } ?: "1"

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1919)),
                                    border = BorderStroke(1.dp, CrimsonRed),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "💣 بمب فعال روی «${bombedPlayer.name}»",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                "سیم خنثی: $bombWire",
                                                color = BronzeGold,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Guardian Sacrifice Button
                                        if (livingGuardian != null) {
                                            Button(
                                                onClick = {
                                                    bombSacrificeTarget = Pair(livingGuardian, bombedPlayer)
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A5F)),
                                                border = BorderStroke(1.dp, Color(0xFF4A90E2)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    "🛡️ فداکاری محافظ (${livingGuardian.name}) برای نجات ${bombedPlayer.name}",
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }

                                        Text(
                                            "برش سیم توسط ${bombedPlayer.name}:",
                                            color = DimMutedText,
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf("1", "2", "3", "4").forEach { wire ->
                                                Button(
                                                    onClick = {
                                                        wireCutTarget = Triple(bombedPlayer, wire, bombWire)
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                                                    border = BorderStroke(1.dp, DarkGreyBorder),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text("سیم $wire", color = OffWhiteText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(displayedPlayers, key = { it.id }) { player ->
                    val r = findRoleById(roles, player.roleId)
                    val isDraggingThis = draggingPlayerId == player.id
                    
                    val lastRecord = config.getHistory().lastOrNull()
                    val hasCrookAct = config.getHistory().any { record -> record.actions.any { it.action == "RemoveRoleForever" && it.targetId == player.id } }
                    val isStolen = hasCrookAct && !player.roleId.orEmpty().contains("saul", ignoreCase = true)
                    val isRevealedByVote = player.temporaryRoleModified && player.roleId == "jack_sparrow"
                    val isDayOrMorning = config.currentPhase == "day" || config.currentPhase == "morning"
                    val isCurrentNightActive = lastRecord != null && lastRecord.night == config.dayNumber - 1 && isDayOrMorning

                    val isWitched = isCurrentNightActive && lastRecord?.actions?.any { !it.isInherited && it.roleId == "wizard" && it.targetId == player.id && it.targetId != "skip" } == true
                    val isNighted = isCurrentNightActive && lastRecord?.actions?.any { it.roleId == "night_sleep" && it.targetId == player.id && it.targetId != "skip" } == true
                    val gunslingerAct = if (isCurrentNightActive) lastRecord?.actions?.find {
                        (it.action == "GiveBullet" || it.action == "GiveWarBullet" || it.action == "GiveBlankBullet" || it.roleId == "gunslinger") &&
                        it.targetId == player.id && it.targetId != "skip"
                    } else null
                    val hasGun = gunslingerAct != null

                    val bombAct = if (isCurrentNightActive) lastRecord?.actions?.find {
                        (it.roleId == "bomber" || it.action.startsWith("PlantBomb") || it.action == "BombPlant") &&
                        it.targetId == player.id && it.targetId != "skip"
                    } else null
                    val bombWire = if (bombAct != null) {
                        bombAct.action.substringAfter("PlantBomb:", "").ifEmpty {
                            bombAct.action.substringAfter("BombPlant:", "")
                        }.ifEmpty { "1" }
                    } else null
                    val isDefused = isCurrentNightActive && (lastRecord?.report?.shielded?.contains(player.id) == true ||
                            lastRecord?.report?.affectedLogMsg?.any { it.contains("خنثی") && it.contains(player.name) } == true)
                    val hasActiveBomb = bombWire != null && !isDefused

                    val isGrayedOut = isStolen || isWitched || isNighted
                    val isSlaughtered = !player.alive && config.getHistory().any { it.report.sixthSenseSlaughtered.contains(player.id) }
                    val statusSuffix = buildString {
                        if (isSlaughtered) append(" (سلاخی شده)")
                        if (isStolen) append(" (قدرت ربوده شده)")
                        if (isRevealedByVote) append(" (نقش فاش شد)")
                        if (isWitched) append(" (جادو شده)")
                        if (isNighted) append(" (افسون شده)")
                        if (hasGun) {
                            val bulletType = when (gunslingerAct?.action) {
                                "GiveWarBullet" -> "جنگی"
                                "GiveBlankBullet" -> "مشقی"
                                else -> "دارد"
                            }
                            append(" (تیر $bulletType)")
                        }
                        if (hasActiveBomb) {
                            append(" (بمب‌گذاری $bombWire)")
                        }
                    }.ifEmpty { null }

                    SwipeablePlayerRow(
                        modifier = if (isDraggingThis) Modifier else Modifier.animateItem(),
                        player = player,
                        role = r,
                        rolesHidden = rolesHidden,
                        namesHidden = namesHidden,
                        isGrayedOut = isGrayedOut,
                        statusSuffix = statusSuffix,
                        onEliminate = { viewModel.eliminatePlayer(player.id, isVoteElimination = config.currentPhase == "day") },
                        onEdit = { editingPlayerNameModel = player },
                        onRestore = { viewModel.restorePlayer(player.id) },
                        hasGun = hasGun,
                        onMoveUp = {
                            val activeList = displayedPlayers
                            val idx = activeList.indexOfFirst { it.id == player.id }
                            if (idx > 0) {
                                val mutable = activeList.toMutableList()
                                val tmp = mutable[idx]
                                mutable[idx] = mutable[idx - 1]
                                mutable[idx - 1] = tmp
                                localList = mutable
                                // BUGFIX: defer DB write to onStopDrag so Room does not
                                // fight the locally animated list mid-drag.
                            }
                        },
                        onMoveDown = {
                            val activeList = displayedPlayers
                            val idx = activeList.indexOfFirst { it.id == player.id }
                            if (idx != -1 && idx < activeList.size - 1) {
                                val mutable = activeList.toMutableList()
                                val tmp = mutable[idx]
                                mutable[idx] = mutable[idx + 1]
                                mutable[idx + 1] = tmp
                                localList = mutable
                                // BUGFIX: defer DB write to onStopDrag as above.
                            }
                        },
                        onVibrate = { viewModel.vibrate(10) },
                        isDragging = isDraggingThis,
                        dragOffsetY = if (isDraggingThis) dragOffsetY else 0f,
                        onStartDrag = {
                            draggingPlayerId = player.id
                            dragOffsetY = 0f
                        },
                        onDrag = { deltaY ->
                            if (draggingPlayerId == player.id) {
                                dragOffsetY += deltaY
                                val idx = localList.indexOfFirst { it.id == player.id }
                                val layoutInfo = listState.layoutInfo
                                val firstVisible = layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
                                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toInt()

                                // Auto-scroll when the dragged row reaches the viewport edge so it
                                // never gets stuck floating at the top/bottom of a long list.
                                if (dragOffsetY < -slotHeightPx * 0.5f && idx > 0 && idx <= firstVisible + 1) {
                                    scope.launch {
                                        listState.animateScrollToItem(
                                            index = (firstVisible - 1).coerceAtLeast(0),
                                            scrollOffset = 0
                                        )
                                    }
                                } else if (dragOffsetY > slotHeightPx * 0.5f && idx != -1 &&
                                    idx < localList.size - 1 && idx >= lastVisible - 1
                                ) {
                                    scope.launch {
                                        listState.animateScrollToItem(
                                            index = (lastVisible + 1).coerceAtMost(localList.size - 1),
                                            scrollOffset = viewportPx
                                        )
                                    }
                                }

                                if (dragOffsetY > slotHeightPx && idx != -1 && idx < localList.size - 1) {
                                    // Move Down
                                    val mutable = localList.toMutableList()
                                    val tmp = mutable[idx]
                                    mutable[idx] = mutable[idx + 1]
                                    mutable[idx + 1] = tmp
                                    localList = mutable
                                    dragOffsetY -= slotHeightPx
                                    viewModel.vibrate(5)
                                } else if (dragOffsetY < -slotHeightPx && idx > 0) {
                                    // Move Up
                                    val mutable = localList.toMutableList()
                                    val tmp = mutable[idx]
                                    mutable[idx] = mutable[idx - 1]
                                    mutable[idx - 1] = tmp
                                    localList = mutable
                                    dragOffsetY += slotHeightPx
                                    viewModel.vibrate(5)
                                }
                            }
                        },
                        onStopDrag = {
                            scope.launch {
                                androidx.compose.animation.core.animate(
                                    initialValue = dragOffsetY,
                                    targetValue = 0f,
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                    )
                                ) { value, _ ->
                                    dragOffsetY = value
                                }
                                isUpdatingDb = true
                                viewModel.updatePlayersOrder(localList)
                                draggingPlayerId = null
                                dragOffsetY = 0f
                            }
                        }
                    )
                }
            }
        }
    }

    // Persistent Night Actions & Reports History Dialog
    if (showNightReportsDialog) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val history = config.getHistory()
        
        AlertDialog(
            onDismissRequest = { showNightReportsDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📋 تاریخچه گزارش شب‌ها",
                        fontWeight = FontWeight.Bold,
                        color = BronzeGold,
                        fontSize = 16.sp
                    )
                    TextButton(
                        onClick = {
                            val textToCopy = generateReportsText(history, viewModel.players.value, viewModel.roles.value)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Game Night Reports History", textToCopy)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "گزارش کل شب‌ها کپی شد! ✓", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("📋 کپی متن", color = EmeraldGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    if (history.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("📭", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("هنوز هیچ شبی خاتمه نیافته است.", color = DimMutedText, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(history) { record ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceLevel2),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BronzeGold.copy(0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "🌙 گزارش شب ${record.night}:",
                                            color = BronzeGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        
                                        // Killed
                                        if (record.report.killed.isEmpty()) {
                                            Text("• شب آرام و بی حادثه (هیچ بازیکنی کشته نشد)", color = DimMutedText, fontSize = 12.sp)
                                        } else {
                                            record.report.killed.forEach { kid ->
                                                val kp = viewModel.players.value.find { it.id == kid }
                                                val kr = findRoleById(viewModel.roles.value, kp?.roleId)
                                                Text("• 💀 ${kp?.name ?: "نامشخص"} کشته شد (نقش: ${kr?.name ?: "نامشخص"})", color = CrimsonRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Shielded
                                        record.report.shielded.forEach { sid ->
                                            val sp = viewModel.players.value.find { it.id == sid }
                                            Text("• 🛡️ ${sp?.name ?: "نامشخص"} زنده ماند (با دفاع/زره)", color = Color.Yellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        // Converted
                                        record.report.converted.forEach { cid ->
                                            val cp = viewModel.players.value.find { it.id == cid }
                                            Text("• 🧠 ${cp?.name ?: "نامشخص"} تغییر گرایش داد (الحاق به مافیا)", color = BronzeGold, fontSize = 12.sp)
                                        }
                                        
                                        if (record.actions.isNotEmpty()) {
                                            HorizontalDivider(color = DarkGreyBorder.copy(0.3f), thickness = 1.dp)
                                            Text("🔍 جزئیات اقدامات:", color = OffWhiteText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            record.actions.forEach { act ->
                                                val actorP = viewModel.players.value.find { it.id == act.playerId }
                                                val actorRole = findRoleById(viewModel.roles.value, act.roleId)
                                                val targetP = if (act.targetId == "skip") null else viewModel.players.value.find { it.id == act.targetId }
                                                
                                                val roleName = actorRole?.name ?: "نامشخص"
                                                val actorName = actorP?.name ?: "نامشخص"
                                                val targetName = if (act.targetId == "performed") "تمام گورها" else (targetP?.name ?: "عبور")
                                                val actDesc = when (act.action.lowercase()) {
                                                    "kill" -> "اقدام به شلیک به"
                                                    "save" -> "نجات دادنِ"
                                                    "shield" -> "محافظت از"
                                                    "silence", "silent" -> "سکوتِ"
                                                    "inquire", "investigate", "detective", "inquiry" -> "استعلام هویتِ"
                                                    "disable", "block" -> "بلاک کردنِ"
                                                    "convert" -> "مرید کردنِ"
                                                    else -> "انجام حرکت روی"
                                                }
                                                Text(
                                                    text = "  - $roleName ($actorName) $actDesc $targetName",
                                                    color = DimMutedText,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNightReportsDialog = false }) {
                    Text("بستن", color = BronzeGold, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DarkSurface
        )
    }

    // In-game Edit Player Name Dialog
    if (editingPlayerNameModel != null) {
        val editingPlayer = editingPlayerNameModel!!
        var nameInput by remember(editingPlayer.id) { mutableStateOf(editingPlayer.name) }

        AlertDialog(
            onDismissRequest = { editingPlayerNameModel = null },
            containerColor = DarkSurface,
            title = { Text("ویرایش نام بازیکن", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text("نام جدید...", color = DimMutedText) },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText,
                        focusedContainerColor = DarkSurfaceLevel2,
                        unfocusedContainerColor = DarkSurfaceLevel2,
                        focusedIndicatorColor = BronzeGold,
                        unfocusedIndicatorColor = DarkGreyBorder
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.trim().isNotEmpty()) {
                            viewModel.updatePlayerName(editingPlayer.id, nameInput.trim())
                            editingPlayerNameModel = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("ذخیره", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlayerNameModel = null }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    // Single Add In-game Role Dialog
    if (showInGameAddRoleDialog) {
        var newPlayerName by remember { mutableStateOf("") }
        var selectedRoleId by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showInGameAddRoleDialog = false },
            containerColor = DarkSurface,
            title = { Text("افزودن بازیکن و نقش جدید", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomTextField(
                        value = newPlayerName,
                        onValueChange = { newPlayerName = it },
                        label = "نام بازیکن جدید"
                    )

                    Text("یک نقش فرعی یا اصلی انتخاب کنید:", color = DimMutedText, fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .border(1.dp, DarkGreyBorder, RoundedCornerShape(8.dp))
                    ) {
                        LazyColumn {
                            items(roles) { r ->
                                val sel = selectedRoleId == r.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedRoleId = r.id }
                                        .background(if (sel) BronzeGold.copy(0.1f) else Color.Transparent)
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${r.icon} ${r.name}", color = OffWhiteText, fontSize = 13.sp)
                                    if (sel) {
                                        Text("✓", color = BronzeGold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlayerName.trim().isNotEmpty() && selectedRoleId != null) {
                            viewModel.addPlayerWithRole(newPlayerName.trim(), selectedRoleId!!)
                            showInGameAddRoleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("ثبت", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showInGameAddRoleDialog = false }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    // Eliminate Confirm Dialog
    if (showEliminateConfirmDialog != null) {
        val p = showEliminateConfirmDialog!!
        AlertDialog(
            onDismissRequest = { showEliminateConfirmDialog = null },
            containerColor = DarkSurface,
            title = { Text("تأیید حذف بازیکن", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("آیا مطمئن هستید که می‌خواهید بازیکن '${p.name}' را از بازی حذف کنید؟", color = OffWhiteText, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminatePlayer(p.id, isVoteElimination = config.currentPhase == "day")
                        showEliminateConfirmDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("تأیید حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEliminateConfirmDialog = null }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    // Dynamic Win Conditions Popup Dialogs
    val isWinConditionsMet = !config.isWinCancelled && sortedPlayers.isNotEmpty()
    
    if (isWinConditionsMet) {
        val alivePlayers = players.filter { it.alive }
        val mafiaCount = alivePlayers.count { it.team == "mafia" }
        val citizenCount = alivePlayers.count { it.team == "citizen" }
        val independentCount = alivePlayers.count { it.team == "independent" }

        var showWinPopup by remember(mafiaCount, citizenCount, independentCount, config.isWinCancelled) { mutableStateOf(true) }
        
        if (showWinPopup) {
            val (winKind, winName) = evaluateWin(players, roles)
            
            if (winKind != WinKind.NONE) {
                val (titleText, bodyText, popupColor) = when (winKind) {
                    WinKind.MAFIA -> Triple(
                        "🔴 برد مافیا",
                        "تعداد اعضای مافیا به اندازهٔ همهٔ بازیکنان دیگر رسید. مافیا پیروز میدان شد!",
                        CrimsonRed
                    )
                    WinKind.CITIZEN -> Triple(
                        "🟢 برد شهروندان",
                        "تمامی اعضای گروه مافیا حذف شدند و شهر با آرامش و عدالت پیروز شد!",
                        EmeraldGreen
                    )
                    else -> Triple(
                        "🟡 برد مستقل",
                        "شخصیت مستقل ${winName ?: ""} به شرط پیروزی خود رسید و بازی را فتح کرد!",
                        Color(0xFFBAB203)
                    )
                }

                AlertDialog(
                    onDismissRequest = { /* Require choice */ },
                    containerColor = DarkSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(2.dp, popupColor, RoundedCornerShape(16.dp)),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (winKind) { WinKind.MAFIA -> "💀"; WinKind.CITIZEN -> "🎉"; else -> "👑" },
                                fontSize = 24.sp
                            )
                            Text(
                                text = titleText,
                                color = popupColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    },
                    text = {
                        Text(
                            text = bodyText,
                            color = OffWhiteText,
                            fontSize = 14.sp,
                            lineHeight = 22.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.setWinnerScreenActive(true) // sets isWinCancelled = true
                                showWinPopup = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = popupColor),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("ادامه بازی", color = if (winKind == WinKind.INDEPENDENT) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = {
                                viewModel.resetGame()
                                showWinPopup = false
                                onNavigateBackToMenu()
                            },
                            border = BorderStroke(1.dp, DarkGreyBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("بازی جدید", color = OffWhiteText)
                        }
                    }
                )
            }
        }
    }

    if (bombSacrificeTarget != null) {
        val (guardian, target) = bombSacrificeTarget!!
        AlertDialog(
            onDismissRequest = { bombSacrificeTarget = null },
            containerColor = DarkSurface,
            title = {
                Text("🛡️ فداکاری محافظ", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Text(
                    "آیا محافظ (${guardian.name}) خودش را فدای ${target.name} می‌کند؟\n\nدر این صورت بمب خنثی شده، ${target.name} از گزند بمب نجات می‌یابد و محافظ (${guardian.name}) کشته شهر شده و از بازی خارج می‌شود.",
                    color = OffWhiteText,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.defuseBombByGuardian(guardian.id, target.id)
                        bombSacrificeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("تایید فداکاری و خروج محافظ", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bombSacrificeTarget = null }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    if (wireCutTarget != null) {
        val (target, chosenWire, correctWire) = wireCutTarget!!
        AlertDialog(
            onDismissRequest = { wireCutTarget = null },
            containerColor = DarkSurface,
            title = {
                Text("✂️ برش سیم بمب", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                val isCorrect = chosenWire == correctWire
                Text(
                    "آیا بازیکن ${target.name} سیم شماره $chosenWire را قطع می‌کند؟\n\n" +
                            if (isCorrect) "✅ این سیم خنثی‌کننده است و بمب با موفقیت خنثی خواهد شد."
                            else "💥 این سیم نادرست است! بمب منفجر شده و ${target.name} کشته شهر می‌شود.",
                    color = OffWhiteText,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.defuseBombByWire(target.id, chosenWire, correctWire)
                        wireCutTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (chosenWire == correctWire) EmeraldGreen else CrimsonRed
                    )
                ) {
                    Text("تأیید برش سیم", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { wireCutTarget = null }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }
}

// ==========================================
// 4. TIMERS SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimersScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val t1 by viewModel.timer1.collectAsState()
    val t2 by viewModel.timer2.collectAsState()
    val t3 by viewModel.timer3.collectAsState()

    val context = LocalContext.current
    val customSoundUri by viewModel.customSoundUri.collectAsState()

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // ignore
            }
            viewModel.saveCustomSoundUri(uri.toString())
            Toast.makeText(context, "صدای دلخواه تایمر با موفقیت ذخیره شد ✓", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تایمرها", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { audioLauncher.launch("audio/*") },
                containerColor = BronzeGold,
                contentColor = DarkBg,
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(36.dp)
        ) {
            CircularTimerNode(
                timerState = t1,
                label = "",
                onToggle = { viewModel.toggleTimer(1) },
                onReset = { viewModel.resetTimer(1) },
                onScrollAdjust = { delta -> viewModel.adjustTimerValDirect(1, delta) }
            )

            CircularTimerNode(
                timerState = t2,
                label = "",
                onToggle = { viewModel.toggleTimer(2) },
                onReset = { viewModel.resetTimer(2) },
                onScrollAdjust = { delta -> viewModel.adjustTimerValDirect(2, delta) }
            )

            CircularTimerNode(
                timerState = t3,
                label = "",
                onToggle = { viewModel.toggleTimer(3) },
                onReset = { viewModel.resetTimer(3) },
                onScrollAdjust = { delta -> viewModel.adjustTimerValDirect(3, delta) }
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CircularTimerNode(
    timerState: GameViewModel.TimerState,
    label: String,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onScrollAdjust: (Int) -> Unit
) {
    var isAdjusting by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    if (showEditDialog) {
        var inputSeconds by remember { mutableStateOf(timerState.origSeconds.toString()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = DarkSurface,
            title = { Text("تنظیم زمان تایمر (ثانیه)", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
            text = {
                OutlinedTextField(
                    value = inputSeconds,
                    onValueChange = { inputSeconds = it.filter { c -> c.isDigit() } },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = OffWhiteText,
                        unfocusedTextColor = OffWhiteText,
                        focusedContainerColor = DarkSurfaceLevel2,
                        unfocusedContainerColor = DarkSurfaceLevel2,
                        focusedIndicatorColor = BronzeGold,
                        unfocusedIndicatorColor = DarkGreyBorder
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val totalSecs = inputSeconds.toIntOrNull() ?: 0
                        if (totalSecs > 0) {
                            val delta = totalSecs - timerState.origSeconds
                            onScrollAdjust(delta)
                        }
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("ذخیره", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        var dragAccumulator by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(DarkSurface)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { 
                            isAdjusting = true 
                            dragAccumulator = 0f
                        },
                        onDragEnd = { isAdjusting = false },
                        onDragCancel = { isAdjusting = false },
                        onVerticalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                            val threshold = 45f
                            if (dragAccumulator <= -threshold) {
                                onScrollAdjust(1)
                                dragAccumulator = 0f
                            } else if (dragAccumulator >= threshold) {
                                onScrollAdjust(-1)
                                dragAccumulator = 0f
                            }
                        }
                    )
                }
                .combinedClickable(
                    onLongClick = { showEditDialog = true },
                    onClick = { onToggle() }
                ),
            contentAlignment = Alignment.Center
        ) {
            val activeArcColor = if (timerState.isPlaying) CrimsonRed else BronzeGold
            // Drawing the arc
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val progress = if (timerState.origSeconds > 0) timerState.valSeconds.toFloat() / timerState.origSeconds else 1f
                drawArc(
                    color = Color(0xFF24242A),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx())
                )
                drawArc(
                    color = activeArcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Time text
            val minutes = timerState.valSeconds / 60
            val seconds = timerState.valSeconds % 60
            val str = String.format("%d:%02d", minutes, seconds)
            Text(
                text = str,
                color = if (isAdjusting) BronzeGoldBright else OffWhiteText,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Reset Button: Small Round Red with NO text and NO icon
        Button(
            onClick = onReset,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE92424),
                contentColor = Color.Transparent
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(24.dp)
        ) {}
    }
}

// ==========================================
// 5. VOTE SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoteScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val players by viewModel.players.collectAsState()
    val roles by viewModel.roles.collectAsState()
    val config by viewModel.gameConfig.collectAsState()
    val activeVotingRoundKey by viewModel.activeVotingRoundKey.collectAsState()
    val activeVotingPlayerIdx by viewModel.activeVotingPlayerIdx.collectAsState()
    val keypadVoteValue by viewModel.keypadVoteValue.collectAsState()
    val drawnCard by viewModel.drawnLastMoveCard.collectAsState()
    val pulledCardsCount by viewModel.pulledCardsCount.collectAsState()
    var showKeypadModal by remember { mutableStateOf(false) }
    var showLastMoveCardModal by remember { mutableStateOf(false) }

    var showFaceOffDialog by remember { mutableStateOf(false) }
    var faceOffStep by remember { mutableIntStateOf(1) }
    var selectedTargetPlayerId by remember { mutableStateOf<String?>(null) }
    var selectedTargetRoleId by remember { mutableStateOf<String?>(null) }
    var faceOffSuccessMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    var isDiceRolling by remember { mutableStateOf(false) }
    val selectedScenario by viewModel.lastMoveScenario.collectAsState()
    val allCards = remember(config, selectedScenario) {
        DefaultLastMoveCards.deckFor(selectedScenario) +
            (config?.getCustomLastMoveCards() ?: emptyList())
    }
    var rollingCardPreview by remember { mutableStateOf<com.example.data.model.LastMoveCard?>(null) }

    fun rollDiceAndDraw() {
        if (isDiceRolling) return
        if (allCards.isEmpty()) return
        coroutineScope.launch {
            isDiceRolling = true
            viewModel.dismissDrawnLastMoveCard()
            if (allCards.isNotEmpty()) {
                repeat(12) { i ->
                    rollingCardPreview = allCards.random()
                    viewModel.vibrate(20)
                    delay(80L + (i * 20L))
                }
            }
            rollingCardPreview = null
            viewModel.drawLastMoveCard()
            isDiceRolling = false
        }
    }

    val alivePlayers = players.filter { it.alive }

    // Parse past rounds in the entire game
    val allRoundsSet = remember(players) {
        val set = mutableSetOf<String>()
        players.forEach { p ->
            p.getVotesMap().keys.forEach { set.add(it) }
        }
        set.toList().sorted()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("رأی‌گیری", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.startVoteRoundInput()
                        showKeypadModal = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("🗳 ثبت رأی جدید (کیپد)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Button(
                    onClick = {
                        // BUGFIX: Do not clear drawnCardIdsInCycle here; cards must stay unique
                        // across nights. Reset only on an explicit game reset.
                        showLastMoveCardModal = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, DarkGreyBorder),
                    shape = RoundedCornerShape(10.dp),
                    enabled = config.isLastMoveCardEnabled
                ) {
                    Text("🃏 کارت حرکت آخر", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
        ) {
            if (alivePlayers.isEmpty()) {
                Text(
                    "هیچ بازیکن زنده‌ای در بازی نیست",
                    color = DimMutedText,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (allRoundsSet.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkSurface, RoundedCornerShape(8.dp))
                                    .padding(vertical = 10.dp, horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    allRoundsSet.forEachIndexed { i, _ ->
                                        Text(
                                            "دور ${i + 1}",
                                            color = BronzeGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.width(36.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Text("لیست بازیکنان", color = DimMutedText, fontSize = 12.sp)
                            }
                        }
                    }

                    items(alivePlayers) { player ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    allRoundsSet.forEach { roundKey ->
                                        val vCount = player.getVotesMap()[roundKey] ?: 0
                                        val maxInRound = remember(players, roundKey) {
                                            players.maxOfOrNull { it.getVotesMap()[roundKey] ?: 0 } ?: 0
                                        }
                                        val isMax = vCount > 0 && vCount == maxInRound
                                        Text(
                                            text = vCount.toString(),
                                            color = if (isMax) CrimsonRed else if (vCount > 0) OffWhiteText.copy(alpha = 0.6f) else DimMutedText.copy(alpha = 0.4f),
                                            fontWeight = if (isMax) FontWeight.Black else FontWeight.Bold,
                                            fontSize = if (isMax) 18.sp else 14.sp,
                                            modifier = Modifier.width(36.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.width(12.dp))
                                
                                val lastRecord = config?.getHistory()?.lastOrNull()
                                val bombAct = lastRecord?.actions?.find {
                                    (it.roleId == "bomber" || it.action.startsWith("PlantBomb") || it.action == "BombPlant") &&
                                    it.targetId == player.id && it.targetId != "skip"
                                }
                                val bombWire = if (bombAct != null) {
                                    bombAct.action.substringAfter("PlantBomb:", "").ifEmpty {
                                        bombAct.action.substringAfter("BombPlant:", "")
                                    }.ifEmpty { "1" }
                                } else null
                                val isDefused = lastRecord?.report?.shielded?.contains(player.id) == true ||
                                        lastRecord?.report?.affectedLogMsg?.any { it.contains("خنثی") && it.contains(player.name) } == true
                                val bombLabel = if (bombWire != null && !isDefused) " (بمب‌گذاری $bombWire)" else ""

                                Text(
                                    "${player.name}$bombLabel",
                                    color = OffWhiteText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Keypad Vote Input Modal
    if (showKeypadModal) {
        val alive = players.filter { it.alive }
        val p = alive.getOrNull(activeVotingPlayerIdx)
        
        AlertDialog(
            onDismissRequest = { showKeypadModal = false },
            containerColor = DarkSurface,
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = p?.name ?: "رأی‌گیری",
                        color = BronzeGold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "بازیکن ${activeVotingPlayerIdx + 1} از ${alive.size}",
                        color = DimMutedText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(DarkSurfaceLevel2, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = keypadVoteValue,
                            color = BronzeGold,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Keypad grid
                    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until 3) {
                                    val key = keys[r * 3 + c]
                                    Button(
                                        onClick = {
                                            when (key) {
                                                "C" -> viewModel.clearVotesKeypad()
                                                "⌫" -> viewModel.deleteVotesKeypadDigit()
                                                else -> viewModel.editVotesKeypadNumber(key.toInt())
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (key == "C") CrimsonRed.copy(0.2f) else DarkSurfaceLevel3
                                        ),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(key, color = if (key == "C") CrimsonRed else OffWhiteText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.votesKeypadPrevious() },
                        enabled = activeVotingPlayerIdx > 0
                    ) {
                        Text("← قبلی", color = if (activeVotingPlayerIdx > 0) BronzeGold else DimMutedText)
                    }
                    Button(
                        onClick = {
                            viewModel.submitVotesKeypadNext {
                                showKeypadModal = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                    ) {
                        Text(if (activeVotingPlayerIdx >= alive.size - 1) "ثبت ✓" else "ثبت و بعدی →", color = Color.White)
                    }
                }
            }
        )
    }

    // Last Move Card Modal
    if (showLastMoveCardModal) {
        AlertDialog(
            onDismissRequest = { if (!isDiceRolling) showLastMoveCardModal = false },
            containerColor = DarkSurface,
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("سناریو:", color = DimMutedText, fontSize = 11.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Right)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultLastMoveCards.SCENARIOS.forEach { opt ->
                            val selected = selectedScenario == opt.id
                            Text(
                                text = opt.title,
                                color = if (selected) DarkBg else BronzeGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) BronzeGold else DarkSurfaceLevel2)
                                    .clickable(enabled = !isDiceRolling) {
                                        viewModel.setLastMoveScenario(opt.id)
                                        viewModel.dismissDrawnLastMoveCard()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (allCards.isEmpty()) {
                        Text(
                            text = "این سناریو کارت حرکت آخر ندارد",
                            color = DimMutedText,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    } else if (isDiceRolling) {
                        val card = rollingCardPreview
                        if (card != null) {
                            Text(
                                text = "در حال بر زدن کارت‌ها... 🎲⚡",
                                color = BronzeGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = DarkSurfaceLevel2),
                                border = BorderStroke(2.dp, BronzeGold.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = card.title,
                                        color = BronzeGoldBright,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = card.text,
                                        color = OffWhiteText.copy(alpha = 0.7f),
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "🎲",
                                fontSize = 120.sp
                            )
                        }
                    } else if (drawnCard == null) {
                        Text(
                            text = "🎲",
                            fontSize = 120.sp,
                            modifier = Modifier.clickable { rollDiceAndDraw() }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "لمس کنید تا کارت بکشید",
                            color = BronzeGold,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { rollDiceAndDraw() }
                        )
                    } else {
                        val card = drawnCard!!
                        Text(
                            text = "کارت حرکت آخر 🎲",
                            color = DimMutedText,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = card.title,
                            color = BronzeGoldBright,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = card.text,
                            color = OffWhiteText,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        if (card.id == "lm_face_off" || card.id == "l6" || card.title == "فیس آف") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    faceOffStep = 1
                                    selectedTargetPlayerId = null
                                    selectedTargetRoleId = null
                                    showFaceOffDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BronzeGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    "🎭 انتخاب بازیکن و انتقال نقش (فیس آف)",
                                    color = DarkBg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "$pulledCardsCount کل کارت کشیده شده",
                            color = DimMutedText,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { rollDiceAndDraw() },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                        ) {
                            Text("کارت بعدی ⏭", color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLastMoveCardModal = false },
                    enabled = !isDiceRolling
                ) {
                    Text("بستن", color = if (isDiceRolling) DimMutedText else BronzeGold)
                }
            }
        )
    }

    // Face Off Interactive Flow Dialog
    if (showFaceOffDialog) {
        val alivePlayersInGame = players.filter { it.alive }
        val targetPlayer = players.find { it.id == selectedTargetPlayerId }

        val inGameRoles = remember(players, roles) {
            val assignedRoleIds = players.mapNotNull { it.roleId }.toSet()
            val list = roles.filter { it.id in assignedRoleIds }.toMutableList()
            if ("simple_mafia" in assignedRoleIds && list.none { it.id == "simple_mafia" }) {
                list.add(
                    CustomRoleEntity(
                        id = "simple_mafia",
                        name = "مافیای ساده",
                        team = "mafia",
                        icon = "🔴",
                        desc = "عضو ساده مافیا",
                        phase = "night",
                        action = "None",
                        priority = 25,
                        nightOrder = 999,
                        targets = 0,
                        limit = "unlimited",
                        cooldown = 0,
                        immunity = "none"
                    )
                )
            }
            if ("simple_citizen" in assignedRoleIds && list.none { it.id == "simple_citizen" }) {
                list.add(
                    CustomRoleEntity(
                        id = "simple_citizen",
                        name = "شهروند ساده",
                        team = "citizen",
                        icon = "🟢",
                        desc = "عضو ساده شهروندی",
                        phase = "night",
                        action = "None",
                        priority = 0,
                        nightOrder = 999,
                        targets = 0,
                        limit = "unlimited",
                        cooldown = 0,
                        immunity = "none"
                    )
                )
            }
            if (list.isEmpty()) roles.filter { it.countSelected > 0 } else list
        }

        AlertDialog(
            onDismissRequest = { showFaceOffDialog = false },
            containerColor = DarkSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🎭", fontSize = 24.sp)
                    Column {
                        Text(
                            text = if (faceOffStep == 1) "فیس آف: انتخاب بازیکن درون بازی" else "فیس آف: انتخاب نقش جدید",
                            color = BronzeGold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (faceOffStep == 1) "مرحله ۱ از ۲ (چه کسی نقش را می‌گیرد؟)" else "مرحله ۲ از ۲ (چه نقشی به او داده شود؟)",
                            color = DimMutedText,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    if (faceOffStep == 1) {
                        Text(
                            text = "بازیکنی از درون بازی که قرار است با این نقش جدید بازی کند را انتخاب کنید:",
                            color = OffWhiteText.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        if (alivePlayersInGame.isEmpty()) {
                            Text(
                                text = "هیچ بازیکن زنده‌ای در بازی یافت نشد.",
                                color = CrimsonRed,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                items(alivePlayersInGame) { p ->
                                    val isSelected = selectedTargetPlayerId == p.id
                                    val pRole = findRoleById(roles, p.roleId)
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedTargetPlayerId = p.id },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) BronzeGold.copy(alpha = 0.18f) else DarkSurfaceLevel2
                                        ),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) BronzeGold else DarkGreyBorder
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { selectedTargetPlayerId = p.id },
                                                    colors = RadioButtonDefaults.colors(
                                                        selectedColor = BronzeGold,
                                                        unselectedColor = DimMutedText
                                                    )
                                                )
                                                Text(
                                                    text = p.name,
                                                    color = if (isSelected) BronzeGoldBright else OffWhiteText,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Step 2: Choose Role in game
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text(
                                text = "بازیکن مقصد: «${targetPlayer?.name ?: ""}»",
                                color = BronzeGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "نقشی که این بازیکن از این پس با آن بازی می‌کند را مشخص کنید. صاحب قبلی این نقش کشته شده و از بازی خارج خواهد شد:",
                                color = OffWhiteText.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(inGameRoles) { r ->
                                val isSelected = selectedTargetRoleId == r.id
                                val prevHolder = players.find { it.roleId == r.id && it.id != selectedTargetPlayerId && it.alive }
                                    ?: players.find { it.roleId == r.id && it.id != selectedTargetPlayerId }
                                val isSelfRole = targetPlayer?.roleId == r.id

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedTargetRoleId = r.id },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) BronzeGold.copy(alpha = 0.18f) else DarkSurfaceLevel2
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) BronzeGold else DarkGreyBorder
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { selectedTargetRoleId = r.id },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = BronzeGold,
                                                    unselectedColor = DimMutedText
                                                )
                                            )
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(r.icon, fontSize = 16.sp)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = r.name,
                                                        color = if (isSelected) BronzeGoldBright else OffWhiteText,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                if (prevHolder != null) {
                                                    Text(
                                                        text = "صاحب فعلی: ${prevHolder.name} ${if (prevHolder.alive) "⚠️ (کشته می‌شود)" else "(قبلاً کشته‌شده)"}",
                                                        color = if (prevHolder.alive) CrimsonRed else DimMutedText,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (prevHolder.alive) FontWeight.Bold else FontWeight.Normal,
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    )
                                                } else if (isSelfRole) {
                                                    Text(
                                                        text = "نقش فعلی خود بازیکن",
                                                        color = DimMutedText,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            color = when (r.team) {
                                                "mafia" -> CrimsonRed.copy(alpha = 0.2f)
                                                "citizen" -> EmeraldGreen.copy(alpha = 0.2f)
                                                else -> BronzeGold.copy(alpha = 0.2f)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = when (r.team) {
                                                    "mafia" -> "مافیا"
                                                    "citizen" -> "شهروند"
                                                    else -> "مستقل"
                                                },
                                                color = when (r.team) {
                                                    "mafia" -> CrimsonRed
                                                    "citizen" -> EmeraldGreen
                                                    else -> BronzeGold
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (faceOffStep == 1) {
                    Button(
                        onClick = { faceOffStep = 2 },
                        enabled = selectedTargetPlayerId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = BronzeGold)
                    ) {
                        Text("بعدی (انتخاب نقش) ➔", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else {
                    Button(
                        onClick = {
                            val targetId = selectedTargetPlayerId ?: return@Button
                            val roleId = selectedTargetRoleId ?: return@Button
                            viewModel.executeFaceOff(targetId, roleId) { tName, rName ->
                                faceOffSuccessMessage = "نقش «$rName» با موفقیت به «$tName» انتقال یافت. از این پس این بازیکن با نقش $rName بازی می‌کند و صاحب قبلی این نقش حذف و به کشته‌شدگان منتقل شد."
                                showFaceOffDialog = false
                            }
                        },
                        enabled = selectedTargetRoleId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Text("تایید و اعمال فیس آف ✓", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            },
            dismissButton = {
                if (faceOffStep == 1) {
                    TextButton(onClick = { showFaceOffDialog = false }) {
                        Text("انصراف", color = DimMutedText)
                    }
                } else {
                    TextButton(onClick = { faceOffStep = 1 }) {
                        Text("← مرحله قبل", color = BronzeGold)
                    }
                }
            }
        )
    }

    if (faceOffSuccessMessage != null) {
        AlertDialog(
            onDismissRequest = { faceOffSuccessMessage = null },
            containerColor = DarkSurface,
            icon = { Text("🎭", fontSize = 36.sp) },
            title = {
                Text(
                    text = "فیس آف با موفقیت اعمال شد",
                    color = BronzeGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = faceOffSuccessMessage ?: "",
                    color = OffWhiteText,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        faceOffSuccessMessage = null
                        showLastMoveCardModal = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BronzeGold)
                ) {
                    Text("متوجه شدم ✓", color = DarkBg, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// ===== ارزیابی مشترک شرط برد (هم برای پاپ‌آپ روز و هم برای صفحهٔ برد) =====
enum class WinKind { NONE, MAFIA, CITIZEN, INDEPENDENT }

private val SURVIVOR_INDEPENDENT_ROLES = listOf("johnny", "zodiac", "jack_sparrow")

fun evaluateWin(players: List<PlayerEntity>, roles: List<CustomRoleEntity>): Pair<WinKind, String?> {
    val alive = players.filter { it.alive }
    if (alive.isEmpty()) return WinKind.NONE to null
    val mafia = alive.count { it.team == "mafia" }
    val citizen = alive.count { it.team == "citizen" }
    val independents = alive.filter { it.team == "independent" }
    val survivors = independents.filter { it.roleId in SURVIVOR_INDEPENDENT_ROLES }

    // مستقل بازمانده‌محور (جانی، زودیاک، جک اسپارو) با رسیدن به فینال سه نفره برنده است
    if (alive.size <= 3 && survivors.isNotEmpty()) {
        val winner = survivors.first()
        return WinKind.INDEPENDENT to (findRoleById(roles, winner.roleId)?.name ?: "مستقل")
    }
    // مافیا با رسیدن به پریتی (برابری تعداد با همهٔ بازیکنان دیگر) برنده است
    if (mafia > 0 && mafia >= alive.size - mafia) return WinKind.MAFIA to null
    // شهروندان فقط وقتی برنده‌اند که مافیا نابود شده و مستقل بازمانده‌محور زنده نمانده باشد
    if (mafia == 0 && citizen > 0 && survivors.isEmpty()) return WinKind.CITIZEN to null
    // فقط مستقل‌های غیر بازمانده‌محور (نوستراداموس، شرلوک) باقی مانده‌اند
    if (mafia == 0 && citizen == 0 && independents.isNotEmpty()) {
        val winner = independents.first()
        return WinKind.INDEPENDENT to (findRoleById(roles, winner.roleId)?.name ?: "مستقل")
    }
    return WinKind.NONE to null
}

fun findRoleById(roles: List<CustomRoleEntity>, roleId: String?): CustomRoleEntity? {
    if (roleId == null) return null
    if (roleId == "simple_mafia") {
        return CustomRoleEntity(
            id = "simple_mafia",
            name = "مافیای ساده",
            team = "mafia",
            icon = "🔴",
            desc = "عضو گروه مافیا: عاری از توانایی شبانه خاص؛ تکیه‌گاه او شلیک شب دسته جمعی و نفوذ روز است.",
            phase = "none",
            action = "None",
            priority = 0,
            nightOrder = 999,
            targets = 0,
            limit = "unlimited",
            cooldown = 0,
            immunity = "none"
        )
    }
    return roles.find { it.id == roleId }
}

fun wasMistressKilledPreviousNightOrDay(players: List<PlayerEntity>, history: List<com.example.data.model.NightReportRecord>, currentNightNumber: Int): Boolean {
    val mistress = players.firstOrNull { it.roleId == "mistress" } ?: return false
    if (mistress.alive) return false

    // 1. Did she die in the night X-1?
    val lastNightRecord = history.firstOrNull { it.night == currentNightNumber - 1 }
    val diedPreviousNight = lastNightRecord?.report?.killed?.contains(mistress.id) == true

    // 2. Did she die during the previous day?
    // If she is dead entering night X, but she didn't die in any night, she died in Day X-1.
    val diedInSomeNight = history.any { it.report?.killed?.contains(mistress.id) == true }
    val diedPreviousDay = !diedInSomeNight

    return diedPreviousNight || diedPreviousDay
}

fun getPlayerActionsCount(config: GameConfigEntity, playerId: String, limitType: String, isReceivedActionStep: Boolean = false): Pair<Int, Int> {
    var spent = 0
    config.getHistory().forEach { record ->
        val executedInThisNight = record.actions.any { act ->
            act.playerId == playerId &&
            act.targetId != "skip" &&
            !act.isReceivedAction &&
            !act.isInherited
        }
        if (executedInThisNight) {
            spent++
        }
    }
    
    if (limitType == "unlimited") {
        return Pair(spent, -999)
    }
    
    val limit = when (limitType) {
        "once_per_game" -> 1
        "twice_per_game" -> 2
        else -> 3
    }
    
    val remaining = maxOf(0, limit - spent)
    return Pair(spent, remaining)
}

fun translateActionToPersian(action: String): String {
    val cleanAction = if (action.startsWith("PredictSide:")) "predictside"
        else if (action.startsWith("PlantBomb:")) "plantbomb"
        else if (action.startsWith("GuessRoleKill:")) "guessrolekill"
        else if (action.startsWith("NatoGuess:")) "guessrolekill"
        else action.lowercase()
    return when (cleanAction) {
        "kill", "shoot" -> "اقدام به شلیک به"
        "sherlocktakerole", "sherlocksteal", "sherlockslaughter", "takerole" -> "تصاحب هویت و سلاخیِ"
        "sixthsensekill" -> "سلاخی حس ششم روی"
        "evennightshoot" -> "شلیک شب زوج به"
        "fatalshoot" -> "شلیک مرگبار به"
        "guessrolekill", "natoguess" -> "عملیات ناتویی و حدس نقش برایِ"
        "save", "heal" -> "نجات دادنِ"
        "shield", "protect" -> "محافظت کردن از"
        "silence", "silent" -> "سایلنت/سکوتِ"
        "inquire", "investigate", "detective", "inquiry" -> "استعلام هویتِ"
        "disable", "block", "disableability", "disablecitizenability", "blockability" -> "بستن قابلیتِ"
        "convert", "convertcitizen", "saulconvert", "convertcitizentomafia", "convertsimplecitizentomafia" -> "معامله و خریداری (تبدیل به مافیا) برایِ"
        "reflectaction" -> "منحرف کردن حرکتِ"
        "removeroleforever" -> "ربودن قدرت‌هایِ"
        "givebullet" -> "اهدا تفنگ به"
        "delayeddeath" -> "مرگ تأخیریِ"
        "blocked" -> "مسدود کردن اکشنِ"
        "revealdeadteams" -> "استعلام گورکنی از"
        "limitexceeded" -> "بی‌اثر (به دلیل اتمام تعداد قابلیت‌ها)"
        "predictalignment", "nostradamuspredict", "predictside" -> "پیشگویی سایدِ"
        "accusemafia" -> "افشاگری مافیا رویِ"
        "curse" -> "طلسم کردنِ"
        "revive", "constantinerevive" -> "احیای دوبارهِ"
        "interrogate", "investigatorinterrogate", "oceaninterrogate" -> "تعیین برای بازپرسی/استعلامِ"
        "plantbomb", "bombplant" -> "کارگذاری بمب رویِ"
        "shieldagainstbomb", "guardianshield" -> "سپر محافظ ضد بمب رویِ"
        "connect", "researcherconnect" -> "اتصال زنجیره به"
        "fakeinquiry", "shayyaddistort" -> "جعل استعلام کارآگاه برایِ"
        else -> "انجام حرکت (${action}) روی"
    }
}

fun generateReportsText(history: List<com.example.data.model.NightReportRecord>, players: List<PlayerEntity>, roles: List<CustomRoleEntity>): String {
    if (history.isEmpty()) return "هیچ گزارش شبانه‌ای هنوز ثبت نشده است."
    
    val sb = java.lang.StringBuilder()
    history.forEach { record ->
        sb.append("📋 --- گزارش شب ${record.night} ---\n")
        
        // Killed
        if (record.report.killed.isEmpty()) {
            sb.append("• شب آرام و بی حادثه (هیچ بازیکنی کشته نشد)\n")
        } else {
            record.report.killed.forEach { kid ->
                val kp = players.find { it.id == kid }
                val kr = findRoleById(roles, kp?.roleId)
                val isSlaughtered = record.report.sixthSenseSlaughtered.contains(kid)
                if (isSlaughtered) {
                    sb.append("• 🔪 ${kp?.name ?: "نامشخص"} سلاخی شد (غیرقابل احیا یا نجات)\n")
                } else {
                    sb.append("• 💀 ${kp?.name ?: "نامشخص"} (نقش: ${kr?.name ?: "نامشخص"}) کشته شد\n")
                }
            }
        }
        
        // Shielded
        if (record.report.shielded.isNotEmpty()) {
            record.report.shielded.forEach { sid ->
                val sp = players.find { it.id == sid }
                sb.append("• 🛡️ ${sp?.name ?: "نامشخص"} جان سالم به در برد (با دفاع فیزیکی)\n")
            }
        }
        
        // Converted
        if (record.report.converted.isNotEmpty()) {
            record.report.converted.forEach { cid ->
                val cp = players.find { it.id == cid }
                sb.append("• 🧠 ${cp?.name ?: "نامشخص"} تغییر گرایش داد و به مافیا پیوست\n")
            }
        }
        
        // Actions
        if (record.actions.isNotEmpty()) {
            sb.append("\n🔍 جزئیات اقدامات:\n")
            record.actions.forEach { act ->
                val actorP = players.find { it.id == act.playerId }
                val actorRole = findRoleById(roles, act.roleId)
                val targetP = if (act.targetId == "skip") null else players.find { it.id == act.targetId }
                
                val actorName = actorP?.name ?: "نامشخص"
                val roleName = actorRole?.name ?: "نامشخص"
                val targetName = if (act.targetId == "performed") "تمام گورها" else (targetP?.name ?: "هیچ‌کدام")
                
                val actDesc = translateActionToPersian(act.action)
                val inheritedTag = if (act.isInherited) " (ارثی)" else ""
                sb.append("  - ${actorName} (نقش: ${roleName}) → اکت: ${actDesc}${inheritedTag} | هدف: ${targetName}\n")
            }
        }
        sb.append("\n")
    }
    return sb.toString()
}

// ==========================================
// 6. NIGHT QUEUE SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NightQueueScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onStartActions: () -> Unit
) {
    val qList = remember(viewModel.players.value, viewModel.roles.value, viewModel.gameConfig.value) {
        viewModel.buildNightQueue()
    }
    val config by viewModel.gameConfig.collectAsState()
    val qIdx by viewModel.nightQueueIdx.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🌑 شب ${config.dayNumber}", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Button(
                    onClick = onStartActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BronzeGold),
                    shape = RoundedCornerShape(10.dp),
                    enabled = qList.isNotEmpty()
                ) {
                    Text("شروع اکشن‌های شب ←", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DarkBg)
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
        ) {
            if (qList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("🌙", fontSize = 56.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("شب آرام", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("هیچ نقشی با اکشن شبانه در بازی وجود ندارد.", color = DimMutedText, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text("مراحل صف اکشن شب:", color = DimMutedText, fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    itemsIndexed(qList) { index, q ->
                        val p = viewModel.players.value.find { it.id == q.playerId }
                        val r = findRoleById(viewModel.roles.value, q.roleId)
                        val inherited = q.isInherited
                        val receives = q.isReceivedAction
                        val recRole = q.receivedRoleId?.let { id -> findRoleById(viewModel.roles.value, id) }

                        val isDead = p?.alive == false
                        val teamColor = if (r?.team == "mafia") CrimsonRed else if (r?.team == "citizen") EmeraldGreen else Color(0xFFBAB203)
                        val teamLabelName = if (receives && recRole != null) "${r?.name ?: "نقش"} (${recRole.name})" else r?.name ?: "نقش"
                        val displayRoleName = teamLabelName
                        val pName = p?.name ?: ""
                        val displayPName = if (isDead) "$pName (حذف شده)" else pName
                        val actionDesc = if (isDead) "حذف شده - بدون اقدام" else (if (inherited) "شات ارثی" else if (receives) "کپی: ${recRole?.name}" else r?.action ?: "")

                        val (spent, remaining) = if (p != null && r != null) {
                            getPlayerActionsCount(config ?: GameConfigEntity(), p.id, r.limit)
                        } else {
                            Pair(-1, -1)
                        }

                        val isActive = index == qIdx

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer(alpha = if (isDead) 0.55f else 1f)
                                .padding(vertical = if (isActive) 6.dp else 0.dp)
                                .border(
                                    width = if (isActive) 3.5.dp else {
                                        if (r?.team == "independent") 2.5.dp else 1.5.dp
                                    },
                                    color = if (isActive) BronzeGold else teamColor,
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive) DarkSurfaceLevel2 else DarkSurface
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (isActive) 16.dp else 12.dp)
                            ) {
                                // Action counts on the left side
                                if (spent != -1 && !isDead) {
                                    Row(
                                        modifier = Modifier.align(Alignment.CenterStart),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = spent.toString(),
                                            color = CrimsonRed,
                                            textDecoration = TextDecoration.LineThrough,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (isActive) 16.sp else 14.sp
                                        )
                                        Text(
                                            text = "/",
                                            color = DimMutedText,
                                            fontSize = if (isActive) 14.sp else 12.sp
                                        )
                                        Text(
                                            text = if (remaining == -999) "بی‌نهایت" else remaining.toString(),
                                            color = EmeraldGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (remaining == -999) 11.sp else (if (isActive) 16.sp else 14.sp)
                                        )
                                    }
                                } else if (isDead) {
                                    Text(
                                        text = "❌ لغو",
                                        color = CrimsonRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.align(Alignment.CenterStart)
                                    )
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (r?.team == "independent") {
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFFF0EB6A), RoundedCornerShape(8.dp))
                                                .border(3.1.dp, Color(0xFFBAB203), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = displayRoleName,
                                                color = Color.Black,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = displayRoleName,
                                            color = teamColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "$displayPName • $actionDesc",
                                        color = if (isActive) OffWhiteText else DimMutedText,
                                        fontSize = if (isActive) 15.sp else 13.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Text(
                                    text = r?.icon ?: "🎭",
                                    fontSize = if (isActive) 28.sp else 20.sp,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 7. NIGHT ACTION SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NightActionScreen(
    viewModel: GameViewModel,
    onProgress: () -> Unit
) {
    val qList = remember(viewModel.players.value, viewModel.roles.value, viewModel.gameConfig.value) {
        viewModel.buildNightQueue()
    }
    val qIdx by viewModel.nightQueueIdx.collectAsState()
    val targetSelectedId by viewModel.selectedNightTargetId.collectAsState()
    val roles by viewModel.roles.collectAsState()
    val config by viewModel.gameConfig.collectAsState()

    val q = qList.getOrNull(qIdx)
    val r = findRoleById(viewModel.roles.value, q?.roleId)
    val p = viewModel.players.value.find { it.id == q?.playerId }
    val received = q?.isReceivedAction == true
    val recRole = q?.receivedRoleId?.let { id -> findRoleById(viewModel.roles.value, id) }
    // Inherited shot = plain Kill for every receiver role, including kingKiller.
    val activeRoleId = if (q?.isInherited == true) "godfather"
                       else if (q?.isReceivedAction == true) q.receivedRoleId
                       else q?.roleId

    val lockingAction = remember(config.nightActionsJson, p) {
        val actions = config.getNightActions()
        if (p == null) null else actions.find { act ->
            // Inherited shot = plain kill, so it never locks the target's ability.
            !act.isInherited && act.targetId == p.id && act.targetId != "skip" && (
                act.roleId in listOf("illusionist", "matador", "wizard") ||
                act.action.lowercase() in listOf("disablecitizenability", "blockability", "block", "disableability", "disable")
            )
        }
    }
    val isLockedByIllusionist = lockingAction != null
    val blockerName = when (lockingAction?.roleId) {
        "matador" -> "ماتادور"
        "illusionist" -> "شعبده‌باز"
        "wizard" -> "جادوگر"
        else -> "قفل‌کننده نقش"
    }
    val blockerIcon = when (lockingAction?.roleId) {
        "matador" -> "🎭"
        "illusionist" -> "🎩"
        "wizard" -> "🧙‍♂️"
        else -> "🔒"
    }

    val previousNightTargetId = remember(config.historyJson, activeRoleId, p) {
        if (activeRoleId in listOf("matador", "illusionist")) {
            val lastRecord = config.getHistory().lastOrNull()
            lastRecord?.actions?.find { act ->
                !act.isInherited && act.playerId == p?.id && (act.roleId == activeRoleId || act.action in listOf("BlockAbility", "DisableCitizenAbility")) && act.targetId != "skip"
            }?.targetId
        } else null
    }

    LaunchedEffect(isLockedByIllusionist, qIdx) {
        if (isLockedByIllusionist) {
            viewModel.selectNightTarget("skip")
        }
    }

    LaunchedEffect(activeRoleId, qIdx) {
        if (activeRoleId == "grave_digger" && viewModel.selectedNightTargetId.value == null) {
            viewModel.selectNightTarget("skip")
        }
        if (activeRoleId == "saul_goodman" && viewModel.selectedNightTargetId.value == null) {
            val deadMafiaExists = viewModel.players.value.any { it.team == "mafia" && !it.alive && it.id != p?.id } ||
                    config.getHistory().any { record -> record.report.killed.any { kid -> viewModel.players.value.find { pl -> pl.id == kid }?.team == "mafia" } }
            if (!deadMafiaExists) {
                viewModel.selectNightTarget("skip")
            }
        }
    }

    val hashashMode by viewModel.hashashActionMode.collectAsState()
    val isSixthSenseActive by viewModel.sixthSenseActive.collectAsState()
    val activeActionLabel = if (q?.isInherited == true) (if (isSixthSenseActive) "SixthSenseKill" else "Kill") else {
        if (activeRoleId == "hashash") {
            hashashMode
        } else if (activeRoleId == "godfather" && isSixthSenseActive) {
            "SixthSenseKill"
        } else {
            recRole?.action ?: r?.action ?: "Kill"
        }
    }
    val activeActionLabelPersian = when (activeActionLabel.lowercase()) {
        "kill", "shoot" -> "شلیک"
        "sherlocktakerole", "sherlocksteal", "sherlockslaughter", "takerole" -> "تصاحب هویت و سلاخی"
        "sixthsensekill" -> "سلاخی حس ششم"
        "evennightshoot" -> "شلیک شب زوج"
        "fatalshoot" -> "شلیک مرگبار"
        "guessrolekill", "natoguess" -> "عملیات ناتویی (حدس نقش)"
        "save", "heal" -> "نجات"
        "shield", "protect" -> "محافظت"
        "silence", "silent" -> "سایلنت"
        "inquire", "investigate", "detective", "inquiry" -> "استعلام هویت"
        "disable", "block", "disableability", "disablecitizenability", "blockability" -> "بستن قابلیت (قفل نقش)"
        "convert", "convertcitizen", "saulconvert", "convertcitizentomafia", "convertsimplecitizentomafia" -> "معامله و خریداری"
        "reflectaction" -> "منحرف کردن حرکت"
        "removeroleforever" -> "ربودن قدرت"
        "givebullet" -> "اهدا تفنگ"
        "delayeddeath" -> "مرگ تأخیری"
        "connect", "researcherconnect" -> "اتصال زنجیره به"
        "interrogate", "investigatorinterrogate", "oceaninterrogate" -> "تعیین برای بازپرسی/استعلام"
        "revealteam", "revealdetteam", "investigateteam" -> "استعلام هویت"
        "predictalignment", "nostradamuspredict", "predictside" -> "پیشگویی ۳ بازیکن"
        "accusemafia" -> "افشاگری مافیا"
        "curse" -> "طلسم"
        "revive", "constantinerevive" -> "احیا بازیکن از رفتگان"
        "plantbomb", "bombplant" -> "کارگذاری بمب"
        "shieldagainstbomb", "guardianshield" -> "سپر ضد بمب"
        "fakeinquiry", "shayyaddistort" -> "جعل استعلام کارآگاه"
        else -> activeActionLabel
    }
    val isConstantine = activeRoleId == "constantine"
    val isNatoOrKingKiller = activeRoleId in listOf("nato", "king_killer")
    val natoGuessedRole by viewModel.natoGuessedRoleId.collectAsState()
    val allAlive = if (isConstantine) viewModel.players.value.filter { !it.alive } else viewModel.players.value.filter { it.alive }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("اکشن‌های شب", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.previousNightStep() }) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    Text(
                        "${qIdx + 1} از ${qList.size}",
                        color = DimMutedText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                val isButtonEnabled = when {
                    p?.alive == false -> true
                    activeRoleId == "investigator" -> targetSelectedId == "skip" || (targetSelectedId != null && targetSelectedId!!.split(",").size == 2)
                    activeRoleId == "nostradamus" -> targetSelectedId == "skip" || (targetSelectedId != null && targetSelectedId!!.split(",").size == 3)
                    isNatoOrKingKiller -> targetSelectedId == "skip" || (targetSelectedId != null && natoGuessedRole != null)
                    else -> targetSelectedId != null
                }

                Button(
                    onClick = {
                        viewModel.submitNightActionStep(onProgress)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BronzeGold,
                        disabledContainerColor = BronzeGold.copy(0.4f)
                    ),
                    enabled = isButtonEnabled
                ) {
                    Text(
                        text = if (isLockedByIllusionist) {
                            if (qIdx >= qList.size - 1) "ثبت قفل نقش و پایان شب ✓" else "ثبت قفل نقش و مرحله بعد →"
                        } else {
                            if (qIdx >= qList.size - 1) "ثبت و پایان شب ✓" else "ثبت و مرحله بعدی →"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkBg
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
        ) {
            if (p?.alive == false) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .background(CrimsonRed.copy(0.15f), RoundedCornerShape(12.dp))
                        .border(1.5.dp, CrimsonRed, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "⚠️ بازیکن حذف شده است",
                            color = CrimsonRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "این بازیکن در طول بازی حذف شده است و اکشن شبانه‌ای ندارد. لطفاً دکمه ثبت را جهت عبور بزنید.",
                            color = OffWhiteText,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Detective Result Banner for GM
            if (activeRoleId == "detective" && targetSelectedId != null && targetSelectedId != "skip") {
                val targetP = viewModel.players.value.find { it.id == targetSelectedId }
                val shayyadAction = viewModel.gameConfig.value?.getNightActions()?.find {
                    (it.roleId == "shayyad" || it.action in listOf("FakeInquiry", "ShayyadDistort")) && it.targetId != "skip"
                }
                val isDistortedByShayyad = shayyadAction != null && (shayyadAction.targetId == targetSelectedId || (p != null && shayyadAction.targetId == p.id))
                val godfatherShowsInnocent = viewModel.gameConfig.value?.doesGodfatherShowInnocent ?: true
                val godfatherHidden = targetP?.roleId == "godfather" && godfatherShowsInnocent
                val naturalPositive = targetP?.team == "mafia" && !godfatherHidden
                val isPositive = if (isDistortedByShayyad) !naturalPositive else naturalPositive

                val resultText = if (isPositive) "🔴 مثبت (مافیا)" else if (godfatherHidden) "🟢 منفی (رئیس مافیا)" else "🟢 منفی (شهروند)"
                val distortionNote = if (isDistortedByShayyad) " (⚠️ جعل شده توسط شیاد)" else ""
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPositive) CrimsonRed.copy(alpha = 0.15f) else EmeraldGreen.copy(alpha = 0.15f)
                    ),
                    border = BorderStroke(1.dp, if (isPositive) CrimsonRed else EmeraldGreen)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isPositive) "🔍" else "🔎", fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "نتیجه استعلام برای گرداننده:",
                                color = DimMutedText,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "استعلام ${targetP?.name ?: ""}: $resultText$distortionNote",
                                color = if (isPositive) CrimsonRed else EmeraldGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            // Header stats
            if (q != null && p != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(r?.icon ?: "🎭", fontSize = 48.sp)
                        Spacer(modifier = Modifier.width(16.dp))
                        val hallajSelectedCitizensCount = remember(targetSelectedId, viewModel.players.value) {
                            if (activeRoleId == "hallaj" && targetSelectedId != null && targetSelectedId != "skip") {
                                val ids = targetSelectedId!!.split(",")
                                viewModel.players.value.filter { ids.contains(it.id) && it.team == "citizen" }.size
                            } else {
                                0
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (received && recRole != null) "${r?.name ?: ""} (${recRole.name})" else r?.name ?: "",
                                    color = BronzeGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )

                                if (activeRoleId == "nostradamus") {
                                    val chosenSide by viewModel.nostradamusChosenSide.collectAsState()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { viewModel.setNostradamusChosenSide("citizen") },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (chosenSide == "citizen") EmeraldGreen else DarkSurfaceLevel3,
                                                contentColor = if (chosenSide == "citizen") Color.Black else Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("شهروند 🟢", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = { viewModel.setNostradamusChosenSide("mafia") },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (chosenSide == "mafia") CrimsonRed else DarkSurfaceLevel3,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("مافیا 🔴", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }
                                }

                                if (activeRoleId == "bomber") {
                                    val selectedWire by viewModel.bomberSelectedWire.collectAsState()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("سیم:", color = BronzeGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        (1..4).forEach { wire ->
                                            val isWireSelected = selectedWire == wire
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .background(
                                                        if (isWireSelected) CrimsonRed else DarkSurfaceLevel3,
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isWireSelected) BronzeGold else DarkGreyBorder,
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable {
                                                        viewModel.setBomberSelectedWire(wire)
                                                        viewModel.vibrate(30)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = wire.toString(),
                                                    color = if (isWireSelected) Color.White else OffWhiteText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (activeRoleId == "hashash") {
                                    val mode by viewModel.hashashActionMode.collectAsState()
                                    Button(
                                        onClick = {
                                            val newMode = if (mode == "RevealTeam") "Shoot" else "RevealTeam"
                                            viewModel.setHashashActionMode(newMode)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (mode == "Shoot") CrimsonRed else DarkSurfaceLevel3,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(
                                            text = if (mode == "Shoot") "شات" else "استعلام",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                if (activeRoleId == "grave_digger") {
                                    val isPerformed = targetSelectedId == "performed"
                                    val (spent, remaining) = getPlayerActionsCount(viewModel.gameConfig.value ?: GameConfigEntity(), p?.id ?: "", r?.limit ?: "unlimited", q?.isReceivedAction == true)
                                    val hasCharges = remaining == -999 || remaining > 0

                                    Button(
                                        onClick = {
                                            if (hasCharges || isPerformed) {
                                                val nextTarget = if (isPerformed) "skip" else "performed"
                                                viewModel.selectNightTarget(nextTarget)
                                                viewModel.vibrate(50)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPerformed) EmeraldGreen else DarkSurfaceLevel3,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp),
                                        enabled = hasCharges || isPerformed
                                    ) {
                                        Text(
                                            text = if (isPerformed) "استعلام روشن" else "استعلام خاموش",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                if (activeRoleId == "gunslinger") {
                                    val currentBulletType by viewModel.gunslingerBulletType.collectAsState()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.setGunslingerBulletType("GiveWarBullet")
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (currentBulletType == "GiveWarBullet") EmeraldGreen else DarkSurfaceLevel3,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text(
                                                text = "تیر جنگی", color = if (currentBulletType == "GiveWarBullet") Color.Black else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                viewModel.setGunslingerBulletType("GiveBlankBullet")
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (currentBulletType == "GiveBlankBullet") BronzeGold else DarkSurfaceLevel3,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text(
                                                text = "تیر مشقی", color = if (currentBulletType == "GiveBlankBullet") Color.Black else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                val hasNatoInGame = viewModel.players.collectAsState().value.any { it.roleId == "nato" }
                                if ((activeRoleId == "godfather" || q?.isInherited == true) && !hasNatoInGame) {
                                    val sixthSense by viewModel.sixthSenseActive.collectAsState()
                                    Button(
                                        onClick = {
                                            viewModel.setSixthSenseActive(!sixthSense)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (sixthSense) CrimsonRed else DarkSurfaceLevel3,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(
                                            text = if (sixthSense) "حس ششم: روشن 🔥" else "حس ششم 🔮",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                } else if ((activeRoleId == "godfather" || q?.isInherited == true) && hasNatoInGame) {
                                    Text(
                                        text = "⚡ حس ششم به دلیل حضور ناتو غیرفعال است",
                                        color = DimMutedText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "بازیکن عامل: ${p.name}${if (isLockedByIllusionist) " (🔒 قفل شده توسط $blockerName)" else ""}",
                                    color = if (isLockedByIllusionist) CrimsonRed else OffWhiteText,
                                    fontSize = 13.sp,
                                    fontWeight = if (isLockedByIllusionist) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            if (activeRoleId == "hallaj" && targetSelectedId != null && targetSelectedId != "skip") {
                                Text(
                                    text = "شهروندان زنده انتخاب شده: $hallajSelectedCitizensCount",
                                    color = EmeraldGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            Text(
                                text = if (q.isInherited) "شات ارثی رئیس مافیا" else recRole?.let { "تأثیر کپی: ${it.name}" } ?: r?.desc ?: "",
                                color = DimMutedText,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp),
                                lineHeight = 16.sp
                            )
                            val (spent, remaining) = if (activeRoleId == "gunslinger") {
                                val config = viewModel.gameConfig.value ?: GameConfigEntity()
                                var bulletsSpent = 0
                                config.getHistory().forEach { record ->
                                    val hasBulAct = record.actions.any { act -> act.playerId == p.id && act.targetId != "skip" && (act.roleId == "gunslinger" || act.action in listOf("GiveWarBullet", "GiveBlankBullet", "GiveBullet")) }
                                    if (hasBulAct) {
                                        bulletsSpent++
                                    }
                                }
                                val hasCurrentAct = config.getNightActions().any { act -> act.playerId == p.id && act.targetId != "skip" && (act.roleId == "gunslinger" || act.action in listOf("GiveWarBullet", "GiveBlankBullet", "GiveBullet")) }
                                val totalSpent = bulletsSpent + (if (hasCurrentAct) 1 else 0)
                                val rem = maxOf(0, 3 - totalSpent)
                                Pair(totalSpent, rem)
                            } else {
                                getPlayerActionsCount(viewModel.gameConfig.value ?: GameConfigEntity(), p.id, r?.limit ?: "unlimited", q?.isReceivedAction == true)
                            }
                            if (spent != -1) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text("باقی‌مانده:", color = DimMutedText, fontSize = 11.sp)
                                    Text(
                                        text = if (remaining == -999) "بی‌نهایت" else remaining.toString(),
                                        color = EmeraldGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("مصرف شده:", color = DimMutedText, fontSize = 11.sp)
                                    Text(text = spent.toString(), color = CrimsonRed, textDecoration = TextDecoration.LineThrough, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Target selector
            val isGraveDigger = activeRoleId == "grave_digger"

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGraveDigger) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DarkSurface)
                                .border(1.dp, BronzeGold.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Column {
                                val isPerformed = targetSelectedId == "performed"
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🕵️‍♂️", fontSize = 24.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "راهنمای عملکرد گورکن",
                                        color = BronzeGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "برای فعال‌سازی استعلام گورکنی، از دکمهٔ «استعلام روشن/خاموش» در کنار نام نقش در بالای کارت استفاده کنید.\n\n" +
                                            "وضعیت فعلی: " + (if (isPerformed) "✅ استعلام روشن است (در پایان شب هویت رفتگان افشا می‌شود)" else "❌ استعلام خاموش است"),
                                    color = OffWhiteText,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                } else {
                    if (isLockedByIllusionist) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1515)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, CrimsonRed)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(blockerIcon, fontSize = 28.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "🔒 نقش توسط $blockerName قفل شده است!",
                                            color = CrimsonRed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "قابلیت این نقش برای امشب مسدود است و امکان استفاده از ابیلیتی وجود ندارد. این نوبت به صورت خودکار بدون عملکرد (رد شدن) ثبت می‌شود.",
                                            color = OffWhiteText,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        if (isConstantine) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFD54F).copy(alpha = 0.12f)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFD54F))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "✨ قابلیت احیای کنستانتین فعال است",
                                        color = Color(0xFFFFD54F),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "یکی از کشته‌شدگان بازی را برای احیا و بازگشت به بازی انتخاب کنید:",
                                        color = OffWhiteText,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        } else if (isNatoOrKingKiller) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurfaceLevel2),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BronzeGold.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("🎯", fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "راهنمای عملیات ناتویی",
                                            color = BronzeGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "• در صورت حدس درست نقش، بازیکن هدف بدون امکان نجات یا احیا حذف می‌شود.\n" +
                                                "• در صورت انجام ناتویی، شلیک عادی مافیا در این شب مصرف و لغو می‌شود.\n" +
                                                "• در صورت عدم تمایل به ناتویی در این شب، گزینه «رد شدن» را انتخاب کنید.",
                                        color = OffWhiteText,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        } else if (activeRoleId == "saul_goodman") {
                            val deadMafiaExists = viewModel.players.value.any { it.team == "mafia" && !it.alive && it.id != p?.id } ||
                                    config.getHistory().any { record -> record.report.killed.any { kid -> viewModel.players.value.find { pl -> pl.id == kid }?.team == "mafia" } }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = if (deadMafiaExists) CrimsonRed.copy(alpha = 0.15f) else CharcoalGray.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (deadMafiaExists) CrimsonRed.copy(alpha = 0.6f) else DarkGreyBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("💼", fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "راهنمای معامله ساول گودمن",
                                            color = if (deadMafiaExists) CrimsonRed else OffWhiteText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (deadMafiaExists) {
                                        Text(
                                            text = "🟢 شرط فعال‌سازی برقرار است: حداقل یک عضو از مافیا از بازی خارج شده است.\n" +
                                                    "• ساول می‌تواند در این شب به جای شلیک شب مافیا، یک شهروند ساده را خریداری و به «مافیای ساده» تبدیل کند.\n" +
                                                    "• در صورت عدم تمایل به معامله در این شب، گزینه «رد شدن» را انتخاب نمایید.",
                                            color = OffWhiteText,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp
                                        )
                                    } else {
                                        Text(
                                            text = "⚠️ شرط فعال‌سازی هنوز برقرار نیست: هنوز هیچ عضوی از گروه مافیا از بازی خارج نشده است.\n" +
                                                    "• قابلیت معامله ساول گودمن تنها پس از خروج حداقل یک مافیا فعال خواهد شد.\n" +
                                                    "• گزینه «رد شدن» به صورت خودکار انتخاب شده است.",
                                            color = DimMutedText,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        } else if (activeRoleId == "sherlock_holmes") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2A38)),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("🕵️", fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "راهنمای نقش شرلوک هلمز",
                                            color = AccentBlue,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "• در دو شب اول فقط نامیرا است.\n" +
                                                "• اگر یک بازیکن را انتخاب کند، نقش آن بازیکن را می‌گیرد و از فردا با آن نقش و ساید بازی می‌کند و بازیکن انتخابی سلاخی می‌شود.\n" +
                                                "• در گزارش صبح، سلاخی بازیکن عنوان خواهد شد.\n" +
                                                "• در صورت انتخاب گزینه «رد شدن»، شرلوک در ساید مستقل باقی می‌ماند.",
                                        color = OffWhiteText,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        } else {
                            Text("انتخاب هدف برای اکشن [$activeActionLabelPersian]:", color = DimMutedText, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }

                    if (isConstantine && allAlive.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurfaceLevel2),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "هیچ بازیکنی تا کنون از بازی خارج نشده است.",
                                    color = DimMutedText,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(16.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                    // Skip target item
                    item {
                        val sel = targetSelectedId == "skip"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(DarkSurface)
                                .border(1.dp, if (sel) BronzeGold else DarkGreyBorder, RoundedCornerShape(10.dp))
                                .clickable { viewModel.selectNightTarget("skip") }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⏭", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "رد شدن بدون عملکرد / بدون هدف",
                                color = if (sel) BronzeGold else OffWhiteText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (sel) {
                                Text("✓", color = BronzeGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (isNatoOrKingKiller && targetSelectedId != null && targetSelectedId != "skip") {
                        val targetedPlayer = allAlive.find { it.id == targetSelectedId }
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, BronzeGold)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("🔮", fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "حدس نقش برای «${targetedPlayer?.name ?: ""}»:",
                                            color = BronzeGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    val guessableRoles = roles.filter { r ->
                                        viewModel.players.value.any { it.roleId == r.id } && r.id !in listOf("nato", "king_killer")
                                    }.ifEmpty { roles.filter { it.team == "citizen" } }

                                    guessableRoles.chunked(2).forEach { rowRoles ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowRoles.forEach { grole ->
                                                val isSelected = natoGuessedRole == grole.id
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSelected) BronzeGold else DarkSurfaceLevel3)
                                                        .border(1.dp, if (isSelected) Color.White else DarkGreyBorder, RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            viewModel.setNatoGuessedRoleId(grole.id)
                                                            viewModel.vibrate(30)
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(grole.icon, fontSize = 16.sp)
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = grole.name,
                                                            color = if (isSelected) DarkBg else OffWhiteText,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (rowRoles.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }

                                    if (natoGuessedRole == null) {
                                        Text(
                                            text = "⚠️ لطفاً یکی از نقش‌های بالا را برای حدس ناتو انتخاب کنید.",
                                            color = CrimsonRed,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    } else {
                                        val selRoleName = roles.find { it.id == natoGuessedRole }?.name ?: natoGuessedRole
                                        Text(
                                            text = "نقش انتخابی برای حدس: $selRoleName ✓",
                                            color = EmeraldGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(allAlive) { player ->
                        val isDoubleShot = if (q != null && activeRoleId == "godfather" && !q.isInherited) {
                            val config = viewModel.gameConfig.value ?: GameConfigEntity()
                            val hist = config.getHistory()
                            val pts = viewModel.players.value
                            wasMistressKilledPreviousNightOrDay(pts, hist, config.dayNumber)
                        } else false

                        val isMultiTargetRole = activeRoleId in listOf("hallaj", "investigator", "nostradamus") || isDoubleShot
                        val sel = if (isMultiTargetRole) {
                            targetSelectedId?.split(",")?.contains(player.id) == true
                        } else {
                            targetSelectedId == player.id
                        }
                        val isConsecutiveTarget = (activeRoleId in listOf("matador", "illusionist")) && player.id == previousNightTargetId
                        val isSelf = player.id == q?.playerId
                        val pRole = findRoleById(roles, player.roleId)
                        val teamColor = if (player.team == "mafia") CrimsonRed else if (player.team == "citizen") EmeraldGreen else Color(0xFFBAB203)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelf) DarkSurfaceLevel2 else DarkSurface)
                                .border(
                                    width = if (sel) 2.5.dp else (if (player.team == "independent") 3.5.dp else 1.5.dp),
                                    color = if (sel) BronzeGold else (if (isSelf) BronzeGold.copy(0.6f) else teamColor),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = (p?.alive == true) && !isLockedByIllusionist && !isGraveDigger && !isConsecutiveTarget) { viewModel.selectNightTarget(player.id) }
                                .padding(if (isSelf) 18.dp else 12.dp)
                                .graphicsLayer(alpha = if (isLockedByIllusionist || p?.alive == false || isConsecutiveTarget) 0.5f else 1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (sel) {
                                Text("✓", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = if (isSelf) 20.sp else 18.sp)
                            }
                        }

                        val rawName = player.name + if (isConstantine) " (حذف شده)" else (if (isSelf) " (من)" else if (isConsecutiveTarget) " (هدف دیشب - غیرمجاز)" else "")
                        Text(
                            text = rawName,
                            color = if (sel) BronzeGold else (if (isSelf) BronzeGoldBright else OffWhiteText),
                            fontSize = if (isSelf) 17.sp else 15.sp,
                            fontWeight = if (isSelf) FontWeight.ExtraBold else FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(2f)
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (pRole != null) {
                                if (player.team == "independent") {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFF0EB6A), RoundedCornerShape(8.dp))
                                            .border(3.1.dp, Color(0xFFBAB203), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = pRole.name,
                                            color = Color.Black,
                                            fontSize = if (isSelf) 13.sp else 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    Text(
                                        text = pRole.name,
                                        color = teamColor,
                                        fontSize = if (isSelf) 14.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Right
                                    )
                                }
                            }
                        }
                    }
                }
                
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

// ==========================================
// 8. MORNING REPORT SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorningReportScreen(
    viewModel: GameViewModel,
    onBackToDay: () -> Unit
) {
    val config by viewModel.gameConfig.collectAsState()
    val playersList by viewModel.players.collectAsState()
    val rolesList by viewModel.roles.collectAsState()
    val lastRecord = config.getHistory().lastOrNull()
    val report = lastRecord?.report

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🌅 گزارش صبح", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Button(
                    onClick = onBackToDay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("ورود به روز بعد ←", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "نتیجه رویدادهای فیزیکی شب گذشته به شرح زیر است:",
                color = DimMutedText,
                fontSize = 13.sp
            )

            if (report == null) {
                Text("خطا در بارگذاری گزارش شب", color = CrimsonRed)
            } else {
                // Red Card: Killed Players
                if (report.killed.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🌙", fontSize = 32.sp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text("شب آرام و بی حادثه", color = OffWhiteText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("خوشبختانه دیشب هیچ بازیکنی کشته نشد.", color = DimMutedText, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                } else {
                    report.killed.forEach { kid ->
                        val kp = playersList.find { it.id == kid }
                        val kr = findRoleById(rolesList, kp?.roleId)
                        val isSlaughtered = report.sixthSenseSlaughtered.contains(kid)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CrimsonRed.copy(0.14f)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, CrimsonRed)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isSlaughtered) "🔪" else "💀", fontSize = 32.sp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = if (isSlaughtered) "${kp?.name ?: "نامشخص"} سلاخی شد" else "${kp?.name ?: "نامشخص"} کشته شد",
                                        color = CrimsonRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = if (isSlaughtered) "وضعیت: سلاخی‌شده (غیرقابل احیا یا نجات)" else "نقش: ${kr?.name ?: "نامشخص"}",
                                        color = DimMutedText,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Dedicated Slaughter News Announcement Card if any player was slaughtered
                if (report.sixthSenseSlaughtered.isNotEmpty()) {
                    report.sixthSenseSlaughtered.distinct().forEach { sid ->
                        val sp = playersList.find { it.id == sid }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CrimsonRed.copy(0.18f)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, CrimsonRed)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🔪", fontSize = 28.sp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "اعلام سلاخی در گزارش صبح",
                                        color = CrimsonRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "بازیکن «${sp?.name ?: "نامشخص"}» در شب گذشته سلاخی شد و از بازی خارج گردید (غیرقابل نجات توسط پزشک یا بازگشت با احیا).",
                                        color = OffWhiteText,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Revived Player Card (displayed directly under killed players)
                val revivedPlayerIds = (report.revived + lastRecord.actions.filter {
                    (it.roleId == "constantine" || it.action in listOf("Revive", "ConstantineRevive")) && it.targetId != "skip"
                }.map { it.targetId }).distinct()

                if (revivedPlayerIds.isNotEmpty()) {
                    revivedPlayerIds.forEach { rid ->
                        val rp = playersList.find { it.id == rid }
                        val rr = findRoleById(rolesList, rp?.roleId)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = EmeraldGreen.copy(0.14f)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, EmeraldGreen)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("✨", fontSize = 32.sp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "${rp?.name ?: "بازیکن"} به بازی بازگشت",
                                        color = EmeraldGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "احیا شده توسط کنستانتین • نقش: «${rr?.name ?: "نامشخص"}»",
                                        color = OffWhiteText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        text = "این بازیکن مجدداً به لیست روزانه بازیکنان زنده اضافه شد.",
                                        color = DimMutedText,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // News Cards (Yellow styling for all news / announcements)
                val NewsYellowColor = Color(0xFFFFD54F)
                val NewsYellowBorder = Color(0xFFFFC107)
                val NewsYellowContainer = Color(0xFFFFD54F).copy(alpha = 0.14f)

                // 1. گردن‌کلفت تیر خورده (Tough Guy Shot)
                val toughGuyHits = (report.toughGuyShot + report.shielded.filter { sid ->
                    playersList.find { it.id == sid }?.roleId == "tough_guy"
                }).distinct()

                if (toughGuyHits.isNotEmpty()) {
                    toughGuyHits.forEach { tid ->
                        val tp = playersList.find { it.id == tid }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = NewsYellowContainer),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, NewsYellowBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("💪", fontSize = 28.sp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "گردن‌کلفت تیر خورد",
                                        color = NewsYellowColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "بازیکن «${tp?.name ?: "گردن‌کلفت"}» در شب گذشته هدف تیر قرار گرفت و زره او شکست.",
                                        color = OffWhiteText,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. شاه‌کشی (King Killer Action)
                val kingKillerAct = lastRecord.actions.find { it.roleId == "king_killer" && it.targetId != "skip" }
                val hasKingKiller = report.kingKillerActionHappened || kingKillerAct != null
                val isKingKillerSuccess = report.kingKillerSuccess || report.affectedLogMsg.any { it.contains("شاه‌کشی موفق") }
                val kingKillerTarget = playersList.find { it.id == report.kingKillerTargetId } ?: playersList.find { it.id == kingKillerAct?.targetId }

                if (hasKingKiller) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = if (isKingKillerSuccess) CrimsonRed.copy(0.14f) else NewsYellowContainer),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, if (isKingKillerSuccess) CrimsonRed else NewsYellowBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👑", fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = if (isKingKillerSuccess) "شاه‌کشی موفق" else "شاه‌کشی ناموفق",
                                    color = if (isKingKillerSuccess) CrimsonRed else NewsYellowColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (isKingKillerSuccess)
                                        "عملیات شاه‌کشی موفق بود؛ بازیکن «${kingKillerTarget?.name ?: "نامشخص"}» با حدس درست نقش از بازی حذف شد."
                                    else
                                        "عملیات شاه‌کشی انجام گردید اما حدس نقش اشتباه بود و کسی حذف نشد.",
                                    color = OffWhiteText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }

                // 3. گورکنی (Grave Digger Action)
                val isGraveDiggerPerformed = report.graveDiggerPerformed || lastRecord.actions.any { act ->
                    (act.roleId == "grave_digger" && act.targetId == "performed") ||
                    (act.isReceivedAction && act.receivedRoleId == "grave_digger" && act.targetId == "performed")
                }
                if (isGraveDiggerPerformed) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = NewsYellowContainer),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, NewsYellowBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⛏️", fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "گورکنی انجام شد",
                                    color = NewsYellowColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "استعلام و نبش قبر توسط گورکن در شب گذشته با موفقیت انجام شد.",
                                    color = OffWhiteText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Night Actions Detail Section
                val nightActions = lastRecord.actions
                if (nightActions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "🔍 جزئیات دقیق اقدامات نقش‌ها در شب:",
                        color = BronzeGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurfaceLevel2),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DarkGreyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            nightActions.forEachIndexed { idx, action ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("⚡", fontSize = 14.sp, color = BronzeGold, modifier = Modifier.padding(end = 8.dp))
                                    
                                    val actorP = playersList.find { it.id == action.playerId }
                                    val actorRole = findRoleById(rolesList, action.roleId)
                                    val targetP = if (action.targetId == "skip") null else playersList.find { it.id == action.targetId }

                                    val roleName = actorRole?.name ?: "نامشخص"
                                    val roleIcon = actorRole?.icon ?: "👤"
                                    val actorName = actorP?.name ?: "نامشخص"
                                    val targetName = if (action.targetId == "performed") "تمام گورها" else (targetP?.name ?: "هیچ‌کدام (عبور)")

                                    val actionDesc = translateActionToPersian(action.action)

                                    Text(
                                        text = "$roleIcon نقش «$roleName» ($actorName) $actionDesc «$targetName»",
                                        color = OffWhiteText,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (idx < nightActions.size - 1) {
                                    HorizontalDivider(color = DarkGreyBorder.copy(alpha = 0.5f), thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ==========================================
// 9. WIN SCREEN
// ==========================================
@Composable
fun WinScreen(
    viewModel: GameViewModel,
    onNewGame: () -> Unit,
    onReturnToGame: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    val players by viewModel.players.collectAsState()
    val roles by viewModel.roles.collectAsState()

    val winStatus = remember(players, roles) {
        val (kind, name) = evaluateWin(players, roles)
        val key = when (kind) {
            WinKind.MAFIA -> "mafia"
            WinKind.CITIZEN -> "citizen"
            WinKind.INDEPENDENT -> "ind"
            WinKind.NONE -> "none"
        }
        key to (name ?: "مستقل")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = when (winStatus.first) {
                "mafia" -> "🔴"
                "citizen" -> "🟢"
                "ind" -> "🔵"
                else -> "🏆"
            },
            fontSize = 72.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when (winStatus.first) {
                "mafia" -> "مافیا پیروز شد!"
                "citizen" -> "شهروندان پیروز شدند!"
                "ind" -> "${winStatus.second} پیروز شد!"
                else -> "پایان بازی"
            },
            color = when (winStatus.first) {
                "mafia" -> CrimsonRed
                "citizen" -> EmeraldGreen
                "ind" -> AccentBlue
                else -> BronzeGold
            },
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = when (winStatus.first) {
                "mafia" -> "مافیا با حذف شهروندان کنترل کامل شهر را به دست گرفت."
                "citizen" -> "شهروندان با وحدت و هوش خود، تمام مافیا را بیرون راندند."
                "ind" -> "بازیکن مستقل با هوش بالای خود به شرط بردش رسید."
                else -> "بازی با اعلام نتیجه داور به پایان رسید."
            },
            color = OffWhiteText,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(48.dp))

        Column(
            modifier = Modifier.width(260.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onNewGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BronzeGold)
            ) {
                Text("شروع بازی جدید", fontWeight = FontWeight.Bold, color = DarkBg, fontSize = 15.sp)
            }

            Button(
                onClick = onReturnToGame,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
            ) {
                Text("لغو نتیجه و بازگشت به بازی", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
            }

            Button(
                onClick = onReturnToMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                border = BorderStroke(1.dp, DarkGreyBorder)
            ) {
                Text("منوی اصلی", color = OffWhiteText, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = DimMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

