package net.vibrantblocks.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistent JSON config for VibrantBlocks. Preserves unknown block IDs and handles malformed files safely.
 */
public final class VibrantBlocksConfig {
    public static final int SCHEMA_VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private boolean enabled = true;
    private final LinkedHashMap<String, BlockAdjustment> blocks = new LinkedHashMap<>();
    private long sequenceCounter = 1L;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, BlockAdjustment> getBlocks() {
        return Collections.unmodifiableMap(blocks);
    }

    public BlockAdjustment get(String blockId) {
        return blocks.get(blockId);
    }

    public long nextSequence() {
        return ++sequenceCounter;
    }

    public void put(String blockId, BlockAdjustment adjustment) {
        if (blockId == null || blockId.isBlank() || adjustment == null) {
            return;
        }
        blocks.put(blockId, adjustment);
        if (adjustment.updatedAt() >= sequenceCounter) {
            sequenceCounter = adjustment.updatedAt();
        }
    }

    public void remove(String blockId) {
        if (blockId != null) {
            blocks.remove(blockId);
        }
    }

    public void resetBlock(String blockId) {
        BlockAdjustment existing = blocks.get(blockId);
        if (existing != null) {
            blocks.put(blockId, existing.zeroed(nextSequence()));
        }
    }

    public void resetAll() {
        long seq = nextSequence();
        for (Map.Entry<String, BlockAdjustment> entry : blocks.entrySet()) {
            entry.setValue(entry.getValue().zeroed(seq));
        }
    }

    public static VibrantBlocksConfig load(Path path) {
        VibrantBlocksConfig config = new VibrantBlocksConfig();
        if (path == null || !Files.isRegularFile(path)) {
            return config;
        }
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (!parsed.isJsonObject()) {
                return config;
            }
            JsonObject root = parsed.getAsJsonObject();
            if (root.has("enabled") && root.get("enabled").isJsonPrimitive()) {
                config.enabled = root.get("enabled").getAsBoolean();
            }
            if (root.has("blocks") && root.get("blocks").isJsonObject()) {
                JsonObject blocksObj = root.getAsJsonObject("blocks");
                for (Map.Entry<String, JsonElement> entry : blocksObj.entrySet()) {
                    if (!entry.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject obj = entry.getValue().getAsJsonObject();
                    boolean entryEnabled = !obj.has("enabled") || !obj.get("enabled").isJsonPrimitive()
                            || obj.get("enabled").getAsBoolean();
                    float sat = readFloat(obj, "saturation");
                    float light = readFloat(obj, "lightness");
                    long updatedAt = readLong(obj, "updatedAt");
                    config.put(entry.getKey(), new BlockAdjustment(entryEnabled, sat, light, updatedAt));
                }
            }
        } catch (Exception ignored) {
            return new VibrantBlocksConfig();
        }
        return config;
    }

    public void save(Path path) {
        if (path == null) {
            return;
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", SCHEMA_VERSION);
        root.addProperty("enabled", enabled);

        JsonObject blocksObj = new JsonObject();
        for (Map.Entry<String, BlockAdjustment> entry : blocks.entrySet()) {
            BlockAdjustment adj = entry.getValue();
            JsonObject item = new JsonObject();
            item.addProperty("enabled", adj.enabled());
            item.addProperty("saturation", round4(adj.saturation()));
            item.addProperty("lightness", round4(adj.lightness()));
            item.addProperty("updatedAt", adj.updatedAt());
            blocksObj.add(entry.getKey(), item);
        }
        root.add("blocks", blocksObj);

        String json = GSON.toJson(root);
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = path.resolveSibling(path.getFileName().toString() + ".tmp");
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // Leave existing config intact if disk write fails.
        }
    }

    private static float readFloat(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
            return 0.0f;
        }
        try {
            float v = obj.get(key).getAsFloat();
            return Float.isFinite(v) ? v : 0.0f;
        } catch (Exception ignored) {
            return 0.0f;
        }
    }

    private static long readLong(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) {
            return 0L;
        }
        try {
            return Math.max(0L, obj.get(key).getAsLong());
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static float round4(float value) {
        return Math.round(value * 10000.0f) / 10000.0f;
    }
}
