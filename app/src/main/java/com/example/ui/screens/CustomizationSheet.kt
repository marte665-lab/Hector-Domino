package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfileDto
import com.example.domain.DominoPreferences
import com.example.domain.DominoTile
import com.example.domain.NumberScaleOption
import com.example.domain.TableThemeOption
import com.example.domain.TextScaleOption
import com.example.domain.TileStyleOption
import com.example.ui.components.DominoTileView
import com.example.ui.components.resolveTableBrush
import com.example.ui.theme.CaribbeanGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizationSheet(
    preferences: DominoPreferences,
    profile: UserProfileDto,
    onDismiss: () -> Unit,
    onSave: (DominoPreferences, String, String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftPrefs by remember(preferences) { mutableStateOf(preferences) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var draftCountry by remember(profile.country) { mutableStateOf(profile.country) }
    var draftSkill by remember(profile.skillLevel) { mutableStateOf(profile.skillLevel) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Personaliza tu Mesa",
                    style = MaterialTheme.typography.headlineMedium,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                }
            }

            // Live mini table & tile preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(resolveTableBrush(draftPrefs.tableTheme)),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DominoTileView(
                        tile = DominoTile(6, 6),
                        tileStyle = draftPrefs.tileStyle,
                        numberScaleFactor = draftPrefs.numberScale.factor,
                        showNumericPips = draftPrefs.showNumericPips,
                        width = 42.dp,
                        height = 80.dp,
                    )
                    DominoTileView(
                        tile = DominoTile(6, 4),
                        tileStyle = draftPrefs.tileStyle,
                        numberScaleFactor = draftPrefs.numberScale.factor,
                        showNumericPips = draftPrefs.showNumericPips,
                        horizontal = true,
                        width = 42.dp,
                        height = 80.dp,
                    )
                }
            }

            // Text Size
            Text("Tamaño de Letras", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextScaleOption.entries.forEach { opt ->
                    FilterChip(
                        selected = draftPrefs.textScale == opt,
                        onClick = { draftPrefs = draftPrefs.copy(textScale = opt) },
                        label = { Text(opt.label) },
                        modifier = Modifier.testTag("text_scale_${opt.key}"),
                    )
                }
            }

            // Number / Pip Size
            Text("Tamaño de Números y Pintas", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberScaleOption.entries.forEach { opt ->
                    FilterChip(
                        selected = draftPrefs.numberScale == opt,
                        onClick = { draftPrefs = draftPrefs.copy(numberScale = opt) },
                        label = { Text(opt.label) },
                        modifier = Modifier.testTag("num_scale_${opt.key}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Mostrar Números en las Fichas", style = MaterialTheme.typography.titleMedium)
                    Text("Cambia los puntos clásicos por números grandes", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = draftPrefs.showNumericPips,
                    onCheckedChange = { draftPrefs = draftPrefs.copy(showNumericPips = it) },
                )
            }

            // Tile Colors
            Text("Color de las Fichas", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TileStyleOption.entries.forEach { opt ->
                    FilterChip(
                        selected = draftPrefs.tileStyle == opt,
                        onClick = { draftPrefs = draftPrefs.copy(tileStyle = opt) },
                        label = { Text(opt.label) },
                        modifier = Modifier.testTag("tile_style_${opt.key}"),
                    )
                }
            }

            // Table Theme
            Text("Tapete y Mesa Caribeña", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TableThemeOption.entries.forEach { opt ->
                    val isSel = draftPrefs.tableTheme == opt
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { draftPrefs = draftPrefs.copy(tableTheme = opt) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(resolveTableBrush(opt))
                                .border(
                                    width = if (isSel) 3.dp else 1.dp,
                                    color = if (isSel) CaribbeanGold else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSel) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(opt.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }

            HorizontalDivider()

            // Dominican Street Rules
            Text("Reglas Callejeras y de Colmadón", style = MaterialTheme.typography.titleMedium)
            RuleSwitchRow(
                title = "Capicúa (+30 pts)",
                subtitle = "Bono al pegar la última ficha por ambas puntas",
                checked = draftPrefs.rules.capicuaEnabled,
                onCheckedChange = {
                    draftPrefs = draftPrefs.copy(rules = draftPrefs.rules.copy(capicuaEnabled = it))
                },
            )
            RuleSwitchRow(
                title = "Zapatera (Doble)",
                subtitle = "Victoria doble si el rival queda en 0 puntos",
                checked = draftPrefs.rules.zapateraEnabled,
                onCheckedChange = {
                    draftPrefs = draftPrefs.copy(rules = draftPrefs.rules.copy(zapateraEnabled = it))
                },
            )
            RuleSwitchRow(
                title = "Mesa Grande / Paso Corrido",
                subtitle = "Bono +25 si todos los rivales pasan seguidos",
                checked = draftPrefs.rules.mesaGrandeEnabled,
                onCheckedChange = {
                    draftPrefs = draftPrefs.copy(rules = draftPrefs.rules.copy(mesaGrandeEnabled = it))
                },
            )

            Text("Puntos Meta de la Partida", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(100, 150, 200, 300).forEach { pts ->
                    FilterChip(
                        selected = draftPrefs.rules.targetScore == pts,
                        onClick = {
                            draftPrefs = draftPrefs.copy(rules = draftPrefs.rules.copy(targetScore = pts))
                        },
                        label = { Text("$pts pts") },
                    )
                }
            }

            HorizontalDivider()

            // Music & Sound
            Text("Música Caribeña y Efectos", style = MaterialTheme.typography.titleMedium)
            RuleSwitchRow(
                title = "Música de Fondo",
                subtitle = "Ritmo merengue-son de colmadón",
                checked = draftPrefs.musicEnabled,
                onCheckedChange = { draftPrefs = draftPrefs.copy(musicEnabled = it) },
            )
            if (draftPrefs.musicEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Volumen", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(12.dp))
                    Slider(
                        value = draftPrefs.musicVolume,
                        onValueChange = { draftPrefs = draftPrefs.copy(musicVolume = it) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            RuleSwitchRow(
                title = "Sonidos de Fichas",
                subtitle = "Golpe en la mesa y fanfarria de Capicúa",
                checked = draftPrefs.sfxEnabled,
                onCheckedChange = { draftPrefs = draftPrefs.copy(sfxEnabled = it) },
            )

            HorizontalDivider()

            // Player Profile
            Text("Tu Perfil en el Ranking", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = draftName,
                onValueChange = { if (it.length <= 40) draftName = it },
                label = { Text("Apodo en la mesa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("País", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("RD", "US", "PR", "ES", "CO", "MX", "GLOBAL").forEach { code ->
                    FilterChip(
                        selected = draftCountry == code,
                        onClick = { draftCountry = code },
                        label = { Text(code) },
                    )
                }
            }
            Text("Nivel", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Principiante", "Colmadero", "Maestro", "Leyenda").forEach { lvl ->
                    FilterChip(
                        selected = draftSkill == lvl,
                        onClick = { draftSkill = lvl },
                        label = { Text(lvl) },
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(draftPrefs, draftName, draftCountry, draftSkill)
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_customization_button"),
            ) {
                Text("Guardar y Aplicar Cambios")
            }
        }
    }
}

@Composable
private fun RuleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
