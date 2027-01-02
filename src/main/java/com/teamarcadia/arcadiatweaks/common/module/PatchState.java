package com.teamarcadia.arcadiatweaks.common.module;

/**
 * What a {@link ModulePatch} is doing, as shown at server start and in the admin menu.
 *
 * @author vyrriox
 */
public enum PatchState {
    ACTIVE("active", "Actif"),
    DISABLED("off in the config", "Eteint par reglage"),
    MOD_ABSENT("mod not installed", "Mod absent"),
    UNRECOGNIZED("mod version not recognized", "Version non reconnue"),
    FAILED("turned off after an error", "Coupe apres une erreur"),
    /** Its mixins are for the other side (dedicated server or client), or not in this single mod jar. */
    UNUSED("not used here", "Inutilise ici");

    private final String logText;
    private final String menuText;

    PatchState(String logText, String menuText) {
        this.logText = logText;
        this.menuText = menuText;
    }

    public String logText() {
        return logText;
    }

    public String menuText() {
        return menuText;
    }
}
