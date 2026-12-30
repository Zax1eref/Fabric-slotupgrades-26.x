package net.anas.slotupgrades.mixin.client;

import net.anas.slotupgrades.SlotUpgrades;
import net.anas.slotupgrades.Station;
import net.anas.slotupgrades.mixin.SlotAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> {
    private InventoryScreenMixin() {
        super(null, null, null);
    }

    @Unique
    private boolean upgraded() {
        return SlotUpgrades.has(this.minecraft.player, Station.CRAFTING);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void moveSlots(Player player, CallbackInfo info) {
        if (SlotUpgrades.has(player, Station.CRAFTING)) {
            List<Slot> grid = SlotUpgrades.grid(this.menu);
            for (int i = 0; i < 9; i++) {
                ((SlotAccessor) grid.get(i)).slotUpgrades$x(80 + i % 3 * 18);
                ((SlotAccessor) grid.get(i)).slotUpgrades$y(8 + i / 3 * 18);
            }
        }
    }

    /** Nine times the first crafting slot of the picture itself, so that it fits to every resource pack. They cover the old four. */
    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void drawSlots(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo info) {
        if (this.upgraded()) {
            for (Slot slot : SlotUpgrades.grid(this.menu)) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 97, 17, 18, 18, 256, 256);
            }
        }
    }

    /** The word "Crafting" stands where the slots are now. */
    @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
    private void noLabel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo info) {
        if (this.upgraded()) {
            info.cancel();
        }
    }
}
