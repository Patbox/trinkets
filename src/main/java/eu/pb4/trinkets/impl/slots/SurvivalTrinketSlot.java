package eu.pb4.trinkets.impl.slots;

import eu.pb4.trinkets.api.SlotGroup;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.SlotType;
import eu.pb4.trinkets.impl.TrinketInventoryImpl;
import eu.pb4.trinkets.impl.TrinketInventoryMenu;
import eu.pb4.trinkets.impl.TrinketUtilities;
import eu.pb4.trinkets.impl.TrinketsMain;
import eu.pb4.trinkets.mixin.client.accessor.RecipeBookScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * A gui slot for a trinket slot, used in the survival inventory, but suited for any case
 */
public class SurvivalTrinketSlot extends Slot implements TrinketSlot {
	private final SlotGroup group;
	private final SlotType type;
	private final TrinketSlotAccess ref;
	private final LivingEntity owner;
	private final int slot;
	private final TrinketInventoryImpl trinket;
	private final BooleanSupplier isDecorative;

	public SurvivalTrinketSlot(TrinketInventoryImpl inventory, int slot, int x, int y,
							   LivingEntity owner, BooleanSupplier isDecorative) {
		super(inventory, slot, x, y, Section.EQUIPMENT);
		this.trinket = inventory;
		this.group = SlotGroup.getEntityGroups(owner).get(inventory.slotType().group());
		this.type = inventory.slotType();
		this.slot = slot;
		this.ref = inventory.getSlotAccess(this.slot);
		this.owner = owner;
		this.isDecorative = isDecorative;
	}

	@Override
	public void setByPlayer(ItemStack itemStack, ItemStack previous) {
		super.setByPlayer(itemStack, previous);
		TrinketUtilities.playEquipmentSound(itemStack, ref, owner);
	}

	@Override
	public ItemStack getItem() {
		if (this.isDecorativeMode()) {
			return this.trinket.getCosmeticItem(this.slot);
		} else {
			return this.trinket.getItem(this.slot);
		}
	}

	@Override
	public void set(ItemStack itemStack) {
		if (this.isDecorativeMode()) {
			this.trinket.setCosmeticItem(this.slot, itemStack);
		} else {
			this.trinket.setItem(this.slot, itemStack);
		}
		this.setChanged();
	}

	@Override
	public ItemStack remove(int amount) {
		if (this.isDecorativeMode()) {
			return this.trinket.removeCosmeticItem(this.slot, amount);
		}

		return this.container.removeItem(this.slot, amount);
	}

	@Override
	public ItemStack getTrinketGhostItem() {
		if (!this.isDecorativeMode()) {
			return this.trinket.getCosmeticItem(this.slot);
		} else {
			return this.trinket.getItem(this.slot);
		}
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return TrinketSlot.canInsert(stack, this.ref, this.owner);
	}

	@Override
	public boolean mayPickup(Player player) {
		return TrinketSlot.mayPickup(this.getItem(), this.ref, player);
	}

	@Override
	public boolean isActive() {
		if (!this.ref.isValid()) {
			return false;
		}

		return super.isActive();
	}

	@Override
	public @Nullable Identifier getNoItemIcon() {
		return type.icon();
	}

	@Override
	public SlotType getType() {
		return type;
	}

	@Override
	public TrinketSlotAccess getAccess() {
		return this.ref;
	}

	@Override
	public SlotGroup getGroup() {
		return this.group;
	}

	@Override
	public LivingEntity getOwner() {
		return this.owner;
	}

	@Override
	public boolean isDecorativeMode() {
		return this.isDecorative.getAsBoolean();
	}
}
