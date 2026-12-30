package net.anas.slotupgrades.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.slotupgrades.Rows;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Shadow
    protected abstract boolean moveItemStackTo(ItemStack stack, int start, int end, boolean backwards);

    /** A shift click into the inventory goes on in the rows out of sight when the three in sight are full. */
    @ModifyReturnValue(method = "moveItemStackTo", at = @At("RETURN"))
    private boolean intoHiddenRows(boolean moved, ItemStack stack, int start, int end, boolean backwards) {
        for (int i = start; !stack.isEmpty() && i < end; i++) {
            if (this.slots.get(i).container instanceof Inventory inventory && this.slots.get(i).getContainerSlot() == 9) {
                AbstractContainerMenuMixin menu = (AbstractContainerMenuMixin) (Object) inventory.player.inventoryMenu;
                return menu.moveItemStackTo(stack, Rows.FIRST_IN_MENU, menu.slots.size(), false) || moved;
            }
        }
        return moved;
    }
}
