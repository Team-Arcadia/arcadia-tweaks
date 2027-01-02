package com.teamarcadia.arcadiatweaks.neoforge.botania;

import java.lang.reflect.Method;

/**
 * Startup check of the Botania patch: loads both target classes, which is when Mixin patches them, and looks for
 * the handlers. All or nothing: a path recorded without its hooks would look empty.
 *
 * @author vyrriox
 */
public final class BotaniaPatchAudit {

    private BotaniaPatchAudit() {}

    public static boolean applied() {
        return hasMethodNamed(BotaniaPins.SPREADER, "arcadia$reuseSimulation")
                && hasMethodNamed(BotaniaPins.SPREADER, "arcadia$recordSimulation")
                && hasMethodNamed(BotaniaPins.BURST, "arcadia$recordStep")
                && hasMethodNamed(BotaniaPins.BURST, "arcadia$recordHit");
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
