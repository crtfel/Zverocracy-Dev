package com.example.zverocracy.sounds;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "zverocracy");

    public static final RegistryObject<SoundEvent> AIR_RAID = SOUNDS.register("air_raid",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("zverocracy", "air_raid")));

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}