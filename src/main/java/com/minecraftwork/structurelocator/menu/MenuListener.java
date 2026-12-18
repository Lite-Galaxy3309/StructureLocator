package com.minecraftwork.structurelocator.menu;

import com.minecraftwork.structurelocator.StructureLocatorPlugin;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** 只处理定位器自己的界面:取消一切点击,然后派发登记好的动作。 */
public final class MenuListener implements Listener {

    private final StructureLocatorPlugin plugin;

    public MenuListener(StructureLocatorPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof LocatorHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        // 只响应上半个界面;玩家自己的背包点了也不做事
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getInventory())) {
            return;
        }
        Runnable action = holder.action(event.getRawSlot());
        if (action == null) {
            return;
        }
        if (plugin.config().playSounds()) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6F, 1.4F);
        }
        action.run();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof LocatorHolder) {
            event.setCancelled(true);
        }
    }
}
