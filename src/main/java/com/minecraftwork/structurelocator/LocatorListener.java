package com.minecraftwork.structurelocator;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** 右键载体物品 → 打开定位菜单。 */
public final class LocatorListener implements Listener {

    private final StructureLocatorPlugin plugin;

    public LocatorListener(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();

        // 只认触发这次事件的那只手,避免主副手各触发一次
        EquipmentSlot hand = event.getHand();
        ItemStack item = hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        if (!plugin.locatorItem().isLocator(item)) {
            return;
        }

        // 拿着载体右键不应该触发方块交互(开箱子、按按钮等)
        event.setCancelled(true);

        if (!player.hasPermission("structurelocator.use")) {
            plugin.config().send(player, "no-permission");
            return;
        }
        plugin.menus().openDimensions(player);
    }
}
