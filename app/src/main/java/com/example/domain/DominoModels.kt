package com.example.domain

import kotlin.math.abs

data class DominoTile(
    val left: Int,
    val right: Int,
) {
    val isDouble: Boolean get() = left == right
    val pipSum: Int get() = left + right
    val keyString: String get() = "$left-$right"

    fun matches(value: Int): Boolean = value == -1 || left == value || right == value

    fun flipped(): DominoTile = DominoTile(right, left)

    fun otherValue(matched: Int): Int = if (left == matched) right else left

    companion object {
        fun parse(raw: String): DominoTile? {
            val parts = raw.trim().split("-", "|", ":")
            if (parts.size != 2) return null
            val a = parts[0].toIntOrNull()?.coerceIn(0, 6) ?: return null
            val b = parts[1].toIntOrNull()?.coerceIn(0, 6) ?: return null
            return DominoTile(a, b)
        }

        fun fullDoubleSixDeck(): List<DominoTile> {
            val list = ArrayList<DominoTile>(28)
            for (i in 0..6) {
                for (j in i..6) {
                    list.add(DominoTile(i, j))
                }
            }
            return list
        }
    }
}

enum class PlaySide {
    FIRST,
    LEFT,
    RIGHT,
}

data class BoardPlacement(
    val tile: DominoTile,
    val playedBySeat: Int,
) {
    val isDouble: Boolean get() = tile.isDouble
}

data class DominoRulesConfig(
    val capicuaEnabled: Boolean = true,
    val zapateraEnabled: Boolean = true,
    val mesaGrandeEnabled: Boolean = true,
    val targetScore: Int = 200,
    val capicuaBonus: Int = 30,
    val pasoCorridoBonus: Int = 25,
    val doubleSixLead: Boolean = true,
)

enum class BotDifficulty(val label: String, val subtitle: String) {
    COLMADERO("Colmadero", "Relajado, ideal para calentar el brazo"),
    AVENTAJADO("Aventajado", "Cuida los dobles y cuenta pintas"),
    TIBURON("Tiburón del Malecón", "Calcula el tranque y cuadra al compañero"),
}

enum class TextScaleOption(val key: String, val label: String, val factor: Float) {
    SMALL("small", "Pequeña", 0.88f),
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Grande", 1.15f),
    XLARGE("xlarge", "Extra", 1.30f);

