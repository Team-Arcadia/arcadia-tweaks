package com.teamarcadia.arcadiatweaks.neoforge.jei;

import com.teamarcadia.arcadiatweaks.neoforge.mixin.ArcadiaMixinTargetInspector;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Releases the collections of the real JEI classes of the production pack.
 *
 * @author THEFricadelle
 */
final class ArcadiaJeiReleaseTest {

    @Test
    void aHolderOfTheOldRecipesStillSeesThemAndJeiNoLongerDoes() throws ReflectiveOperationException {
        final Object data = construct("mezz.jei.library.recipes.collect.RecipeTypeData", null, List.of());
        data.getClass().getMethod("addRecipes", java.util.Collection.class).invoke(data, List.of("a", "b"));
        data.getClass().getMethod("addFocusLinks", Object.class, List.class).invoke(data, "a", List.of());
        final List<?> heldByAnotherMod = (List<?>) data.getClass().getMethod("getRecipes").invoke(data);

        ArcadiaJeiRelease.renew(data, "recipes");
        ArcadiaJeiRelease.renew(data, "focusLinks");

        assertEquals(List.of("a", "b"), heldByAnotherMod);
        assertTrue(((List<?>) data.getClass().getMethod("getRecipes").invoke(data)).isEmpty());
        assertTrue(((Map<?, ?>) ArcadiaJeiRelease.get(data, "focusLinks")).isEmpty());
        assertSame(ArrayList.class, ArcadiaJeiRelease.get(data, "recipes").getClass());
    }

    @Test
    void theIndexesOfARecipeMapAreReplaced() throws ReflectiveOperationException {
        final Object recipeMap = construct("mezz.jei.library.recipes.collect.RecipeMap", null, null);
        for (String name : List.of("recipeTable", "ingredientUidToCategoryMap", "categoryCatalystUidToRecipeCategoryMap")) {
            final Object before = ArcadiaJeiRelease.get(recipeMap, name);
            ArcadiaJeiRelease.renew(recipeMap, name);
            assertNotSame(before, ArcadiaJeiRelease.get(recipeMap, name), name);
        }
    }

    /** The other fields the release reaches: their owners need a running game, so their bytecode is read. */
    @Test
    void everyFieldOfThePathExists() {
        for (String[] path : new String[][] {
                {"library.recipes.RecipeManager", "internal", "Lmezz/jei/library/recipes/RecipeManagerInternal;"},
                {"library.recipes.RecipeManagerInternal", "recipeTypeDataMap", "Lmezz/jei/library/recipes/collect/RecipeTypeDataMap;"},
                {"library.recipes.RecipeManagerInternal", "recipeMaps", "Ljava/util/EnumMap;"},
                {"library.recipes.collect.RecipeTypeDataMap", "uidMap", "Ljava/util/Map;"},
                {"gui.ingredients.IngredientFilterApi", "ingredientFilter", "Lmezz/jei/gui/ingredients/IngredientFilter;"},
                {"gui.ingredients.IngredientFilter", "ingredientListCached", "Ljava/util/List;"},
                {"gui.ingredients.IngredientFilter", "elementInfoCache", "Ljava/util/Map;"},
                {"gui.ingredients.IngredientFilter", "elementSearch", "Lmezz/jei/gui/search/IElementSearch;"},
                {"gui.search.ElementSearch", "allElements", "Ljava/util/Map;"},
                {"gui.search.ElementSearch", "prefixedSearchables", "Ljava/util/Map;"},
                {"gui.search.ElementSearch", "combinedSearchables", "Lmezz/jei/common/search/CombinedSearchables;"}
        }) {
            assertTrue(ArcadiaMixinTargetInspector.hasField("mezz.jei." + path[0], path[1], path[2]), path[0] + "." + path[1]);
        }
    }

    private static Object construct(String className, Object... arguments) throws ReflectiveOperationException {
        for (Constructor<?> constructor : Class.forName(className).getDeclaredConstructors()) {
            if (constructor.getParameterCount() == arguments.length) {
                constructor.setAccessible(true);
                return constructor.newInstance(arguments);
            }
        }
        throw new NoSuchMethodException(className);
    }
}
