package eu.pb4.trinkets.impl.client.slot;

import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import eu.pb4.trinkets.impl.TrinketInventoryImpl;
import eu.pb4.trinkets.impl.TrinketsConfig;
import eu.pb4.trinkets.impl.TrinketsMain;
import eu.pb4.trinkets.impl.client.TrinketScreenManager;
import eu.pb4.trinkets.impl.client.render.ClientTrinketsManager;
import eu.pb4.trinkets.impl.payload.ToggleVisibilityPayload;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class TrinketSlotWidget extends SlotWidget {
    public static final WidgetSprites VISIBILITY_TOGGLE_SPRITES = new WidgetSprites(
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/visibility_button"),
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/visibility_button_disabled"),
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/visibility_button_highlighted"),
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/visibility_button_disabled_highlighted")
    );

    public static final int VISIBILITY_BUTTON_SIZE = 5;

    private final TrinketSlot trinketSlot;
    private boolean wasClicked = false;

    public TrinketSlotWidget(Slot slot, Minecraft minecraft, int containerWidth, int leftPos, int topPos, TooltipProvider tooltipProvider) {
        super(slot, minecraft, containerWidth, leftPos, topPos, tooltipProvider);
        this.trinketSlot = (TrinketSlot) slot;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        if (!this.isActive()) {
            return;
        }

        if (this.slot() instanceof TrinketSlot trinketSlot && this.slot().getItem().isEmpty() && !trinketSlot.getTrinketGhostItem().isEmpty()) {
            graphics.item(trinketSlot.getTrinketGhostItem(), this.getX() + 1, this.getY() + 1);
            graphics.blitSprite(GuiPipeline.TEXTURED, TrinketScreenManager.SLOT_TEXTURE, this.getX(), this.getY(), 18, 18, 0xAAFFFFFF);
        }

        if (this.slot() instanceof TrinketSlot trinketSlot && trinketSlot.isDecorativeMode()) {
            graphics.blitSprite(GuiPipeline.TEXTURED, TrinketScreenManager.DECORATIVE_SLOT_OVERLAY_TEXTURE, this.getX() - 3, this.getY() - 3, 24, 24);
        }

        super.extractWidgetRenderState(graphics);

        if (TrinketsConfig.instance.highlightCompatibleSlots) {
            var stack = this.minecraft.gui.screen() instanceof AbstractContainerScreen containerScreen ? containerScreen.getMenu().getCarried() : ItemStack.EMPTY;

            if (!stack.isEmpty() && TrinketSlot.canInsert(stack, trinketSlot.getAccess(), trinketSlot.getOwner()) && this.slot().isHighlightable()) {
                graphics.blitSprite(GuiPipeline.TEXTURED, TrinketScreenManager.COMPATIBLE_SLOT_HIGHLIGHT_TEXTURE, this.getX() - 3, this.getY() - 3, 24, 24);
            }
        }

        if (canHideEquipment()) {
            var x = this.getRight() - VISIBILITY_BUTTON_SIZE;
            var y = this.getY();
            var isAt = graphics.mouseX() < x + VISIBILITY_BUTTON_SIZE && graphics.mouseY() < y + VISIBILITY_BUTTON_SIZE
                    && graphics.mouseX() >= x && graphics.mouseY() >= y;
            graphics.blitSprite(GuiPipeline.TEXTURED, VISIBILITY_TOGGLE_SPRITES.get(trinketSlot.getAccess().isVisible(), isAt), x, y, VISIBILITY_BUTTON_SIZE, VISIBILITY_BUTTON_SIZE, -1);
        }
    }

    @Override
    protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
        if (this.isHighlighted()) {
            List<Component> text = null;

            if (TrinketsConfig.serverSyncedGameplay.equipmentHiding && isAtVisiblityToggle(graphics.mouseX(), graphics.mouseY()) && canHideEquipment()) {
                text = List.of(Component.translatable("button.trinkets.toggle_visiblity"));
            } else if (TrinketsConfig.instance.showSlotTooltip && trinketSlot.isDecorativeMode() && this.slot().getItem().isEmpty()) {
                text = List.of(trinketSlot.getType().getTranslation(),
                        Component.translatable("text.trinkets.slot.cosmetic_slot").setStyle(Style.EMPTY.withColor(TextColor.DARK_PURPLE).withItalic(true))
                );
            } else if (TrinketsConfig.instance.showSlotTooltip && this.slot().getItem().isEmpty()) {
                text = List.of(trinketSlot.getType().getTranslation());
            }

            if (text != null) {
                graphics.setComponentTooltipForNextFrame(this.minecraft.font, text, graphics.mouseX(), graphics.mouseY());
            } else {
                super.extractTooltipForNextRenderPass(graphics);
            }
        }
    }

    private boolean isAtVisiblityToggle(double ex, double ey) {
        var x = this.getRight() - VISIBILITY_BUTTON_SIZE;
        var y = this.getY();
        return ex < x + VISIBILITY_BUTTON_SIZE && ey < y + VISIBILITY_BUTTON_SIZE && ex >= x && ey >= y;
    }

    private boolean canHideEquipment() {
        var item = this.slot().getItem();
        var ghostItem = this.trinketSlot.getTrinketGhostItem();
        return TrinketsConfig.serverSyncedGameplay.equipmentHiding && (
                (!item.isEmpty() && (TrinketRendererRegistry.hasRenderer(item.getItem()) || !ClientTrinketsManager.INSTANCE.getResolved(item).isEmpty()))
                        || (!ghostItem.isEmpty() && (TrinketRendererRegistry.hasRenderer(ghostItem.getItem()) || !ClientTrinketsManager.INSTANCE.getResolved(ghostItem).isEmpty())));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (canHideEquipment() && this.trinketSlot.getAccess().inventory() instanceof TrinketInventoryImpl inventory) {
            if (isAtVisiblityToggle(event.x(), event.y())) {
                var value = !this.trinketSlot.getAccess().isVisible();
                inventory.setVisible(this.trinketSlot.getAccess().index(), value);
                AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
                Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(new ToggleVisibilityPayload(this.trinketSlot.getAccess().reference(), value)));
                this.wasClicked = true;
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    public boolean wasClickedAndInvalidate() {
        var old = this.wasClicked;
        this.wasClicked = false;
        return old;
    }
}
