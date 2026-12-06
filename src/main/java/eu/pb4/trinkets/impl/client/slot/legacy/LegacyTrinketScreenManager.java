package eu.pb4.trinkets.impl.client.slot.legacy;

import eu.pb4.trinkets.api.SlotGroup;
import eu.pb4.trinkets.api.SlotType;
import eu.pb4.trinkets.impl.TrinketsConfig;
import eu.pb4.trinkets.impl.client.OverlayableScreen;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.TrinketsClient;
import eu.pb4.trinkets.impl.client.slot.TrinketScreenManagerBackend;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotGroupWidget;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotWidget;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import eu.pb4.trinkets.impl.slots.TrinketSlotState;
import eu.pb4.trinkets.mixin.client.accessor.CreativeSlotAccessor;
import eu.pb4.trinkets.mixin.client.accessor.RecipeBookScreenAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static eu.pb4.trinkets.impl.client.TrinketScreenManager.*;

@Environment(EnvType.CLIENT)
public class LegacyTrinketScreenManager implements TrinketScreenManagerBackend {
    public static final LegacyTrinketScreenManager INSTANCE = new LegacyTrinketScreenManager();

    @Override
    public List<Rect2i> getExclusionAreas(TrinketScreen trinketScreen) {
        return List.of();
    }

