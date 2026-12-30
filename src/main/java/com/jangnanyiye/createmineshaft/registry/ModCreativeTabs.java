package com.jangnanyiye.createmineshaft.registry;

import com.jangnanyiye.createmineshaft.CreateMineshaft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateMineshaft.MOD_ID);
    private static Supplier<Item> optionalElectrifiedItem = () -> null;

    public static void setOptionalElectrifiedItem(Supplier<Item> item) {
        optionalElectrifiedItem = item == null ? () -> null : item;
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VEIN_MINING =
            CREATIVE_MODE_TABS.register("vein_mining", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_mineshaft"))
                    .icon(() -> new ItemStack(ModItems.MECHANICAL_MINE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.MECHANICAL_MINE.get());
                        Item optional = optionalElectrifiedItem.get();
                        if (optional != null) {
                            output.accept(optional);
                        }
                    })
                    .build());

    private ModCreativeTabs() {}
}
