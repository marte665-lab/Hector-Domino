package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BoardPlacement
import com.example.domain.DominoTile
import com.example.domain.TableThemeOption
import com.example.domain.TileStyleOption
import com.example.ui.theme.CaribbeanEmerald
import com.example.ui.theme.CaribbeanGold
import com.example.ui.theme.CaribbeanTurquoise
import com.example.ui.theme.ColmadonGreenLight
import com.example.ui.theme.DominicanRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyWarm
import com.example.ui.theme.StreetConcreteDark
import com.example.ui.theme.StreetConcreteLight
import com.example.ui.theme.TileEbonyBg
import com.example.ui.theme.TileEbonyBorder
import com.example.ui.theme.TileEbonyDoublePip
import com.example.ui.theme.TileEbonyPip
import com.example.ui.theme.TileFlagBlueBg
import com.example.ui.theme.TileFlagBlueBorder
import com.example.ui.theme.TileFlagBlueDoublePip
import com.example.ui.theme.TileFlagBluePip
import com.example.ui.theme.TileIvoryBg
import com.example.ui.theme.TileIvoryBorder
import com.example.ui.theme.TileIvoryDoublePip
import com.example.ui.theme.TileIvoryPip
import com.example.ui.theme.TileMahoganyBg
import com.example.ui.theme.TileMahoganyBorder
import com.example.ui.theme.TileMahoganyDoublePip
import com.example.ui.theme.TileMahoganyPip
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class TilePalette(
    val bg: Color,
    val border: Color,
    val pip: Color,
    val doublePip: Color,
    val divider: Color,
)

fun resolveTilePalette(style: TileStyleOption): TilePalette = when (style) {
    TileStyleOption.IVORY -> TilePalette(TileIvoryBg, TileIvoryBorder, TileIvoryPip, TileIvoryDoublePip, Color(0xFFBBA992))
    TileStyleOption.EBONY -> TilePalette(TileEbonyBg, TileEbonyBorder, TileEbonyPip, TileEbonyDoublePip, Color(0xFF54617A))
    TileStyleOption.FLAG_BLUE -> TilePalette(TileFlagBlueBg, TileFlagBlueBorder, TileFlagBluePip, TileFlagBlueDoublePip, Color(0xFF7BB3FF))
    TileStyleOption.MAHOGANY -> TilePalette(TileMahoganyBg, TileMahoganyBorder, TileMahoganyPip, TileMahoganyDoublePip, Color(0xFFC07F58))
}

fun resolveTableBrush(theme: TableThemeOption): Brush = when (theme) {
    TableThemeOption.COLMADON_GREEN -> Brush.radialGradient(listOf(ColmadonGreenLight, CaribbeanEmerald, Color(0xFF063225)))
    TableThemeOption.MAHOGANY_DARK -> Brush.radialGradient(listOf(MahoganyWarm, MahoganyDark, Color(0xFF1B0B04)))
    TableThemeOption.CARIBBEAN_TEAL -> Brush.radialGradient(listOf(CaribbeanTurquoise, Color(0xFF005B52), Color(0xFF003631)))
    TableThemeOption.STREET_CONCRETE -> Brush.radialGradient(listOf(StreetConcreteLight, StreetConcreteDark, Color(0xFF14171D)))
}

