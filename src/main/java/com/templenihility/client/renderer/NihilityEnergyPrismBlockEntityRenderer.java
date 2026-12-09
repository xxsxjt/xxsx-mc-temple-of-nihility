package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.templenihility.block.NihilityEnergyPrismBlock;
import com.templenihility.blockentity.NihilityEnergyPrismBlockEntity;
import com.templenihility.energy.VoidEnergyUiPolicy;
import com.templenihility.init.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * In-world 3D BlockEntityRenderer for the Nihility Energy Prism:
 * renders a hovering, slowly precessing crystal core above the prism block whose elevation,
 * rotation velocity, and twin orbiting shard motes visually reflect live open-face harvesting
 * and 4-tier CHARGE_LEVEL (0..3).
 */
public final class NihilityEnergyPrismBlockEntityRenderer
        implements BlockEntityRenderer<NihilityEnergyPrismBlockEntity, NihilityEnergyPrismBlockEntityRenderer.PrismRenderState> {

    private final ItemModelResolver itemModelResolver;

    public NihilityEnergyPrismBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public PrismRenderState createRenderState() {
        return new PrismRenderState();
    }

    @Override
    public void extractRenderState(NihilityEnergyPrismBlockEntity prism, PrismRenderState state, float partialTick,
                                   Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(prism, state, breakProgress);
        Level level = prism.getLevel();
        state.ageTicks = level == null ? 0.0F : ((level.getGameTime() & 0x3FFFFL) + partialTick);
        state.openFaces = level == null ? 0 : prism.getOpenFaceCount(level, prism.getBlockPos());

        BlockState blockState = prism.getBlockState();
        int blockTier = blockState.hasProperty(NihilityEnergyPrismBlock.CHARGE_LEVEL)
            ? blockState.getValue(NihilityEnergyPrismBlock.CHARGE_LEVEL)
            : 0;
        int syncedTier = VoidEnergyUiPolicy.chargeLevelFor(prism.getEnergy(), prism.getMaxEnergy());
        state.chargeLevel = Math.max(blockTier, syncedTier);
        state.autoCharge = prism.isAutoChargeEnabled();

        int seed = (int) prism.getBlockPos().asLong();
        state.coreCrystal.clear();
        itemModelResolver.updateForTopItem(
            state.coreCrystal,
            new ItemStack(ModItems.NIHILITY_CRYSTAL.get()),
            ItemDisplayContext.GROUND,
            level,
            null,
            seed
        );
        state.orbitShard.clear();
        if (state.chargeLevel >= 2 || (state.openFaces >= 4 && state.chargeLevel >= 1)) {
            itemModelResolver.updateForTopItem(
                state.orbitShard,
                new ItemStack(ModItems.NIHILITY_SHARD.get()),
                ItemDisplayContext.GROUND,
                level,
                null,
                seed ^ 0x5A5A
            );
        }
    }

    @Override
    public void submit(PrismRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        if (state.coreCrystal.isEmpty()) {
            return;
        }
        boolean harvesting = state.openFaces > 0;
        float spinSpeed = harvesting
            ? (1.15F + state.openFaces * 0.35F + state.chargeLevel * 0.90F)
            : 0.35F;
        float baseY = harvesting
            ? (1.22F + state.chargeLevel * 0.055F)
            : 1.10F;
        float bobAmp = harvesting ? (0.045F + state.chargeLevel * 0.012F) : 0.015F;
        float bob = Mth.sin(state.ageTicks * (harvesting ? 0.095F : 0.04F)) * bobAmp;
        float scale = 0.72F + state.chargeLevel * 0.08F;

        // Hovering precessing volumetric crystal core (crossed perpendicular planes so it never flattens edge-on)
        float coreYaw = state.ageTicks * spinSpeed;
        float coreTilt = Mth.sin(state.ageTicks * 0.05F) * (harvesting ? 9.0F : 2.5F);
        for (int plane = 0; plane < 2; plane++) {
            poseStack.pushPose();
            poseStack.translate(0.5, baseY + bob, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(coreYaw + plane * 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(plane == 0 ? coreTilt : -coreTilt));
            poseStack.scale(scale, scale, scale);
            state.coreCrystal.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        // Twin counter-orbiting void shard motes when actively charged
        if (!state.orbitShard.isEmpty()) {
            float radius = 0.28F + state.chargeLevel * 0.03F;
            float orbitAngle = -state.ageTicks * (0.065F + state.chargeLevel * 0.022F);
            for (int i = 0; i < 2; i++) {
                float a = orbitAngle + i * Mth.PI;
                float ox = Mth.cos(a) * radius;
                float oz = Mth.sin(a) * radius;
                float oy = Mth.sin(state.ageTicks * 0.14F + i * Mth.PI) * 0.04F;

                poseStack.pushPose();
                poseStack.translate(0.5 + ox, baseY + 0.04F + oy, 0.5 + oz);
                poseStack.mulPose(Axis.YP.rotationDegrees(-state.ageTicks * (spinSpeed * 1.4F) + i * 180.0F));
                poseStack.scale(0.36F, 0.36F, 0.36F);
                state.orbitShard.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
        }
    }

    public static final class PrismRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState coreCrystal = new ItemStackRenderState();
        public final ItemStackRenderState orbitShard = new ItemStackRenderState();
        public float ageTicks;
        public int openFaces;
        public int chargeLevel;
        public boolean autoCharge;
    }
}
