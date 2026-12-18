package com.minecraftwork.structurelocator.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

/** 定位器界面的 InventoryHolder:用 instanceof 识别界面,并记录每格的动作。 */
public final class LocatorHolder implements InventoryHolder {

    private final Map<Integer, Runnable> actions = new HashMap<>();
    private Inventory inventory;

    public void attach(Inventory inventory) {
        this.inventory = inventory;
    }

    public void action(int slot, Runnable action) {
        if (action != null) {
            actions.put(slot, action);
        }
    }

    public Runnable action(int slot) {
        return actions.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