    @Override
    public void createSlotWidgets(AbstractContainerScreen abstractContainerScreen, TrinketScreen trinketScreen, int leftPos, int topPos, List<SlotWidget> regularSlots,
                                  Consumer<TrinketSlotGroupWidget> widgets) {
        var state = (LegacyTrinketSlotState) trinketScreen.trinkets$getSlotState();
        var minecraft = Minecraft.getInstance();

        var byType = new IdentityHashMap<SlotType, List<Slot>>();

        for (var slot : abstractContainerScreen.getMenu().slots) {
            if (slot instanceof TrinketSlot trinketSlot) {
                byType.computeIfAbsent(trinketSlot.getType(), _ -> new ArrayList<>()).add(slot);
            }
        }

        var innerSidebar = new ArrayList<SlotWidget>();
        var outerSidebar = new ArrayList<SlotWidget>();

        state.forAllGroups((group, types) -> {
            var groupNum = state.getGroupNum(group);
            var bounds = state.getGroupPos(group);
            if (types.isEmpty() || byType.isEmpty()) {
                return;
            }

            int width = state.getSlotWidth(group) + 1;
            if (!(group.hasSlotAttachment() && !state.forceSidebar())) width -= 1;

            int x = leftPos + bounds.x() - (width - 1) / 2 * 18 - 1;
            var y = bounds.y() + topPos - 1;

            HoverSlotWidget groupWidget = new GroupHoverSlotWidget(x, y, width, Component.empty(), new TrinketSlotState.Area2i(leftPos + bounds.x() - 1, y - 9, 18, 18 * 2), group);
            groupWidget.isVisibleCheck.add(() -> TrinketsClient.quickMoveGroup == group);
            SlotWidget skippedTypeSlot = null;

            if (groupNum < 0 && !state.forceSidebar()) {
                for (var slot : regularSlots) {
                    if (slot.slot() instanceof CreativeSlotAccessor wrapper ? wrapper.trinkets$target().index == -groupNum : slot.slot().index == -groupNum) {
                        groupWidget.isVisibleCheck.add(slot::isHighlighted);
                        groupWidget.hiddenBehind = slot;
                        break;
                    }
                }
            } else {
                skippedTypeSlot = new TrinketSlotWidget(byType.get(types.getFirst()).getFirst(), minecraft, width, leftPos, topPos, SlotWidget.defaultTooltip(minecraft));
                (groupNum < 4 && !state.forceSidebar() ? innerSidebar : outerSidebar).add(skippedTypeSlot);
                groupWidget.isVisibleCheck.add(skippedTypeSlot::isHighlighted);
                groupWidget.hiddenBehind = skippedTypeSlot;
            }

            for (int i = 0; i < types.size(); i++) {
                var type = types.get(i);
                var slots = byType.get(type);
                if (slots.isEmpty()) {
                    continue;
                }

                var slot = slots.getFirst();

                SlotWidget baseSlotWidget;
                if (skippedTypeSlot != null && i == 0) {
                    baseSlotWidget = skippedTypeSlot;
                } else {
                    baseSlotWidget = new TrinketSlotWidget(slot, minecraft, width, leftPos, topPos, SlotWidget.defaultTooltip(minecraft));
                    groupWidget.slotWidgets.add(baseSlotWidget);
                }

                if (slots.size() > 1) {
                    var typeSize = state.getSlotHeight(group, i);
                    int top = ((typeSize.y() - 1) / 2) * 18;

                    var nx = baseSlotWidget.getX();

                    var rightCorner = nx != x + width * 18 - 18;
                    var leftCorner = nx != x;

                    var typeWidget = new TypeHoverSlotWidget(nx, y - top, typeSize.y(),
                            leftCorner, rightCorner, type.getTranslation(),
                            new TrinketSlotState.Area2i(leftCorner ? nx - 9 : nx, y, rightCorner ? 18 * 2 : 18 + 9, 18));
                    typeWidget.isVisibleCheck.add(() -> TrinketsClient.quickMoveType == type);

                    typeWidget.hiddenBehind = baseSlotWidget;
                    typeWidget.isVisibleCheck.add(baseSlotWidget::isHighlighted);
                    groupWidget.isVisibleCheck.add(typeWidget::isVisible);
                    for (int s = 1; s < slots.size(); s++) {
                        var slott = new TrinketSlotWidget(slots.get(s), minecraft, 18, leftPos, topPos, SlotWidget.defaultTooltip(minecraft));
                        typeWidget.slotWidgets.add(slott);
                        typeWidget.isVisibleCheck.add(slott::isHighlighted);

                    }
                    widgets.accept(typeWidget);
                }
            }

            if (!groupWidget.slotWidgets.isEmpty()) {
                widgets.accept(groupWidget);
            }
        });

        if (!innerSidebar.isEmpty()) {
            var minY = Integer.MAX_VALUE;
            for (var x : innerSidebar) {
                minY = Math.min(x.getY(), minY);
            }
            var inner = new InnerSidebarWidget(innerSidebar.getFirst().getX(), minY, 18, 18 * innerSidebar.size(), Component.empty());
            inner.slotWidgets.addAll(innerSidebar);
            widgets.accept(inner);
        }

        if (!outerSidebar.isEmpty()) {
            var maxHeight = TrinketsConfig.instance.sidebarHeight;

            int width = (outerSidebar.size() / maxHeight + 1);
            int height = width > 1 ? maxHeight : outerSidebar.size() % maxHeight;

            var inner = new OuterSidebarWidget(leftPos - width * 18 - 4, topPos, 18 * width + 7 + 4, 18 * height + 14, Component.empty());
            inner.isVisibleCheck.add(() -> !trinketScreen.trinkets$isRecipeBookOpen());
            inner.slotWidgets.addAll(outerSidebar);
            widgets.accept(inner);
        }
    }

    @Override
    public void tick(AbstractContainerScreen abstractContainerScreen, TrinketScreen screen) {
        if (TrinketsClient.quickMoveTimer > 0) {
            TrinketsClient.quickMoveTimer--;

            if (TrinketsClient.quickMoveTimer <= 0) {
                TrinketsClient.quickMoveGroup = null;
                TrinketsClient.quickMoveType = null;
            }
        }
    }

    public static class GroupHoverSlotWidget extends HoverSlotWidget {
        private final int slotWidth;
        private final SlotGroup slotGroup;

