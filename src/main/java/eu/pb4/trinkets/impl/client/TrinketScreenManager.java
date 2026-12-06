package eu.pb4.trinkets.impl.client;

import eu.pb4.trinkets.impl.TrinketsMain;
import eu.pb4.trinkets.impl.client.slot.ClientTrinketSlotState;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotGroupWidget;
import eu.pb4.trinkets.impl.payload.ToggleCosmeticModePayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.function.Consumer;

@Environment(EnvType.CLIENT)
public class TrinketScreenManager {
    public static final Identifier MORE_SLOTS = Identifier.fromNamespaceAndPath("trinkets", "textures/gui/more_slots.png");
    public static final Identifier MORE_SLOTS_INDICATOR_HORIZONTAL = Identifier.fromNamespaceAndPath("trinkets", "container/more_slots_indicator_horizontal");
    public static final Identifier MORE_SLOTS_INDICATOR_HORIZONTAL_COMPATIBLE_HIGHLIGHT = Identifier.fromNamespaceAndPath("trinkets", "container/more_slots_indicator_horizontal_compatible_highlight");
    public static final Identifier MORE_SLOTS_INDICATOR_VERTICAL = Identifier.fromNamespaceAndPath("trinkets", "container/more_slots_indicator_vertical");
    public static final Identifier MORE_SLOTS_INDICATOR_VERTICAL_STANDALONE = Identifier.fromNamespaceAndPath("trinkets", "container/more_slots_indicator_vertical_standalone");
    public static final Identifier SLOT_TEXTURE = Identifier.withDefaultNamespace("container/slot");

    public static final Identifier COMPATIBLE_SLOT_HIGHLIGHT_TEXTURE = Identifier.fromNamespaceAndPath("trinkets", "container/compatible_slot_highlight");
    public static final Identifier DECORATIVE_SLOT_OVERLAY_TEXTURE = Identifier.fromNamespaceAndPath("trinkets", "container/decorative_slot_overlay");

    private static WeakReference<TrinketScreen> currentScreen;

    public static final WidgetSprites COSMETIC_TOGGLE_SPRITES = new WidgetSprites(
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/cosmetic_slot_button"),
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/regular_slot_button"),
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/cosmetic_slot_button_highlighted"),
            Identifier.fromNamespaceAndPath(TrinketsMain.NAMESPACE, "widget/regular_slot_button_highlighted")
    );

    public static void init(TrinketScreen screen) {
        currentScreen = new WeakReference<>(screen);
    }

    public static void close() {
        init(null);
    }

    private static TrinketScreen getCurrentScreen() {
        if (currentScreen == null) {
            return null;
        }
        return currentScreen.get();
    }

    public static void tryUpdateTrinketsSlot() {

    }

    public static void tick(AbstractContainerScreen abstractContainerScreen, TrinketScreen screen) {
        if (screen.trinkets$getSlotState() instanceof ClientTrinketSlotState state) {
            state.getScreenBackend().tick(abstractContainerScreen, screen);
        }
    }

    public static AbstractWidget createToggleDecorativeModeButton(TrinketScreen screen, int leftPos, int topPos) {
        var leftOffsetPos = 3 + (screen instanceof CreativeModeInventoryScreen ? 71 : 25);
        topPos += 3 + (screen instanceof CreativeModeInventoryScreen ? 6 + 40 - 10 : 8 + 65 - 10 + 2);

        return new CosmeticButton(leftPos + leftOffsetPos, topPos, screen, Component.empty());
    }

    public static void createWidgets(AbstractContainerScreen abstractContainerScreen, TrinketScreen trinketScreen, int leftPos, int topPos, Consumer<AbstractWidget> widgets) {
        if (trinketScreen.trinkets$getSlotState() instanceof ClientTrinketSlotState state) {
            state.getScreenBackend().createWidgets(abstractContainerScreen, trinketScreen, leftPos, topPos, widgets);
        }
    }

    public static void createSlotWidgets(AbstractContainerScreen abstractContainerScreen, TrinketScreen trinketScreen, int leftPos, int topPos, List<SlotWidget> regularSlots,
                                         Consumer<TrinketSlotGroupWidget> widgets) {
        if (trinketScreen.trinkets$getSlotState() instanceof ClientTrinketSlotState state) {
            state.getScreenBackend().createSlotWidgets(abstractContainerScreen, trinketScreen, leftPos, topPos, regularSlots, widgets);
        }
    }

    private static final class CosmeticButton extends Button {
        private final TrinketScreen screen;

        public CosmeticButton(final int x, final int y, TrinketScreen screen, final Component message) {
            super(x, y, 8, 8, message, null, DEFAULT_NARRATION);
            this.screen = screen;
            this.updateTooltip();
        }

        private void updateTooltip() {
            this.setTooltip(Tooltip.create(Component.translatable("button.trinkets.switch_to_"
                    + (!screen.trinkets$getHandler().trinkets$isCosmeticMode() ? "cosmetic" : "regular") + "_slots")));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            var mode = !screen.trinkets$getHandler().trinkets$isCosmeticMode();
            screen.trinkets$getHandler().trinkets$setCosmeticMode(mode);
            Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(new ToggleCosmeticModePayload(mode)));
            this.updateTooltip();
        }

        public void extractContents(final GuiGraphicsExtractor graphics) {
            Identifier sprite = COSMETIC_TOGGLE_SPRITES.get(!screen.trinkets$getHandler().trinkets$isCosmeticMode(), this.isHovered());
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, this.getX(), this.getY(), this.width, this.height);
        }
    }
}
