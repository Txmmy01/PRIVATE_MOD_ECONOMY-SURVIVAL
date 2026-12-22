package de.txmmy01.survivaleconomy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public final class SurvivalEconomy implements ModInitializer {
    public static final String MOD_ID = "survivaleconomy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        EconomyConfig.load();
        EconomyCommands.register();
        ServerLifecycleEvents.SERVER_STARTED.register(EconomyManager::load);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> EconomyManager.save());
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
            Map<String, Object> shop = EconomyConfig.section(EconomyConfig.shop(), "shop");
            Map<String, Object> chest = EconomyConfig.section(shop, "chest");
            if (!Boolean.TRUE.equals(chest.get("enabled"))) return InteractionResult.PASS;
            Object x = chest.get("x");
            Object y = chest.get("y");
            Object z = chest.get("z");
            if (!(x instanceof Number) || !(y instanceof Number) || !(z instanceof Number)) return InteractionResult.PASS;
            BlockPos configured = new BlockPos(((Number) x).intValue(), ((Number) y).intValue(), ((Number) z).intValue());
            if (!configured.equals(hit.getBlockPos())) return InteractionResult.PASS;
            String dimension = String.valueOf(chest.getOrDefault("world", "minecraft:overworld"));
            if (!world.dimension().identifier().toString().equals(dimension)) return InteractionResult.PASS;
            var state = world.getBlockState(configured);
            if (!state.is(Blocks.CHEST) && !state.is(Blocks.TRAPPED_CHEST)) return InteractionResult.PASS;
            ShopMenu.open(serverPlayer);
            return InteractionResult.SUCCESS;
        });
        LOGGER.info("Survival Economy initialized");
    }
}
