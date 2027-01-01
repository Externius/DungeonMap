package externius.rdmg.models

import externius.rdmg.database.DungeonEntity
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.RoamingMonsterFrequency
import externius.rdmg.models.enums.RoomDensity
import externius.rdmg.models.enums.RoomSize
import externius.rdmg.models.enums.TrapFrequency
import externius.rdmg.models.enums.TreasureValue
import externius.rdmg.ui.screens.MainFormState

data class DungeonConfig(
    val dungeonDifficultyEnum: DungeonDifficulty = DungeonDifficulty.Medium,
    val dungeonSizeEnum: DungeonSize = DungeonSize.Small,
    val roomDensityEnum: RoomDensity = RoomDensity.Low,
    val roomSizeEnum: RoomSize = RoomSize.Small,
    val trapFrequencyEnum: TrapFrequency = TrapFrequency.None,
    val roamingMonsterFrequencyEnum: RoamingMonsterFrequency = RoamingMonsterFrequency.None,
    val treasureValueEnum: TreasureValue = TreasureValue.Standard,
    val itemRarityEnum: ItemRarity = ItemRarity.Rare,
    val hasCorridor: Boolean = false,
    val hasDeadEnds: Boolean = false,
    val partyLevel: Int = 1,
    val partySize: Int = 4,
    val monsterType: String? = null,
    val theme: String? = null,
    val jsonMonster: String? = null,
    val jsonTreasure: String? = null,
) {
    val dungeonDifficulty: Int get() = dungeonDifficultyEnum.index
    val dungeonSize: Int get() = dungeonSizeEnum.gridValue
    val roomDensity: Int get() = roomDensityEnum.percentValue
    val roomSize: Int get() = roomSizeEnum.percentValue
    val traps: Int get() = trapFrequencyEnum.percentValue
    val roamingMonsters: Int get() = roamingMonsterFrequencyEnum.percentValue
    val treasureValue: Double get() = treasureValueEnum.multiplier
    val itemsRarity: Int get() = itemRarityEnum.level
}

fun MainFormState.toDungeonConfig(
    jsonMonster: String? = null,
    jsonTreasure: String? = null,
): DungeonConfig {
    return DungeonConfig(
        dungeonDifficultyEnum = dungeonDifficulty,
        dungeonSizeEnum = dungeonSize,
        roomDensityEnum = roomDensity,
        roomSizeEnum = roomSize,
        trapFrequencyEnum = traps,
        roamingMonsterFrequencyEnum = roamingMonsters,
        treasureValueEnum = treasureValue,
        itemRarityEnum = itemsRarity,
        hasCorridor = isCorridorsYes,
        hasDeadEnds = YesNoOptions.parse(deadEnds),
        partyLevel = partyLevel.toIntOrNull() ?: 1,
        partySize = partySize.toIntOrNull() ?: 4,
        monsterType = monsterType.takeIf { it.isNotBlank() }?.lowercase(),
        theme = theme.takeIf { it.isNotBlank() }?.lowercase(),
        jsonMonster = jsonMonster,
        jsonTreasure = jsonTreasure,
    )
}

fun DungeonEntity.toDungeonConfig(
    jsonMonster: String? = null,
    jsonTreasure: String? = null,
    fallbackTheme: String? = null,
): DungeonConfig {
    return DungeonConfig(
        dungeonDifficultyEnum = dungeonDifficulty?.let { DungeonDifficulty.fromString(it) }
            ?: DungeonDifficulty.Medium,
        dungeonSizeEnum = dungeonSize?.let { DungeonSize.fromString(it) }
            ?: DungeonSize.Small,
        roomDensityEnum = roomDensity?.let { RoomDensity.fromString(it) }
            ?: RoomDensity.Low,
        roomSizeEnum = roomSize?.let { RoomSize.fromString(it) }
            ?: RoomSize.Small,
        trapFrequencyEnum = traps?.let { TrapFrequency.fromString(it) }
            ?: TrapFrequency.None,
        roamingMonsterFrequencyEnum = roamingMonsters?.let { RoamingMonsterFrequency.fromString(it) }
            ?: RoamingMonsterFrequency.None,
        treasureValueEnum = treasureValue?.let { TreasureValue.fromString(it) }
            ?: TreasureValue.Standard,
        itemRarityEnum = itemsRarity?.let { ItemRarity.fromString(it) }
            ?: ItemRarity.Rare,
        hasCorridor = corridors?.let { YesNoOptions.parse(it) } ?: false,
        hasDeadEnds = deadEnds?.let { YesNoOptions.parse(it) } ?: false,
        partyLevel = partyLevel?.toIntOrNull() ?: 1,
        partySize = partySize?.toIntOrNull() ?: 4,
        monsterType = monsterType?.takeIf { it.isNotBlank() }?.lowercase(),
        theme = fallbackTheme?.takeIf { it.isNotBlank() }?.lowercase(),
        jsonMonster = jsonMonster,
        jsonTreasure = jsonTreasure,
    )
}
