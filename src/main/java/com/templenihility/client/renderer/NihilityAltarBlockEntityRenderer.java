package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.templenihility.blockentity.NihilityAltarBlockEntity;
import com.templenihility.ritual.AltarStrippingRitualPolicy.StrippingStage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * In-world 3D BlockEntityRenderer for the Zeroing Altar:
 * renders the active input/output catalyst or 4-stage stripping core
 * levitating and rotating above the altar surface.
 */
public final class NihilityAltarBlockEntityRenderer
        implements BlockEntityRenderer<NihilityAltarBlockEntity, NihilityAltarBlockEntityRenderer.AltarRenderState> {

    private final ItemModelResolver itemModelResolver;

    public NihilityAltarBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public AltarRenderState createRenderState() {
        return new AltarRenderState();
    }

    @Override
    public void extractRenderState(NihilityAltarBlockEntity altar, AltarRenderState state, float partialTick,
                                   Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(altar, state, breakProgress);
        Level level = altar.getLevel();
        ItemStack display = altar.getDisplayStack();
        state.displayItem.clear();
        state.strippingStageIndex = altar.getStrippingStage().index();
        state.ageTicks = level == null ? 0.0F : ((level.getGameTime() & 0x3FFFFL) + partialTick);
        if (!display.isEmpty()) {
            int seed = (int) altar.getBlockPos().asLong();
            itemModelResolver.updateForTopItem(state.displayItem, display, ItemDisplayContext.GROUND, level, null, seed);
        }
    }

    @Override
    public void submit(AltarRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        if (state.displayItem.isEmpty()) {
            return;
        }
        boolean stripping = state.strippingStageIndex > StrippingStage.IDLE.index();
        float spinSpeed = stripping ? (3.4F + state.strippingStageIndex * 1.4F) : 1.6F;
        float bob = (float) Math.sin(state.ageTicks * (stripping ? 0.14F : 0.08F)) * 0.06F;
        float baseY = stripping ? (1.32F + state.strippingStageIndex * 0.06F) : 1.18F;
        float scale = stripping ? 1.12F : 0.92F;

        poseStack.pushPose();
        poseStack.translate(0.5, baseY + bob, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.ageTicks * spinSpeed));
        poseStack.scale(scale, scale, scale);
        state.displayItem.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static final class AltarRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState displayItem = new ItemStackRenderState();
        public float ageTicks;
        public int strippingStageIndex;
    }
}
