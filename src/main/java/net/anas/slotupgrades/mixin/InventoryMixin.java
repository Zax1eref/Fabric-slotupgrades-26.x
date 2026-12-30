package net.anas.slotupgrades.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.anas.slotupgrades.Rows;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/** The rows out of sight belong to the inventory: things are picked up into them, used and crafted out of them, and dropped with the rest. */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Shadow
    @Final
    public Player player;

    @Shadow
    public abstract ItemStack getItem(int slot);

    @Shadow
    public abstract void setItem(int slot, ItemStack stack);

    @Shadow
    public abstract void setChanged();

    @Shadow
    private boolean hasRemainingSpaceForItem(ItemStack there, ItemStack added) {
        throw new AssertionError();
    }

    @Unique
    private List<ItemStack> hidden() {
        return Rows.hidden(this.player);
    }

    @Unique
    private boolean isHidden(int slot) {
        return slot >= Rows.FIRST && slot < Rows.FIRST + this.hidden().size();
    }

    @Unique
    private int orHidden(int slot, Predicate<ItemStack> wanted) {
        List<ItemStack> hidden = this.hidden();
        for (int i = 0; slot == -1 && i < hidden.size(); i++) {
            if (wanted.test(hidden.get(i))) {
                return Rows.FIRST + i;
            }
        }
        return slot;
    }

    @ModifyReturnValue(method = "getContainerSize", at = @At("RETURN"))
    private int more(int size) {
        return size + this.hidden().size();
    }

    @ModifyReturnValue(method = "isEmpty", at = @At("RETURN"))
    private boolean allEmpty(boolean empty) {
        return empty && this.hidden().stream().allMatch(ItemStack::isEmpty);
    }

    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    private void get(int slot, CallbackInfoReturnable<ItemStack> info) {
        if (this.isHidden(slot)) {
            info.setReturnValue(this.hidden().get(slot - Rows.FIRST));
        }
    }

    @Inject(method = "setItem", at = @At("HEAD"), cancellable = true)
    private void set(int slot, ItemStack stack, CallbackInfo info) {
        if (slot >= Rows.FIRST && this.player.level().isClientSide()) {
            // the server tells of new rows this way
            while (!this.isHidden(slot)) {
                this.hidden().add(ItemStack.EMPTY);
            }
            ((Rows.Menu) this.player.inventoryMenu).slotUpgrades$rows(false);
        }
        if (this.isHidden(slot)) {
            this.hidden().set(slot - Rows.FIRST, stack);
            this.setChanged();
            info.cancel();
        }
    }

    @Inject(method = "removeItem(II)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void remove(int slot, int count, CallbackInfoReturnable<ItemStack> info) {
        if (this.isHidden(slot)) {
            info.setReturnValue(ContainerHelper.removeItem(this.hidden(), slot - Rows.FIRST, count));
        }
    }

    @Inject(method = "removeItemNoUpdate", at = @At("HEAD"), cancellable = true)
    private void removeAll(int slot, CallbackInfoReturnable<ItemStack> info) {
        if (this.isHidden(slot)) {
            info.setReturnValue(this.hidden().set(slot - Rows.FIRST, ItemStack.EMPTY));
        }
    }

    @Inject(method = "removeItem(Lnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private void removeThis(ItemStack stack, CallbackInfo info) {
        this.hidden().replaceAll(there -> there == stack ? ItemStack.EMPTY : there);
    }

    @ModifyReturnValue(method = "getFreeSlot", at = @At("RETURN"))
    private int freeSlot(int slot) {
        return this.orHidden(slot, ItemStack::isEmpty);
    }

    @ModifyReturnValue(method = "getSlotWithRemainingSpace", at = @At("RETURN"))
    private int slotWithSpace(int slot, ItemStack added) {
        return this.orHidden(slot, there -> this.hasRemainingSpaceForItem(there, added));
    }

    @ModifyReturnValue(method = "findSlotMatchingItem", at = @At("RETURN"))
    private int find(int slot, ItemStack wanted) {
        return this.orHidden(slot, there -> !there.isEmpty() && ItemStack.isSameItemSameComponents(wanted, there));
    }

    @ModifyReturnValue(method = "findSlotMatchingCraftingIngredient", at = @At("RETURN"))
    private int findIngredient(int slot, Holder<Item> item, ItemStack existing) {
        return this.orHidden(slot, there -> !there.isEmpty() && there.is(item) && Inventory.isUsableForCrafting(there)
            && (existing.isEmpty() || ItemStack.isSameItemSameComponents(existing, there)));
    }

    /** These three use the list of the 36 slots with a number that can be out of sight now. */
    @WrapOperation(method = {"add(ILnet/minecraft/world/item/ItemStack;)Z", "addAndPickItem", "pickSlot"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;get(I)Ljava/lang/Object;"))
    private Object getAny(NonNullList<ItemStack> items, int slot, Operation<Object> original) {
        return this.isHidden(slot) ? this.getItem(slot) : original.call(items, slot);
    }

    @WrapOperation(method = {"add(ILnet/minecraft/world/item/ItemStack;)Z", "addAndPickItem", "pickSlot"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;set(ILjava/lang/Object;)Ljava/lang/Object;"))
    private Object setAny(NonNullList<ItemStack> items, int slot, Object stack, Operation<Object> original) {
        if (!this.isHidden(slot)) {
            return original.call(items, slot, stack);
        }
        ItemStack before = this.getItem(slot);
        this.setItem(slot, (ItemStack) stack);
        return before;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tickHidden(CallbackInfo info) {
        for (ItemStack stack : this.hidden()) {
            if (!stack.isEmpty()) {
                stack.inventoryTick(this.player.level(), this.player, null);
            }
        }
    }

    @Inject(method = "dropAll", at = @At("HEAD"))
    private void dropHidden(CallbackInfo info) {
        this.hidden().replaceAll(stack -> {
            ItemEntity drop = stack.isEmpty() ? null : this.player.createItemStackToDrop(stack, true, false);
            if (drop != null) {
                this.player.level().addFreshEntity(drop);
            }
            return ItemStack.EMPTY;
        });
    }

    @Inject(method = "clearContent", at = @At("TAIL"))
    private void clearHidden(CallbackInfo info) {
        Collections.fill(this.hidden(), ItemStack.EMPTY);
    }

    @Inject(method = "fillStackedContents", at = @At("TAIL"))
    private void countHidden(StackedItemContents contents, CallbackInfo info) {
        this.hidden().forEach(contents::accountSimpleStack);
    }
}
