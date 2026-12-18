# StructureLocator — 结构定位器（Paper 1.20.1）

消耗经验等级，在指定维度定位指定结构的**某个变种**（如「平原村庄」而不是任意村庄）。

右键载体物品 → 选维度 → 选结构 → 选变种 → 扣除经验后在范围内定位最近的一个，
聊天栏给出坐标、世界与距离。

- **服务端**：Paper 1.20.1（`api-version: 1.20`）
- **构建**：Maven，产物 `target/StructureLocator-1.0.0.jar`
- **前置**：无

---

## 指令

| 指令 | 说明 |
|---|---|
| `/slocate` | 打开定位菜单 |
| `/slocate 定位` | 直接定位（在当前维度找最近的结构） |
| `/slocate 结构 <id>` | 一步定位到指定结构 |
| `/slocate give [玩家]` | 发放载体物品 |
| `/slocate list` | 列出本维度可定位的结构 |
| `/slocate reload` | 重载配置 |

别名：`/locator`、`/dingwei`、`/jiegoudingwei`、`/结构定位`、`/定位`。

## 权限

| 节点 | 默认 | 说明 |
|---|---|---|
| `structurelocator.use` | true | 打开菜单并定位 |
| `structurelocator.free` | op | 定位不消耗经验 |
| `structurelocator.admin` | op | 重载 / 发物品 |

---

## 配置

`plugins/StructureLocator/config.yml`：

| 键 | 默认 | 说明 |
|---|---|---|
| `settings.cost-levels` | 20 | 每次定位消耗的经验等级，`0` = 免费 |
| `settings.cooldown-seconds` | 10 | 定位冷却，`0` = 无冷却 |
| `settings.search-radius-chunks` | 100 | 搜索半径（区块），与原版 `/locate` 一致（1600 格） |
| `settings.find-unexplored` | false | 只找未探索区块（原版 `findUnexplored` 语义） |
| `settings.refund-on-failure` | true | 找不到时退还经验 |
| `settings.play-sounds` / `action-bar-hint` | true | 音效 / 定位中的 ActionBar 提示 |
| `item.*` | — | 载体物品的名字、lore、附魔光效、是否注册配方 |
| `gui.*` | — | 三个界面的标题与图标材质 |
| `messages.*` | — | 全部文案（支持 `&` 颜色代码与 `{cost}`/`{x}` 等占位符） |

### 默认合成配方（3×3）

```
钻石        磁石                        钻石
紫水晶碎片   时钟                        紫水晶碎片
紫颂果      磁石   下界合金升级锻造模板
```

九个格子都能在 `recipe.a-top-left` … `i-bottom-right` 里改成任意 `Material`，留空表示该格必须为空。

---

## 实现要点

- `StructureCatalog` 枚举所有 `StructureType`，并把它拆成「结构 + 变种」两级
  （同一个 `StructureType` 下 `village_plains` / `village_desert` 这类 `StructureSet` 才是变种）。
- `LocateService` 调用 Paper 的 `World#locateNearestStructure`，在**主线程同步**执行——
  半径调大会明显变慢，默认 100 区块是与原版 `/locate` 对齐的安全值。
- 扣经验在定位**前**发生，失败时按 `refund-on-failure` 退回；同一玩家有 in-flight 锁，防止连点刷。
- `LocatorItem` 用 PDC 打标记，`LocatorListener` 只认带标记的物品。

---

## 参考项目

本插件为原创实现。定位语义与界面参考：

- [Chunky](https://github.com/pop4959/Chunky) — 区块/结构范围扫描的实现方式。
- [EssentialsX](https://essentialsx.net/) — 消耗类指令（扣费、冷却、失败退款）的通用交互约定。
- [原版 `/locate`](https://minecraft.wiki/w/Commands/locate) — `search-radius-chunks` 与 `find-unexplored` 的语义直接对齐原版。

工作区内配套项目：

- [Guide](https://github.com/Lite-Galaxy3309/Guide) — `StructureLocatorHook` 把定位菜单挂进 `/guide`。
