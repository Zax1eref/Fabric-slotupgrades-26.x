package net.anas.slotupgrades.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.anas.slotupgrades.SlotUpgrades;
import net.anas.slotupgrades.Station;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractCraftingMenu.class)
public abstract class AbstractCraftingMenuMixin {
    @Shadow
    protected abstract Player owner();

    /** The grid of the inventory always has nine places. Without the upgrade nothing can get into five of them. */
    @WrapOperation(method = "<init>", at = @At(value = "NEW", target = "(Lnet/minecraft/world/inventory/AbstractContainerMenu;II)Lnet/minecraft/world/inventory/TransientCraftingContainer;"))
    private TransientCraftingContainer ninePlaces(AbstractContainerMenu menu, int width, int height, Operation<TransientCraftingContainer> original) {
        return menu instanceof InventoryMenu ? original.call(menu, 3, 3) : original.call(menu, width, height);
    }

    /** The recipe book asks for the size. */
    @ModifyExpressionValue(method = {"handlePlacement", "getGridWidth", "getGridHeight"}, at = {
        @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/AbstractCraftingMenu;width:I"),
        @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/AbstractCraftingMenu;height:I")})
    private int size(int size) {
        return (Object) this instanceof InventoryMenu && SlotUpgrades.has(this.owner(), Station.CRAFTING) ? 3 : size;
    }
}
