package net.anas.slotupgrades.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Slot.class)
public interface SlotAccessor {
    @Mutable
    @Accessor("x")
    void slotUpgrades$x(int x);

    @Mutable
    @Accessor("y")
    void slotUpgrades$y(int y);
}
