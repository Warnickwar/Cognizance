package org.warnickwar.cognizance.api.debug;

import net.minecraft.core.Registry;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.ModRegistries;
import org.warnickwar.cognizance.api.debug.components.*;

public final class ModDebugComponents {

    public static final DebugComponentType<BasicDetailsComponent> BASIC_DETAILS =
        register(
            "basic_details",
            DebugComponentType.create(BasicDetailsComponent::new)
        );

    public static final DebugComponentType<LevelComponent> LEVEL =
        register(
            "level",
            DebugComponentType.create(LevelComponent::new)
        );

    public static final DebugComponentType<Vec3Component> POSITION =
        register(
            "world_position",
            DebugComponentType.create(Vec3Component::new)
        );

    public static final DebugComponentType<Vec3Component> OLD_POSITION =
        register(
            "old_world_position",
            DebugComponentType.create(Vec3Component::new)
        );

    public static final DebugComponentType<MobNameComponent> MOB_NAME =
        register(
            "mob_name",
            DebugComponentType.create(MobNameComponent::new)
        );

    public static final DebugComponentType<EntityTypeComponent> MOB_TYPE =
        register(
            "entity_type",
            DebugComponentType.create(EntityTypeComponent::new)
        );

    private static <T extends DebugComponent> DebugComponentType<T> register(String name, DebugComponentType<T> type) {
        return Registry.register(
            ModRegistries.DEBUG_COMPONENTS,
            Constants.loc(name),
            type
        );
    }
}
