package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LeaderboardEntryDto
import com.example.data.TournamentEntryDto
import com.example.data.UiState
import com.example.data.UserProfileDto
import com.example.ui.theme.CaribbeanGold
import com.example.ui.theme.DominicanBlue
import com.example.ui.theme.DominicanRed
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun RankingAndTournamentsScreen(
    profile: UserProfileDto,
    leaderboardState: UiState<List<LeaderboardEntryDto>>,
    tournamentState: UiState<List<TournamentEntryDto>>,
    weekId: String,
    onJoinTournament: () -> Unit,
    onPlayTournamentMatch: () -> Unit,
) {
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Global, 1 = Torneo Semanal
    var countryFilter by remember { mutableStateOf("TODOS") }
    var skillFilter by remember { mutableStateOf("TODOS") }

    val countries = listOf("TODOS", "RD", "US", "PR", "ES", "CO", "MX")
    val skills = listOf("TODOS", "Principiante", "Colmadero", "Maestro", "Leyenda")

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Clasificación & Torneos", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Tu ELO: ${profile.eloRating} • ${profile.skillLevel} (${profile.country})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = {
                            val txt = "¡Mira mis estadísticas en Dominó RD! ELO: ${profile.eloRating}, Victorias: ${profile.wins}, Capicúas: ${profile.capicuas}, Zapateras: ${profile.zapateras}. ¡Te reto a la mesa!"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, txt)
                            }
                            context.startActivity(Intent.createChooser(intent, "Compartir estadísticas"))
                        },
                        modifier = Modifier.size(48.dp).testTag("share_ranking_stats"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_share))
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Filled.Leaderboard, contentDescription = null) },
                        label = { Text("Tabla Global") },
                    )
                    SegmentedButton(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null) },
                        label = { Text("Torneo Semanal") },
                    )
                }
            }

            if (selectedSection == 0) {
                // Country Filter Buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Filtrar por País", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            countries.forEach { c ->
                                FilterChip(
                                    selected = countryFilter == c,
                                    onClick = { countryFilter = c },
                                    label = { Text(countryDisplay(c)) },
                                    modifier = Modifier.testTag("filter_country_$c"),
                                )
                            }
                        }

                        Text("Filtrar por Nivel de Habilidad", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            skills.forEach { s ->
                                FilterChip(
                                    selected = skillFilter == s,
                                    onClick = { skillFilter = s },
                                    label = { Text(if (s == "TODOS") "Todos los niveles" else s) },
                                    modifier = Modifier.testTag("filter_skill_$s"),
                                )
                            }
                        }
                    }
                }

                when (leaderboardState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item {
                        Text(leaderboardState.message, color = DominicanRed)
                    }
                    is UiState.Success -> {
                        val filtered = leaderboardState.data.filter { entry ->
                            (countryFilter == "TODOS" || entry.country == countryFilter) &&
                                (skillFilter == "TODOS" || entry.skillLevel == skillFilter)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "No hay jugadores registrados con este filtro todavía.",
                                        modifier = Modifier.padding(18.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(filtered, key = { _, e -> e.id }) { idx, entry ->
                                val isMe = entry.userId == profile.userId
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isMe) DominicanBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isMe) 1.6.dp else 1.dp,
                                        color = if (isMe) DominicanBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = when (idx) {
                                                0 -> CaribbeanGold
                                                1 -> Color(0xFFB0BEC5)
                                                2 -> Color(0xFFD78246)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "#${idx + 1}",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (idx <= 2) Color.Black else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = "${entry.displayName} ${countryFlag(entry.country)}",
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                text = "${entry.skillLevel} • ${entry.wins}V • ${entry.capicuas} Capicúas",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "${entry.eloRating}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // WEEKLY TOURNAMENT
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = DominicanBlue),
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Copa Semanal Colmadón • $weekId",
                                style = MaterialTheme.typography.titleLarge,
                                color = CaribbeanGold,
                            )
                            Text(
                                text = "Suma puntos por cada victoria, Capicúa (+30) y Zapatera (+50) esta semana.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onJoinTournament,
                                    colors = ButtonDefaults.buttonColors(containerColor = CaribbeanGold, contentColor = Color.Black),
                                    modifier = Modifier.height(48.dp).testTag("join_tournament_button"),
                                ) {
                                    Text("Inscribirme", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onPlayTournamentMatch,
                                    colors = ButtonDefaults.buttonColors(containerColor = DominicanRed, contentColor = Color.White),
                                    modifier = Modifier.height(48.dp).testTag("play_tournament_match_button"),
                                ) {
                                    Text("Jugar Ronda", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                when (tournamentState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item {
                        Text(tournamentState.message, color = DominicanRed)
                    }
                    is UiState.Success -> {
                        val list = tournamentState.data
                        if (list.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "¡Sé el primero en inscribirte al torneo de esta semana!",
                                        modifier = Modifier.padding(18.dp),
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(list, key = { _, e -> e.id }) { idx, entry ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(36.dp),
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text("${entry.displayName} ${countryFlag(entry.country)}", style = MaterialTheme.typography.titleMedium)
                                            Text("${entry.matchesPlayed} partidas • ${entry.capicuaBonusCount} Capicúas", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text(
                                            text = "${entry.points} pts",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = DominicanRed,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun countryDisplay(code: String): String = when (code) {
    "TODOS" -> "Todos"
    "RD" -> "RD 🇩🇴"
    "US" -> "EE.UU. 🇺🇸"
    "PR" -> "PR 🇵🇷"
    "ES" -> "España 🇪🇸"
    "CO" -> "Colombia 🇨🇴"
    "MX" -> "México 🇲🇽"
    else -> code
}

private fun countryFlag(code: String): String = when (code) {
    "RD" -> "🇩🇴"
    "US" -> "🇺🇸"
    "PR" -> "🇵🇷"
    "ES" -> "🇪🇸"
    "CO" -> "🇨🇴"
    "MX" -> "🇲🇽"
    else -> "🌎"
}
