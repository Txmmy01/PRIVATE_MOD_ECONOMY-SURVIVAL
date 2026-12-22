package de.txmmy01.survivaleconomy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class EconomyManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type DATA_TYPE = new TypeToken<Map<String, Long>>() {}.getType();
    private static final Map<UUID, Long> BALANCES = new ConcurrentHashMap<>();
    private static Path file;

    private EconomyManager() {}

    public static synchronized void load(MinecraftServer server) {
        try {
            Path directory = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("survival-economy");
            Files.createDirectories(directory);
            file = directory.resolve("balances.json");
            BALANCES.clear();
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    Map<String, Long> stored = GSON.fromJson(reader, DATA_TYPE);
                    if (stored != null) stored.forEach((id, balance) -> {
                        try { BALANCES.put(UUID.fromString(id), Math.max(0L, balance)); }
                        catch (IllegalArgumentException ignored) {}
                    });
                }
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Kontostände konnten nicht geladen werden", exception);
        }
    }

    public static synchronized void save() {
        if (file == null) return;
        try (Writer writer = Files.newBufferedWriter(file)) {
            Map<String, Long> stored = new java.util.TreeMap<>();
            BALANCES.forEach((id, balance) -> stored.put(id.toString(), balance));
            GSON.toJson(stored, writer);
        } catch (Exception exception) {
            SurvivalEconomy.LOGGER.error("Kontostände konnten nicht gespeichert werden", exception);
        }
    }

    public static long balance(UUID player) { return BALANCES.getOrDefault(player, 0L); }

    public static synchronized boolean withdraw(UUID player, long amount) {
        if (amount <= 0) return false;
        long current = balance(player);
        if (current < amount) return false;
        BALANCES.put(player, current - amount);
        save();
        return true;
    }

    public static synchronized boolean deposit(UUID player, long amount) {
        if (amount <= 0) return false;
        try {
            BALANCES.put(player, Math.addExact(balance(player), amount));
            save();
            return true;
        } catch (ArithmeticException exception) {
            return false;
        }
    }

    public static synchronized boolean transfer(UUID from, UUID to, long amount) {
        if (amount <= 0 || from.equals(to) || balance(from) < amount) return false;
        long target;
        try { target = Math.addExact(balance(to), amount); }
        catch (ArithmeticException exception) { return false; }
        BALANCES.put(from, balance(from) - amount);
        BALANCES.put(to, target);
        save();
        return true;
    }

    public static synchronized void set(UUID player, long amount) {
        BALANCES.put(player, Math.max(0L, amount));
        save();
    }
}
