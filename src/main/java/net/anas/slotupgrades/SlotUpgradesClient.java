package net.anas.slotupgrades;

import net.anas.slotupgrades.mixin.client.AbstractContainerScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.stream.Stream;

public class SlotUpgradesClient implements ClientModInitializer {
    private static final Identifier TAB = SlotUpgrades.id("tab");
    private static final Identifier TAB_OPEN = SlotUpgrades.id("tab_open");
    private static final int IN_A_ROW = 9;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)) {
                return;
            }
            RowsOnScreen.add(container);
            Station open = screen instanceof InventoryScreen ? Station.CRAFTING : Station.of(screen.getTitle());
            List<Station> pages = SlotUpgrades.upgrades(minecraft.player).stream().filter(station -> station != Station.CRAFTING).sorted().toList();
            if (open == null || pages.isEmpty()) {
                return;
            }
            pages = Stream.concat(Stream.of(Station.CRAFTING), pages.stream()).toList();
            for (int i = 0; i < pages.size(); i++) {
                Screens.getWidgets(screen).add(new Tab(container, pages.get(i), i, pages.get(i) == open));
            }
        });
    }

    /** An icon above the inventory that leads to a page. */
    private static class Tab extends AbstractButton {
        private final AbstractContainerScreen<?> screen;
        private final Station station;
        private final ItemStack icon;
        private final int index;
        private final boolean open;

        Tab(AbstractContainerScreen<?> screen, Station station, int index, boolean open) {
            super(0, 0, 18, 18, station == Station.CRAFTING ? Component.translatable("container.inventory") : station.block.getName());
            this.screen = screen;
            this.station = station;
            this.icon = new ItemStack(station == Station.CRAFTING ? Items.CHEST : station.block);
            this.index = index;
            this.open = open;
            this.setTooltip(Tooltip.create(this.getMessage()));
            this.place();
        }

        /** The recipe book moves the inventory to the side. */
        private void place() {
            AbstractContainerScreenAccessor at = (AbstractContainerScreenAccessor) this.screen;
            this.setPosition(at.slotUpgrades$left() + 3 + this.index % IN_A_ROW * 19, at.slotUpgrades$top() - 17 - this.index / IN_A_ROW * 18);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            this.place();
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.open ? TAB_OPEN : TAB, this.getX(), this.getY(), 18, 18);
            graphics.item(this.icon, this.getX() + 1, this.getY() + 1);
            if (this.isHoveredOrFocused() && !this.open) {
                graphics.outline(this.getX(), this.getY(), 18, 18, -1);
            }
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (this.open) {
                return;
            }
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            // the server puts it into the inventory, and letting go of the mouse up here must not throw it
            player.containerMenu.setCarried(ItemStack.EMPTY);
            if (this.station == Station.CRAFTING) {
                // like closing the page, but without the moment that puts the mouse back into the middle
                player.connection.send(new ServerboundContainerClosePacket(player.containerMenu.containerId));
                player.containerMenu = player.inventoryMenu;
                minecraft.gui.setScreen(new InventoryScreen(player));
            } else {
                ClientPlayNetworking.send(new SlotUpgrades.Open(this.station));
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
