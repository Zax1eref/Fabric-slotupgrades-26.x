# Slot Upgrades

Craft an upgrade, right-click with it, and your inventory can do more. For Minecraft 26.3 on Fabric. Needs Fabric API.

- **Crafting Slot Upgrade:** the four crafting slots of the inventory become nine.
- **Inventory Upgrade:** one more row for your inventory, as often as you like. There are always three rows on the screen: scroll with the mouse wheel or pull the bar beside them, and type into the search above to find something. This works on every page that shows your inventory, chests too.
- **Sort:** the small button above your inventory fills up stacks and puts everything in order, in all rows. It is there from the start, on every page that shows your inventory. The hotbar and what is in a chest stay as they are.
- **All other upgrades:** an icon appears above the inventory. Click it to open that page, click the chest to go back.

| Upgrade | Recipe |
| --- | --- |
| Crafting | crafting table in the middle, 4 iron ingots around it |
| Inventory | chest in the middle, 3 iron ingots above and beside it, crafting table below |
| Furnace, Blast Furnace, Smoker, Smithing, Anvil, Grindstone, Stonecutter, Loom, Cartography, Brewing, Ender Chest | the block in the middle, 3 iron ingots above and beside it, crafting table below |
| Enchanting | the same with 3 bookshelves instead of the iron |

## Good to know

- Furnaces and the brewing stand go on working while their page is closed, as long as you are in the game.
- Upgrades and everything in the furnaces stay with you when you die.
- The ender chest page shows the same items as every ender chest in the world, so nothing in it is lost if you remove the mod.
- The enchanting page counts as a table with all fifteen bookshelves. The anvil never breaks.
- What you hold or have in the crafting grid goes back into the inventory when you switch the page.
- The creative inventory has no crafting grid, so there are no icons in it.
- What you pick up or shift-click goes on into the added rows when the first ones are full. When you die, they drop their items like all others, and the rows stay.
- Take everything out of the furnaces and the added rows before you remove the mod. What is in them is gone without it.

## Just Enough Items

The `+` button fills all nine slots, and every page. The upgrades are listed next to the blocks they stand for. In the inventory it takes from all rows, on other pages from the three rows on the screen and the hotbar. The mod works without JEI too.

## Building

Put `jei-26.3-fabric-31.24.0.132.jar` into `libs`, then `gradlew build`. That also plays the tests on a server without a window. `tools/data.py` writes the models, recipes and pictures.
