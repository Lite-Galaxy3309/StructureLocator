package com.minecraftwork.structurelocator;

import org.bukkit.World;
import org.bukkit.generator.structure.Structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 结构目录:维度 → 基础结构(组) → 变种。
 *
 * <p>数据来自 Paper 1.20.1 的 {@link Structure} 常量。注意 Paper 把「变种」也做成了
 * 独立常量(例如 {@code VILLAGE_PLAINS} 与 {@code VILLAGE_DESERT}、
 * {@code MINESHAFT} 与 {@code MINESHAFT_MESA}),所以「选变种」就是选这些常量。</p>
 *
 * <p>构建是<b>延迟</b>的:静态初始化里访问 {@code Structure} 常量会触发 Paper 的结构
 * 注册表,必须等服务器起来之后才能做,所以放在首次调用时构建。</p>
 */
public final class StructureCatalog {

    /* ------------------------------------------------------------------ 维度 */

    public enum Dimension {
        OVERWORLD("overworld", "主世界", World.Environment.NORMAL),
        NETHER("nether", "下界", World.Environment.NETHER),
        END("end", "末地", World.Environment.THE_END);

        private final String id;
        private final String displayName;
        private final World.Environment environment;

        Dimension(String id, String displayName, World.Environment environment) {
            this.id = id;
            this.displayName = displayName;
            this.environment = environment;
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public World.Environment environment() {
            return environment;
        }

        public static Dimension parse(String raw) {
            if (raw == null) {
                return null;
            }
            String trimmed = raw.trim();
            String key = trimmed.toLowerCase(Locale.ROOT);
            for (Dimension dimension : values()) {
                if (dimension.id.equals(key)
                        || dimension.name().toLowerCase(Locale.ROOT).equals(key)
                        || dimension.displayName.equals(trimmed)) {
                    return dimension;
                }
            }
            return null;
        }
    }

    /* ------------------------------------------------------------------ 模型 */

    public record Variant(String id, String displayName, Structure structure) {
    }

    public static final class Group {
        private final String id;
        private final String displayName;
        private final Dimension dimension;
        private final List<Variant> variants;

        Group(String id, String displayName, Dimension dimension, List<Variant> variants) {
            this.id = id;
            this.displayName = displayName;
            this.dimension = dimension;
            this.variants = List.copyOf(variants);
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public Dimension dimension() {
            return dimension;
        }

        public List<Variant> variants() {
            return variants;
        }

        /** 是否有多个变种需要玩家选。 */
        public boolean hasVariants() {
            return variants.size() > 1;
        }

        public Variant only() {
            return variants.get(0);
        }
    }

    /* ------------------------------------------------------------------ 目录 */

    private static final List<Group> GROUPS = new ArrayList<>();
    private static final Map<String, Group> GROUP_BY_ID = new LinkedHashMap<>();
    private static boolean initialised;

    private StructureCatalog() {
    }

    private static synchronized void ensureInit() {
        if (initialised) {
            return;
        }
        // 先置位:万一 build() 中途抛异常,也不会留下半份数据,
        // 被后续调用再追加一遍导致结构重复。
        initialised = true;
        try {
            build();
        } catch (Throwable throwable) {
            GROUPS.clear();
            GROUP_BY_ID.clear();
            throw throwable;
        }
    }

    private static void group(Dimension dimension, String id, String displayName, Variant... variants) {
        Group group = new Group(id, displayName, dimension, List.of(variants));
        GROUPS.add(group);
        GROUP_BY_ID.put(id.toLowerCase(Locale.ROOT), group);
    }

    private static Variant variant(String id, String displayName, Structure structure) {
        return new Variant(id, displayName, structure);
    }

