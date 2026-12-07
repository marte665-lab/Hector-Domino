package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ApunteRoundEntry
import com.example.domain.DominoPreferences
import com.example.ui.components.resolveTableBrush
import com.example.ui.theme.CaribbeanGold
import com.example.ui.theme.DominicanBlue
import com.example.ui.theme.DominicanRed
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApunteScreen(
    entries: List<ApunteRoundEntry>,
    teamAName: String,
    teamBName: String,
    preferences: DominoPreferences,
    onUpdateTeamNames: (String, String) -> Unit,
    onAddRound: (team: String, basePoints: Int, capicua: Boolean, paso: Boolean, zapatera: Boolean, note: String) -> Unit,
    onUndo: () -> Unit,
    onResetAndSave: () -> Unit,
    onOpenCustomize: () -> Unit,
) {
    val context = LocalContext.current
    val totalA = remember(entries) { entries.filter { it.team == "Nosotros" }.sumOf { it.totalPoints } }
    val totalB = remember(entries) { entries.filter { it.team == "Ellos" }.sumOf { it.totalPoints } }
    val target = preferences.rules.targetScore

    var selectedTeam by remember { mutableStateOf("Nosotros") }
    var pointsInput by remember { mutableStateOf("") }
    var capicuaChecked by remember { mutableStateOf(false) }
    var pasoChecked by remember { mutableStateOf(false) }
    var zapateraChecked by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(resolveTableBrush(preferences.tableTheme)),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Apunte de Colmadón",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Meta a $target puntos • Reglas callejeras",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CaribbeanGold,
                        )
                    }
                    Row {
                        IconButton(onClick = onUndo, enabled = entries.isNotEmpty()) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer", tint = Color.White)
                        }
                        IconButton(onClick = onOpenCustomize) {
                            Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.cd_settings), tint = Color.White)
                        }
                    }
                }
            }

            // BIG SCORES CARD (Scales directly with user's Number Scale preference!)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ScoreColumn(
                                name = teamAName,
                                score = totalA,
                                target = target,
                                accent = DominicanBlue,
                                numberScale = preferences.numberScale.factor,
                                selected = selectedTeam == "Nosotros",
                                onSelect = { selectedTeam = "Nosotros" },
                                modifier = Modifier.weight(1f),
                            )
                            ScoreColumn(
                                name = teamBName,
                                score = totalB,
                                target = target,
                                accent = DominicanRed,
                                numberScale = preferences.numberScale.factor,
                                selected = selectedTeam == "Ellos",
                                onSelect = { selectedTeam = "Ellos" },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (totalA >= target || totalB >= target) {
                            val winner = if (totalA >= totalB) teamAName else teamBName
                            val isZapato = (totalA >= target && totalB == 0) || (totalB >= target && totalA == 0)
                            Surface(
                                color = DominicanRed,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (isZapato) "¡ZAPATO PARA $winner! ($totalA - $totalB)" else "¡GANÓ $winner! ($totalA - $totalB)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CaribbeanGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }

            // QUICK INPUT & STREET RULE BONUSES
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Anotar mano a: $selectedTeam",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selectedTeam == "Nosotros") DominicanBlue else DominicanRed,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = teamAName,
                                onValueChange = { onUpdateTeamNames(it, teamBName) },
                                label = { Text("Equipo 1") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = teamBName,
                                onValueChange = { onUpdateTeamNames(teamAName, it) },
                                label = { Text("Equipo 2") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        OutlinedTextField(
                            value = pointsInput,
                            onValueChange = { raw ->
                                if (raw.all { it.isDigit() } && raw.length <= 3) pointsInput = raw
                            },
                            label = { Text("Tantos de la mano") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("apunte_points_input"),
                        )

                        // Quick tap chips
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 20, 30, 40, 50).forEach { quick ->
                                AssistChipSafe(label = "+$quick") {
                                    val cur = pointsInput.toIntOrNull() ?: 0
                                    pointsInput = (cur + quick).toString()
                                }
                            }
                        }

                        // Street rules toggles
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = capicuaChecked,
                                onClick = { capicuaChecked = !capicuaChecked },
                                label = { Text("Capicúa (+${preferences.rules.capicuaBonus})") },
                            )
                            FilterChip(
                                selected = pasoChecked,
                                onClick = { pasoChecked = !pasoChecked },
                                label = { Text("Paso Corrido (+${preferences.rules.pasoCorridoBonus})") },
                            )
                            FilterChip(
                                selected = zapateraChecked,
                                onClick = { zapateraChecked = !zapateraChecked },
                                label = { Text("Zapatera x2") },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val base = pointsInput.toIntOrNull() ?: 0
                                    onAddRound(selectedTeam, base, capicuaChecked, pasoChecked, zapateraChecked, "")
                                    pointsInput = ""
                                    capicuaChecked = false
                                    pasoChecked = false
                                    zapateraChecked = false
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("add_apunte_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Sumar Puntos")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onResetAndSave,
                                enabled = entries.isNotEmpty(),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cerrar y Guardar")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareTxt = "Apunte Dominó RD: $teamAName $totalA - $totalB $teamBName (${entries.size} manos jugadas)."
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareTxt)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Compartir apunte"))
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_share), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compartir")
                            }
                        }
                    }
                }
            }

            // ROUND LOG
            items(entries, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Mano #${item.roundNumber} • ${if (item.team == "Nosotros") teamAName else teamBName}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(item.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "+${item.totalPoints}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (18f * preferences.numberScale.factor).sp,
                            color = if (item.team == "Nosotros") DominicanBlue else DominicanRed,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreColumn(
    name: String,
    score: Int,
    target: Int,
    accent: Color,
    numberScale: Float,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else Color.Transparent),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = accent, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                text = score.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (36f * numberScale).coerceAtMost(54f).sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Faltan ${(target - score).coerceAtLeast(0)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AssistChipSafe(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.height(38.dp),
    ) {
        Text(label, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
    }
}