        public GroupHoverSlotWidget(int x, int y, int width, Component message, TrinketSlotState.Area2i holeBounds, SlotGroup slotGroup) {
            super(20, x - 4, y - 4, width * 18 + 8, 18 + 8, message, holeBounds);
            this.slotWidth = width;
            this.slotGroup = slotGroup;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            drawTexture(graphics, MORE_SLOTS, this.getX(), this.getY(), 0, 0, 4, 26);

            var middle = this.slotWidgets.size() / 2;
            for (int i = 0; i < this.slotWidth; i++) {
                drawTexture(graphics, MORE_SLOTS, this.getX() + i * 18 + 4, this.getY(), 4, 0, 18, 26);
                if (TrinketsConfig.instance.showSlotsIndicator && i != middle) {
                    var s = this.getChildAt(this.getX() + i * 18 + 5, this.getY() + 5);

                    if (s.isPresent() && s.orElseThrow() instanceof TrinketSlotWidget slotWidget && slotWidget.slot().container.getContainerSize() > 1) {
                        graphics.blitSprite(GuiPipeline.TEXTURED, MORE_SLOTS_INDICATOR_VERTICAL, this.getX() + i * 18 - 3, this.getY() - 3, 32, 32);
                    }
                }
            }

            drawTexture(graphics, MORE_SLOTS, this.getX() + this.width - 4, this.getY(), 22, 0, 4, 26);

            super.extractWidgetRenderState(graphics);
        }

        @Override
        public void extractRenderStateForInactive(GuiGraphicsExtractor graphics) {
            if (!TrinketsConfig.instance.showSlotsIndicator || this.hiddenBehind == null
                    || this.hiddenBehind.slot().x < 0 && Minecraft.getInstance().gui.screen() instanceof RecipeBookScreenAccessor accessor && accessor.trinkets$getRecipeBookComponent().isActive()) {
                return;
            }
            var g = this.slotGroup;

            graphics.blitSprite(GuiPipeline.TEXTURED,
                    isGroupHighlighted(g) ? MORE_SLOTS_INDICATOR_HORIZONTAL_COMPATIBLE_HIGHLIGHT : MORE_SLOTS_INDICATOR_HORIZONTAL,
                    this.hiddenBehind.getX() - 7, this.hiddenBehind.getY() - 7, 32, 32);
        }

        private boolean isGroupHighlighted(SlotGroup group) {
            var carried = Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen screen ? screen.getMenu().getCarried() : ItemStack.EMPTY;
            if (carried.isEmpty() || !(Minecraft.getInstance().gui.screen() instanceof TrinketScreen screen)) {
                return false;
            }

            var slotTypes = ((LegacyTrinketSlotState) screen.trinkets$getSlotState()).getSlotTypes(group);
            var att = screen.trinkets$getHandler().trinkets$attachment();

            if (TrinketsConfig.instance.highlightCompatibleSlots) {
                for (var type : slotTypes) {
                    var inv = Objects.requireNonNull(att.getInventory(type.getId()));

                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        if (TrinketSlot.canInsert(carried, inv.getSlotAccess(i), att.getEntity())) {
                            return true;
                        }
                    }
                }
            }

