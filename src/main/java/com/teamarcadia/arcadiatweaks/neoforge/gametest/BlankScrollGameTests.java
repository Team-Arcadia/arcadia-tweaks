package com.teamarcadia.arcadiatweaks.neoforge.gametest;

import com.teamarcadia.arcadiatweaks.ArcadiaTweaks;
import com.teamarcadia.arcadiatweaks.common.config.ArcadiaConfig;
import io.redspace.ironsspellbooks.api.config.SpellConfigManager;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.block.alchemist_cauldron.AlchemistCauldronTile;
import io.redspace.ironsspellbooks.config.ServerConfigs;
import io.redspace.ironsspellbooks.item.InkItem;
import io.redspace.ironsspellbooks.registries.BlockRegistry;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Iron's Spells blank scroll guard, on a real alchemist cauldron ticked until it melts its scroll.
 *
 * @author vyrriox
 */
@GameTestHolder(ArcadiaTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlankScrollGameTests {

    private static final String TEMPLATE = "empty";
    private static final String BATCH = ArcadiaTweaks.MOD_ID;
    private static final BlockPos CAULDRON = new BlockPos(1, 2, 1);
    /** A scroll melts once it has been boiling for more than 100 ticks. */
    private static final int MELTING_TICKS = 102;

    private BlankScrollGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 20)
    public static void aBlankScrollCrashesOnlyWithoutTheGuard(GameTestHelper helper) {
        final ItemStack blank = blankScroll();
        helper.assertTrue(ISpellContainer.get(blank) == null, "The scroll should have no spell container");

        final AlchemistCauldronTile unguarded = cauldronWith(helper, blank);
        NullPointerException crash = null;
        try {
            with(false, () -> melt(helper, unguarded));
        } catch (NullPointerException e) {
            crash = e;
        }
        helper.assertTrue(crash != null, "Without the guard a blank scroll should crash the cauldron");
        helper.assertValueEqual(crash.getStackTrace()[0].getMethodName(), "getInkFromScroll", "where it crashes");
        helper.assertTrue(!unguarded.inputItems.getFirst().isEmpty(), "The scroll should still be there for the next crash");

        final AlchemistCauldronTile guarded = cauldronWith(helper, blank);
        with(true, () -> melt(helper, guarded));
        assertMeltedInto(helper, guarded, SpellRarity.COMMON);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 20)
    public static void aScrollOfEachRarityStillGivesItsInk(GameTestHelper helper) {
        loadSpellConfig(helper);
        final Map<SpellRarity, ItemStack> scrolls = new EnumMap<>(SpellRarity.class);
        for (AbstractSpell spell : SpellRegistry.REGISTRY) {
            for (int level = spell.getMinLevel(); level <= spell.getMaxLevel() && spell != SpellRegistry.none(); level++) {
                scrolls.putIfAbsent(spell.getRarity(level), scrollOf(spell, level));
            }
        }
        helper.assertValueEqual(scrolls.size(), SpellRarity.values().length, "rarities found");
        scrolls.forEach((rarity, scroll) -> {
            for (boolean guard : new boolean[]{false, true}) {
                final AlchemistCauldronTile cauldron = cauldronWith(helper, scroll);
                with(guard, () -> melt(helper, cauldron));
                assertMeltedInto(helper, cauldron, rarity);
            }
        });
        helper.succeed();
    }

    /** Every spell at every level, and a container without a spell, which Iron's Spells handles itself. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void theGuardChangesNoInkOfAScrollWithAContainer(GameTestHelper helper) {
        loadSpellConfig(helper);
        int compared = 0;
        for (AbstractSpell spell : SpellRegistry.REGISTRY) {
            for (int level = spell.getMinLevel(); level <= spell.getMaxLevel(); level++) {
                assertSameInk(helper, scrollOf(spell, level), spell.getSpellId() + " " + level);
                compared++;
            }
        }
        helper.assertTrue(compared > 100, "Only " + compared + " scrolls compared");

        final ItemStack empty = blankScroll();
        ISpellContainer.set(empty, ISpellContainer.create(1, false, false));
        assertSameInk(helper, empty, "empty container");
        helper.succeed();
    }

    private static void assertSameInk(GameTestHelper helper, ItemStack scroll, String name) {
        final InkItem off = with(false, () -> AlchemistCauldronTile.getInkFromScroll(scroll));
        final InkItem on = with(true, () -> AlchemistCauldronTile.getInkFromScroll(scroll));
        helper.assertTrue(off != null && on == off, name + ": " + off + " without the guard, " + on + " with it");
    }

    private static void assertMeltedInto(GameTestHelper helper, AlchemistCauldronTile cauldron, SpellRarity rarity) {
        helper.assertTrue(cauldron.inputItems.getFirst().isEmpty(), "The " + rarity + " scroll should be used up");
        helper.assertTrue(cauldron.fluidInventory.contains(InkItem.getInkForRarity(rarity).fluid(), 250),
                "The cauldron should hold " + rarity + " ink: " + cauldron.fluidInventory.fluids());
        helper.assertTrue(cauldron.fluidInventory.contains(Fluids.WATER.builtInRegistryHolder(), 750),
                "The cauldron should keep the rest of its water: " + cauldron.fluidInventory.fluids());
    }

    private static AlchemistCauldronTile cauldronWith(GameTestHelper helper, ItemStack scroll) {
        helper.destroyBlock(CAULDRON);
        helper.setBlock(CAULDRON, BlockRegistry.ALCHEMIST_CAULDRON.get());
        final AlchemistCauldronTile cauldron = helper.getBlockEntity(CAULDRON);
        cauldron.fluidInventory.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        cauldron.inputItems.set(0, scroll.copy());
        return cauldron;
    }

    /** The recycle chance is 50% by default: every scroll has to give ink here. */
    private static Void melt(GameTestHelper helper, AlchemistCauldronTile cauldron) {
        final double chance = ServerConfigs.SCROLL_RECYCLE_CHANCE.get();
        ServerConfigs.SCROLL_RECYCLE_CHANCE.set(1.0);
        try {
            for (int tick = 0; tick < MELTING_TICKS; tick++) {
                AlchemistCauldronTile.serverTick(helper.getLevel(), cauldron.getBlockPos(), cauldron.getBlockState(), cauldron);
            }
        } finally {
            ServerConfigs.SCROLL_RECYCLE_CHANCE.set(chance);
            // A scroll left in a ticking cauldron would crash the test server.
            helper.getLevel().removeBlockEntity(cauldron.getBlockPos());
        }
        return null;
    }

    /** Iron's Spells reads the rarity and levels of its spells when the first player joins. */
    private static void loadSpellConfig(GameTestHelper helper) {
        SpellConfigManager.onDatapackSync(new OnDatapackSyncEvent(helper.getLevel().getServer().getPlayerList(), null));
    }

    private static ItemStack blankScroll() {
        return new ItemStack(ItemRegistry.SCROLL.get());
    }

    private static ItemStack scrollOf(AbstractSpell spell, int level) {
        final ItemStack scroll = blankScroll();
        ISpellContainer.set(scroll, ISpellContainer.createScrollContainer(spell, level, scroll));
        return scroll;
    }

    private static <T> T with(boolean guard, Supplier<T> body) {
        final ModConfigSpec.BooleanValue flag = ArcadiaConfig.IRONS_SPELLS_BLANK_SCROLL_GUARD;
        final boolean saved = flag.get();
        flag.set(guard);
        try {
            return body.get();
        } finally {
            flag.set(saved);
        }
    }
}
