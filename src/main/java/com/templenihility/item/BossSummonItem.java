package com.templenihility.item;

import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.entity.BossProgressionPolicy;
import com.templenihility.entity.NihilityCreature;
import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.NihilitySaint;
import com.templenihility.init.ModEntities;
import com.templenihility.init.ModParticles;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.stasis.VoidStasisManager;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Repeatable survival boss summoning sigil for T4 Grand Envoy (Envoy's Edict)
 * and T5 Nihility Saint (Covenant of the Saint).
 */
public class BossSummonItem extends Item {
    public enum TargetBoss {
        GRAND_ENVOY(false, "tooltip.templenihility.envoy_edict",
            "message.templenihility.envoy_edict_summoned",
            "message.templenihility.envoy_edict_already_present"),
        NIHILITY_SAINT(true, "tooltip.templenihility.saint_covenant",
            "message.templenihility.saint_covenant_summoned",
            "message.templenihility.saint_covenant_already_present");

        final boolean saint;
        final String tooltipKey;
        final String summonedKey;
        final String duplicateKey;

        TargetBoss(boolean saint, String tooltipKey, String summonedKey, String duplicateKey) {
            this.saint = saint;
            this.tooltipKey = tooltipKey;
            this.summonedKey = summonedKey;
            this.duplicateKey = duplicateKey;
        }
    }

    private final TargetBoss targetBoss;

    public BossSummonItem(TargetBoss targetBoss, Item.Properties properties) {
        super(properties);
        this.targetBoss = targetBoss;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        NihilityAspect aspect = targetBoss.saint ? NihilityAspect.NIHILITY : NihilityAspect.VOID;
        tooltip.accept(aspect.line());
        tooltip.accept(Component.translatable(targetBoss.tooltipKey).withStyle(aspect.detailStyle()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        double checkRadius = BossProgressionPolicy.duplicateCheckRadius(targetBoss.saint);
        AABB bounds = player.getBoundingBox().inflate(checkRadius);
        boolean alreadyPresent = targetBoss.saint
            ? !serverLevel.getEntitiesOfClass(NihilitySaint.class, bounds, NihilitySaint::isAlive).isEmpty()
            : !serverLevel.getEntitiesOfClass(NihilityGrandEnvoy.class, bounds, NihilityGrandEnvoy::isAlive).isEmpty();
        if (alreadyPresent) {
            player.sendOverlayMessage(Component.translatable(targetBoss.duplicateKey));
            return InteractionResult.FAIL;
        }

        Vec3 lookHoriz = new Vec3(player.getLookAngle().x, 0.0, player.getLookAngle().z);
        if (lookHoriz.lengthSqr() < 1.0E-4) {
            lookHoriz = new Vec3(0.0, 0.0, 1.0);
        } else {
            lookHoriz = lookHoriz.normalize();
        }
        Vec3 rawPos = player.position().add(lookHoriz.scale(BossProgressionPolicy.SUMMON_FORWARD_DISTANCE));
        BlockPos safePos = findSafeSpawnPos(serverLevel, BlockPos.containing(rawPos.x, player.getY(), rawPos.z));
        Vec3 spawnCenter = Vec3.atBottomCenterOf(safePos);

        NihilityCreature boss = targetBoss.saint
            ? ModEntities.NIHILITY_SAINT.get().create(serverLevel, EntitySpawnReason.EVENT)
            : ModEntities.NIHILITY_GRAND_ENVOY.get().create(serverLevel, EntitySpawnReason.EVENT);
        if (boss == null) {
            return InteractionResult.FAIL;
        }

        float yaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - spawnCenter.z, player.getX() - spawnCenter.x)) - 90.0);
        boss.setPos(spawnCenter.x, spawnCenter.y, spawnCenter.z);
        boss.setYRot(yaw);
        boss.setYHeadRot(yaw);
        boss.setYBodyRot(yaw);
        boss.setHomeTo(safePos, targetBoss.saint ? 24 : 18);
        boss.setPersistenceRequired();
        serverLevel.addFreshEntity(boss);
        boss.becomeHostileImmediately(player);

        byte domeKind = targetBoss.saint ? SpatialDistortionPolicy.KIND_COLLAPSE : SpatialDistortionPolicy.KIND_DOMAIN;
        VoidStasisManager.addTimedZone(
            serverLevel,
            spawnCenter.add(0.0, 1.2, 0.0),
            BossProgressionPolicy.summonDomeRadius(targetBoss.saint),
            BossProgressionPolicy.summonDomeTicks(targetBoss.saint),
            domeKind
        );
        serverLevel.sendParticles(ModParticles.ZERO_SIGIL.get(),
            spawnCenter.x, spawnCenter.y + 1.4, spawnCenter.z, 8, 0.8, 0.6, 0.8, 0.0);
        serverLevel.sendParticles(ModParticles.NIHILITY_RIPPLE.get(),
            spawnCenter.x, spawnCenter.y + 0.6, spawnCenter.z, 6, 0.9, 0.3, 0.9, 0.02);
        serverLevel.playSound(null, spawnCenter.x, spawnCenter.y, spawnCenter.z,
            targetBoss.saint ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.RESPAWN_ANCHOR_SET_SPAWN,
            SoundSource.HOSTILE, 1.15F, targetBoss.saint ? 0.45F : 0.65F);

        if (targetBoss.saint) {
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.SPATIAL_COLLAPSE, 0, "");
        }
        player.sendOverlayMessage(Component.translatable(targetBoss.summonedKey));
        player.getCooldowns().addCooldown(stack, 60);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    private static BlockPos findSafeSpawnPos(ServerLevel level, BlockPos base) {
        for (int dy = 0; dy <= 4; dy++) {
            BlockPos up = base.above(dy);
            if (level.getBlockState(up).getCollisionShape(level, up).isEmpty()
                && level.getBlockState(up.above()).getCollisionShape(level, up.above()).isEmpty()) {
                return up;
            }
        }
        return base.above();
    }
}
