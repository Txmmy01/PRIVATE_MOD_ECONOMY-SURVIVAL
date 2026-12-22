package de.txmmy01.survivaleconomy;

import net.fabricmc.loader.api.FabricLoader;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EconomyConfig {
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve("survival-economy");
    private static Map<String, Object> main = Map.of();
    private static Map<String, Object> shop = Map.of();
    private static Map<String, Object> sell = Map.of();
    private static Map<String, Object> messages = Map.of();

    private EconomyConfig() {}

    public static synchronized void load() {
        try {
            Files.createDirectories(DIRECTORY);
            main = read("config.yml");
            shop = read("shop.yml");
            sell = read("sell.yml");
            messages = read("messages.yml");
        } catch (Exception exception) {
            throw new IllegalStateException("Economy-Konfiguration konnte nicht geladen werden", exception);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> read(String file) throws Exception {
        Path path = DIRECTORY.resolve(file);
        if (Files.notExists(path)) {
            try (InputStream input = EconomyConfig.class.getResourceAsStream("/defaults/" + file)) {
                if (input == null) throw new IllegalStateException("Standardkonfiguration fehlt: " + file);
                Files.copy(input, path);
            }
        }
        Object value;\n        try (InputStream input = Files.newInputStream(path)) {\n            value = new Load(LoadSettings.builder().build()).loadFromInputStream(input);\n        }
        if (!(value instanceof Map<?, ?> map)) throw new IllegalArgumentException(file + " muss eine YAML-Map enthalten");
        return (Map<String, Object>) map;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> section(Map<String, Object> root, String key) {
        Object value = root.get(key);
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    public static Map<String, Object> main() { return main; }
    public static Map<String, Object> shop() { return shop; }
    public static Map<String, Object> sell() { return sell; }
    public static Map<String, Object> messages() { return messages; }

    public static String currencyName() {
        return String.valueOf(section(section(main, "economy"), "currency").getOrDefault("name", "Coins"));
    }

    public static String message(String key, String fallback) {
        Object value = section(messages, "messages").get(key);
        return value == null ? fallback : String.valueOf(value).replace('&', '§');
    }

    public static long number(Object value, long fallback) {
        if (value instanceof Number number) return number.longValue();
        try { return new BigDecimal(String.valueOf(value)).longValueExact(); }
        catch (Exception ignored) { return fallback; }
    }

    public static boolean enabled(String command) {
        return Boolean.TRUE.equals(section(section(main, "economy"), "commands").get(command));
    }

    public static synchronized void reload() { load(); }
}
