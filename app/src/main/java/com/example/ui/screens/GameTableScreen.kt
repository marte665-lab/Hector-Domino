package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MultiplayerRoomDto
import com.example.data.RoomChatMessageDto
import com.example.domain.DominoEngine
import com.example.domain.DominoGameState
import com.example.domain.DominoPreferences
import com.example.domain.DominoTile
import com.example.domain.PlaySide
import com.example.ui.components.DealtHandTile
import com.example.ui.components.DominoSnakeBoard
import com.example.ui.components.MiniTileBackRow
import com.example.ui.components.resolveTableBrush
import com.example.ui.theme.CaribbeanGold
import com.example.ui.theme.DominicanBlue
import com.example.ui.theme.DominicanRed
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTableScreen(
    gameState: DominoGameState,
    preferences: DominoPreferences,
    isOnline: Boolean,
    onlineRoom: MultiplayerRoomDto?,
    mySeat: Int,
    roomMessages: List<RoomChatMessageDto>,
    onPlayTile: (DominoTile, PlaySide) -> Unit,
    onPassOrDraw: () -> Unit,
    onNextRound: () -> Unit,
    onToggleMusic: () -> Unit,
    onOpenCustomize: () -> Unit,
    onSendRoomChat: (String) -> Unit,
    onExitTable: () -> Unit,
) {
    BackHandler { onExitTable() }

    val context = LocalContext.current
    var selectedTile by remember(gameState.dealEpoch, gameState.board.size) { mutableStateOf<DominoTile?>(null) }
    var showChatSheet by remember { mutableStateOf(false) }

    val validMoves = remember(gameState, mySeat) {
        if (gameState.currentTurn == mySeat && gameState.roundSummary == null) {
            DominoEngine.getValidMoves(gameState, mySeat)
        } else emptyList()
    }
    val validMoveTiles = remember(validMoves) { validMoves.map { it.tile }.toSet() }

    val selectedMoves = remember(selectedTile, validMoves) {
        val sel = selectedTile ?: return@remember emptyList()
        validMoves.filter { it.tile == sel }
    }
    val canChooseLeft = selectedMoves.any { it.side == PlaySide.LEFT }
    val canChooseRight = selectedMoves.any { it.side == PlaySide.RIGHT }
    val myHand = gameState.hands.getOrElse(mySeat) { emptyList() }
    val isMyTurn = gameState.currentTurn == mySeat && gameState.roundSummary == null &&
        (!isOnline || onlineRoom?.status == "playing")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(resolveTableBrush(preferences.tableTheme))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP MINIMALIST EDGE BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.38f),
                    ) {
                        IconButton(
                            onClick = onExitTable,
                            modifier = Modifier.size(48.dp).testTag("exit_table_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White,
                            )
                        }
                    }

                    // Compact Score Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, CaribbeanGold.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "NOS ${gameState.teamAScore}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (13f * preferences.numberScale.factor).coerceAtMost(20f).sp,
                                color = Color(0xFF81D4FA),
                            )
                            Text("•", color = Color.White.copy(alpha = 0.6f))
                            Text(
                                text = "ELLOS ${gameState.teamBScore}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (13f * preferences.numberScale.factor).coerceAtMost(20f).sp,
                                color = Color(0xFFFF8A80),
                            )
                            Text(
                                text = "/${gameState.rules.targetScore}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = CaribbeanGold,
                            )
                        }
                    }
                }

                // Right minimalist edge icons
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isOnline && onlineRoom != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.38f),
                        ) {
                            IconButton(
                                onClick = { showChatSheet = true },
                                modifier = Modifier.size(48.dp).testTag("room_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = stringResource(R.string.cd_chat),
                                    tint = CaribbeanGold,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.38f),
                    ) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier.size(48.dp).testTag("toggle_music_button"),
                        ) {
                            Icon(
                                imageVector = if (preferences.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                contentDescription = stringResource(R.string.cd_music),
                                tint = Color.White,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.38f),
                    ) {
                        IconButton(
                            onClick = onOpenCustomize,
                            modifier = Modifier.size(48.dp).testTag("customize_table_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }

            // Online waiting banner if waiting for friend
            if (isOnline && onlineRoom?.status == "waiting") {
                Surface(
                    color = DominicanBlue.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CaribbeanGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Esperando rival • Código: ${onlineRoom.roomCode}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CaribbeanGold,
                            )
                            Text(
                                text = "Comparte este código con un amigo para iniciar",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "¡Únete a mi mesa de Dominó RD! Código de sala: ${onlineRoom.roomCode}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Invitar a la mesa"))
                            },
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Compartir código", tint = Color.White)
                        }
                    }
                }
            }

            // PARTNER / TOP SEAT CHIP
            if (gameState.playerCount >= 2) {
                val topSeat = if (gameState.playerCount == 4) (mySeat + 2) % 4 else (mySeat + 1) % 2
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SeatStatusPill(
                        name = gameState.playerNames.getOrElse(topSeat) { "Jugador" },
                        tileCount = gameState.hands.getOrElse(topSeat) { emptyList() }.size,
                        isActive = gameState.currentTurn == topSeat,
                        tileStyle = preferences.tileStyle,
                    )
                }
            }

            // MAIN TABLE PLAY AREA (Occupies ~75%+ of viewport, left & right opponents hug outer edges)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) {
                // Center Snake Domino Chain
                DominoSnakeBoard(
                    board = gameState.board,
                    leftEnd = gameState.leftEnd,
                    rightEnd = gameState.rightEnd,
                    tileStyle = preferences.tileStyle,
                    numberScaleFactor = preferences.numberScale.factor,
                    showNumericPips = preferences.showNumericPips,
                    canPlayLeft = canChooseLeft,
                    canPlayRight = canChooseRight,
                    onPlayLeft = {
                        selectedTile?.let { onPlayTile(it, PlaySide.LEFT) }
                        selectedTile = null
                    },
                    onPlayRight = {
                        selectedTile?.let { onPlayTile(it, PlaySide.RIGHT) }
                        selectedTile = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (gameState.playerCount == 4) 18.dp else 4.dp),
                )

                // Left & Right Edge Opponent Chips (for 4-player Mesa Grande)
                if (gameState.playerCount == 4) {
                    val leftSeat = (mySeat + 3) % 4
                    val rightSeat = (mySeat + 1) % 4
                    SeatStatusPill(
                        name = gameState.playerNames.getOrElse(leftSeat) { "Izq" },
                        tileCount = gameState.hands.getOrElse(leftSeat) { emptyList() }.size,
                        isActive = gameState.currentTurn == leftSeat,
                        tileStyle = preferences.tileStyle,
                        compact = true,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 8.dp),
                    )
                    SeatStatusPill(
                        name = gameState.playerNames.getOrElse(rightSeat) { "Der" },
                        tileCount = gameState.hands.getOrElse(rightSeat) { emptyList() }.size,
                        isActive = gameState.currentTurn == rightSeat,
                        tileStyle = preferences.tileStyle,
                        compact = true,
                        modifier = Modifier.align(Alignment.TopEnd).padding(end = 2.dp, top = 8.dp),
                    )
                }

                // Subtle bottom-center action banner inside table edge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp),
                ) {
                    Text(
                        text = gameState.lastActionBanner,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                // Capicúa / Zapatera celebration badge
                androidx.compose.animation.AnimatedVisibility(
                    visible = gameState.lastHighlightEffect.isNotBlank(),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DominicanRed,
                        border = BorderStroke(2.dp, CaribbeanGold),
                        shadowElevation = 8.dp,
                    ) {
                        Text(
                            text = gameState.lastHighlightEffect,
                            style = MaterialTheme.typography.titleMedium,
                            color = CaribbeanGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // BOTTOM EDGE PLAYER HAND & TURN ACTION
            Surface(
                color = Color.Black.copy(alpha = 0.36f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(
                                        if (isMyTurn) Color(0xFF69F0AE) else Color.White.copy(alpha = 0.35f),
                                        CircleShape,
                                    ),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isMyTurn) "¡Tu turno! (${myHand.size} fichas)" else "Turno de ${gameState.playerNames.getOrElse(gameState.currentTurn) { "rival" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isMyTurn) CaribbeanGold else Color.White.copy(alpha = 0.8f),
                            )
                        }

                        if (isMyTurn && validMoves.isEmpty()) {
                            Button(
                                onClick = onPassOrDraw,
                                colors = ButtonDefaults.buttonColors(containerColor = DominicanRed),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(40.dp).testTag("pass_or_draw_button"),
                            ) {
                                Text(
                                    text = if (gameState.playerCount == 2 && gameState.boneyard.isNotEmpty()) {
                                        "Robar (${gameState.boneyard.size})"
                                    } else {
                                        "Pasar"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else if (selectedTile != null && selectedMoves.size == 2) {
                            Text(
                                text = "Elige punta arriba",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaribbeanGold,
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        myHand.forEachIndexed { idx, tile ->
                            val isPlayable = isMyTurn && tile in validMoveTiles
                            val capGlow = validMoves.any { it.tile == tile && it.wouldBeCapicua }
                            DealtHandTile(
                                tile = tile,
                                index = idx,
                                dealEpoch = gameState.dealEpoch,
                                tileStyle = preferences.tileStyle,
                                numberScaleFactor = preferences.numberScale.factor,
                                showNumericPips = preferences.showNumericPips,
                                playable = isPlayable,
                                selected = selectedTile == tile,
                                isCapicuaGlow = capGlow,
                                onClick = {
                                    if (!isPlayable) return@DealtHandTile
                                    val tileMoves = validMoves.filter { it.tile == tile }
                                    if (tileMoves.size == 1) {
                                        selectedTile = null
                                        onPlayTile(tile, tileMoves.first().side)
                                    } else if (tileMoves.size >= 2) {
                                        selectedTile = if (selectedTile == tile) null else tile
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        // ROUND / MATCH SUMMARY DIALOG
        val summary = gameState.roundSummary
        if (summary != null) {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = when {
                            summary.matchFinished && summary.winnerTeam == "Nosotros" -> "¡VICTORIA DOMINICANA!"
                            summary.matchFinished -> "Fin de la Partida"
                            summary.isZapatera -> "¡ZAPATERA!"
                            summary.isCapicua -> "¡CAPICÚA!"
                            else -> "Ronda ${gameState.roundNumber} Cerrada"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(summary.reason, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Marcador: Nosotros ${gameState.teamAScore} - ${gameState.teamBScore} Ellos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                confirmButton = {
                    if (summary.matchFinished) {
                        Button(onClick = onExitTable) {
                            Text("Volver al Menú")
                        }
                    } else {
                        Button(
                            onClick = onNextRound,
                            modifier = Modifier.testTag("next_round_button"),
                        ) {
                            Text("Siguiente Ronda")
                        }
                    }
                },
                dismissButton = {
                    if (summary.matchFinished) {
                        OutlinedButton(
                            onClick = {
                                val text = "¡Acabo de terminar una partida en Dominó RD! Marcador: Nosotros ${gameState.teamAScore} - ${gameState.teamBScore} Ellos. ${summary.reason}"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Compartir en redes"))
                            },
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    } else {
                        TextButton(onClick = onExitTable) {
                            Text("Salir")
                        }
                    }
                },
            )
        }

        // REAL-TIME ROOM CHAT SHEET
        if (showChatSheet) {
            var draftMsg by remember { mutableStateOf("") }
            ModalBottomSheet(onDismissRequest = { showChatSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                ) {
                    Text("Chat de la Mesa", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("¡Tira que se hace tarde!", "¡Capicúa!", "¡Agua!", "¡Zapato!", "¡Buena jugada!").forEach { phrase ->
                            AssistChip(
                                onClick = { onSendRoomChat(phrase) },
                                label = { Text(phrase) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.height(220.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(roomMessages, key = { it.id }) { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(msg.authorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draftMsg,
                            onValueChange = { if (it.length <= 200) draftMsg = it },
                            placeholder = { Text("Escribe a la mesa...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (draftMsg.isNotBlank()) {
                                    onSendRoomChat(draftMsg)
                                    draftMsg = ""
                                }
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatStatusPill(
    name: String,
    tileCount: Int,
    isActive: Boolean,
    tileStyle: com.example.domain.TileStyleOption,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.widthIn(max = if (compact) 118.dp else 200.dp),
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = if (isActive) 0.65f else 0.38f),
        border = BorderStroke(
            width = if (isActive) 1.6.dp else 1.dp,
            color = if (isActive) CaribbeanGold else Color.White.copy(alpha = 0.25f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) CaribbeanGold else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!compact) {
                MiniTileBackRow(count = tileCount, tileStyle = tileStyle)
            } else {
                Text(
                    text = "$tileCount",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