@Composable
fun DominoTileView(
    tile: DominoTile,
    tileStyle: TileStyleOption,
    numberScaleFactor: Float,
    showNumericPips: Boolean,
    horizontal: Boolean = false,
    width: Dp = 46.dp,
    height: Dp = 88.dp,
    playable: Boolean = false,
    selected: Boolean = false,
    isCapicuaGlow: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val palette = resolveTilePalette(tileStyle)
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.09f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tile_select_scale",
    )
    val borderColor = when {
        isCapicuaGlow -> CaribbeanGold
        selected -> CaribbeanGold
        playable -> Color(0xFF69F0AE)
        else -> palette.border
    }
    val borderWidth = if (selected || isCapicuaGlow || playable) 2.2.dp else 1.2.dp

    val actualW = if (horizontal) height else width
    val actualH = if (horizontal) width else height

    Surface(
        modifier = modifier
            .size(actualW, actualH)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (selected) -8f else 0f
            }
            .shadow(elevation = if (selected) 10.dp else 4.dp, shape = RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(10.dp),
        color = palette.bg,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        if (horizontal) {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                TileHalf(
                    value = tile.left,
                    pipColor = if (tile.isDouble) palette.doublePip else palette.pip,
                    numberScale = numberScaleFactor,
                    showNumbers = showNumericPips,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(actualH * 0.72f)
                        .background(palette.divider),
                )
                TileHalf(
                    value = tile.right,
                    pipColor = if (tile.isDouble) palette.doublePip else palette.pip,
                    numberScale = numberScaleFactor,
                    showNumbers = showNumericPips,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                TileHalf(
                    value = tile.left,
                    pipColor = if (tile.isDouble) palette.doublePip else palette.pip,
                    numberScale = numberScaleFactor,
                    showNumbers = showNumericPips,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .height(1.5.dp)
                        .width(actualW * 0.72f)
                        .background(palette.divider),
                )
                TileHalf(
                    value = tile.right,
                    pipColor = if (tile.isDouble) palette.doublePip else palette.pip,
                    numberScale = numberScaleFactor,
                    showNumbers = showNumericPips,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun TileHalf(
    value: Int,
    pipColor: Color,
    numberScale: Float,
    showNumbers: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (showNumbers) {
            Text(
                text = value.toString(),
                color = pipColor,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (16f * numberScale).sp,
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.5.dp)) {
                val w = size.width
                val h = size.height
                val r = (minOf(w, h) * 0.135f * numberScale.coerceIn(0.85f, 1.35f))
                val cx = w / 2f
                val cy = h / 2f
                val lx = w * 0.24f
                val rx = w * 0.76f
                val ty = h * 0.24f
                val by = h * 0.76f

                val pts: List<Offset> = when (value) {
                    1 -> listOf(Offset(cx, cy))
                    2 -> listOf(Offset(lx, ty), Offset(rx, by))
                    3 -> listOf(Offset(lx, ty), Offset(cx, cy), Offset(rx, by))
                    4 -> listOf(Offset(lx, ty), Offset(rx, ty), Offset(lx, by), Offset(rx, by))
                    5 -> listOf(Offset(lx, ty), Offset(rx, ty), Offset(cx, cy), Offset(lx, by), Offset(rx, by))
                    6 -> listOf(
                        Offset(lx, ty), Offset(rx, ty),
                        Offset(lx, cy), Offset(rx, cy),
                        Offset(lx, by), Offset(rx, by),
                    )
                    else -> emptyList()
                }
                for (pt in pts) {
                    drawCircle(color = pipColor, radius = r, center = pt)
                }
            }
        }
    }
}

@Composable
fun DealtHandTile(
    tile: DominoTile,
    index: Int,
    dealEpoch: Int,
    tileStyle: TileStyleOption,
    numberScaleFactor: Float,
    showNumericPips: Boolean,
    playable: Boolean,
    selected: Boolean,
    isCapicuaGlow: Boolean,
    onClick: () -> Unit,
) {
    val offsetY = remember(dealEpoch, index) { Animatable(-180f) }
    val alphaAnim = remember(dealEpoch, index) { Animatable(0f) }

    LaunchedEffect(dealEpoch, index) {
        offsetY.snapTo(-180f)
        alphaAnim.snapTo(0f)
        delay(index * 45L)
        alphaAnim.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
        offsetY.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    DominoTileView(
        tile = tile,
        tileStyle = tileStyle,
        numberScaleFactor = numberScaleFactor,
        showNumericPips = showNumericPips,
        horizontal = false,
        width = 44.dp,
        height = 84.dp,
        playable = playable,
        selected = selected,
        isCapicuaGlow = isCapicuaGlow,
        onClick = onClick,
        modifier = Modifier
            .testTag("hand_tile_${tile.keyString}")
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .graphicsLayer { alpha = alphaAnim.value },
    )
}

@Composable
fun DominoSnakeBoard(
    board: List<BoardPlacement>,
    leftEnd: Int,
    rightEnd: Int,
    tileStyle: TileStyleOption,
    numberScaleFactor: Float,
    showNumericPips: Boolean,
    canPlayLeft: Boolean,
    canPlayRight: Boolean,
    onPlayLeft: () -> Unit,
    onPlayRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (board.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    text = "MESA LISTA",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Toca tu ficha de salida para abrir el juego",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        } else {
            val isTabletOrWide = maxWidth > 540.dp
            val tileShort = if (isTabletOrWide) 32.dp else 27.dp
            val tileLong = if (isTabletOrWide) 60.dp else 52.dp
            val perRow = ((maxWidth - 28.dp) / (tileLong + 6.dp)).toInt().coerceIn(4, 9)
            val rows = board.chunked(perRow)
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (canPlayLeft) {
                    EndActionChip(
                        label = "Jugar Izquierda ($leftEnd)",
                        onClick = onPlayLeft,
                        modifier = Modifier.testTag("play_left_end_button"),
                    )
                }

                rows.forEachIndexed { rowIdx, rowItems ->
                    val reverseRow = rowIdx % 2 == 1
                    val ordered = if (reverseRow) rowItems.reversed() else rowItems
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ordered.forEach { placement ->
                            val displayTile = if (reverseRow) placement.tile.flipped() else placement.tile
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                            ) {
                                DominoTileView(
                                    tile = displayTile,
                                    tileStyle = tileStyle,
                                    numberScaleFactor = numberScaleFactor * 0.88f,
                                    showNumericPips = showNumericPips,
                                    horizontal = !placement.isDouble,
                                    width = tileShort,
                                    height = tileLong,
                                )
                            }
                        }
                    }
                }

                if (canPlayRight) {
                    EndActionChip(
                        label = "Jugar Derecha ($rightEnd)",
                        onClick = onPlayRight,
                        modifier = Modifier.testTag("play_right_end_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun EndActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = CaribbeanGold,
        border = BorderStroke(1.5.dp, Color.White),
        shadowElevation = 6.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF1E1300),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun MiniTileBackRow(
    count: Int,
    tileStyle: TileStyleOption,
    modifier: Modifier = Modifier,
) {
    val palette = resolveTilePalette(tileStyle)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(count.coerceIn(0, 7)) {
            Box(
                modifier = Modifier
                    .size(width = 7.dp, height = 12.dp)
                    .background(palette.bg.copy(alpha = 0.92f), RoundedCornerShape(2.dp))
                    .border(0.6.dp, palette.border, RoundedCornerShape(2.dp)),
            )
        }
    }
}
