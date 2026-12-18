package com.pockyl.inventorybackups.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A slot that only shows its item. */
final class LockedSlot extends Slot {
    /** Locks a copy of {@code slot}, in the same place and section. */
    LockedSlot(Slot slot) {
        super(slot.container, slot.getContainerSlot(), slot.x, slot.y, slot.getSection());
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }
}
