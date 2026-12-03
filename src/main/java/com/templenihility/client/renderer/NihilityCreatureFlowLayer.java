package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.templenihility.TempleNihilityMod;
import com.templenihility.client.model.NihilityCreatureModel;
import com.templenihility.client.model.NihilityFlowModel;
import com.templenihility.entity.CreatureDispositionPolicy.Disposition;
import com.templenihility.entity.NihilityFollower;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class NihilityCreatureFlowLayer extends RenderLayer<NihilityRenderState, NihilityCreatureModel> {
    private static final Identifier FLOW_TEXTURE = Identifier.fromNamespaceAndPath(
        TempleNihilityMod.MOD_ID, "textures/entity/nihility_flow.png");

    private final NihilityFlowModel flowModel;

    public NihilityCreatureFlowLayer(RenderLayerParent<NihilityRenderState, NihilityCreatureModel> parent,
                                     NihilityFlowModel flowModel) {
        super(parent);
        this.flowModel = flowModel;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords,
                       NihilityRenderState state, float yRot, float xRot) {
        flowModel.setupAnim(state);
        submitNodeCollector.order(1).submitModel(
            flowModel,
            state,
            poseStack,
            RenderTypes.entityTranslucent(FLOW_TEXTURE),
            0xF000F0,
            OverlayTexture.NO_OVERLAY,
            flowingTint(state),
            null,
            0,
            null
        );
    }

    private static int flowingTint(NihilityRenderState state) {
        float pulse = 0.88f + 0.12f * Mth.sin(state.ageInTicks * 0.12f + state.tier);
        int lum = Math.round(218 * pulse);
        int alpha = 78;

        boolean heightened =
            (state.tier >= 5 && (state.saintWingShieldTicks > 0 || state.saintAstrolabeCharge >= 5 || state.saintSwordLiberation))
            || (state.tier == 4 && (state.grandEnvoyDomainActive || state.ritualShieldCharges > 0))
            || (state.tier == 3 && state.envoyBackstabTicks > 0)
            || (state.tier == 2 && state.followerHalberdStance == NihilityFollower.STANCE_GUARD_PARRY)
            || (state.tier == 1 && (state.believerCastingTicks > 0 || state.believerPulseTicks > 0));

        if (heightened) {
            lum = Math.round(245 * pulse);
            alpha = 132;
        } else if (state.disposition == Disposition.CHALLENGE) {
            lum = Math.round(240 * pulse);
            alpha = 175;
        } else if (state.disposition == Disposition.ALERT || state.disposition == Disposition.HOSTILE) {
            lum = Math.round(230 * pulse);
            alpha = 104;
        }
        int r = clampByte(lum - 4);
        int g = clampByte(lum);
        int b = clampByte(lum + 6);
        return (clampByte(alpha) << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clampByte(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
