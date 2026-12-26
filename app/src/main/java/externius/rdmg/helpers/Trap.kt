package externius.rdmg.helpers

import externius.rdmg.models.enums.DungeonDifficulty

private data class TrapTemplate(
    val name: String,
    val saveAttribute: String,
    val spotDc: String,
    val disableDc: String,
    val disableSkill: String,
    val hasAttackBonus: Boolean,
    val damageType: String,
    val condition: String = ""
)

internal object Trap {
    private val trapSeverity = arrayOf("Setback", "Dangerous", "Deadly")
    private val trapSave = intArrayOf(10, 12, 16, 21)
    private val trapAttackBonus = intArrayOf(3, 6, 9, 13)
    private val trapDmgSeverity = arrayOf(
        intArrayOf(1, 2, 4),
        intArrayOf(2, 4, 10),
        intArrayOf(4, 10, 18),
        intArrayOf(10, 18, 24)
    )

    private val trapKind = listOf(
        TrapTemplate("Collapsing Roof", "Dexterity", "10", "15", "Dexterity", false, "bludgeoning"),
        TrapTemplate("Falling Net", "Strength", "10", "15", "Dexterity", false, "", "restrained."),
        TrapTemplate(
            "Fire-Breathing Statue",
            "Dexterity",
            "15",
            "13",
            "Dispel Magic",
            false,
            "fire"
        ),
        TrapTemplate("Spiked Pit", "Constitution", "15", "15", "Intelligence", false, "piercing"),
        TrapTemplate("Locking Pit", "Strength", "10", "15", "Intelligence", false, "", "locked."),
        TrapTemplate("Poison Darts", "Constitution", "15", "15", "Intelligence", true, "poison"),
        TrapTemplate("Poison Needle", "Constitution", "15", "15", "Dexterity", false, "poison"),
        TrapTemplate(
            "Rolling Sphere",
            "Dexterity",
            "15",
            "15",
            "Intelligence",
            false,
            "bludgeoning"
        )
    )

    private val trapDoorKind = listOf(
        TrapTemplate("Fire trap", "Dexterity", "10", "15", "Intelligence", false, "fire"),
        TrapTemplate(
            "Lock Covered in Dragon Bile",
            "Constitution",
            "10",
            "15",
            "Intelligence",
            false,
            "poison"
        ),
        TrapTemplate("Hail of Needles", "Dexterity", "15", "13", "Dexterity", false, "piercing"),
        TrapTemplate(
            "Stone Blocks from Ceiling",
            "Dexterity",
            "15",
            "15",
            "Intelligence",
            true,
            "bludgeoning"
        ),
        TrapTemplate(
            "Doorknob Smeared with Contact Poison",
            "Constitution",
            "15",
            "10",
            "Intelligence",
            false,
            "poison"
        ),
        TrapTemplate("Poison Darts", "Constitution", "15", "15", "Intelligence", true, "poison"),
        TrapTemplate("Poison Needle", "Constitution", "15", "15", "Dexterity", false, "poison"),
        TrapTemplate("Energy Drain", "Constitution", "15", "15", "Dispel Magic", false, "necrotic")
    )

    private fun getTrapAttackBonus(
        trap: TrapTemplate,
        trapDanger: Int,
        dungeonHelper: DungeonHelper
    ): String {
        return if (trap.hasAttackBonus) {
            val min = trapAttackBonus[trapDanger]
            val max = trapAttackBonus[trapDanger + 1]
            ", (attack bonus +" + dungeonHelper.getRandomInt(min, max) + ")."
        } else {
            "."
        }
    }

    private fun getTrapSaveDC(trapDanger: Int, dungeonHelper: DungeonHelper): Int {
        val min = trapSave[trapDanger]
        val max = trapSave[trapDanger + 1]
        return dungeonHelper.getRandomInt(min, max)
    }

    private fun getTrapDamage(trapDanger: Int, partyLevel: Int): Int {
        return if (partyLevel < 5) {
            trapDmgSeverity[0][trapDanger]
        } else if (partyLevel < 11) {
            trapDmgSeverity[1][trapDanger]
        } else if (partyLevel < 17) {
            trapDmgSeverity[2][trapDanger]
        } else {
            trapDmgSeverity[3][trapDanger]
        }
    }

    fun getTrapName(count: Int): String {
        return "#TRAP$count#"
    }

    private fun getTrapDanger(
        dungeonDifficulty: DungeonDifficulty,
        dungeonHelper: DungeonHelper
    ): Int {
        return when (dungeonDifficulty) {
            DungeonDifficulty.Easy -> dungeonHelper.getRandomInt(0, 1)
            DungeonDifficulty.Medium, DungeonDifficulty.Hard -> dungeonHelper.getRandomInt(0, 2)
            DungeonDifficulty.Deadly -> dungeonHelper.getRandomInt(0, 3)
        }
    }

    fun getCurrentTrap(
        door: Boolean,
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        dungeonHelper: DungeonHelper
    ): String {
        val trapDanger = getTrapDanger(dungeonDifficulty, dungeonHelper)
        val trap = if (door) {
            trapDoorKind[dungeonHelper.getRandomInt(0, trapDoorKind.size)]
        } else {
            trapKind[dungeonHelper.getRandomInt(0, trapKind.size)]
        }
        return if (trap.damageType.isNotEmpty()) {
            "${trap.name} [${trapSeverity[trapDanger]}]: DC ${trap.spotDc} to spot, DC ${trap.disableDc} to disable (${trap.disableSkill}), DC ${
                getTrapSaveDC(
                    trapDanger,
                    dungeonHelper
                )
            } ${trap.saveAttribute} save or take ${
                getTrapDamage(
                    trapDanger,
                    partyLevel
                )
            }D10 (${trap.damageType}) damage${getTrapAttackBonus(trap, trapDanger, dungeonHelper)}"
        } else {
            "${trap.name} [${trapSeverity[trapDanger]}]: DC ${trap.spotDc} to spot, DC ${trap.disableDc} to disable (${trap.disableSkill}), DC ${
                getTrapSaveDC(
                    trapDanger,
                    dungeonHelper
                )
            } ${trap.saveAttribute} save or ${trap.condition}"
        }
    }
}
