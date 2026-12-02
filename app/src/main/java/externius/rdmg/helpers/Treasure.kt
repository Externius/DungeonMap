package externius.rdmg.helpers

import externius.rdmg.models.DungeonParams
import externius.rdmg.models.Treasures
import externius.rdmg.models.enums.DungeonDifficulty
import kotlin.math.floor

internal object Treasure {
    private const val BASE = "Treasures: "

    private val treasureGP = intArrayOf(
        0, 300, 600, 900, 1200, 1600, 2000, 2600, 3400, 4500, 5800,
        7500, 9800, 13000, 17000, 22000, 28000, 36000, 47000, 61000, 80000
    )

    private val itemCount = intArrayOf(
        0, 4, 4, 5, 5, 7, 7, 8, 8, 8, 9,
        9, 9, 9, 9, 12, 12, 12, 15, 15, 15
    )

    private fun getFiltered(
        params: DungeonParams,
        sumValue: Int
    ): List<Treasures> {
        val result = mutableListOf<Treasures>()
        if (params.monsterType.equals("any", ignoreCase = true)) {
            for (treasure in params.treasureList) {
                val rarity = treasure.rarity ?: 0
                val cost = treasure.cost ?: 0
                if (rarity <= params.itemsRarity.level && cost < sumValue) {
                    result.add(treasure)
                }
            }
        } else {
            for (treasure in params.treasureList) {
                val rarity = treasure.rarity ?: 0
                val cost = treasure.cost ?: 0
                val types = treasure.types
                if (rarity <= params.itemsRarity.level && cost < sumValue && types != null && types.contains(
                        params.monsterType
                    )
                ) {
                    result.add(treasure)
                }
            }
        }
        return result
    }

    fun getTreasure(params: DungeonParams, dungeonHelper: DungeonHelper): String {
        if (floor(Math.random() * 100) > params.treasurePercentage) {
            return "${BASE}Empty"
        }
        val sumValue = (treasureGP[params.partyLevel] * params.treasureValue.multiplier).toInt()
        val filteredTreasures = getFiltered(params, sumValue)
        return BASE + calcTreasure(
            filteredTreasures,
            params.dungeonDifficulty,
            params.partyLevel,
            sumValue,
            dungeonHelper
        )
    }

    private fun calcTreasure(
        filteredTreasures: List<Treasures>,
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        sumValue: Int,
        dungeonHelper: DungeonHelper
    ): String {
        val sb = StringBuilder()
        var currentValue = 0
        val targetItemCount = getItemsCount(dungeonDifficulty, partyLevel, dungeonHelper)
        var currentCount = 0
        var maxAttempt = filteredTreasures.size * 2
        val finalList = mutableListOf<Treasures>()
        while (currentCount < targetItemCount && maxAttempt > 0 && filteredTreasures.isNotEmpty()) {
            val currentTreasure =
                filteredTreasures[dungeonHelper.getRandomInt(0, filteredTreasures.size)]
            val cost = currentTreasure.cost ?: 0
            if (currentValue + cost < sumValue) {
                currentValue += cost
                finalList.add(currentTreasure)
                currentCount++
            }
            maxAttempt--
        }
        val map = mutableMapOf<Treasures, Int>()
        for (temp in finalList) {
            map[temp] = (map[temp] ?: 0) + 1
        }
        for ((key, value) in map) {
            if (value > 1) {
                sb.append(value).append("x ")
            }
            sb.append(key.name).append(", ")
        }
        sb.append(dungeonHelper.getRandomInt(1, sumValue - currentValue))
        sb.append(" gp")
        return sb.toString()
    }

    private fun getItemsCount(
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        dungeonHelper: DungeonHelper
    ): Int {
        return when (dungeonDifficulty) {
            DungeonDifficulty.Easy -> dungeonHelper.getRandomInt(0, itemCount[partyLevel])
            DungeonDifficulty.Medium -> dungeonHelper.getRandomInt(2, itemCount[partyLevel])
            DungeonDifficulty.Hard -> dungeonHelper.getRandomInt(3, itemCount[partyLevel])
            DungeonDifficulty.Deadly -> dungeonHelper.getRandomInt(4, itemCount[partyLevel])
        }
    }
}
