package net.anas.slotupgrades;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SlotUpgrades implements ModInitializer {
    private static final Codec<Set<Station>> SET = Station.CODEC.listOf().xmap(Set::copyOf, List::copyOf);
    private static final AttachmentType<Set<Station>> UPGRADES = AttachmentRegistry.create(id("upgrades"), builder -> builder
        .persistent(SET).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(SET), AttachmentSyncPredicate.targetOnly()));
    static final AttachmentType<Machines> MACHINES = AttachmentRegistry.create(id("machines"), builder -> builder
        .persistent(Machines.CODEC).copyOnDeath().initializer(() -> new Machines(Map.of())));
    static final AttachmentType<List<ItemStack>> ROWS = AttachmentRegistry.create(id("rows"), builder -> builder
        // an item of a mod that is gone must not take all others with it
        .persistent(ItemStack.OPTIONAL_CODEC.orElse(ItemStack.EMPTY).listOf().xmap(ArrayList::new, stacks -> stacks))
        .copyOnDeath().initializer(ArrayList::new));
    static final AttachmentType<List<Integer>> ROWS_IN_SIGHT = AttachmentRegistry.create(id("rows_in_sight"), builder -> builder
        .persistent(Codec.INT.listOf()).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly()));
    public static final Map<Station, Item> ITEMS = new EnumMap<>(Station.class);
    private static final ResourceKey<Item> ROW = ResourceKey.create(Registries.ITEM, id("inventory_upgrade"));
    public static final Item ROW_UPGRADE = new Rows.Upgrade(new Item.Properties().setId(ROW));

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("slot-upgrades", path);
    }

    @Override
    public void onInitialize() {
        for (Station station : Station.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(station.getSerializedName() + "_slot_upgrade"));
            ITEMS.put(station, Registry.register(BuiltInRegistries.ITEM, key, new UpgradeItem(station, new Item.Properties().setId(key))));
        }
        Registry.register(BuiltInRegistries.ITEM, ROW, ROW_UPGRADE);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            ITEMS.values().forEach(output::accept);
            output.accept(ROW_UPGRADE);
        });
        PayloadTypeRegistry.serverboundPlay().register(Open.TYPE, Open.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Open.TYPE, (open, context) -> open(context.player(), open.station()));
        PayloadTypeRegistry.serverboundPlay().register(Show.TYPE, Show.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Show.TYPE, (show, context) -> Rows.show(context.player(), show.rows()));
        PayloadTypeRegistry.serverboundPlay().register(Sort.TYPE, StreamCodec.unit(Sort.NOW));
        ServerPlayNetworking.registerGlobalReceiver(Sort.TYPE, (sort, context) -> Rows.sort(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
            player.getAttachedOrCreate(MACHINES).tick(player);
            ((Rows.Menu) player.inventoryMenu).slotUpgrades$rows(false);
        }));
    }

    public static Set<Station> upgrades(Player player) {
        return player.getAttachedOrElse(UPGRADES, Set.of());
    }

    public static boolean has(Player player, Station station) {
        return upgrades(player).contains(station);
    }

    public static void add(Player player, Station station) {
        Set<Station> upgrades = new HashSet<>(upgrades(player));
        upgrades.add(station);
        player.setAttached(UPGRADES, Set.copyOf(upgrades));
    }

    /** All nine slots of the crafting grid in the inventory, row by row, also while five of them are still locked. */
    public static List<Slot> grid(InventoryMenu menu) {
        return menu.slots.stream().filter(slot -> slot.container == menu.getCraftSlots()).sorted(Comparator.comparingInt(Slot::getContainerSlot)).toList();
    }

    public static void open(ServerPlayer player, Station station) {
        if (station == Station.CRAFTING || !has(player, station) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        // what is held or lies in the crafting grid goes back into the inventory
        player.doCloseContainer();
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> station.table != null
            ? station.table.open(id, inventory, new Station.Here(player))
            : player.getAttachedOrCreate(MACHINES).get(player, station).createMenu(id, inventory, player), station.title()));
    }

    /** The player pressed the icon of a page. */
    record Open(Station station) implements CustomPacketPayload {
        static final Type<Open> TYPE = new Type<>(id("open"));
        static final StreamCodec<FriendlyByteBuf, Open> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.fromCodec(Station.CODEC), Open::station, Open::new);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** The player pressed the button that sorts the inventory. */
    record Sort() implements CustomPacketPayload {
        static final Type<Sort> TYPE = new Type<>(id("sort"));
        static final Sort NOW = new Sort();

        @Override
        public Type<Sort> type() {
            return TYPE;
        }
    }

    /** The player scrolled or searched: these three rows are to be in sight. */
    record Show(List<Integer> rows) implements CustomPacketPayload {
        static final Type<Show> TYPE = new Type<>(id("show"));
        static final StreamCodec<FriendlyByteBuf, Show> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(3)), Show::rows, Show::new);

        @Override
        public Type<Show> type() {
            return TYPE;
        }
    }
}
