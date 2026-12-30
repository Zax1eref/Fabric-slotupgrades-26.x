package net.anas.slotupgrades;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** The furnaces and the brewing stand of one player, with what is in them. They are the blocks of the game, but stand nowhere. */
class Machines {
    static final Codec<Machines> CODEC = Codec.unboundedMap(Station.CODEC, CompoundTag.CODEC).xmap(Machines::new, Machines::save);

    private final Map<Station, CompoundTag> saved;
    private final Map<Station, BaseContainerBlockEntity> running = new EnumMap<>(Station.class);

    Machines(Map<Station, CompoundTag> saved) {
        this.saved = saved;
    }

    private Map<Station, CompoundTag> save() {
        Map<Station, CompoundTag> all = new HashMap<>(this.saved);
        this.running.forEach((station, machine) -> all.put(station, machine.saveCustomOnly(machine.getLevel().registryAccess())));
        return all;
    }

    BaseContainerBlockEntity get(ServerPlayer player, Station station) {
        BaseContainerBlockEntity machine = this.running.computeIfAbsent(station, key -> {
            BaseContainerBlockEntity made = key.machine.get();
            CompoundTag tag = this.saved.get(key);
            if (tag != null) {
                made.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), tag));
            }
            return made;
        });
        machine.setLevel(player.level());
        return machine;
    }

    @SuppressWarnings("unchecked")
    void tick(ServerPlayer player) {
        for (Station station : SlotUpgrades.upgrades(player)) {
            if (station.machine != null) {
                BaseContainerBlockEntity machine = this.get(player, station);
                BlockEntityTicker<BaseContainerBlockEntity> ticker = (BlockEntityTicker<BaseContainerBlockEntity>)
                    machine.getBlockState().getTicker(player.level(), (BlockEntityType<BaseContainerBlockEntity>) machine.getType());
                ticker.tick(player.level(), player.blockPosition(), machine.getBlockState(), machine);
            }
        }
    }
}
