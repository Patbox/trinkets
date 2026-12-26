package eu.pb4.trinkets.mixin;

import eu.pb4.trinkets.api.*;
import eu.pb4.trinkets.impl.*;
import eu.pb4.trinkets.impl.client.TrinketsClient;
import eu.pb4.trinkets.impl.slots.SurvivalTrinketSlot;
import eu.pb4.trinkets.impl.slots.TrinketSlotState;
import eu.pb4.trinkets.mixin.accessor.AbstractedContainerMenuAccessor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.List;

/**
 * Adds trinket slots to the player's screen handler
 *
 * @author Emi
 */
@Mixin(value = InventoryMenu.class, priority = 500)
public abstract class InventoryMenuMixin extends AbstractContainerMenu implements TrinketInventoryMenu {
    @Shadow
    @Final
    private Player owner;
    @Unique
    private int trinketSlotStart = -1;
    @Unique
    private int trinketSlotEnd = -1;

    @Unique
    private TrinketSlotState trinketsSlotState;

    @Unique
    private boolean decorativeMode = false;
    @Unique
    private boolean hasCosmeticSlots = false;

    private InventoryMenuMixin() {
        super(null, 0);
    }

    @Inject(at = @At("RETURN"), method = "<init>")
    private void init(Inventory playerInv, boolean onServer, Player owner, CallbackInfo info) {
        trinkets$updateTrinketSlots(true);
    }

    @Override
    public void trinkets$updateTrinketSlots(boolean reinitializeAttachment) {
        var trinkets = LivingEntityTrinketAttachment.get(owner);

        if (reinitializeAttachment) {
            trinkets.rebuild();
        }

        var sortedInventories = trinkets.inventory.values().stream()
                .filter(x -> !x.slotType().isHidden())
                .sorted(
                // First by group order, then by group name, then by group name, then by slot type order and then by id.
                Comparator.<TrinketInventoryImpl>comparingInt(inv -> SlotGroup.getPlayerGroups(owner).get(inv.slotType().group()).order())
                        .thenComparing(inv -> inv.slotType().group())
                        .thenComparingInt(inv -> inv.slotType().order())
                        .thenComparing(inv -> inv.slotType().getId())
        ).toList();

        //noinspection unchecked
        this.trinketsSlotState = TrinketSlotState.create(this.owner, this, trinkets, (List<TrinketInventory>) (Object) sortedInventories);

        // If you are looking into this because your slot ids seem broken then yeah it might be trinkets fault
        // Because having modded slots added to vanilla menus is jank and not great for mod compat
        // Honestly this would really benefit from some common library, but oh well.

        if (this.trinketSlotStart != -1) {
            var oldMax = this.slots.size();
            while (this.trinketSlotStart < this.trinketSlotEnd) {
                this.slots.remove(trinketSlotStart);
                ((AbstractedContainerMenuAccessor) (this)).trinkets$getLastSlots().remove(trinketSlotStart);
                ((AbstractedContainerMenuAccessor) (this)).trinkets$getRemoteSlots().remove(trinketSlotStart);
                this.trinketSlotEnd--;
            }

            if (this.trinketSlotStart > slots.size()) {
                var indexDiff = oldMax - this.slots.size();

                for (int i = 0; i < slots.size(); i++) {
                    var slot = this.slots.get(i);

                    // The possible library might use high indexes for some magic jank, so if it's above old max it's likely
                    // using some its own thing to make it work™
                    if (slot.index < oldMax) {
                        slot.index -= indexDiff;
                    }
                }
            }
        }

        this.trinketSlotStart = slots.size();
        this.hasCosmeticSlots = false;

        int baseIndex = 0;
        for (var inv : sortedInventories) {
            for (int i = 0; i < inv.getContainerSize(); i++) {
                var info = this.trinketsSlotState.getSlotConfig(baseIndex, inv, i);
                baseIndex++;
                this.addSlot(new SurvivalTrinketSlot(inv, i, info.x(), info.y(), owner,
                        () -> this.trinkets$isCosmeticMode() && inv.hasCosmeticItems()
                ));
            }

            this.hasCosmeticSlots |= inv.hasCosmeticItems();
        }


        this.trinketSlotEnd = slots.size();
    }

    @Override
    public int trinkets$getTrinketSlotStart() {
        return trinketSlotStart;
    }

    @Override
    public int trinkets$getTrinketSlotEnd() {
        return trinketSlotEnd;
    }

    @Inject(at = @At("HEAD"), method = "removed")
    private void onClosed(Player player, CallbackInfo info) {
        Level world = player.level();
        if (TrinketsMain.IS_CLIENT && world.isClientSide()) {
            TrinketsClient.activeGroup = null;
            TrinketsClient.activeType = null;
            TrinketsClient.quickMoveGroup = null;
        }
    }

    @Override
    public TrinketSlotState trinkets$getSlotState() {
        return this.trinketsSlotState;
    }

    @Override
    public TrinketAttachment trinkets$attachment() {
        return TrinketsApi.getAttachment(this.owner);
    }

    @Override
    public boolean trinkets$hasSlots() {
        return this.trinketSlotStart != this.trinketSlotEnd;
    }

    @Override
    public boolean trinkets$hasCosmetic() {
        return this.hasCosmeticSlots;
    }

    @Override
    public boolean trinkets$isCosmeticMode() {
        return this.decorativeMode && TrinketsConfig.getGameplay(this.owner.level().isClientSide()).cosmeticSlots;
    }

    @Override
    public void trinkets$setCosmeticMode(boolean value) {
        this.decorativeMode = value;
    }

    @Inject(at = @At("HEAD"), method = "quickMoveStack", cancellable = true)
    private void quickMove(Player player, int index, CallbackInfoReturnable<ItemStack> info) {
        Slot slot = slots.get(index);

        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            if (index >= trinketSlotStart && index < trinketSlotEnd) {
                if (!this.moveItemStackTo(stack, 9, 45, false)) {
                    info.setReturnValue(ItemStack.EMPTY);
                } else {
                    info.setReturnValue(stack);
                }
            } else if (index >= 9 && index < 45) {
                for (int i = trinketSlotStart; i < trinketSlotEnd; i++) {
                    Slot s = slots.get(i);
                    if (!(s instanceof SurvivalTrinketSlot ts) || !s.mayPlace(stack)) {
                        continue;
                    }

                    SlotType type = ts.getType();
                    TrinketSlotAccess ref = ts.getAccess();

                    boolean res = type.quickMoveCheck(stack, ref, player);

                    if (res) {
                        if (this.moveItemStackTo(stack, i, i + 1, false)) {
                            Level world = player.level();
                            if (TrinketsMain.IS_CLIENT && world.isClientSide()) {
                                TrinketsClient.quickMoveTimer = 20;
                                TrinketsClient.quickMoveGroup = SlotGroup.getEntityGroups(this.owner).get(type.group());
                                if (ref.index() > 0) {
                                    TrinketsClient.quickMoveType = type;
                                } else {
                                    TrinketsClient.quickMoveType = null;
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}