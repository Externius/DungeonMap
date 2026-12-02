package externius.rdmg.models

import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.TreasureValue

data class DungeonParams(
    val partyLevel: Int = 1,
    val partySize: Int = 4,
    val dungeonDifficulty: DungeonDifficulty = DungeonDifficulty.Medium,
    val treasureValue: TreasureValue = TreasureValue.Standard,
    val itemsRarity: ItemRarity = ItemRarity.Rare,
    val monsterType: String = "",
    val monsterList: List<Monster> = emptyList(),
    val treasureList: List<Treasures> = emptyList()
) {
    val treasurePercentage: Int
        get() = when (dungeonDifficulty) {
            DungeonDifficulty.Easy -> kotlin.random.Random.nextInt(20, 71)
            DungeonDifficulty.Medium -> kotlin.random.Random.nextInt(30, 81)
            DungeonDifficulty.Hard -> kotlin.random.Random.nextInt(40, 91)
            DungeonDifficulty.Deadly -> kotlin.random.Random.nextInt(50, 101)
        }

    val monsterPercentage: Int
        get() = when (dungeonDifficulty) {
            DungeonDifficulty.Easy -> kotlin.random.Random.nextInt(40, 81)
            DungeonDifficulty.Medium -> kotlin.random.Random.nextInt(50, 91)
            DungeonDifficulty.Hard -> kotlin.random.Random.nextInt(60, 101)
            DungeonDifficulty.Deadly -> kotlin.random.Random.nextInt(70, 101)
        }
}
