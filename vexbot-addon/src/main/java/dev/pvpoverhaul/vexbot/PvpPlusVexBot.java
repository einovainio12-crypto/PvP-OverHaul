package dev.pvpoverhaul.vexbot;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.api.VexBotEvents;

public final class PvpPlusVexBot implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("pvpplusvexbot");

    @Override
    public void onInitialize() {
        VexBotEvents.registerDeathListener((victim, killer) -> {
            VexBotCombatPlanner.onDeath(victim);
        });
        LOGGER.info("PvP+ VexBot combat compatibility loaded for VexBot 3.2.5+mc26.3.");
    }
}
