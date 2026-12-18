package com.minecraftwork.structurelocator;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 文本与物品工具。
 *
 * <p>本插件刻意<b>不使用</b> Adventure MiniMessage:只用传统 {@code &} 颜色码 +
 * {@link ChatColor#translateAlternateColorCodes}。MiniMessage 一旦在字符串里
 * 遇到 {@code §} 就会抛异常(fixed 于 EntityCleaner 的坑),而这里所有文本都可能
 * 混入世界名、结构名等外部内容,用传统写法更省心。</p>
 */
public final class Text {

    private Text() {
    }

    public static String color(String text) {
        return text == null ? "" : ChatColor.translateAlternateColorCodes('&', text);
    }

    public static List<String> color(List<String> lines) {
        List<String> out = new ArrayList<>(lines == null ? 0 : lines.size());
        if (lines != null) {
            for (String line : lines) {
                out.add(color(line));
            }
        }
        return out;
    }

    /** 把 {key} 占位符替换成对应值,成对传入 key, value, key, value... */
    public static String replace(String text, Object... pairs) {
        String out = text == null ? "" : text;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            out = out.replace("{" + pairs[i] + "}", String.valueOf(pairs[i + 1]));
        }
        return out;
    }

    /** 去掉颜色码,得到纯文本(用于日志或长度判断)。 */
    public static String plain(String text) {
        return ChatColor.stripColor(color(text));
    }

    public static ItemStack item(Material material, String name, List<String> lore) {
        return item(material, name, lore, false);
    }

    public static ItemStack item(Material material, String name, List<String> lore, boolean glow) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(name));
            if (lore != null && !lore.isEmpty()) {
                meta.setLore(color(lore));
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS,
                    ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_DYE);
            if (glow) {
                // 附魔光效:加一个隐藏的假附魔。DURABILITY 在 1.20.1 一定存在。
                meta.addEnchant(Enchantment.DURABILITY, 1, true);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
