package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.templenihility.TempleNihilityMod;
import com.templenihility.client.model.VoidSpellModel;
import com.templenihility.entity.VoidSpellEntity;
import com.templenihility.entity.VoidSpellEntity.SpellKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class VoidSpellRenderer extends EntityRenderer<VoidSpellEntity, VoidSpellRenderState> {
    private static final Identifier BASE_TEXTURE = Identifier.fromNamespaceAndPath(
        TempleNihilityMod.MOD_ID, "textures/entity/nihility_saint.png");
    private static final Identifier FLOW_TEXTURE = Identifier.fromNamespaceAndPath(
        TempleNihilityMod.MOD_ID, "textures/entity/nihility_flow.png");

    private final VoidSpellModel model;

    public VoidSpellRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new VoidSpellModel(context.bakeLayer(VoidSpellModel.LAYER_LOCATION));
        this.shadowRadius = 0.0f;
    }

    @Override
    public VoidSpellRenderState createRenderState() {
        return new VoidSpellRenderState();
    }

    @Override
    public void extractRenderState(VoidSpellEntity entity, VoidSpellRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.kind = entity.getSpellKind();
        state.returning = entity.isReturning();
        state.dropping = entity.isDropping();
        state.yRot = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
    }

    @Override
    public void submit(VoidSpellRenderState state, PoseStack poseStack,
                       SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);
        poseStack.pushPose();
        if (state.kind == SpellKind.JUDGMENT_LANCE) {
            poseStack.scale(1.15f, 1.15f, 1.15f);
        } else if (state.kind == SpellKind.MONOLITH_PILLAR) {
            poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot));
            poseStack.scale(0.95f, 0.95f, 0.95f);
        } else if (state.kind == SpellKind.AEGIS_SHIELD) {
            poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot));
            poseStack.scale(1.05f, 1.05f, 1.05f);
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot));
            poseStack.mulPose(Axis.XP.rotationDegrees(-state.xRot));
            float scale = switch (state.kind) {
                case FLOATING_SWORD -> 1.18f;
                case CRYSTAL_BOLT -> 0.92f;
                default -> 0.88f;
            };
            poseStack.scale(scale, scale, scale);
        }

        model.setupAnim(state);
        submitNodeCollector.submitModel(
            model,
            state,
            poseStack,
            RenderTypes.entityCutout(BASE_TEXTURE),
            state.lightCoords,
            OverlayTexture.NO_OVERLAY,
            -1,
            null,
            0,
            null
        );

        int auraTint = switch (state.kind) {
            case JUDGMENT_LANCE -> 0xB8E4E8EE;
            case AEGIS_SHIELD -> 0xB8D8DEE6;
            case MONOLITH_PILLAR -> state.dropping ? 0xC0EEF2F6 : 0xA8C8D0DA;
            case CRYSTAL_BOLT -> 0xA8D4DCE4;
            default -> state.returning ? 0xCCDCE4EC : 0xB8C8D2DC;
        };
        poseStack.scale(1.06f, 1.06f, 1.06f);
        submitNodeCollector.order(1).submitModel(
            model,
            state,
            poseStack,
            RenderTypes.entityTranslucent(FLOW_TEXTURE),
            0xF000F0,
            OverlayTexture.NO_OVERLAY,
            auraTint,
            null,
            0,
            null
        );
        poseStack.popPose();
    }
}
