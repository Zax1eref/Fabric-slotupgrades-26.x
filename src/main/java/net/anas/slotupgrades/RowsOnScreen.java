package net.anas.slotupgrades;

import net.anas.slotupgrades.mixin.client.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

/** The scroll bar beside the three rows of the inventory, on every page that shows them, and the search and the button to sort above. */
public class RowsOnScreen extends AbstractWidget {
    private static final int HEIGHT = 54;

    private final AbstractContainerScreen<?> screen;
    private final Player player = Minecraft.getInstance().player;
    private final Slot first;
    private final EditBox search;
    /** Where the search ends, counted from the corner of the page. The recipe book moves the page. */
    private final int searchRight;
    private final Sort sort = new Sort();
    private boolean sortAbove;
    /** All rows, or those where something was found. */
    private List<Integer> rows;
    private int top;
    private List<Integer> asked;
    private boolean dragged;
    private final Map<ItemStack, Boolean> found = new IdentityHashMap<>();

    private RowsOnScreen(AbstractContainerScreen<?> screen, Slot first) {
        super(0, 0, 6, HEIGHT, Component.translatable("container.inventory"));
        this.screen = screen;
        this.first = first;
        this.search = new EditBox(Minecraft.getInstance().font, 64, 12, Component.translatable("slot-upgrades.search"));
        this.search.setHint(Component.translatable("slot-upgrades.search").withStyle(EditBox.SEARCH_HINT_STYLE));
        this.search.setResponder(text -> this.find());
        int right = first.x + 161;
        for (Slot slot : screen.getMenu().slots) {
            // the result of the loom reaches down to here
            if (slot.isActive() && slot.y < first.y - 13 && slot.y + 17 > first.y - 13 && slot.x + 17 > right - this.search.getWidth() && slot.x < right) {
                right = slot.x - 6;
            }
        }
        this.searchRight = right;
        this.search.visible = Rows.count(this.player) > 3;
        this.asked = Rows.inSight(this.player);
        this.find();
        this.place();
    }

    static void add(AbstractContainerScreen<?> screen) {
        // a server without this version of the mod has none of it
        if (!ClientPlayNetworking.canSend(SlotUpgrades.Sort.TYPE) || screen instanceof CreativeModeInventoryScreen) {
            return;
        }
        screen.getMenu().slots.stream().filter(slot -> slot.container instanceof Inventory && slot.getContainerSlot() == 9 && slot.isActive()).findFirst()
            .ifPresent(first -> {
                RowsOnScreen rows = new RowsOnScreen(screen, first);
                if (rows.search.visible) {
                    rows.listen();
                }
                rows.addSort();
            });
    }

    private void listen() {
        List<AbstractWidget> widgets = Screens.getWidgets(this.screen);
        // the recipe book has its button here, and a beacon has no room at all
        if (this.isCovered(this.search)) {
            this.search.setWidth(44);
            this.place();
        }
        this.search.visible = !this.isCovered(this.search);
        if (this.search.visible) {
            widgets.add(this.search);
        }
        widgets.add(this);
        ((Shown) this.screen).slotUpgrades$rows(this);

        GuiEventListener usual = this.screen.getFocused();
        ScreenMouseEvents.beforeMouseClick(this.screen).register((at, event) -> {
            if (this.search.isFocused() && !this.search.isMouseOver(event.x(), event.y())) {
                at.setFocused(usual);
            }
        });
        ScreenMouseEvents.allowMouseDrag(this.screen).register((at, event, x, y) -> {
            if (this.dragged) {
                this.dragTo(event.y());
            }
            return !this.dragged;
        });
        ScreenMouseEvents.beforeMouseRelease(this.screen).register((at, event) -> this.dragged = false);
        // before the game and other mods, which move items with the wheel. A bundle needs it itself
        ScreenMouseEvents.allowMouseScroll(this.screen).register((at, x, y, sideways, up) -> {
            Slot slot = ((AbstractContainerScreenAccessor) at).slotUpgrades$hovered();
            if (!this.isOverRows(x, y) || slot != null && slot.getItem().is(ItemTags.BUNDLES)) {
                return true;
            }
            this.scrollTo(this.top - (int) Math.signum(up));
            return false;
        });
        // letters belong to the search, also those that close the page or throw things
        ScreenKeyboardEvents.allowKeyPress(this.screen).register((at, event) -> {
            if (!this.search.isFocused() || event.isEscape()) {
                return true;
            }
            this.search.keyPressed(event);
            return false;
        });
    }

    private void addSort() {
        // in the inventory the recipe book has its button there
        this.sortAbove = this.isCovered(this.sort);
        this.place();
        if (!this.isCovered(this.sort)) {
            Screens.getWidgets(this.screen).add(this.sort);
        }
    }

    private boolean isCovered(AbstractWidget widget) {
        return Screens.getWidgets(this.screen).stream().anyMatch(other -> other.visible && other.getX() < widget.getRight() && other.getRight() > widget.getX()
            && other.getY() < widget.getBottom() && other.getBottom() > widget.getY());
    }

