package eu.pb4.trinkets.impl.client.slot;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;

import java.util.List;

public interface TrinketSlotGroupWidget {
    List<SlotWidget> children();
    int priority();

    default void extractRenderStateForInactive(GuiGraphicsExtractor graphics) {
    }

    default boolean drawEarly() {
        return false;
    }
}