            return false;
        }
    }

    public static class TypeHoverSlotWidget extends HoverSlotWidget {
        private final int slotHeight;
        private final boolean leftMiddleCorner;
        private final boolean rightMiddleCorner;

        public TypeHoverSlotWidget(int x, int y, int height, boolean leftMiddleCorner, boolean rightMiddleCorner, Component message, TrinketSlotState.Area2i holeBounds) {
            super(50, x - 4, y - 4, 18 + 8, height * 18 + 8, message, holeBounds);
            this.leftMiddleCorner = leftMiddleCorner;
            this.rightMiddleCorner = rightMiddleCorner;
            this.slotHeight = height;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            if (this.slotWidgets.size() >= 2) {
                drawTexture(graphics, MORE_SLOTS, this.getX(), this.getY(), 0, 0, 26, 4);
            }

            var middleField = (this.slotWidgets.size()) / 2;

            for (int i = 0; i < this.slotHeight; i++) {
                if (i == middleField) {
                    if (this.leftMiddleCorner) {
                        drawTexture(graphics, MORE_SLOTS, this.getX(), this.getY() + i * 18 + 1, 4, 1, 3, 3);
                    }
                    if (this.rightMiddleCorner) {
                        drawTexture(graphics, MORE_SLOTS, this.getX() + 19 + 4, this.getY() + i * 18 + 1, 4, 1, 3, 3);
                    }
                } else {
                    drawTexture(graphics, MORE_SLOTS, this.getX(), this.getY() + i * 18 + 4, 0, 4, 26, 18);

                    if (i == middleField + 1) {
                        if (this.leftMiddleCorner) {
                            drawTexture(graphics, MORE_SLOTS, this.getX(), this.getY() + i * 18 + 1 + 3, 0, 61, 3, 3);
                        }
                        if (this.rightMiddleCorner) {
                            drawTexture(graphics, MORE_SLOTS, this.getX() + 19 + 4, this.getY() + i * 18 + 1 + 3, 4, 22, 3, 3);
                        }
                    }
                }
            }

            drawTexture(graphics, MORE_SLOTS, this.getX(), this.getY() + this.getHeight() - 4, 0, 22, 26, 4);

            super.extractWidgetRenderState(graphics);
        }
    }

    public static class OuterSidebarWidget extends HoverSlotWidget {
        public OuterSidebarWidget(int x, int y, int width, int height, Component message) {
            super(0, x, y, width, height, message, new TrinketSlotState.Area2i(0, 0, 0, 0));
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            var maxHeight = TrinketsConfig.instance.sidebarHeight;
            var x = this.getX() + this.width - 7;
            var y = this.getY();

            int width = this.slotWidgets.size() / maxHeight;
            int height = this.slotWidgets.size() % maxHeight;

            if (height == 0) {
                height = maxHeight;
                width--;
            }

            drawTexture(graphics, MORE_SLOTS, x + 3, y, 7, 26, 1, 7);
            // Repeated tops and bottoms
            for (int i = 0; i < width; i++) {
                drawTexture(graphics, MORE_SLOTS, x - 15 - 18 * i, y, 7, 26, 18, 7);
                drawTexture(graphics, MORE_SLOTS, x - 15 - 18 * i, y + maxHeight * 18 + 7, 7, 51, 18, 7);
            }
            // Top and bottom
            drawTexture(graphics, MORE_SLOTS, x - 15 - 18 * width, y, 7, 26, 18, 7);
            drawTexture(graphics, MORE_SLOTS, x - 15 - 18 * width, y + 7 + 18 * height, 7, 51, 18, 7);
            // Corners
            drawTexture(graphics, MORE_SLOTS, x - 22 - 18 * width, y, 0, 26, 7, 7);
            drawTexture(graphics, MORE_SLOTS, x - 22 - 18 * width, y + 7 + 18 * height, 0, 51, 7, 7);
            // Outer sides
            for (int i = 0; i < height; i++) {
                drawTexture(graphics, MORE_SLOTS, x - 22 - 18 * width, y + 7 + 18 * i, 0, 34, 7, 18);
            }

            // Inner sides
            if (width > 0) {
                for (int i = height; i < TrinketsConfig.instance.sidebarHeight; i++) {
                    drawTexture(graphics, MORE_SLOTS, x - 4 - 18 * width, y + 7 + 18 * i, 0, 34, 7, 18);
                }
            }

            if (width > 0 && height < TrinketsConfig.instance.sidebarHeight) {
                // Bottom corner
                drawTexture(graphics, MORE_SLOTS, x - 4 - 18 * width, y + maxHeight * 18 + 7, 0, 51, 7, 7);
                // Inner corner
                drawTexture(graphics, MORE_SLOTS, x - 4 - 18 * width, y + 7 + 18 * height, 0, 58, 7, 7);
            }
            if (width > 0 || height == TrinketsConfig.instance.sidebarHeight) {
                // Inner corner
                drawTexture(graphics, MORE_SLOTS, x, y + maxHeight * 18 + 7, 0, 58, 3, 7);
            }

            if (width == 0 && height <= TrinketsConfig.instance.sidebarHeight) {
                // Inner corner
                drawTexture(graphics, MORE_SLOTS, x, y + height * 18 + 7, 0, 58, 3, 7);
            }

            super.extractWidgetRenderState(graphics);
        }

        @Override
        public boolean drawEarly() {
            return true;
        }
    }

    public static class InnerSidebarWidget extends HoverSlotWidget {
        public InnerSidebarWidget(int x, int y, int width, int height, Component message) {
            super(0, x, y, width, height, message, new TrinketSlotState.Area2i(0, 0, 0, 0));
            this.isVisibleCheck.add(() -> true);
        }

        @Override
        public boolean drawEarly() {
            return true;
        }
    }

    public static class HoverSlotWidget extends AbstractContainerWidget implements TrinketSlotGroupWidget {
        public final List<SlotWidget> slotWidgets = new ArrayList<>();
        public final List<BooleanSupplier> isVisibleCheck = new ArrayList<>();
        private final int priority;
        private TrinketSlotState.Area2i holeBounds;
        @Nullable
        public SlotWidget hiddenBehind = null;

        private boolean wasHoveredLastDraw;

        public HoverSlotWidget(int priority, int x, int y, int width, int height, Component message, TrinketSlotState.Area2i holeBounds) {
            super(x, y, width, height, message);
            this.priority = priority;
            this.holeBounds = holeBounds;
        }

        @Override
        protected boolean areCoordinatesInRectangle(double x, double y) {
            if (this.holeBounds.contains((int) x, (int) y)) {
                return false;
            }

            return super.areCoordinatesInRectangle(x, y);
        }

        @Override
        protected int contentHeight() {
            return this.height;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            //graphics.fill(this.holeBounds.x(), this.holeBounds.y(), this.holeBounds.x() + this.holeBounds.width(), this.holeBounds.y() + this.holeBounds.height(), 0xAAFF0000 | this.priority);
            //graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), 0xAAFF0000 | this.priority);

            OverlayableScreen.PRIORITY_OVERRIDE.push(this.priority);
            for (var slot : slotWidgets) {
                graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_TEXTURE, slot.getX(), slot.getY(), 18, 18);
                slot.extractRenderState(graphics);
            }
            OverlayableScreen.PRIORITY_OVERRIDE.popInt();
            this.wasHoveredLastDraw = false;
            this.wasHoveredLastDraw = this.isVisible();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {

        }

        @Override
        public boolean isVisible() {
            if (this.isHighlighted() || this.wasHoveredLastDraw) {
                return true;
            }

            for (var v : isVisibleCheck) {
                if (v.getAsBoolean()) {
                    return super.isVisible();
                }
            }

            return false;
        }

        @Override
        public void setX(int x) {
            this.holeBounds = new TrinketSlotState.Area2i(this.holeBounds.x() + x - this.getX(), this.holeBounds.y(), this.holeBounds.width(), this.holeBounds.y());

            super.setX(x);
        }

        @Override
        public void setY(int y) {
            this.holeBounds = new TrinketSlotState.Area2i(this.holeBounds.x(), this.holeBounds.y() + y - this.getY(), this.holeBounds.width(), this.holeBounds.y());

            super.setX(y);
        }

        @Override
        public List<SlotWidget> children() {
            return this.slotWidgets;
        }

        @Override
        public int priority() {
            return this.priority;
        }

        protected static void drawTexture(GuiGraphicsExtractor context, Identifier texture, int x, int y, int u, int v, int width, int height) {
            context.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, 256, 256);
        }
    }
}
