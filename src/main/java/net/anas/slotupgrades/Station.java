package net.anas.slotupgrades;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/** What an upgrade brings into the inventory. Crafting stands for the page of the inventory itself, all others have a page of their own. */
public enum Station implements StringRepresentable {
    CRAFTING(Blocks.CRAFTING_TABLE, null, null),
    FURNACE(Blocks.FURNACE, null, () -> new FurnaceBlockEntity(BlockPos.ZERO, Blocks.FURNACE.defaultBlockState()) {
        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }),
    BLAST_FURNACE(Blocks.BLAST_FURNACE, null, () -> new BlastFurnaceBlockEntity(BlockPos.ZERO, Blocks.BLAST_FURNACE.defaultBlockState()) {
        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }),
    SMOKER(Blocks.SMOKER, null, () -> new SmokerBlockEntity(BlockPos.ZERO, Blocks.SMOKER.defaultBlockState()) {
        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }),
    SMITHING(Blocks.SMITHING_TABLE, SmithingMenu::new, null),
    ANVIL(Blocks.ANVIL, AnvilMenu::new, null),
    GRINDSTONE(Blocks.GRINDSTONE, GrindstoneMenu::new, null),
    STONECUTTER(Blocks.STONECUTTER, StonecutterMenu::new, null),
    LOOM(Blocks.LOOM, LoomMenu::new, null),
    CARTOGRAPHY(Blocks.CARTOGRAPHY_TABLE, CartographyTableMenu::new, null),
    ENCHANTING(Blocks.ENCHANTING_TABLE, EnchantmentMenu::new, null),
    BREWING(Blocks.BREWING_STAND, null, () -> new BrewingStandBlockEntity(BlockPos.ZERO, Blocks.BREWING_STAND.defaultBlockState()) {
        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }),
    ENDER_CHEST(Blocks.ENDER_CHEST, (id, inventory, access) -> ChestMenu.threeRows(id, inventory, inventory.player.getEnderChestInventory()), null);

    public static final Codec<Station> CODEC = StringRepresentable.fromEnum(Station::values);

    public final Block block;
    final @Nullable Table table;
    /** For what goes on working while its page is closed. */
    final @Nullable Supplier<BaseContainerBlockEntity> machine;

    Station(Block block, @Nullable Table table, @Nullable Supplier<BaseContainerBlockEntity> machine) {
        this.block = block;
        this.table = table;
        this.machine = machine;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The title of the page. The insertion tells the client that the page was opened from the inventory and not at a block. */
    Component title() {
        return this.block.getName().withStyle(style -> style.withInsertion(SlotUpgrades.id(this.getSerializedName()).toString()));
    }

    static @Nullable Station of(Component title) {
        for (Station station : values()) {
            if (SlotUpgrades.id(station.getSerializedName()).toString().equals(title.getStyle().getInsertion())) {
                return station;
            }
        }
        return null;
    }

    interface Table {
        AbstractContainerMenu open(int id, Inventory inventory, ContainerLevelAccess access);
    }

    /** A table that is always where the player is. */
    public record Here(Player player) implements ContainerLevelAccess {
        @Override
        public <T> Optional<T> evaluate(BiFunction<Level, BlockPos, T> action) {
            return Optional.of(action.apply(this.player.level(), this.player.blockPosition()));
        }

        /** Menus ask this way only whether their block is still there and near enough. */
        @Override
        public <T> T evaluate(BiFunction<Level, BlockPos, T> action, T defaultValue) {
            return defaultValue;
        }
    }
}
