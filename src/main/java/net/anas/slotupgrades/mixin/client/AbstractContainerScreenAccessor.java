package net.anas.slotupgrades.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int slotUpgrades$left();

    @Accessor("topPos")
    int slotUpgrades$top();

    @Accessor("hoveredSlot")
    @Nullable Slot slotUpgrades$hovered();
}
