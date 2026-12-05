package org.warnickwar.cognizance.api.client.debug.render.details;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.warnickwar.cognizance.api.client.debug.render.DebugDetail;
import org.warnickwar.cognizance.api.core.identifier.Identity;
import org.warnickwar.cognizance.api.debug.DebugInformation;
import org.warnickwar.cognizance.api.debug.ModDebugComponents;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public class SelectorDetail extends DebugDetail {

    public static final Identity<SelectorDetail> ID = Identity.of("selection_detail");

    private static final double RAYCAST_DISTANCE = 8;
    private static final float TIME_TO_CLEAR = 5f;

    @Nullable
    private UUID currentSelected = null;
    private float timeUntilClear = 0.0f;

    @Override
    public void process(Minecraft client, Collection<DebugInformation> fullList) {
        Entity camEntity = client.cameraEntity;
        assert camEntity != null;
        Vec3 eyePosition = camEntity.getEyePosition();
        Vec3 viewVector = camEntity.getViewVector(1.0F).scale(RAYCAST_DISTANCE);
        Vec3 eyeEnd = eyePosition.add(viewVector);
        assert client.level != null;
        ResourceKey<Level> playerLevel = client.level.dimension();

        for (DebugInformation info : fullList) {
            // For non-level selection, you probably should implement your own!
            //  I'm not. The code is here for you to copy lol.
            if (info.hasComponent(ModDebugComponents.LEVEL) && playerLevel == info.getComponentSafe(ModDebugComponents.LEVEL).getLevelId() &&
                hitsAABB(eyePosition, eyeEnd, info.getInteractionArea())) {
                currentSelected = info.getUUID();
                timeUntilClear = TIME_TO_CLEAR;
                return;
            }
        }

        if (timeUntilClear <= 0.0f) {
            currentSelected = null;
        } else {
            timeUntilClear -= (client.getTimer().getGameTimeDeltaTicks() * 50.0f) / 1000f;
        }
    }

    @Nullable
    public UUID getSelectedInformation() {
        return currentSelected;
    }

    @SuppressWarnings("SameParameterValue")
    private static boolean hitsAABB(Vec3 eyeStart, Vec3 eyeEnd, AABB target) {
        Optional<Vec3> clipResult = target.clip(eyeStart, eyeEnd);
        return clipResult.isPresent();
    }

}
