package com.chesspvp;

import com.chesspvp.mc.ChessCommands;
import com.chesspvp.mc.ChessEvents;
import com.chesspvp.mc.ConfigIO;
import com.chesspvp.mc.ModAttachments;
import com.chesspvp.mc.ModItems;
import com.chesspvp.mc.Net;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChessPvP implements ModInitializer {
    public static final String MOD_ID = "chesspvp";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ConfigIO.load();
        ModAttachments.init();
        ModItems.init();
        Net.registerPayloads();
        Net.registerServerReceivers();
        ChessEvents.register();
        ChessCommands.register();
        LOGGER.info("Chess PvP loaded: pick a piece, grab a weapon, and capture the enemy king!");
    }
}
