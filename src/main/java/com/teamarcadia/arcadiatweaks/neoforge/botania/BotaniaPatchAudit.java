package com.teamarcadia.arcadiatweaks.neoforge.botania;

import java.lang.reflect.Method;

/**
 * Startup check of the Botania patches: loads the target classes, which is when Mixin patches them, and looks for
 * the handlers. All or nothing for each patch: a path or a network recorded without its hooks would look unchanged.
 *
 * @author vyrriox
 */
public final class BotaniaPatchAudit {

    private BotaniaPatchAudit() {}

    public static boolean burstSimulationApplied() {
        return hasMethodNamed(BotaniaPins.SPREADER, "arcadia$reuseSimulation")
                && hasMethodNamed(BotaniaPins.SPREADER, "arcadia$recordSimulation")
                && hasMethodNamed(BotaniaPins.BURST, "arcadia$recordStep")
                && hasMethodNamed(BotaniaPins.BURST, "arcadia$recordHit");
    }

    public static boolean curioKeysApplied() {
        return hasMethodNamed(BotaniaPins.CURIOS, "arcadia$searchWithKnownKey");
    }

    public static boolean corporeaWalksApplied() {
        return hasMethodNamed(BotaniaPins.CORPOREA, "arcadia$skipRepeatedWalk")
                && hasMethodNamed(BotaniaPins.CORPOREA, "arcadia$recordWalk")
                && hasMethodNamed(BotaniaPins.CORPOREA, "arcadia$reportChange");
    }

    public static boolean flowerScansApplied() {
        return hasMethodNamed(BotaniaPins.BUBBELL, "arcadia$onlyWater")
                && hasMethodNamed(BotaniaPins.EXOFLAME, "arcadia$onlyBlockEntities")
                && hasMethodNamed(BotaniaPins.MUNCHDEW, "arcadia$onlyLeaves");
    }

    private static boolean hasMethodNamed(String className, String part) {
        try {
            for (Method m : Class.forName(className, false, BotaniaPatchAudit.class.getClassLoader()).getDeclaredMethods()) {
                if (m.getName().contains(part)) {
                    return true;
                }
            }
            return false;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
