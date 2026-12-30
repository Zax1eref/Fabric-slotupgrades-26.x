package net.anas.slotupgrades.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.slotupgrades.Rows;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin {
    @Shadow
    @Final
    private Inventory inventory;

    /** What lies in the grid may go back into any row. */
    @ModifyReturnValue(method = "getAmountOfFreeSlotsInInventory", at = @At("RETURN"))
    private int more(int free) {
        return free + (int) Rows.hidden(this.inventory.player).stream().filter(ItemStack::isEmpty).count();
    }
}
