package com.minecraftwork.structurelocator;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.List;

/** config.yml 的统一读取入口。所有取值都带安全默认值,缺键不会炸。 */
public final class LocatorConfig {

    private final StructureLocatorPlugin plugin;

    public LocatorConfig(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    /* ---------- settings ---------- */

    /** 每次定位消耗的经验等级。 */
    public int costLevels() {
        return Math.max(0, cfg().getInt("settings.cost-levels", 20));
    }

    /** 两次定位之间的冷却秒数。 */
    public int cooldownSeconds() {
        return Math.max(0, cfg().getInt("settings.cooldown-seconds", 10));
    }

    /** 搜索半径,单位区块。 */
    public int searchRadiusChunks() {
        return Math.max(1, cfg().getInt("settings.search-radius-chunks", 100));
    }

    public boolean findUnexplored() {
        return cfg().getBoolean("settings.find-unexplored", false);
    }

    public boolean refundOnFailure() {
        return cfg().getBoolean("settings.refund-on-failure", true);
    }

    public boolean playSounds() {
        return cfg().getBoolean("settings.play-sounds", true);
    }

    public boolean actionBarHint() {
        return cfg().getBoolean("settings.action-bar-hint", true);
    }

    /* ---------- item ---------- */

    public String itemName() {
        return cfg().getString("item.name", "&b结构定位器");
    }

    public List<String> itemLore() {
        List<String> lore = cfg().getStringList("item.lore");
        return lore == null ? Collections.emptyList() : lore;
    }

    public boolean itemGlow() {
        return cfg().getBoolean("item.glow", true);
    }

    public boolean recipeEnabled() {
        return cfg().getBoolean("item.recipe-enabled", true);
    }

    /** 取配方某一格的材料名,返回 null 表示该格留空。 */
    public String recipeSlot(String slot) {
        String raw = cfg().getString("recipe." + slot);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    /* ---------- gui ---------- */

    public String guiTitle(String key, String def) {
        return cfg().getString("gui." + key, def);
    }

    public Material guiIcon(String key, Material def) {
        String raw = cfg().getString("gui.icons." + key);
        if (raw == null || raw.isBlank()) {
            return def;
        }
        Material material = Material.matchMaterial(raw.trim());
        return material == null ? def : material;
    }

    /* ---------- messages ---------- */

    public String prefix() {
        return cfg().getString("messages.prefix", "&8[&b定位&8] &r");
    }

    public String rawMessage(String key, String def) {
        return cfg().getString("messages." + key, def);
    }

    /** 带前缀发一条消息,支持 {占位符} 替换。 */
    public void send(CommandSender to, String key, Object... pairs) {
        String body = rawMessage(key, "");
        to.sendMessage(Text.color(prefix() + Text.replace(body, pairs)));
    }

    /** 不带前缀发一条消息。 */
    public void sendRaw(CommandSender to, String text) {
        to.sendMessage(Text.color(text));
    }
}
