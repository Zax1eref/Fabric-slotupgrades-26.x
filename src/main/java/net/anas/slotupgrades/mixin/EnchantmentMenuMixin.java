package net.anas.slotupgrades.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.anas.slotupgrades.Station;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    @Shadow
    @Final
    private ContainerLevelAccess access;

    /** No shelves can stand around a table in the inventory. They are in the recipe of the upgrade instead, and count as the full fifteen. */
    @WrapOperation(method = "lambda$slotsChanged$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentCost(Lnet/minecraft/util/RandomSource;IILnet/minecraft/world/item/ItemStack;)I"))
    private int shelvesInside(RandomSource random, int slot, int shelves, ItemStack stack, Operation<Integer> original) {
        return original.call(random, slot, this.access instanceof Station.Here ? 15 : shelves, stack);
    }
}
