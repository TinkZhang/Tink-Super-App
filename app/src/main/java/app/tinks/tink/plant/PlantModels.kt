package app.tinks.tink.plant

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val DEFAULT_PLANT_DEX_SLOTS = 200

enum class PlantDexFilter(val label: String) {
    ALL("全部"),
    UNLOCKED("已点亮"),
    LOCKED("未解锁"),
}

data class PlantDexSlot(
    val slotNumber: Int,
    val species: PlantSpeciesDto?,
    val silhouetteVariant: Int,
) {
    val isUnlocked: Boolean get() = species != null
    val formattedSlotNumber: String get() = "#%03d".format(slotNumber)
}

data class PlantExplorerRank(
    val title: String,
    val emoji: String,
    val nextMilestone: Int,
)

fun plantExplorerRank(unlockedCount: Int): PlantExplorerRank = when {
    unlockedCount < 5 -> PlantExplorerRank("萌芽小探险家", "🌱", 5)
    unlockedCount < 20 -> PlantExplorerRank("草地小达人", "🍀", 20)
    unlockedCount < 50 -> PlantExplorerRank("花园小博士", "🌼", 50)
    unlockedCount < 100 -> PlantExplorerRank("森林守护者", "🌳", 100)
    unlockedCount < 200 -> PlantExplorerRank("自然博物官", "🦋", 200)
    else -> PlantExplorerRank("植物大百科冠军", "🏆", unlockedCount)
}

fun buildPlantDexSlots(
    species: List<PlantSpeciesDto>,
    totalSlots: Int = DEFAULT_PLANT_DEX_SLOTS,
): List<PlantDexSlot> {
    val bySlot = species.associateBy { it.slotNumber }
    val maxSlot = maxOf(
        DEFAULT_PLANT_DEX_SLOTS,
        totalSlots,
        species.maxOfOrNull { it.slotNumber } ?: 0,
    )
    return (1..maxSlot).map { slot ->
        PlantDexSlot(
            slotNumber = slot,
            species = bySlot[slot],
            silhouetteVariant = (slot - 1) % 6,
        )
    }
}

fun filterPlantDexSlots(
    slots: List<PlantDexSlot>,
    filter: PlantDexFilter,
): List<PlantDexSlot> = when (filter) {
    PlantDexFilter.ALL -> slots
    PlantDexFilter.UNLOCKED -> slots.filter { it.isUnlocked }
    PlantDexFilter.LOCKED -> slots.filter { !it.isUnlocked }
}

fun formatPlantDate(isoString: String?): String {
    if (isoString.isNullOrBlank()) return ""
    return runCatching {
        val instant = OffsetDateTime.parse(isoString)
            .atZoneSameInstant(ZoneId.systemDefault())
        instant.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))
    }.getOrElse {
        isoString.take(10)
    }
}

fun buildPlantSpeechText(species: PlantSpeciesDto): String = buildString {
    append(species.commonName)
    append("。")
    if (!species.familyName.isNullOrBlank()) {
        append("它属于")
        append(species.familyName)
        append("。")
    }
    append(species.description)
    if (!species.funFact.isNullOrBlank()) {
        append(" 小秘密：")
        append(species.funFact)
    }
}
