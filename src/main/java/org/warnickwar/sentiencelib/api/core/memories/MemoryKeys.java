package org.warnickwar.sentiencelib.api.core.memories;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.warnickwar.sentiencelib.Constants;

import javax.annotation.Nullable;
import java.util.Optional;

@SuppressWarnings("unused")
public final class MemoryKeys {

    @SuppressWarnings("SameParameterValue")
    private static <U> MemoryModuleType<U> register(String identifier, @Nullable Codec<U> codec) {
        return Registry.register(BuiltInRegistries.MEMORY_MODULE_TYPE, ResourceLocation.fromNamespaceAndPath(Constants.MODID, identifier), new MemoryModuleType<>(Optional.ofNullable(codec)));
    }

    private static <U> MemoryModuleType<U> register(String identifier) {
        return register(identifier, null);
    }
}
