package com.teamarcadia.arcadiatweaks.neoforge.jei;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import mezz.jei.api.runtime.IJeiRuntime;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;

/**
 * Makes a stopped JEI let go of its recipes and its search index.
 *
 * <p>About fifteen mods of the pack keep the {@link IJeiRuntime} in a static field and do not clear it in
 * {@code onRuntimeUnavailable}. Everything it reaches (680 MB in Arcadia 2.0.41) then stays in memory next to
 * the new data until the next start hands them the new runtime.</p>
 *
 * <p>The collections are replaced by empty ones, never emptied: a mod that still holds one of them, or a view
 * of it, keeps seeing what it saw. A late call on the stopped runtime finds no recipe instead of failing.</p>
 *
 * @author THEFricadelle
 */
public final class ArcadiaJeiRelease {

    private static boolean failed;

    private ArcadiaJeiRelease() {}

    public static void release(IJeiRuntime stopped) {
        if (failed) {
            return;
        }
        try {
            releaseRecipes(stopped.getRecipeManager());
            releaseSearch(stopped.getIngredientFilter());
            ArcadiaTweaks.LOGGER.info("[jei] The stopped JEI let go of its recipes and its search index");
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            ArcadiaTweaks.LOGGER.warn("[jei] This JEI is not the one release_stopped_runtime knows: what is left of the stopped JEI "
                    + "stays in memory until the next start, as without the patch", e);
        }
    }

    static void releaseRecipes(Object recipeManager) throws ReflectiveOperationException {
        final Object internal = get(recipeManager, "internal");
        for (Object data : ((Map<?, ?>) get(get(internal, "recipeTypeDataMap"), "uidMap")).values()) {
            renew(data, "recipes");
            renew(data, "focusLinks");
        }
        for (Object recipeMap : ((Map<?, ?>) get(internal, "recipeMaps")).values()) {
            renew(recipeMap, "recipeTable");
            renew(recipeMap, "ingredientUidToCategoryMap");
            renew(recipeMap, "categoryCatalystUidToRecipeCategoryMap");
        }
    }

    static void releaseSearch(Object ingredientFilterApi) throws ReflectiveOperationException {
        if (!ingredientFilterApi.getClass().getName().equals("mezz.jei.gui.ingredients.IngredientFilterApi")) {
            // JEI without its own item list: there is no index.
            return;
        }
        final Object filter = get(ingredientFilterApi, "ingredientFilter");
        field(filter, "ingredientListCached").set(filter, null);
        renew(filter, "elementInfoCache");
        final Object search = get(filter, "elementSearch");
        renew(search, "allElements");
        renew(search, "prefixedSearchables");
        renew(search, "combinedSearchables");
    }

    /** Puts a new empty object of the same class in the field. */
    static void renew(Object owner, String name) throws ReflectiveOperationException {
        final Field field = field(owner, name);
        final Class<?> type = field.get(owner).getClass();
        final Constructor<?> constructor = type.getDeclaredConstructor();
        if (!type.getName().startsWith("java.")) {
            constructor.setAccessible(true);
        }
        field.set(owner, constructor.newInstance());
    }

    static Object get(Object owner, String name) throws ReflectiveOperationException {
        return field(owner, name).get(owner);
    }

    private static Field field(Object owner, String name) throws ReflectiveOperationException {
        final Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
