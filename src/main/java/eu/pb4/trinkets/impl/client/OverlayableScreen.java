package eu.pb4.trinkets.impl.client;

import eu.pb4.trinkets.impl.client.slot.TrinketSlotGroupWidget;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.util.Util;

import java.util.List;

@Environment(EnvType.CLIENT)
public interface OverlayableScreen {
    IntStack PRIORITY_OVERRIDE = Util.make(new IntArrayList(16), x -> x.push(Integer.MIN_VALUE));

    <T extends AbstractWidget & TrinketSlotGroupWidget> List<T> trinkets$widgets();

    List<AbstractWidget> trinkets$repositionable();

    void trinkets$drawTrinketsElements(GuiGraphicsExtractor graphics);
}
