package com.teamarcadia.arcadiatweaks.common.module;

import java.util.List;

public interface ArcadiaModule {

    String id();

    List<ModulePatch> patches();

    boolean enabledByConfig();

    /** Only called with a patch in place, even when the config turns the module off: an admin can turn it on later. */
    default void onServerStarting() {}

    /** After a {@code /reload}, under the same condition. */
    default void onDataReloaded() {}

    /** After the last world save, under the same condition. */
    default void onServerStopped() {}
}
