package de.txmmy01.survivaleconomy;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SurvivalEconomy implements ModInitializer {
    public static final String MOD_ID = "survivaleconomy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Survival Economy initialized");
    }
}
