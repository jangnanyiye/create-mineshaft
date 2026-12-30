package com.jangnanyiye.createmineshaft.mining;

import net.minecraft.world.entity.player.Player;

/** Shared surface of the two mine block entities for menus and integration code. */
public interface MineBlockEntity {

    MineLogic mineLogic();

    boolean canInteract(Player player);
}
