package org.warnickwar.cognizance.api.client.debug.render.system;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.client.debug.render.DebugSystem;
import org.warnickwar.cognizance.api.debug.DebugComponentType;
import org.warnickwar.cognizance.api.debug.DebugInformation;
import org.warnickwar.cognizance.api.debug.ModDebugComponents;
import org.warnickwar.cognizance.api.debug.components.*;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class BasicEntityDebugRenderer extends DebugSystem {

    private static final Component PLANNING_TRANSLATION = Component.translatable("debug.cognizance.planning").withStyle(ChatFormatting.ITALIC);
    private static final Component[] TRANSLATION_VARIANTS = {
        PLANNING_TRANSLATION.copy()
            .append("."),
        PLANNING_TRANSLATION.copy()
            .append(".."),
        PLANNING_TRANSLATION.copy()
            .append("...")
    };

    private static final double RENDER_RANGE = 30.0D;

    private static final float TYPE_TEXT_SCALE = 0.025F;
    private static final float NAME_TEXT_SCALE = 0.025F;
    private static final float ACTION_TEXT_SCALE = 0.025F;
    private static final float DESIRE_TEXT_SCALE = 0.0275F;
    private static final float PLANNING_TEXT_SCALE = 0.0175F;

    private static final float STARTING_OFFSET = 1.25F;
    private static final float OFFSET_MOD = 0.25F;
    private static final float SPACE_BETWEEN_TEXTS = -0.05F;

    private static final double RAYCAST_DISTANCE = 8;

    private static Component CURRENT_TRANSLATION = TRANSLATION_VARIANTS[0];

    private UUID lastLookedAtUuid;

    @Override
    public void preRender(Collection<DebugInformation> validInformationComponents) {
        Minecraft client = Minecraft.getInstance();

        // Update current Planning translation
        ClientLevel level = client.level;
        assert level != null;
        int index = Math.toIntExact(Math.floorDiv(level.getGameTime() % 30, 10));
        CURRENT_TRANSLATION = TRANSLATION_VARIANTS[index];

        // Update Selected
        Entity camEntity = client.cameraEntity;
        assert camEntity != null;
        Vec3 eyePosition = camEntity.getEyePosition();
        Vec3 viewVector = camEntity.getViewVector(1.0F).scale(RAYCAST_DISTANCE);
        Vec3 eyeEnd = eyePosition.add(viewVector);
        ResourceKey<Level> playerLevel = level.dimension();

        for (DebugInformation info : validInformationComponents) {
            if (playerLevel == info.getComponentSafe(ModDebugComponents.LEVEL).getLevelId() &&
                hitsAABB(eyePosition, eyeEnd, info.getInteractionArea())) {
                lastLookedAtUuid = info.getUUID();
                break;
            }
        }
    }

    @Override
    public void render(Minecraft client, DebugInformation current, PoseStack poseStack, MultiBufferSource.BufferSource buffer, double camX, double camY, double camZ) {
        LevelComponent level = current.getComponentSafe(ModDebugComponents.LEVEL);
        assert client.level != null;

        // Ignore rendering if not in our dimension for some reason.
        if (client.level.dimension() != level.getLevelId()) return;

        // Don't render if too far away
        Vec3Component pos = current.getComponentSafe(ModDebugComponents.POSITION);

        // Consider Velocity if supplied
        Vec3Component velocity = current.getComponent(ModDebugComponents.VELOCITY);

        // get Partial Tick
        float partialTick = getCurrentPartialTick(client);

        Vec3 resPos = pos.getVector();
        if (velocity != null) {
            Vec3 velocityVector = velocity.getVector();
            resPos = resPos.add(velocityVector.x * partialTick, velocityVector.y * partialTick, velocityVector.z * partialTick);
        }

        if (resPos.distanceToSqr(camX, camY, camZ) >= RENDER_RANGE * RENDER_RANGE) {
            return;
        }

        // Render normally according to specifications
        boolean isSelected = lastLookedAtUuid == current.getUUID();
        // Done to properly render the stack
        float offset = STARTING_OFFSET;

        EntityTypeComponent type = current.getComponentSafe(ModDebugComponents.MOB_TYPE);
        BasicDetailsComponent mindDetails = current.getComponentSafe(ModDebugComponents.BASIC_DETAILS);

        MobNameComponent name = current.getComponent(ModDebugComponents.MOB_NAME);

        Quaternionf orientation = client.gameRenderer.getMainCamera().rotation();

        EntityType<?> entityType = type.getEntityType();
        assert entityType != null;

        Font font = client.font;

        renderFloatingText(font, camX, camY, camZ, orientation,
            poseStack, buffer, Component.literal(EntityType.getKey(entityType).toString()),
            resPos.x, resPos.y + offset, resPos.z,
            Constants.TEXT_COLOR.WHITE, TYPE_TEXT_SCALE, 0);
        offset += OFFSET_MOD;


        boolean shouldShift = false;
        // Render a custom name as well if the Entity has one
        if (name != null) {
            renderFloatingText(font, camX, camY, camZ, orientation,
                poseStack, buffer, name.getMobName(),
                resPos.x, resPos.y + offset, resPos.z,
                Constants.TEXT_COLOR.WHITE, NAME_TEXT_SCALE, 0);
            shouldShift = true;
        }
        // Render if the Data is Planning currently
        if (mindDetails.isPlanning()) {
            float offsetToRight = name != null ? ((-font.width(name.getMobName()) * NAME_TEXT_SCALE) / 2) + (-font.width(CURRENT_TRANSLATION) * PLANNING_TEXT_SCALE / 2) + SPACE_BETWEEN_TEXTS : 0;
            double yPos = (resPos.y + offset) - (font.lineHeight * Math.abs(PLANNING_TEXT_SCALE - NAME_TEXT_SCALE));
            renderFloatingText(font, camX, camY, camZ, orientation,
                poseStack, buffer, CURRENT_TRANSLATION,
                resPos.x, yPos, resPos.z,
                Constants.TEXT_COLOR.RED,
                PLANNING_TEXT_SCALE, offsetToRight);
            shouldShift = true;
        }
        // Only shift if either detail has been rendered
        if (shouldShift) {
            offset += OFFSET_MOD;
        }

        // Display Actions if Selected
        if (isSelected) {
            Component[] currentActions = mindDetails.getCurrentActions();
            for (int i = 4; i >= 0; i--) {
                int color = i == 0 ?
                    Constants.TEXT_COLOR.WHITE :
                    Constants.TEXT_COLOR.ORANGE;
                renderFloatingText(font, camX, camY, camZ, orientation,
                    poseStack, buffer, Component.literal((i+1) + ": ").append(currentActions[i]),
                    resPos.x, resPos.y + offset, resPos.z,
                    color, ACTION_TEXT_SCALE, 0);
                offset += OFFSET_MOD;
            }
        }

        // Always render current Desire
        renderFloatingText(font, camX, camY, camZ, orientation,
            poseStack, buffer, mindDetails.getCurrentDesire(),
            resPos.x, resPos.y + offset, resPos.z,
            mindDetails.hasDesire() ?
            Constants.TEXT_COLOR.RED : Constants.TEXT_COLOR.GREEN,
            DESIRE_TEXT_SCALE, 0);
    }

    @Override
    public void onDeselect() {
        lastLookedAtUuid = null;
    }

    @Override
    public Set<DebugComponentType<?>> requiredComponents() {
        return Set.of(
            ModDebugComponents.MOB_TYPE,
            ModDebugComponents.LEVEL,
            ModDebugComponents.POSITION,
            ModDebugComponents.BASIC_DETAILS
        );
    }

    public static void renderFloatingText(Font font, double camX, double camY, double camZ, Quaternionf cameraRotation,
                                          PoseStack poseStack, MultiBufferSource bufferSource, Component text,
                                          double x, double y, double z,
                                          int color, float scale,
                                          float xOffset) {
            poseStack.pushPose();
            poseStack.translate((float)(x - camX), (float)(y - camY), (float)(z - camZ));
            poseStack.mulPose(cameraRotation);
            poseStack.scale(scale, -scale, scale);
            float f = (float)(-font.width(text)) / 2.0F;
            f -= xOffset / scale;
            font.drawInBatch(text, f, 0.0F, color, false, poseStack.last().pose(), bufferSource, Font.DisplayMode.SEE_THROUGH, 0, 15728880);
            poseStack.popPose();

    }

    @SuppressWarnings("SameParameterValue")
    private static boolean hitsAABB(Vec3 eyeStart, Vec3 eyeEnd, AABB target) {
        Optional<Vec3> clipResult = target.clip(eyeStart, eyeEnd);
        return clipResult.isPresent();
    }

}
