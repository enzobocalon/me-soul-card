package com.mesoulcard;

import com.mesoulcard.common.SoulAccelerationManager;
import com.mesoulcard.core.Registration;
import com.mesoulcard.network.PacketHandler;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;

@Mod(MESoulCard.MOD_ID)
public class MESoulCard {
    public static final String MOD_ID = "mesoulcard";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final boolean ENABLE_DEBUG_LOGS = false;

    public MESoulCard(IEventBus modEventBus, ModContainer modContainer) {
        Registration.init(modEventBus);
        modEventBus.addListener(this::commonSetup);

        NeoForge.EVENT_BUS.register(this);

        PacketHandler.init(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        Registration.registerUpgrades();
        Registration.registerServices();
    }

    public static Identifier makeId(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static boolean isDevEnv() {
        return !FMLLoader.getCurrent().isProduction();
    }

    public static boolean isDebugLogEnabled() {
        return isDevEnv() && ENABLE_DEBUG_LOGS;
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        // Clear all acceleration locks when server stops
        SoulAccelerationManager.clearAll();
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        // Clear locks for the unloading chunk to prevent stale cache entries
        if (!event.getLevel().isClientSide()) {
            SoulAccelerationManager.clearChunk((Level) event.getLevel(), event.getChunk().getPos());
        }
    }
}
