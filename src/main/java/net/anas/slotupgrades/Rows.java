package net.anas.slotupgrades;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/**
 * The rows that inventory upgrades add. Three rows are always in the 27 slots of the game, so that every page, chest and other mod can use them.
 * The others wait behind the last slot number of the game. Scrolling changes which three are in sight.
 */
public class Rows {
    /** The first slot number of the rows out of sight, after the 36 slots, the armor, the second hand, the body and the saddle. */
    public static final int FIRST = 43;
    /** The first of their slots in the menu of the inventory, after those of the game and five more for crafting. */
    public static final int FIRST_IN_MENU = 51;
    public static final List<Integer> TOP = List.of(0, 1, 2);

    public static List<ItemStack> hidden(Player player) {
        return player.getAttachedOrCreate(SlotUpgrades.ROWS);
    }

    public static int count(Player player) {
        return 3 + hidden(player).size() / 9;
    }

    public static List<Integer> inSight(Player player) {
        return player.getAttachedOrElse(SlotUpgrades.ROWS_IN_SIGHT, TOP);
    }

    /** The number of the first slot of a row, counted from the top. */
    public static int slot(List<Integer> inSight, int row) {
        int at = inSight.indexOf(row);
        return at >= 0 ? 9 + at * 9 : FIRST + (row - (int) inSight.stream().filter(other -> other < row).count()) * 9;
    }

    public static void add(ServerPlayer player) {
        for (int i = 0; i < 9; i++) {
            hidden(player).add(ItemStack.EMPTY);
        }
        ((Menu) player.inventoryMenu).slotUpgrades$rows(false);
    }

    /** Brings three rows into the slots of the game. */
    public static void show(ServerPlayer player, List<Integer> rows) {
        if (rows.equals(inSight(player)) || rows.size() != 3 || new HashSet<>(rows).size() != 3 || rows.stream().anyMatch(row -> row < 0 || row >= count(player))) {
            return;
        }
        put(player, rows, all(player));
    }

    /** Fills up stacks and orders all rows the way the game lists its items. The hotbar stays as it is. */
    public static void sort(ServerPlayer player) {
        List<ItemStack> all = all(player);
        all.removeIf(ItemStack::isEmpty);
        // the same things lie side by side then
        all.sort(Comparator.<ItemStack>comparingInt(stack -> BuiltInRegistries.ITEM.getId(stack.getItem()))
            .thenComparing(stack -> stack.getHoverName().getString()).thenComparingInt(ItemStack::getDamageValue).thenComparingInt(ItemStack::hashItemAndComponents));
        List<ItemStack> sorted = new ArrayList<>();
        for (ItemStack stack : all) {
            ItemStack last = sorted.isEmpty() ? ItemStack.EMPTY : sorted.getLast();
            int more = Math.min(stack.getCount(), player.getInventory().getMaxStackSize(last) - last.getCount());
            if (more > 0 && ItemStack.isSameItemSameComponents(last, stack)) {
                last.grow(more);
                stack.shrink(more);
            }
            if (!stack.isEmpty()) {
                sorted.add(stack);
            }
        }
        put(player, inSight(player), sorted);
    }

    private static List<ItemStack> all(Player player) {
        List<Integer> inSight = inSight(player);
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < count(player) * 9; i++) {
            all.add(player.getInventory().getItem(slot(inSight, i / 9) + i % 9));
        }
        return all;
    }

    private static void put(ServerPlayer player, List<Integer> rows, List<ItemStack> all) {
        for (int i = 0; i < count(player) * 9; i++) {
            player.getInventory().setItem(slot(rows, i / 9) + i % 9, i < all.size() ? all.get(i) : ItemStack.EMPTY);
        }
        player.setAttached(SlotUpgrades.ROWS_IN_SIGHT, rows);
        // the screen must never see the new rows with the old items for longer than a moment
        player.containerMenu.broadcastChanges();
        ((Menu) player.inventoryMenu).slotUpgrades$rows(false);
    }

    /** The menu of the inventory. */
    public interface Menu {
        /** Tells the client what changed out of sight, or everything, and gives every row its slots in the menu. */
        void slotUpgrades$rows(boolean everything);
    }

    static class Upgrade extends Item {
        Upgrade(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer owner) {
                add(owner);
                owner.getItemInHand(hand).consume(1, owner);
                level.playSound(null, owner, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1, 1);
                owner.sendOverlayMessage(Component.translatable("slot-upgrades.row", count(owner)));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
