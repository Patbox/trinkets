package eu.pb4.trinkets.impl.client.slot.sidebar;

import eu.pb4.trinkets.impl.TrinketsConfig;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.slot.TrinketScreenManagerBackend;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotGroupWidget;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotWidget;
import eu.pb4.trinkets.impl.client.slot.legacy.LegacyTrinketScreenManager;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Environment(EnvType.CLIENT)
public class SidebarTrinketScreenManager implements TrinketScreenManagerBackend {
    public static final SidebarTrinketScreenManager INSTANCE = new SidebarTrinketScreenManager();

    @Override
    public List<Rect2i> getExclusionAreas(TrinketScreen trinketScreen) {
        if (trinketScreen instanceof CreativeModeInventoryScreen creativeInventoryScreen &&
                !creativeInventoryScreen.isInventoryOpen()) {
            return List.of();
        }
        List<Rect2i> rects = new ArrayList<>();
        int x = trinketScreen.trinkets$getX();
        int y = trinketScreen.trinkets$getY();
        var handler = (SidebarTrinketSlotStateImpl) trinketScreen.trinkets$getSlotState();
        if (trinketScreen.trinkets$isRecipeBookOpen()) {
            return List.of();
        }

        var maxHeight = TrinketsConfig.instance.sidebarHeight;

        int width = handler.width();
        int height = handler.lastHeight();
        if (width > 0) {
            rects.add(new Rect2i(-4 - 18 * width + x, y, 7 + 18 * width, 14 + 18 * maxHeight));
        }

        if (height > 0) {
            rects.add(new Rect2i(-22 - 18 * width + x, y, 25, 14 + 18 * height));
        }
        return rects;
    }

    @Override
    public void createSlotWidgets(AbstractContainerScreen abstractContainerScreen, TrinketScreen trinketScreen, int leftPos, int topPos, List<SlotWidget> regularSlots, Consumer<TrinketSlotGroupWidget> slotBoundWidgets) {
        var outerSidebar = new ArrayList<SlotWidget>();
        var minecraft = Minecraft.getInstance();

        for (var slot : abstractContainerScreen.getMenu().slots) {
            if (slot instanceof TrinketSlot) {
                outerSidebar.add(new TrinketSlotWidget(slot, minecraft, 200, leftPos, topPos, SlotWidget.defaultTooltip(minecraft)));
            }
        }

        if (!outerSidebar.isEmpty()) {
            var maxHeight = TrinketsConfig.instance.sidebarHeight;

            int width = (outerSidebar.size() / maxHeight + 1);
            int height = width > 1 ? maxHeight : outerSidebar.size() % maxHeight;

            var inner = new LegacyTrinketScreenManager.OuterSidebarWidget(leftPos - width * 18 - 4, topPos, 18 * width + 7 + 4, 18 * height + 14, Component.empty());
            inner.isVisibleCheck.add(() -> !trinketScreen.trinkets$isRecipeBookOpen());
            inner.slotWidgets.addAll(outerSidebar);
            slotBoundWidgets.accept(inner);
        }
    }
}
