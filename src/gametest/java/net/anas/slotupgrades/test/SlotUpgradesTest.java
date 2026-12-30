package net.anas.slotupgrades.test;

import net.anas.slotupgrades.Rows;
import net.anas.slotupgrades.SlotUpgrades;
import net.anas.slotupgrades.Station;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.List;

public class SlotUpgradesTest {
    @GameTest
    public void fourSlotsBecomeNine(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        InventoryMenu menu = player.inventoryMenu;
        equal(helper, menu.slots.size(), 51);
        equal(helper, menu.getSlot(InventoryMenu.SHIELD_SLOT).getContainerSlot(), 40);
        equal(helper, menu.getInputGridSlots().size(), 4);

        // the four slots of the normal game work as before, and nothing gets into the others
        for (int i = 1; i <= 4; i++) {
            menu.getSlot(i).set(new ItemStack(Items.OAK_PLANKS));
        }
        equal(helper, menu.getSlot(0).getItem().getItem(), Items.CRAFTING_TABLE);
        menu.setCarried(new ItemStack(Items.STONE, 5));
        menu.clicked(46, 0, ContainerInput.PICKUP, player);
        equal(helper, menu.getCarried().getCount(), 5);
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        equal(helper, player.getInventory().countItem(Items.CRAFTING_TABLE), 1);
        equal(helper, menu.getSlot(1).hasItem(), false);
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(Items.OAK_PLANKS, 8));
        place(helper, player, "crafting_table");
        equal(helper, menu.getSlot(0).getItem().getItem(), Items.CRAFTING_TABLE);
        player.doCloseContainer();
        equal(helper, player.getInventory().countItem(Items.OAK_PLANKS), 8);

