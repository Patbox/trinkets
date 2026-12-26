package eu.pb4.trinkets.impl.client.slot;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.jspecify.annotations.Nullable;

import java.util.List;

public interface TrinketSlotGroupWidget {
    List<SlotWidget> children();
    int priority();

    @Nullable
    default SlotWidget getSlotAt(double x, double y) {
        for (SlotWidget slotWidget : this.children()) {
            if (slotWidget.isMouseOver(x, y)) {
                return slotWidget;
            }
        }

        return null;
    }

    default void updateX(int leftPos) {
        for (var y : this.children()) {
            y.updateX(leftPos);
        }
    }

    default void extractRenderStateForInactive(GuiGraphicsExtractor graphics) {
    }

    default boolean drawEarly() {
        return false;
    }
}
