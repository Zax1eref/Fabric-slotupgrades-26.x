package net.anas.slotupgrades.mixin.client;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    /** The creative inventory puts the crafting grid out of sight, but knows only the slots of the game. */
    @ModifyArg(method = "selectTab", index = 2, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V"))
    private int hide(Slot slot, int index, int x, int y) {
        return index > InventoryMenu.SHIELD_SLOT ? -2000 : x;
    }
}
