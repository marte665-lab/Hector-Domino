package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LobbyChatMessageDto
import com.example.data.MatchRecordDto
import com.example.data.MultiplayerRoomDto
import com.example.data.UiState
import com.example.data.UserProfileDto
import com.example.domain.BotDifficulty
import com.example.domain.DominoPreferences
import com.example.ui.theme.CaribbeanGold
import com.example.ui.theme.DominicanBlue
import com.example.ui.theme.DominicanRed
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyHomeScreen(
    profile: UserProfileDto,
    preferences: DominoPreferences,
    canClaimDaily: Boolean,
    waitingRoomsState: UiState<List<MultiplayerRoomDto>>,
    onClaimDailyReward: () -> Unit,
    onStartBotMatch: (BotDifficulty, Int) -> Unit,
    onCreateOnlineRoom: (Int) -> Unit,
    onJoinRoomByCode: (String) -> Unit,
    onJoinRoomById: (String) -> Unit,
    onToggleMusic: () -> Unit,
    onOpenCustomize: () -> Unit,
) {
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.AVENTAJADO) }
    var botPlayerCount by remember { mutableIntStateOf(4) }
    var roomCodeInput by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // HERO HEADER WITH QUICK ACTIONS
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(166.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_colmadon_banner),
                            contentDescription = "Colmadón Dominó RD",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)),
                        )
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.80f)))
                            ),
                        )
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.5f)) {
                                IconButton(onClick = onToggleMusic, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = if (preferences.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                        contentDescription = stringResource(R.string.cd_music),
                                        tint = Color.White,
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.5f)) {
                                IconButton(onClick = onOpenCustomize, modifier = Modifier.size(48.dp).testTag("home_customize_button")) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = stringResource(R.string.cd_settings),
                                        tint = CaribbeanGold,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                        ) {
                            Text(
                                text = "¡Qué lo qué, ${profile.displayName}!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "${profile.coins} monedas • Racha ${profile.streakDays}d • ${profile.wins}V / ${profile.capicuas} Capicúas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CaribbeanGold,
                            )
                        }
                    }
                }
            }

            // DAILY REWARDS CHEST
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (canClaimDaily) CaribbeanGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.5.dp, if (canClaimDaily) CaribbeanGold else Color.Transparent),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Filled.CardGiftcard,
                                contentDescription = stringResource(R.string.cd_daily_reward),
                                tint = DominicanRed,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Recompensa Diaria • Día ${profile.streakDays + if (canClaimDaily) 1 else 0}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (canClaimDaily) "¡Tu cofre caribeño está listo!" else "Vuelve mañana para seguir sumando",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Button(
                            onClick = onClaimDailyReward,
                            enabled = canClaimDaily,
                            modifier = Modifier.height(48.dp).testTag("claim_daily_reward_button"),
                        ) {
                            Text(if (canClaimDaily) "Reclamar" else "Listo")
                        }
                    }
                }
            }

            // QUICK PLAY VS CHALLENGING BOTS
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Partida Rápida vs Bots Desafiantes", style = MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = botPlayerCount == 4,
                                onClick = { botPlayerCount = 4 },
                                label = { Text("Mesa Grande (2 vs 2)") },
                            )
                            FilterChip(
                                selected = botPlayerCount == 2,
                                onClick = { botPlayerCount = 2 },
                                label = { Text("Mano a Mano (1 vs 1)") },
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = selectedDifficulty == diff,
                                    onClick = { selectedDifficulty = diff },
                                    label = { Text(diff.label) },
                                )
                            }
                        }
                        Text(selectedDifficulty.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Button(
                            onClick = { onStartBotMatch(selectedDifficulty, botPlayerCount) },
                            colors = ButtonDefaults.buttonColors(containerColor = DominicanBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_bot_match_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sentarse a la Mesa", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ONLINE MULTIPLAYER & FRIENDS ROOMS
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = DominicanRed)
                            Spacer(Modifier.width(8.dp))
                            Text("Multijugador en Línea y Amigos", style = MaterialTheme.typography.titleLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onCreateOnlineRoom(2) },
                                colors = ButtonDefaults.buttonColors(containerColor = DominicanRed),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("create_online_room_button"),
                            ) {
                                Text("Crear Sala 1v1")
                            }
                            OutlinedButton(
                                onClick = { onCreateOnlineRoom(4) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Mesa de 4")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { if (it.length <= 8) roomCodeInput = it.uppercase() },
                                label = { Text("Código de amigo") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { if (roomCodeInput.isNotBlank()) onJoinRoomByCode(roomCodeInput) },
                                enabled = roomCodeInput.isNotBlank(),
                                modifier = Modifier.height(52.dp),
                            ) {
                                Text("Entrar")
                            }
                        }
                    }
                }
            }

            // OPEN WAITING ROOMS LIST
            if (waitingRoomsState is UiState.Success && waitingRoomsState.data.isNotEmpty()) {
                item {
                    Text("Mesas Abiertas Esperando Rival", style = MaterialTheme.typography.titleMedium)
                }
                items(waitingRoomsState.data, key = { it.id }) { room ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.clickable { onJoinRoomById(room.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Mesa de ${room.hostName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Código ${room.roomCode} • ${room.memberUids.size}/${room.maxPlayers} jugadores • ${room.targetScore} pts",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            Button(onClick = { onJoinRoomById(room.id) }, modifier = Modifier.height(44.dp)) {
                                Text("Unirse")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColmadonHubScreen(
    profile: UserProfileDto,
    chatState: UiState<List<LobbyChatMessageDto>>,
    historyState: UiState<List<MatchRecordDto>>,
    onSendChat: (String) -> Unit,
    onOpenCustomize: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var draftMsg by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // PLAYER PROFILE & STATS CARD
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = DominicanBlue),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text(
                                    "${profile.skillLevel} • ${profile.country} • ${profile.coins} monedas",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CaribbeanGold,
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val share = "Estadísticas en Dominó RD (${profile.displayName}): ${profile.wins} victorias, ${profile.capicuas} Capicúas, ${profile.zapateras} Zapateras, ELO ${profile.eloRating}."
                                        val i = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, share)
                                        }
                                        context.startActivity(Intent.createChooser(i, "Compartir perfil"))
                                    },
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_share), tint = Color.White)
                                }
                                IconButton(onClick = onOpenCustomize) {
                                    Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.cd_settings), tint = CaribbeanGold)
                                }
                                IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión", tint = Color.White)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniStat("Victorias", profile.wins.toString())
                            MiniStat("Capicúas", profile.capicuas.toString())
                            MiniStat("Zapateras", profile.zapateras.toString())
                            MiniStat("ELO", profile.eloRating.toString())
                        }
                    }
                }
            }

            // REAL-TIME COLMADÓN CHAT
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Chat del Colmadón (En Vivo)", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("¿Quién arma mesa?", "¡Capicúa limpia!", "¡Llegué al colmadón!", "¡Doble seis al paño!").forEach { q ->
                                AssistChip(onClick = { onSendChat(q) }, label = { Text(q) })
                            }
                        }

                        when (chatState) {
                            is UiState.Success -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (chatState.data.isEmpty()) {
                                        Text(
                                            "¡Saluda al colmadón para empezar la conversación!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        chatState.data.takeLast(12).forEach { msg ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = "${msg.authorName} (${msg.country})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DominicanBlue,
                                                    )
                                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            is UiState.Error -> Text(chatState.message, color = DominicanRed)
                            is UiState.Loading -> Text("Conectando al chat...", style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = draftMsg,
                                onValueChange = { if (it.length <= 200) draftMsg = it },
                                placeholder = { Text("Comenta en tiempo real...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("colmadon_chat_input"),
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (draftMsg.isNotBlank()) {
                                        onSendChat(draftMsg)
                                        draftMsg = ""
                                    }
                                },
                                modifier = Modifier.size(48.dp).testTag("send_colmadon_chat_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                            }
                        }
                    }
                }
            }

            // RECENT MATCH HISTORY
            item {
                Text("Historial Reciente", style = MaterialTheme.typography.titleMedium)
            }
            if (historyState is UiState.Success) {
                if (historyState.data.isEmpty()) {
                    item {
                        Text(
                            "Aún no has cerrado partidas. Juega o guarda tu primer apunte.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(historyState.data, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.summary, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Modo: ${m.mode} • ${if (m.won) "Victoria" else "Derrota"}${if (m.capicuaCount > 0) " • ${m.capicuaCount} Capicúa" else ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${m.nosotrosScore}-${m.ellosScore}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (m.won) Color(0xFF2E7D32) else DominicanRed,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
    }
}