    companion object {
        fun fromKey(key: String): TextScaleOption = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class NumberScaleOption(val key: String, val label: String, val factor: Float) {
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Grande", 1.20f),
    XLARGE("xlarge", "Gigante", 1.38f);

    companion object {
        fun fromKey(key: String): NumberScaleOption = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class TileStyleOption(val key: String, val label: String) {
    IVORY("ivory", "Marfil Clásico"),
    EBONY("ebony", "Ébano Nocturno"),
    FLAG_BLUE("flag_blue", "Azul Bandera"),
    MAHOGANY("mahogany", "Caoba RD");

    companion object {
        fun fromKey(key: String): TileStyleOption = entries.firstOrNull { it.key == key } ?: IVORY
    }
}

enum class TableThemeOption(val key: String, val label: String) {
    COLMADON_GREEN("colmadon_green", "Paño Colmadón"),
    MAHOGANY_DARK("mahogany_dark", "Caoba Tallada"),
    CARIBBEAN_TEAL("caribbean_teal", "Mar Caribe"),
    STREET_CONCRETE("street_concrete", "Callejón Urbano");

    companion object {
        fun fromKey(key: String): TableThemeOption = entries.firstOrNull { it.key == key } ?: COLMADON_GREEN
    }
}

data class DominoPreferences(
    val textScale: TextScaleOption = TextScaleOption.NORMAL,
    val numberScale: NumberScaleOption = NumberScaleOption.LARGE,
    val tileStyle: TileStyleOption = TileStyleOption.IVORY,
    val tableTheme: TableThemeOption = TableThemeOption.COLMADON_GREEN,
    val showNumericPips: Boolean = false,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val rules: DominoRulesConfig = DominoRulesConfig(),
)

data class StoryChapter(
    val id: Int,
    val title: String,
    val location: String,
    val rivalName: String,
    val rivalQuote: String,
    val lore: String,
    val difficulty: BotDifficulty,
    val targetScore: Int,
    val capicuaRequired: Boolean,
    val zapateraEnabled: Boolean,
    val rewardCoins: Int,
)

object DominicanStoryCatalog {
    val chapters: List<StoryChapter> = listOf(
        StoryChapter(
            id = 1,
            title = "El Colmadón de Villa Juana",
            location = "Santo Domingo • Esquina Caliente",
            rivalName = "Don Chucho",
            rivalQuote = "Aquí el que no sabe contar pintas paga los refrescos.",
            lore = "En el colmadón del barrio la mesa nunca se enfría. Entre bachata suave y golpes de ficha en madera, aprendes la salida por la doble seis y el respeto al compañero.",
            difficulty = BotDifficulty.COLMADERO,
            targetScore = 100,
            capicuaRequired = true,
            zapateraEnabled = true,
            rewardCoins = 120,
        ),
        StoryChapter(
            id = 2,
            title = "Sombra del Parque Independencia",
            location = "Zona Colonial • Tardes de Dominó",
            rivalName = "La Prima Yaniris",
            rivalQuote = "Te voy a dar una capicúa que va a sonar hasta la Conde.",
            lore = "Los veteranos juegan a oído y memoria: cuentan cada ficha que cae al paño. Si dejas las dos puntas abiertas para tu última ficha, ¡grita Capicúa y suma +30!",
            difficulty = BotDifficulty.COLMADERO,
            targetScore = 150,
            capicuaRequired = true,
            zapateraEnabled = true,
            rewardCoins = 180,
        ),
        StoryChapter(
            id = 3,
            title = "Brisa del Malecón",
            location = "Avenida George Washington • Frente al Mar",
            rivalName = "El Capitán Moreta",
            rivalQuote = "Si te doy zapato hoy, no vuelves a la mesa hasta el domingo.",
            lore = "En Mesa Grande cada paso corrido vale oro y dejar al rival en cero puntos activa la temida Zapatera doble. El sonido de las olas acompaña la estrategia.",
            difficulty = BotDifficulty.AVENTAJADO,
            targetScore = 200,
            capicuaRequired = true,
            zapateraEnabled = true,
            rewardCoins = 260,
        ),
        StoryChapter(
            id = 4,
            title = "Noche en Santiago de los Caballeros",
            location = "El Monumento • Mesa de Maestros",
            rivalName = "Papá Cibao",
            rivalQuote = "Aquí se tranca el juego con cálculo frío, compadre.",
            lore = "El Cibao aporta disciplina táctica: cuadra la pinta fuerte de tu pareja, esconde tu fallo y fuerza el tranque cuando tu equipo tenga menos tantos.",
            difficulty = BotDifficulty.AVENTAJADO,
            targetScore = 200,
            capicuaRequired = true,
            zapateraEnabled = true,
            rewardCoins = 350,
        ),
        StoryChapter(
            id = 5,
            title = "Copa Nacional del Caribe",
            location = "Gran Arena Caribe • Final de Campeones",
            rivalName = "El Tiburón de San Pedro",
            rivalQuote = "Bienvenido a las grandes ligas del dominó dominicano.",
            lore = "La cima del dominó criollo: partidas a 200 puntos con todas las reglas callejeras encendidas. Solo quien domina la Capicúa, la Zapatera y el Tranque levanta el trofeo.",
            difficulty = BotDifficulty.TIBURON,
            targetScore = 200,
            capicuaRequired = true,
            zapateraEnabled = true,
            rewardCoins = 500,
        ),
    )
}

data class ApunteRoundEntry(
    val id: Long,
    val roundNumber: Int,
    val team: String, // "Nosotros" or "Ellos"
    val basePoints: Int,
    val capicuaBonus: Int,
    val pasoBonus: Int,
    val zapateraApplied: Boolean,
    val note: String,
) {
    val totalPoints: Int get() = basePoints + capicuaBonus + pasoBonus
}

data class ValidMove(
    val tile: DominoTile,
    val side: PlaySide,
    val wouldBeCapicua: Boolean = false,
)

data class DominoRoundSummary(
    val winnerTeam: String, // "Nosotros", "Ellos", or "Empate"
    val reason: String,
    val pointsAwarded: Int,
    val isCapicua: Boolean,
    val isZapatera: Boolean,
    val matchFinished: Boolean,
)

data class DominoGameState(
    val playerCount: Int = 4,
    val playerNames: List<String> = listOf("Tú", "Rival 1", "Tu Pareja", "Rival 2"),
    val hands: List<List<DominoTile>> = List(4) { emptyList() },
    val boneyard: List<DominoTile> = emptyList(),
    val board: List<BoardPlacement> = emptyList(),
    val leftEnd: Int = -1,
    val rightEnd: Int = -1,
    val currentTurn: Int = 0,
    val teamAScore: Int = 0, // Seat 0 & Seat 2 (Nosotros)
    val teamBScore: Int = 0, // Seat 1 & Seat 3 (Ellos)
    val roundNumber: Int = 1,
    val passStreak: Int = 0,
    val lastLeaderSeat: Int = 0,
    val lastActionBanner: String = "¡Salida por la doble seis!",
    val lastHighlightEffect: String = "", // "CAPICÚA", "ZAPATERA", "PASO CORRIDO", "TRANQUE"
    val capicuaCountMatch: Int = 0,
    val zapateraTriggeredMatch: Boolean = false,
    val rules: DominoRulesConfig = DominoRulesConfig(),
    val roundSummary: DominoRoundSummary? = null,
    val dealEpoch: Int = 1,
)
