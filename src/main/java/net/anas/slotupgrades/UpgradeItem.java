package net.anas.slotupgrades;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

class UpgradeItem extends Item {
    private final Station station;

    UpgradeItem(Station station, Properties properties) {
        super(properties);
        this.station = station;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (SlotUpgrades.has(player, this.station)) {
            player.sendOverlayMessage(Component.translatable("slot-upgrades.already"));
            return InteractionResult.FAIL;
        }
        SlotUpgrades.add(player, this.station);
        player.getItemInHand(hand).consume(1, player);
        level.playSound(null, player, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1, 1);
        player.sendOverlayMessage(this.station == Station.CRAFTING
            ? Component.translatable("slot-upgrades.crafting") : Component.translatable("slot-upgrades.added", this.station.block.getName()));
        return InteractionResult.SUCCESS;
    }
}