    private static void build() {
        /* ---------------- 主世界 ---------------- */

        group(Dimension.OVERWORLD, "village", "村庄",
                variant("village_plains", "平原村庄", Structure.VILLAGE_PLAINS),
                variant("village_desert", "沙漠村庄", Structure.VILLAGE_DESERT),
                variant("village_savanna", "热带草原村庄", Structure.VILLAGE_SAVANNA),
                variant("village_snowy", "雪原村庄", Structure.VILLAGE_SNOWY),
                variant("village_taiga", "针叶林村庄", Structure.VILLAGE_TAIGA));

        group(Dimension.OVERWORLD, "pillager_outpost", "掠夺者前哨站",
                variant("pillager_outpost", "掠夺者前哨站", Structure.PILLAGER_OUTPOST));

        group(Dimension.OVERWORLD, "mineshaft", "废弃矿井",
                variant("mineshaft", "标准矿井", Structure.MINESHAFT),
                variant("mineshaft_mesa", "恶地矿井", Structure.MINESHAFT_MESA));

        group(Dimension.OVERWORLD, "mansion", "林地府邸",
                variant("mansion", "林地府邸", Structure.MANSION));

        group(Dimension.OVERWORLD, "jungle_pyramid", "丛林神庙",
                variant("jungle_pyramid", "丛林神庙", Structure.JUNGLE_PYRAMID));

        group(Dimension.OVERWORLD, "desert_pyramid", "沙漠神殿",
                variant("desert_pyramid", "沙漠神殿", Structure.DESERT_PYRAMID));

        group(Dimension.OVERWORLD, "igloo", "雪屋",
                variant("igloo", "雪屋", Structure.IGLOO));

        group(Dimension.OVERWORLD, "shipwreck", "沉船",
                variant("shipwreck", "海底沉船", Structure.SHIPWRECK),
                variant("shipwreck_beached", "搁浅沉船", Structure.SHIPWRECK_BEACHED));

        group(Dimension.OVERWORLD, "swamp_hut", "女巫小屋",
                variant("swamp_hut", "女巫小屋", Structure.SWAMP_HUT));

        group(Dimension.OVERWORLD, "stronghold", "要塞",
                variant("stronghold", "要塞", Structure.STRONGHOLD));

        group(Dimension.OVERWORLD, "monument", "海底神殿",
                variant("monument", "海底神殿", Structure.MONUMENT));

        group(Dimension.OVERWORLD, "ocean_ruin", "海底废墟",
                variant("ocean_ruin_cold", "寒冷海底废墟", Structure.OCEAN_RUIN_COLD),
                variant("ocean_ruin_warm", "温暖海底废墟", Structure.OCEAN_RUIN_WARM));

        group(Dimension.OVERWORLD, "buried_treasure", "埋藏的宝藏",
                variant("buried_treasure", "埋藏的宝藏", Structure.BURIED_TREASURE));

        group(Dimension.OVERWORLD, "ruined_portal", "废弃传送门",
                variant("ruined_portal_desert", "沙漠废弃传送门", Structure.RUINED_PORTAL_DESERT),
                variant("ruined_portal_jungle", "丛林废弃传送门", Structure.RUINED_PORTAL_JUNGLE),
                variant("ruined_portal_swamp", "沼泽废弃传送门", Structure.RUINED_PORTAL_SWAMP),
                variant("ruined_portal_mountain", "山地废弃传送门", Structure.RUINED_PORTAL_MOUNTAIN),
                variant("ruined_portal_ocean", "海洋废弃传送门", Structure.RUINED_PORTAL_OCEAN));

        group(Dimension.OVERWORLD, "ancient_city", "远古城市",
                variant("ancient_city", "远古城市", Structure.ANCIENT_CITY));

        group(Dimension.OVERWORLD, "trail_ruins", "古迹废墟",
                variant("trail_ruins", "古迹废墟", Structure.TRAIL_RUINS));

        /* ---------------- 下界 ---------------- */

        group(Dimension.NETHER, "fortress", "下界要塞",
                variant("fortress", "下界要塞", Structure.FORTRESS));

        group(Dimension.NETHER, "bastion_remnant", "堡垒遗迹",
                variant("bastion_remnant", "堡垒遗迹", Structure.BASTION_REMNANT));

        group(Dimension.NETHER, "nether_fossil", "下界化石",
                variant("nether_fossil", "下界化石", Structure.NETHER_FOSSIL));

        group(Dimension.NETHER, "ruined_portal_nether", "废弃传送门(下界)",
                variant("ruined_portal_nether", "下界废弃传送门", Structure.RUINED_PORTAL_NETHER));

        /* ---------------- 末地 ---------------- */

        group(Dimension.END, "end_city", "末地城",
                variant("end_city", "末地城", Structure.END_CITY));
    }

    /* ------------------------------------------------------------------ 查询 */

    public static List<Group> all() {
        ensureInit();
        return Collections.unmodifiableList(GROUPS);
    }

    public static List<Group> byDimension(Dimension dimension) {
        ensureInit();
        List<Group> out = new ArrayList<>();
        for (Group group : GROUPS) {
            if (group.dimension() == dimension) {
                out.add(group);
            }
        }
        return out;
    }

    public static Group byId(String id) {
        if (id == null) {
            return null;
        }
        ensureInit();
        return GROUP_BY_ID.get(id.trim().toLowerCase(Locale.ROOT));
    }

    /** 在全部组里按变种 id 找变种;找到返回所在组 + 变种,否则 null。 */
    public static Match findVariant(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        ensureInit();
        String key = id.trim().toLowerCase(Locale.ROOT);
        for (Group group : GROUPS) {
            for (Variant variant : group.variants()) {
                if (variant.id().equals(key)) {
                    return new Match(group, variant);
                }
            }
        }
        return null;
    }

    /**
     * 解析一个写法:先当变种 id 找,再当组 id 找(组只取第一个变种)。
     * 这样 {@code /slocate village} 与 {@code /slocate village_desert} 都能用。
     */
    public static Match resolve(String raw) {
        Match direct = findVariant(raw);
        if (direct != null) {
            return direct;
        }
        Group group = byId(raw);
        if (group == null) {
            return null;
        }
        return new Match(group, group.only());
    }

    public record Match(Group group, Variant variant) {
    }

    /** 全部变种数量,用于日志。 */
    public static int variantCount() {
        ensureInit();
        int total = 0;
        for (Group group : GROUPS) {
            total += group.variants().size();
        }
        return total;
    }
}
