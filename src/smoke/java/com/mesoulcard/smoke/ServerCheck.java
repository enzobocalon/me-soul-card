package com.mesoulcard.smoke;

import appeng.core.definitions.AEParts;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.parts.crafting.PatternProviderPart;
import appeng.parts.misc.InterfacePart;
import com.glodblock.github.appflux.util.helpers.IUpgradableMenu;
import com.mesoulcard.Config;
import com.mesoulcard.MESoulCard;
import com.mesoulcard.common.SoulAccelerationManager;
import com.mesoulcard.common.SoulDistributor;
import com.mesoulcard.common.interfaces.IPatternProviderSoulSlotHost;
import com.mesoulcard.common.interfaces.IPatternProviderSoulSlotMenu;
import com.mesoulcard.common.interfaces.ISoulDistributorAccessor;
import com.mesoulcard.core.Registration;
import com.mesoulcard.helper.SoulAccelerationHelper;
import com.mesoulcard.helper.SoulCardSlotInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.pedroksl.advanced_ae.common.definitions.AAEItems;
import net.pedroksl.advanced_ae.common.parts.AdvPatternProviderPart;
import net.pedroksl.advanced_ae.common.parts.SmallAdvPatternProviderPart;
import net.pedroksl.advanced_ae.gui.advpatternprovider.AdvPatternProviderMenu;
import net.pedroksl.advanced_ae.gui.advpatternprovider.SmallAdvPatternProviderMenu;

@EventBusSubscriber(modid = MESoulCard.MOD_ID)
public class ServerCheck {

    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) {
        if (!(event.getServer() instanceof GameTestServer server)) {
            return;
        }

        var level = server.overworld();
        checkRecipe(server);
        checkDistributors(level);
        checkPatternProvider(level);
        checkFurnaceAcceleration(level);

        MESoulCard.LOGGER.info("Soul Card server checks passed");
    }

    private static void checkRecipe(GameTestServer server) {
        var recipe = ResourceKey.create(Registries.RECIPE, Registration.SOUL_CARD.getId());
        if (server.getRecipeManager().byKey(recipe).isEmpty()) {
            throw new AssertionError("Missing Soul Card recipe");
        }
    }

    private static void checkDistributors(ServerLevel level) {
        var meInterface = new InterfacePart(AEParts.INTERFACE.get());
        requireDistributor(meInterface.getInterfaceLogic());

        if (ModList.get().isLoaded("advanced_ae")) {
            AdvancedAECheck.run(level);
        }
    }

    private static class AdvancedAECheck {
        static void run(ServerLevel level) {
            var provider = new AdvPatternProviderPart(AAEItems.ADV_PATTERN_PROVIDER.get());
            requireDistributor(provider.getLogic());

            if (!ModList.get().isLoaded("appflux")) {
                return;
            }

            var inventory = FakePlayerFactory.getMinecraft(level).getInventory();
            var small = new SmallAdvPatternProviderPart(AAEItems.SMALL_ADV_PATTERN_PROVIDER.get());
            checkToolbox(new AdvPatternProviderMenu(1, inventory, provider));
            checkToolbox(new SmallAdvPatternProviderMenu(2, inventory, small));
        }

        private static void checkToolbox(AdvPatternProviderMenu menu) {
            if (!(menu instanceof IUpgradableMenu upgrades) || upgrades.getToolbox() == null) {
                throw new AssertionError("Missing Applied Flux toolbox on " + menu.getClass().getSimpleName());
            }
        }
    }

    private static SoulDistributor requireDistributor(Object logic) {
        if (logic instanceof ISoulDistributorAccessor accessor) {
            var distributor = accessor.meSoulCard$getDistributor();
            if (distributor != null) {
                return distributor;
            }
        }
        throw new AssertionError("Missing distributor on " + logic.getClass().getSimpleName());
    }

    private static void checkPatternProvider(ServerLevel level) {
        var provider = new PatternProviderPart(AEParts.PATTERN_PROVIDER.get());
        var logic = provider.getLogic();
        if (!(logic instanceof IPatternProviderSoulSlotHost host) || host.meSoulCard$getSoulUpgradeInventory() == null) {
            throw new AssertionError("Pattern provider has no Soul Card inventory");
        }

        var player = FakePlayerFactory.getMinecraft(level);
        var menu = new PatternProviderMenu(PatternProviderMenu.TYPE, 1, player.getInventory(), provider);
        checkSlotFilter(menu);
        checkPersistence(level, requireDistributor(logic));
    }

    private static void checkSlotFilter(PatternProviderMenu menu) {
        if (!(menu instanceof IPatternProviderSoulSlotMenu slots) || !slots.meSoulCard$hasSoulSlot()) {
            throw new AssertionError("Pattern provider menu has no Soul Card slot");
        }

        var slot = menu.slots.stream()
                .filter(slots::meSoulCard$isSoulSlot)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Soul Card slot missing from menu slots"));

        if (!slot.mayPlace(Registration.SOUL_CARD.get().getDefaultInstance())) {
            throw new AssertionError("Slot rejected the Soul Card");
        }
        if (slot.mayPlace(Items.STONE.getDefaultInstance())) {
            throw new AssertionError("Slot accepted stone");
        }
    }

    private static void checkPersistence(ServerLevel level, SoulDistributor distributor) {
        var card = Registration.SOUL_CARD.get();
        var slot = new SoulCardSlotInventory(AEParts.PATTERN_PROVIDER, () -> {});
        slot.setItemDirect(0, card.getDefaultInstance());
        distributor.setAccelerationMultiplier(6);

        var registries = level.registryAccess();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        slot.writeToNBT(output, "slot");
        distributor.writeToNBT(output);

        slot.clear();
        distributor.setAccelerationMultiplier(1);

        var input = TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult());
        slot.readFromNBT(input, "slot");
        distributor.readFromNBT(input);

        if (!slot.isInstalled(card)) {
            throw new AssertionError("Soul Card missing after reload");
        }
        if (distributor.getAccelerationMultiplier() != 6) {
            throw new AssertionError("Acceleration multiplier changed after reload");
        }
    }

    private static void checkFurnaceAcceleration(ServerLevel level) {
        var pos = new BlockPos(0, level.getMaxY() - 5, 0);
        if (!level.isEmptyBlock(pos)) {
            throw new AssertionError("Test position occupied at " + pos);
        }

        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        try {
            var furnace = (FurnaceBlockEntity) level.getBlockEntity(pos);
            furnace.setItem(0, Items.IRON_ORE.getDefaultInstance());
            furnace.setItem(1, Items.COAL.getDefaultInstance());

            if (!SoulAccelerationHelper.accelerate(level, pos, level.getBlockState(pos), 1)) {
                throw new AssertionError("Furnace rejected acceleration");
            }
            if (!furnace.getItem(1).isEmpty()) {
                throw new AssertionError("Furnace did not consume fuel");
            }

            checkAccelerationLock(level, pos);
        } finally {
            level.removeBlock(pos, false);
        }
    }

    private static void checkAccelerationLock(ServerLevel level, BlockPos pos) {
        if (!Config.ENABLE_ACCELERATION_LOCK.get()) {
            return;
        }
        if (!SoulAccelerationManager.tryAcquire(level, pos, "first")) {
            throw new AssertionError("First distributor could not acquire the lock");
        }
        try {
            if (SoulAccelerationManager.tryAcquire(level, pos, "second")) {
                throw new AssertionError("Two distributors acquired the same lock");
            }
        } finally {
            SoulAccelerationManager.release(level, pos, "first");
            SoulAccelerationManager.release(level, pos, "second");
        }
    }
}
