package net.anas.slotupgrades.mixin.client;

import net.anas.slotupgrades.RowsOnScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements RowsOnScreen.Shown {
    @Unique
    private RowsOnScreen rows;

    @Override
    public void slotUpgrades$rows(RowsOnScreen rows) {
        this.rows = rows;
    }

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void shade(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo info) {
        if (this.rows != null) {
            this.rows.shade(graphics);
        }
    }
}
