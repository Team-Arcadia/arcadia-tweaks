package com.teamarcadia.arcadiatweaks.common.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A config file from another version or edited by hand comes back usable: NeoForge calls {@code correct} on the
 * file it read, and a value it cannot use takes its default or the nearest limit.
 *
 * @author vyrriox
 */
class ArcadiaConfigRepairTest {

    @Test
    void anOldFileKeepsItsChoicesAndGetsTheMissingOnes() {
        final CommentedConfig repaired = repair("""
                [modules]
                botany = false
                [safety]
                entityMoveGuardLimit = 250.0
                """);
        assertEquals(false, repaired.get(ArcadiaConfig.MODULE_BOTANY_ENABLED.getPath()));
        assertEquals(250.0, repaired.<Double>get(ArcadiaConfig.ENTITY_MOVE_GUARD_LIMIT.getPath()));
        assertEquals(true, repaired.get(ArcadiaConfig.MODULE_SPARE_WORK_ENABLED.getPath()));
        assertEquals(ArcadiaConfig.BOTANY.s2CoalesceN.getDefault(), repaired.get(ArcadiaConfig.BOTANY.s2CoalesceN.getPath()));
    }

    @Test
    void aValueOfTheWrongTypeTakesItsDefaultAndOneOutOfRangeTheNearestLimit() {
        final CommentedConfig repaired = repair("""
                sparework = 3
                [modules]
                botany = "maybe"
                [safety]
                entityMoveGuardLimit = -1.0
                """);
        assertEquals(ArcadiaConfig.MODULE_BOTANY_ENABLED.getDefault(), repaired.get(ArcadiaConfig.MODULE_BOTANY_ENABLED.getPath()));
        assertEquals(10.0, repaired.<Double>get(ArcadiaConfig.ENTITY_MOVE_GUARD_LIMIT.getPath()));
        assertEquals(true, repaired.get(ArcadiaConfig.SPARE_WORK.fastSuiteSkipEmptyParallelLookup.getPath()));
    }

    private static CommentedConfig repair(String toml) {
        final CommentedConfig config = new TomlParser().parse(toml);
        assertFalse(ArcadiaConfig.SPEC.isCorrect(config), "the file should need a repair");
        ArcadiaConfig.SPEC.correct(config);
        assertTrue(ArcadiaConfig.SPEC.isCorrect(config));
        return config;
    }
}
