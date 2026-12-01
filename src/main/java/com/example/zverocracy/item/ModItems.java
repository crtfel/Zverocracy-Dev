package com.example.zverocracy.item;

import com.example.zverocracy.ZverocracyMod;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ZverocracyMod.MOD_ID);

    public static final RegistryObject<Item> TABLET =
            ITEMS.register("tablet", TabletItem::new);

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ZverocracyMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("zverocracy",
            () -> CreativeModeTab.builder()
                    .title(Component.literal("Зверократия"))
                    .icon(() -> TABLET.get().getDefaultInstance())
                    .displayItems((params, output) -> output.accept(TABLET.get()))
                    .build());
}