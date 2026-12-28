package net.vibrantblocks.engine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.vibrantblocks.compat.VbCompat;
import net.vibrantblocks.core.SpriteOwnershipGraph;
import net.vibrantblocks.core.StarterBlocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Indexes supported blocks from {@code BuiltInRegistries.BLOCK} for the active Minecraft version.
 */
public final class BlockCatalog {
    public enum Filter {
        ALL,
        TINTED,
        TEXTURE
    }

    public record Entry(
            String id,
            Block block,
            String displayName,
            String searchKey,
            ItemStack icon,
            boolean tinted,
            boolean sharedTexture,
            int starterRank) {
    }

    private final List<Entry> entries;
    private final Map<String, Entry> byId;

    private BlockCatalog(List<Entry> entries, Map<String, Entry> byId) {
        this.entries = entries;
        this.byId = byId;
    }

    public static BlockCatalog empty() {
        return new BlockCatalog(List.of(), Map.of());
    }

    public static BlockCatalog build(SpriteOwnershipGraph ownership, java.util.Set<String> tintedIds) {
        Map<String, Integer> starterRanks = new HashMap<>();
        for (int i = 0; i < StarterBlocks.PINNED_IDS.size(); i++) {
            starterRanks.put(StarterBlocks.PINNED_IDS.get(i), i);
        }

        List<Entry> list = new ArrayList<>();
        Map<String, Entry> map = new HashMap<>();

        for (Block block : BuiltInRegistries.BLOCK) {
            String id = VbCompat.blockId(block);
            if (id == null || "minecraft:air".equals(id) || "minecraft:void_air".equals(id) || "minecraft:cave_air".equals(id)) {
                continue;
            }
            boolean tinted = tintedIds.contains(id);
            boolean hasTexture = ownership.hasUntintedSprites(id);
            if (!tinted && !hasTexture) {
                // Skip block-entity-only or invisible blocks with no block-atlas quads.
                continue;
            }
            boolean shared = !tinted && ownership.isSharedTexture(id);
            String name = block.getName().getString();
            if (name == null || name.isBlank()) {
                name = prettifyId(id);
            }
            ItemStack icon = resolveIcon(block, id);
            String searchKey = (name + " " + id).toLowerCase(Locale.ROOT);
            int rank = starterRanks.getOrDefault(id, Integer.MAX_VALUE);

            Entry entry = new Entry(id, block, name, searchKey, icon, tinted, shared, rank);
            list.add(entry);
            map.put(id, entry);
        }

        list.sort(Comparator
                .comparingInt(Entry::starterRank)
                .thenComparing(Entry::displayName, String.CASE_INSENSITIVE_ORDER));

        return new BlockCatalog(List.copyOf(list), Map.copyOf(map));
    }

    public List<Entry> all() {
        return entries;
    }

    public Entry get(String blockId) {
        return byId.get(blockId);
    }

    public List<Entry> query(String rawSearch, Filter filter) {
        String needle = rawSearch == null ? "" : rawSearch.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>(Math.min(entries.size(), 128));
        for (Entry entry : entries) {
            if (filter == Filter.TINTED && !entry.tinted()) {
                continue;
            }
            if (filter == Filter.TEXTURE && entry.tinted()) {
                continue;
            }
            if (!needle.isEmpty() && !entry.searchKey().contains(needle)) {
                continue;
            }
            out.add(entry);
        }
        return out;
    }

    private static ItemStack resolveIcon(Block block, String id) {
        Item item = block.asItem();
        if (item != null && item != Items.AIR) {
            return new ItemStack(item);
        }
        if ("minecraft:water".equals(id)) {
            return new ItemStack(Items.WATER_BUCKET);
        }
        if ("minecraft:lava".equals(id)) {
            return new ItemStack(Items.LAVA_BUCKET);
        }
        return ItemStack.EMPTY;
    }

    public static String prettifyId(String id) {
        int colon = id.indexOf(':');
        String path = colon >= 0 ? id.substring(colon + 1) : id;
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder(path.length() + 4);
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1));
            }
        }
        return sb.toString();
    }
}
