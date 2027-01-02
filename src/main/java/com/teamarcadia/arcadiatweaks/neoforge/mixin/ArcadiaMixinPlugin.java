package com.teamarcadia.arcadiatweaks.neoforge.mixin;

import com.teamarcadia.arcadiatweaks.common.module.ModulePatch;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Applies the mixins of a {@link ModulePatch} all together or not at all: a mod that is not installed is
 * skipped silently, a mod whose code changed keeps its own code.
 *
 * <p>No nested or anonymous class and no switch on an enum in a plugin: both compile to a class inside a mixin
 * package, which Mixin refuses to load.
 *
 * @author vyrriox
 */
public abstract class ArcadiaMixinPlugin implements IMixinConfigPlugin {

    private final Map<ModulePatch, Boolean> applied = new HashMap<>();

    /** The patch a mixin belongs to, or null for a mixin this plugin does not know: it is then left out. */
    protected abstract ModulePatch patchOf(String simpleMixinName);

    /** What changed in the code the patch relies on, empty when all of it is as expected. */
    protected abstract List<String> problems(ModulePatch patch);

    /** Names of the mixins ({@code targets}: mixin to target class) whose check fails. */
    protected static List<String> incompatible(Map<String, String> targets, BiPredicate<String, String> compatible) {
        return targets.entrySet().stream()
                .filter(entry -> !compatible.test(entry.getKey(), entry.getValue()))
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
    }

    protected boolean installed(ModulePatch patch, String targetClassName) {
        for (String modId : patch.modIds()) {
            if (!installed(modId, targetClassName)) {
                return false;
            }
        }
        return true;
    }

    /** FML has no mod list in a unit test: the target class answers there. */
    protected static boolean installed(String modId, String targetClassName) {
        final LoadingModList mods = LoadingModList.get();
        return mods == null ? ArcadiaMixinTargetInspector.hasClass(targetClassName) : mods.getModFileById(modId) != null;
    }

    @Override
    public final boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        final ModulePatch patch = patchOf(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1));
        if (patch == null) {
            return false;
        }
        Boolean known = applied.get(patch);
        if (known == null) {
            known = check(patch, targetClassName);
            applied.put(patch, known);
        }
        return known;
    }

    /** A check that throws is a mod this patch cannot read: starting without the patch beats not starting. */
    private boolean check(ModulePatch patch, String targetClassName) {
        List<String> problems;
        try {
            if (!installed(patch, targetClassName)) {
                patch.modAbsent();
                return false;
            }
            problems = problems(patch);
        } catch (RuntimeException | LinkageError e) {
            problems = List.of("check failed: " + e);
        }
        if (problems.isEmpty()) {
            patch.recognized();
            return true;
        }
        patch.unrecognized(problems);
        return false;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