        SlotUpgrades.add(player, Station.CRAFTING);
        equal(helper, menu.getInputGridSlots().size(), 9);
        equal(helper, List.of(menu.getGridWidth(), menu.getGridHeight()), List.of(3, 3));
        // a furnace by hand
        for (int i = 0; i < 9; i++) {
            if (i != 4) {
                menu.setCarried(new ItemStack(Items.COBBLESTONE, 2));
                menu.clicked(SlotUpgrades.grid(menu).get(i).index, 0, ContainerInput.PICKUP, player);
            }
        }
        equal(helper, menu.getSlot(0).getItem().getItem(), Items.FURNACE);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        equal(helper, player.getInventory().countItem(Items.FURNACE), 2);
        // a pickaxe by the recipe book, and what is left comes back
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(Items.DIAMOND, 4));
        player.getInventory().add(new ItemStack(Items.STICK, 2));
        place(helper, player, "diamond_pickaxe");
        equal(helper, menu.getSlot(0).getItem().getItem(), Items.DIAMOND_PICKAXE);
        menu.clicked(47, 0, ContainerInput.QUICK_MOVE, player);
        player.doCloseContainer();
        equal(helper, List.of(player.getInventory().countItem(Items.DIAMOND), player.getInventory().countItem(Items.STICK)), List.of(4, 2));
        done(helper, player);
    }

    @GameTest
    public void rightClickAddsAnUpgradeOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (Station station : Station.values()) {
            Item item = SlotUpgrades.ITEMS.get(station);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
            equal(helper, SlotUpgrades.has(player, station), false);
            for (int i = 0; i < 2; i++) {
                player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
                equal(helper, SlotUpgrades.has(player, station), true);
                equal(helper, player.getMainHandItem().getCount(), 1);
            }
            // every upgrade can be made, out of a crafting table among other things
            CraftingRecipe recipe = recipe(helper, "slot-upgrades:" + station.getSerializedName() + "_slot_upgrade").value();
            equal(helper, recipe.placementInfo().ingredients().stream().anyMatch(i -> i.test(new ItemStack(Items.CRAFTING_TABLE))), true);
            equal(helper, recipe.placementInfo().ingredients().stream().anyMatch(i -> i.test(new ItemStack(station.block))), true);
        }
        done(helper, player);
    }

    @GameTest(maxTicks = 100)
    public void everyPageOpensAndGivesBack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<Station> pages = List.of(Station.values()).subList(1, Station.values().length);
        SlotUpgrades.open(player, Station.FURNACE);
        equal(helper, player.containerMenu, player.inventoryMenu);
        var sequence = helper.startSequence();
        for (Station station : pages) {
            sequence.thenExecute(() -> {
                SlotUpgrades.add(player, station);
                // held, and lying in the crafting grid or on the page before
                player.getInventory().clearContent();
                player.containerMenu.setCarried(new ItemStack(Items.DIRT, 7));
                SlotUpgrades.open(player, station);
                equal(helper, player.getInventory().countItem(Items.DIRT), 7);
                helper.assertTrue(player.containerMenu != player.inventoryMenu, Component.literal(station + " did not open"));
                if (station != Station.FURNACE && station != Station.BLAST_FURNACE && station != Station.SMOKER && station != Station.BREWING && station != Station.ENDER_CHEST) {
                    player.containerMenu.getSlot(0).set(new ItemStack(Items.STONE, 3));
                }
            }).thenIdle(3).thenExecute(() -> {
                helper.assertTrue(player.containerMenu != player.inventoryMenu, Component.literal(station + " closed by itself"));
                int stone = player.containerMenu.getSlot(0).getItem().getCount();
                player.doCloseContainer();
                equal(helper, player.getInventory().countItem(Items.STONE), stone);
            });
        }
        sequence.thenExecute(() -> done(helper, player));
    }

    @GameTest(maxTicks = 700)
    public void furnacesGoOnWhileClosed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        for (Station station : List.of(Station.FURNACE, Station.BLAST_FURNACE, Station.SMOKER, Station.BREWING)) {
            SlotUpgrades.add(player, station);
        }
        put(player, Station.FURNACE, new ItemStack(Items.RAW_IRON, 2), new ItemStack(Items.COAL));
        put(player, Station.BLAST_FURNACE, new ItemStack(Items.RAW_GOLD, 2), new ItemStack(Items.COAL));
        put(player, Station.SMOKER, new ItemStack(Items.BEEF, 2), new ItemStack(Items.COAL));
        ItemStack water = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER);
        put(player, Station.BREWING, water, ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.NETHER_WART), new ItemStack(Items.BLAZE_POWDER));
        helper.startSequence().thenIdle(230).thenExecute(() -> {
            // none of them came into the world
            equal(helper, helper.getLevel().getBlockState(pos).isAir(), true);
            equal(helper, look(player, Station.FURNACE, 2), new ItemStack(Items.IRON_INGOT).toString());
            equal(helper, look(player, Station.BLAST_FURNACE, 2), new ItemStack(Items.GOLD_INGOT, 2).toString());
            equal(helper, look(player, Station.SMOKER, 2), new ItemStack(Items.COOKED_BEEF, 2).toString());

            // saved and loaded in the middle of the second ingot
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
            player.saveWithoutId(output);
            CompoundTag tag = output.buildResult();
            ServerPlayer again = player(helper);
            again.load(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), tag));
            equal(helper, SlotUpgrades.upgrades(again).size(), 4);
            equal(helper, look(again, Station.FURNACE, 2), new ItemStack(Items.IRON_INGOT).toString());
            equal(helper, look(again, Station.FURNACE, 0), new ItemStack(Items.RAW_IRON).toString());
            again.getInventory().clearContent();
            again.discard();
        }).thenIdle(200).thenExecute(() -> {
            equal(helper, look(player, Station.FURNACE, 2), new ItemStack(Items.IRON_INGOT, 2).toString());
            SlotUpgrades.open(player, Station.BREWING);
            equal(helper, player.containerMenu.getSlot(0).getItem().get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).is(net.minecraft.world.item.alchemy.Potions.AWKWARD), true);
            // the experience comes with the ingots
            SlotUpgrades.open(player, Station.FURNACE);
            player.containerMenu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
            equal(helper, player.getInventory().countItem(Items.IRON_INGOT), 2);
            player.doCloseContainer();
            // death takes neither the upgrades nor what is in the furnaces
            ServerPlayer reborn = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            equal(helper, SlotUpgrades.upgrades(reborn).size(), 4);
            equal(helper, look(reborn, Station.SMOKER, 2), new ItemStack(Items.COOKED_BEEF, 2).toString());
            done(helper, reborn);
        });
    }

    @GameTest
    public void enderChestIsTheOneOfTheWorld(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        SlotUpgrades.add(player, Station.ENDER_CHEST);
        put(player, Station.ENDER_CHEST, new ItemStack(Items.DIAMOND, 3));
        equal(helper, player.getEnderChestInventory().getItem(0).getCount(), 3);
        // put in at a block, taken out in the inventory
        player.getEnderChestInventory().setItem(26, new ItemStack(Items.EMERALD, 5));
        SlotUpgrades.open(player, Station.ENDER_CHEST);
        player.containerMenu.clicked(26, 0, ContainerInput.QUICK_MOVE, player);
        player.doCloseContainer();
        equal(helper, player.getInventory().countItem(Items.EMERALD), 5);
        equal(helper, player.getEnderChestInventory().getItem(26).isEmpty(), true);
        player.getEnderChestInventory().clearContent();
        done(helper, player);
    }

    @GameTest
    public void enchantingReachesThirty(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        SlotUpgrades.add(player, Station.ENCHANTING);
        SlotUpgrades.open(player, Station.ENCHANTING);
        EnchantmentMenu menu = (EnchantmentMenu) player.containerMenu;
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        equal(helper, menu.costs[2], 30);
        menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        player.giveExperienceLevels(30);
        equal(helper, menu.clickMenuButton(player, 2), true);
        equal(helper, menu.getSlot(0).getItem().isEnchanted(), true);
        // a table in the world still wants its shelves
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, Blocks.ENCHANTING_TABLE);
        EnchantmentMenu real = new EnchantmentMenu(1, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(pos)));
        real.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        helper.assertTrue(real.costs[2] <= 8, Component.literal("costs " + real.costs[2]));
        player.doCloseContainer();
        done(helper, player);
    }

    @GameTest
    public void rowsAreAddedWithoutEnd(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SlotUpgrades.ROW_UPGRADE, 40));
        for (int i = 4; i <= 40; i++) {
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            equal(helper, Rows.count(player), i);
        }
        equal(helper, player.getMainHandItem().getCount(), 3);
        equal(helper, player.inventoryMenu.slots.size(), Rows.FIRST_IN_MENU + 37 * 9);
        equal(helper, recipe(helper, "slot-upgrades:inventory_upgrade").value().placementInfo().ingredients().stream()
            .anyMatch(i -> i.test(new ItemStack(Items.CRAFTING_TABLE))), true);
        done(helper, player);
    }

    @GameTest
    public void scrollingLosesNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        full(helper, player, 7);
        List<ItemStack> before = byRow(player);
        equal(helper, before.stream().map(ItemStack::getDamageValue).toList(), java.util.stream.IntStream.range(9, 72).boxed().toList());
        for (List<Integer> rows : List.of(List.of(1, 2, 3), List.of(4, 5, 6), List.of(6, 0, 3), List.of(2, 5, 1), Rows.TOP)) {
            Rows.show(player, rows);
            equal(helper, Rows.inSight(player), rows);
            equal(helper, byRow(player), before);
            for (int i = 0; i < 27; i++) {
                helper.assertTrue(player.getInventory().getItem(9 + i) == before.get(rows.get(i / 9) * 9 + i % 9), Component.literal("wrong item in sight at " + i));
            }
        }
        // what a changed client could send
        for (List<Integer> wrong : List.of(List.of(0, 1), List.of(0, 0, 1), List.of(0, 1, 7), List.of(-1, 0, 1), List.<Integer>of())) {
            Rows.show(player, wrong);
            equal(helper, Rows.inSight(player), Rows.TOP);
        }
        equal(helper, byRow(player), before);
        Rows.show(player, List.of(3, 4, 5));
        player.doCloseContainer();
        equal(helper, Rows.inSight(player), Rows.TOP);
        equal(helper, byRow(player), before);
        done(helper, player);
    }

    @GameTest
    public void sortingLosesNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        full(helper, player, 5);
        Rows.show(player, List.of(3, 1, 4));
        for (int i = 9; i < Rows.FIRST + 18; i++) {
            if (i < 36 || i >= Rows.FIRST) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        ItemStack worn = new ItemStack(Items.DIAMOND_SWORD);
        worn.setDamageValue(7);
        ItemStack named = new ItemStack(Items.DIRT, 5);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("My dirt"));
        List<ItemStack> things = List.of(new ItemStack(Items.STICK, 3), new ItemStack(Items.DIRT, 40), worn, new ItemStack(Items.DIRT, 40), named, new ItemStack(Items.DIAMOND_SWORD),
            new ItemStack(Items.ENDER_PEARL, 10), new ItemStack(Items.STONE), new ItemStack(Items.DIRT, 50), new ItemStack(Items.ENDER_PEARL, 9));
        for (int i = 0; i < things.size(); i++) {
            player.getInventory().setItem(Rows.slot(Rows.inSight(player), i / 2) + i % 2 * 5, things.get(i));
        }
        player.getInventory().setItem(40, new ItemStack(Items.DIRT, 2));
        for (int i = 0; i < 2; i++) {
            Rows.sort(player);
            List<ItemStack> sorted = byRow(player);
            equal(helper, sorted.stream().limit(11).map(stack -> stack.getCount() + " " + stack.getHoverName().getString() + " " + stack.getDamageValue()).toList(), List.of("1 Stone 0", "64 Dirt 0", "64 Dirt 0", "2 Dirt 0", "5 My dirt 0",
                "1 Diamond Sword 0", "1 Diamond Sword 7", "3 Stick 0", "16 Ender Pearl 0", "3 Ender Pearl 0", "0 Air 0"));
            equal(helper, sorted.stream().skip(10).allMatch(ItemStack::isEmpty), true);
            equal(helper, Rows.inSight(player), List.of(3, 1, 4));
        }
        // the hotbar and the second hand are left alone
        for (int i = 0; i < 9; i++) {
            equal(helper, player.getInventory().getItem(i).getDamageValue(), i);
        }
        equal(helper, player.getInventory().getItem(40).getCount(), 2);
        done(helper, player);
    }

    @GameTest
    public void rowsOutOfSightAreInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        full(helper, player, 5);
        equal(helper, player.getInventory().add(new ItemStack(Items.DIRT)), false);
        ItemStack last = player.getInventory().getItem(Rows.FIRST + 17);
        equal(helper, last.getDamageValue(), 53);

        // picked up, on top of others too
        player.getInventory().removeItemNoUpdate(Rows.FIRST + 3);
        equal(helper, player.getInventory().add(new ItemStack(Items.DIRT, 10)), true);
        equal(helper, player.getInventory().add(new ItemStack(Items.DIRT, 10)), true);
        equal(helper, player.getInventory().getItem(Rows.FIRST + 3).getCount(), 20);
        // a shift click out of a chest, which knows only three rows
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(0, new ItemStack(Items.DIRT, 64));
        ChestMenu menu = ChestMenu.threeRows(1, player.getInventory(), chest);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        equal(helper, List.of(player.getInventory().getItem(Rows.FIRST + 3).getCount(), chest.getItem(0).getCount()), List.of(64, 20));
        // taken into the hand
        player.getInventory().pickSlot(Rows.FIRST + 3);
        equal(helper, player.getMainHandItem().getItem(), Items.DIRT);
        equal(helper, player.getInventory().getItem(Rows.FIRST + 3).getItem(), Items.DIAMOND_SWORD);
        // used up
        player.getInventory().removeItem(last);
        equal(helper, player.getInventory().getItem(Rows.FIRST + 17).isEmpty(), true);
        // crafted out of it by the recipe book
        player.getInventory().setItem(Rows.FIRST + 17, new ItemStack(Items.OAK_PLANKS, 4));
        place(helper, player, "crafting_table");
        equal(helper, player.inventoryMenu.getSlot(0).getItem().getItem(), Items.CRAFTING_TABLE);
        equal(helper, player.getInventory().getItem(Rows.FIRST + 17).isEmpty(), true);
        player.doCloseContainer();
        equal(helper, player.getInventory().getItem(Rows.FIRST + 17).getCount(), 4);
        // counted and taken by commands
        equal(helper, player.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.OAK_PLANKS), false, -1, player.inventoryMenu.getCraftSlots()), 4);
        equal(helper, player.getInventory().getItem(Rows.FIRST + 17).isEmpty(), true);
        done(helper, player);
    }

    @GameTest
    public void rowsStay(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        full(helper, player, 6);
        Rows.show(player, List.of(3, 4, 5));
        List<ItemStack> before = byRow(player);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
        player.saveWithoutId(output);
        ServerPlayer again = player(helper);
        again.load(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), output.buildResult()));
        equal(helper, again.getInventory().getContainerSize(), player.getInventory().getContainerSize());
        equal(helper, byRow(again).stream().map(ItemStack::getDamageValue).toList(), before.stream().map(ItemStack::getDamageValue).toList());
        again.getInventory().clearContent();
        equal(helper, again.getInventory().isEmpty(), true);
        again.discard();

        // back from the End, which makes a new player
        player = helper.getLevel().getServer().getPlayerList().respawn(player, true, Entity.RemovalReason.CHANGED_DIMENSION);
        equal(helper, byRow(player), before);

        // on death everything drops, the rows stay
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.getInventory().dropAll();
        equal(helper, player.getInventory().isEmpty(), true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3), drop -> drop.getItem().is(Items.DIAMOND_SWORD));
        equal(helper, drops.stream().map(drop -> drop.getItem().getDamageValue()).distinct().count(), 63L);
        equal(helper, drops.size(), 63);
        drops.forEach(Entity::discard);
        ServerPlayer reborn = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        equal(helper, List.of(Rows.count(reborn), Rows.hidden(reborn).size()), List.of(6, 27));
        reborn.inventoryMenu.sendAllDataToRemote();
        equal(helper, reborn.inventoryMenu.slots.size(), Rows.FIRST_IN_MENU + 27);
        done(helper, reborn);
    }

    /** A sword with its own number of scratches in every slot. */
    private static void full(GameTestHelper helper, ServerPlayer player, int rows) {
        while (Rows.count(player) < rows) {
            Rows.add(player);
        }
        for (int i = 0; i < 9 + rows * 9; i++) {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.setDamageValue(i);
            equal(helper, player.getInventory().add(sword), true);
        }
    }

    private static List<ItemStack> byRow(ServerPlayer player) {
        return java.util.stream.IntStream.range(0, Rows.count(player) * 9)
            .mapToObj(i -> player.getInventory().getItem(Rows.slot(Rows.inSight(player), i / 9) + i % 9)).toList();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        return player;
    }

    private static void put(ServerPlayer player, Station station, ItemStack... stacks) {
        SlotUpgrades.open(player, station);
        for (int i = 0; i < stacks.length; i++) {
            player.containerMenu.getSlot(i).set(stacks[i]);
        }
        player.doCloseContainer();
    }

    private static String look(ServerPlayer player, Station station, int slot) {
        SlotUpgrades.open(player, station);
        AbstractContainerMenu menu = player.containerMenu;
        String found = menu.getSlot(slot).getItem().toString();
        player.doCloseContainer();
        return found;
    }

    @SuppressWarnings("unchecked")
    private static RecipeHolder<CraftingRecipe> recipe(GameTestHelper helper, String id) {
        return (RecipeHolder<CraftingRecipe>) helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).orElseThrow();
    }

    /** As the recipe book does it. */
    private static void place(GameTestHelper helper, ServerPlayer player, String id) {
        player.inventoryMenu.handlePlacement(false, false, recipe(helper, id), helper.getLevel(), player.getInventory());
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        player.getInventory().clearContent();
        player.discard();
        helper.succeed();
    }

    private static void equal(GameTestHelper helper, Object is, Object should) {
        helper.assertTrue(is.equals(should), Component.literal("is " + is + ", should be " + should));
    }
}
