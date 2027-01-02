package com.teamarcadia.arcadiatweaks.common.modules.accessories;

import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;

/**
 * Runtime switches of the Accessories module. Holds no Accessories type, so it is
 * safe to load in every jar variant and without Accessories installed.
 *
 * @author vyrriox
 */
public final class AccessoriesTweaks {

    private AccessoriesTweaks() {}

    /** C1 switch, read on every {@code Inventory.contains(ItemStack)} call on the server. */
    public static boolean containsFastPathEnabled() {
        return ModulePatch.ACCESSORIES.enabled() && ArcadiaConfig.ACCESSORIES.containsFastPath.get();
    }

    /** T-A switch, read once per living entity tick on the server. */
    public static boolean tickAllocationTrimmedEnabled() {
        return ModulePatch.ACCESSORIES.enabled() && ArcadiaConfig.ACCESSORIES.tickAllocationTrimmed.get();
    }
}
