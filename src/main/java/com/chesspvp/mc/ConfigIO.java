package com.chesspvp.mc;

import com.chesspvp.ChessPvP;
import com.chesspvp.core.Rules;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads config/chesspvp.json. A broken file is never overwritten; defaults are used instead. */
public final class ConfigIO {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile Rules rules = new Rules().sanitize();

    private ConfigIO() {}

    public static Rules rules() {
        return rules;
    }

    /** @return true if the file was read (or created) without problems */
    public static boolean load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("chesspvp.json");
        try {
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    Rules loaded = GSON.fromJson(reader, Rules.class);
                    if (loaded != null) rules = loaded.sanitize();
                }
            }
            // write back so options added by newer versions of the mod show up in the file
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(rules), StandardCharsets.UTF_8);
            return true;
        } catch (IOException | RuntimeException e) {
            ChessPvP.LOGGER.warn("Could not read {} ({}). Using the settings that were already loaded.", file, e.toString());
            return false;
        }
    }
}
