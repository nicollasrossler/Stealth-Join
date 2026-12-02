package com.stealthjoin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.level.ServerPlayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Guarda a lista de jogadores cujas mensagens de entrada ficam ocultas.
 * Arquivo: config/stealthjoin.json
 */
public final class HiddenPlayers {
    private static final Logger LOGGER = LogManager.getLogger("StealthJoin");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Map<UUID, String> HIDDEN = new ConcurrentHashMap<>();
    private static volatile Path file;

    /** Jogador que esta entrando agora (usado pelo Mixin). */
    public static final ThreadLocal<ServerPlayer> JOINING = new ThreadLocal<>();

    private HiddenPlayers() {}

    /** Chamado pelo loader com a pasta config. */
    public static void init(Path configDir) {
        file = configDir.resolve("stealthjoin.json");
    }

    public static boolean isHidden(UUID uuid) {
        return HIDDEN.containsKey(uuid);
    }

    public static boolean add(UUID uuid, String name) {
        boolean isNew = HIDDEN.put(uuid, name) == null;
        save();
        return isNew;
    }

    /** Remove pelo nome (ignora maiusculas/minusculas). */
    public static boolean removeByName(String name) {
        boolean removed = HIDDEN.entrySet().removeIf(e -> e.getValue().equalsIgnoreCase(name));
        if (removed) save();
        return removed;
    }

    public static List<String> names() {
        List<String> list = new ArrayList<>(HIDDEN.values());
        list.sort(String.CASE_INSENSITIVE_ORDER);
        return list;
    }

    public static synchronized void load() {
        HIDDEN.clear();
        if (file == null) return;
        if (!Files.exists(file)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("hiddenPlayers")) {
                for (JsonElement el : root.getAsJsonArray("hiddenPlayers")) {
                    JsonObject o = el.getAsJsonObject();
                    HIDDEN.put(UUID.fromString(o.get("uuid").getAsString()),
                            o.has("name") ? o.get("name").getAsString() : "?");
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to read {}", file, e);
        }
    }

    public static synchronized void save() {
        if (file == null) return;
        JsonObject root = new JsonObject();
        JsonArray arr = new JsonArray();
        HIDDEN.forEach((uuid, name) -> {
            JsonObject o = new JsonObject();
            o.addProperty("uuid", uuid.toString());
            o.addProperty("name", name);
            arr.add(o);
        });
        root.add("hiddenPlayers", arr);
        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(root, writer);
        } catch (IOException e) {
            LOGGER.error("Failed to save {}", file, e);
        }
    }
}