    private void place() {
        AbstractContainerScreenAccessor at = (AbstractContainerScreenAccessor) this.screen;
        this.setPosition(at.slotUpgrades$left() + this.first.x + 161, at.slotUpgrades$top() + this.first.y - 1);
        this.search.setX(at.slotUpgrades$left() + this.searchRight - this.search.getWidth());
        this.search.setY(this.getY() - 12);
        this.sort.setX(this.search.visible && !this.sortAbove ? this.search.getX() - 13 : this.search.getRight() - 12);
        this.sort.setY(this.search.getY() - (this.sortAbove ? 13 : 0));
    }

    private boolean isOverRows(double x, double y) {
        return x >= this.getX() - 161 && x < this.getRight() && y >= this.getY() && y < this.getBottom();
    }

    /** Leaves only the rows where something fits to the search. */
    private void find() {
        this.found.clear();
        List<Integer> all = IntStream.range(0, Rows.count(this.player)).boxed().toList();
        List<Integer> inSight = Rows.inSight(this.player);
        this.rows = new ArrayList<>(all.stream().filter(row -> IntStream.range(0, 9)
            .anyMatch(i -> this.fits(this.player.getInventory().getItem(Rows.slot(inSight, row) + i)))).toList());
        if (this.rows.isEmpty()) {
            this.rows.addAll(all);
        }
        // three are always in sight
        all.stream().filter(row -> !this.rows.contains(row)).limit(Math.max(0, 3 - this.rows.size())).toList().forEach(this.rows::add);
        this.scrollTo(0);
    }

    private boolean fits(ItemStack stack) {
        String wanted = this.search.getValue().toLowerCase(Locale.ROOT).strip();
        return wanted.isEmpty() || !stack.isEmpty() && this.found.computeIfAbsent(stack, key -> Screen.getTooltipFromItem(Minecraft.getInstance(), key).stream()
            .anyMatch(line -> line.getString().toLowerCase(Locale.ROOT).contains(wanted)));
    }

    private void scrollTo(int row) {
        this.top = Mth.clamp(row, 0, this.rows.size() - 3);
        List<Integer> three = List.copyOf(this.rows.subList(this.top, this.top + 3));
        if (!three.equals(this.asked)) {
            this.asked = three;
            ClientPlayNetworking.send(new SlotUpgrades.Show(three));
        }
    }

    private int handle() {
        return Math.max(8, HEIGHT * 3 / this.rows.size());
    }

    private void dragTo(double y) {
        if (this.rows.size() > 3) {
            this.scrollTo((int) Math.round((y - this.getY() - this.handle() / 2.0) / (HEIGHT - this.handle()) * (this.rows.size() - 3)));
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.dragged = true;
        this.dragTo(event.y());
    }

    @Override
    public boolean shouldTakeFocusAfterInteraction() {
        return false;
    }

    @Override
    public void playDownSound(SoundManager sounds) {
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        this.place();
        int x = this.getX();
        int y = this.getY() + (this.rows.size() == 3 ? 0 : (HEIGHT - this.handle()) * this.top / (this.rows.size() - 3));
        graphics.fill(x, this.getY(), x + 3, this.getBottom(), 0xFF373737);
        graphics.fill(x, y, x + 3, y + this.handle(), this.isHovered() || this.dragged ? -1 : 0xFFC6C6C6);
        graphics.fill(x + 2, y, x + 3, y + this.handle(), 0xFF8B8B8B);
        graphics.fill(x, y + this.handle() - 1, x + 3, y + this.handle(), 0xFF8B8B8B);
    }

    /** What was not searched for goes dark. */
    public void shade(GuiGraphicsExtractor graphics) {
        for (Slot slot : this.screen.getMenu().slots) {
            if (slot.isActive() && slot.container instanceof Inventory && slot.getContainerSlot() < 36 && !this.fits(slot.getItem())) {
                graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xB0202020);
            }
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }

    private class Sort extends AbstractButton {
        Sort() {
            super(0, 0, 12, 12, Component.translatable("slot-upgrades.sort"));
            this.setTooltip(Tooltip.create(this.getMessage()));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            // what was found lies elsewhere afterwards. This also goes back to the top
            RowsOnScreen.this.search.setValue("");
            ClientPlayNetworking.send(SlotUpgrades.Sort.NOW);
        }

        @Override
        public boolean shouldTakeFocusAfterInteraction() {
            return false;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            RowsOnScreen.this.place();
            int x = this.getX();
            int y = this.getY();
            graphics.fill(x, y, x + 12, y + 12, this.isHoveredOrFocused() ? -1 : 0xFF373737);
            graphics.fill(x + 1, y + 1, x + 11, y + 11, 0xFFC6C6C6);
            for (int i = 0; i < 3; i++) {
                graphics.fill(x + 2, y + 2 + i * 3, x + 10 - i * 3, y + 4 + i * 3, 0xFF373737);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    /** A screen that can show the rows. */
    public interface Shown {
        void slotUpgrades$rows(RowsOnScreen rows);
    }
}
