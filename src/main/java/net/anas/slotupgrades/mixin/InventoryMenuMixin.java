package net.anas.slotupgrades.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.anas.slotupgrades.Rows;
import net.anas.slotupgrades.SlotUpgrades;
import net.anas.slotupgrades.Station;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractCraftingMenu implements Rows.Menu {
    /** What the client knows of the rows out of sight. */
    @Unique
    private final List<ItemStack> sent = new ArrayList<>();

    private InventoryMenuMixin() {
        super(null, 0, 0, 0);
    }

    /** The same four slots, but in the upper left corner of a grid that is three wide. */
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/InventoryMenu;addCraftingGridSlots(II)V"))
    private void fourSlots(InventoryMenu menu, int left, int top) {
        for (int i = 0; i < 4; i++) {
            this.addSlot(new Slot(this.craftSlots, i % 2 + i / 2 * 3, left + i % 2 * 18, top + i / 2 * 18));
        }
    }

    /** The other five come last, so that every slot of the game keeps its number. */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void fiveMore(Inventory inventory, boolean active, Player owner, CallbackInfo info) {
        for (int i : new int[]{2, 5, 6, 7, 8}) {
            this.addSlot(new Slot(this.craftSlots, i, 0, 0) {
                @Override
                public boolean isActive() {
                    return SlotUpgrades.has(owner, Station.CRAFTING);
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return this.isActive();
                }
            });
        }
    }

    @ModifyReturnValue(method = "getInputGridSlots", at = @At("RETURN"))
    private List<Slot> nineSlots(List<Slot> four) {
        return SlotUpgrades.has(this.owner(), Station.CRAFTING) ? SlotUpgrades.grid((InventoryMenu) (Object) this) : four;
    }

    /** The client is new to the inventory and has to get the rows before the slots of the menu. */
    @Override
    public void sendAllDataToRemote() {
        this.slotUpgrades$rows(true);
        super.sendAllDataToRemote();
    }

    @Override
    public void slotUpgrades$rows(boolean everything) {
        List<ItemStack> hidden = Rows.hidden(this.owner());
        if (this.owner() instanceof ServerPlayer player) {
            for (int i = 0; i < hidden.size(); i++) {
                boolean added = i == this.sent.size();
                if (everything || added || !ItemStack.matches(this.sent.get(i), hidden.get(i))) {
                    ItemStack now = hidden.get(i).copy();
                    player.connection.send(new ClientboundSetPlayerInventoryPacket(Rows.FIRST + i, now.copy()));
                    if (added) {
                        this.sent.add(now);
                    } else {
                        this.sent.set(i, now);
                    }
                }
            }
        }
        // they are never shown, but the "+" of JEI, advancements and double clicks reach the items through them
        // shortcut: the game sends the number of a slot as a short, so rows from 3600 on have no slots here
        while (this.slots.size() < Math.min(Rows.FIRST_IN_MENU + hidden.size(), Short.MAX_VALUE)) {
            this.addSlot(new Slot(this.owner().getInventory(), Rows.FIRST + this.slots.size() - Rows.FIRST_IN_MENU, 0, 0) {
                @Override
                public boolean isActive() {
                    return false;
                }
            });
        }
    }
}
