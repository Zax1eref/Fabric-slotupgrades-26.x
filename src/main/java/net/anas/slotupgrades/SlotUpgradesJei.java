package net.anas.slotupgrades;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** Loaded by JEI only. The pages are the menus of the game, so JEI fills those by itself. */
public class SlotUpgradesJei implements IModPlugin {
    private static final Map<Station, List<IRecipeType<?>>> SHOWS = Map.of(
        Station.CRAFTING, List.of(RecipeTypes.CRAFTING),
        Station.FURNACE, List.of(RecipeTypes.SMELTING, RecipeTypes.SMELTING_FUEL),
        Station.BLAST_FURNACE, List.of(RecipeTypes.BLASTING, RecipeTypes.BLASTING_FUEL),
        Station.SMOKER, List.of(RecipeTypes.SMOKING, RecipeTypes.SMOKING_FUEL),
        Station.SMITHING, List.of(RecipeTypes.SMITHING),
        Station.ANVIL, List.of(RecipeTypes.ANVIL),
        Station.GRINDSTONE, List.of(RecipeTypes.GRINDSTONE),
        Station.STONECUTTER, List.of(RecipeTypes.STONECUTTING),
        Station.BREWING, List.of(RecipeTypes.BREWING));

    @Override
    public Identifier getPluginUid() {
        return SlotUpgrades.id("jei");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        SHOWS.forEach((station, types) -> types.forEach(type -> registration.addCraftingStation(type, SlotUpgrades.ITEMS.get(station))));
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new Grid(registration.getTransferHelper()));
    }

    /** Takes the place of JEI's own handler for the inventory, which knows only four slots. */
    private record Grid(IRecipeTransferHandlerHelper helper) implements IRecipeTransferInfo<InventoryMenu, RecipeHolder<CraftingRecipe>> {
        @Override
        public Class<? extends InventoryMenu> getContainerClass() {
            return InventoryMenu.class;
        }

        @Override
        public Optional<MenuType<InventoryMenu>> getMenuType() {
            return Optional.empty();
        }

        @Override
        public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Override
        public boolean canHandle(InventoryMenu menu, RecipeHolder<CraftingRecipe> recipe) {
            return SlotUpgrades.has(Minecraft.getInstance().player, Station.CRAFTING) || recipe.value().display().stream().allMatch(display -> switch (display) {
                case ShapedCraftingRecipeDisplay shaped -> shaped.width() <= 2 && shaped.height() <= 2;
                case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients().size() <= 4;
                default -> false;
            });
        }

        @Override
        public IRecipeTransferError getHandlingError(InventoryMenu menu, RecipeHolder<CraftingRecipe> recipe) {
            return this.helper.createUserErrorWithTooltip(Component.translatable("jei.tooltip.error.recipe.transfer.too.large.player.inventory"));
        }

        @Override
        public List<Slot> getRecipeSlots(InventoryMenu menu, RecipeHolder<CraftingRecipe> recipe) {
            return SlotUpgrades.grid(menu);
        }

        @Override
        public List<Slot> getInventorySlots(InventoryMenu menu, RecipeHolder<CraftingRecipe> recipe) {
            return Stream.concat(menu.slots.subList(InventoryMenu.INV_SLOT_START, InventoryMenu.USE_ROW_SLOT_END).stream(), menu.slots.stream().skip(Rows.FIRST_IN_MENU)).toList();
        }
    }
}
