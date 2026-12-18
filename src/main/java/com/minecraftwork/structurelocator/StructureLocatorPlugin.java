package com.minecraftwork.structurelocator;

import com.minecraftwork.structurelocator.menu.MenuListener;
import com.minecraftwork.structurelocator.menu.MenuManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * StructureLocator —— 结构定位器。
 *
 * <p>用带 NBT 标记的时钟当载体,右键打开「维度 → 结构 → 变种」三级箱子菜单,
 * 选定后扣除经验等级,在目标维度定位该结构的最近一处。</p>
 */
public final class StructureLocatorPlugin extends JavaPlugin {

    private LocatorConfig config;
    private LocateService locator;
    private LocatorItem locatorItem;
    private MenuManager menus;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.config = new LocatorConfig(this);
        this.locator = new LocateService(this);
        this.locatorItem = new LocatorItem(this);
        this.menus = new MenuManager(this);

        this.locatorItem.registerRecipe();

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new LocatorListener(this), this);

        LocatorCommand executor = new LocatorCommand(this);
        PluginCommand command = getCommand("slocate");
        if (command != null) {
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().warning("plugin.yml 里找不到 slocate 指令,指令将不可用。");
        }

        try {
            getLogger().info("结构目录已载入:维度 " + StructureCatalog.Dimension.values().length
                    + " 个,结构 " + StructureCatalog.all().size()
                    + " 种,变种 " + StructureCatalog.variantCount() + " 个。");
        } catch (Throwable throwable) {
            getLogger().warning("结构目录初始化失败,菜单将不可用: " + throwable);
        }
    }

    @Override
    public void onDisable() {
        if (locatorItem != null) {
            locatorItem.unregisterRecipe();
        }
    }

    /** 重载配置并重新注册配方。 */
    public void reloadAll() {
        reloadConfig();
        if (locatorItem != null) {
            locatorItem.unregisterRecipe();
            locatorItem.registerRecipe();
        }
    }

    public LocatorConfig config() {
        return config;
    }

    public LocateService locator() {
        return locator;
    }

    public LocatorItem locatorItem() {
        return locatorItem;
    }

    public MenuManager menus() {
        return menus;
    }
}
