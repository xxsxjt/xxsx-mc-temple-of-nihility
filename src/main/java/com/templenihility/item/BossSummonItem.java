package com.templenihility.item;

import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.blockentity.NihilityAltarBlockEntity;
import com.templenihility.client.SpatialDistortionPolicy;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.energy.VoidPower;
import com.templenihility.entity.BossProgressionPolicy;
import com.templenihility.entity.NihilityCreature;
import com.templenihility.entity.NihilityGrandEnvoy;
import com.templenihility.entity.NihilitySaint;
import com.templenihility.init.ModEntities;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.world.NihilityVisualEffects;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Reusable ritual boss summoner for survival progression.
 * Consumes partial boss-drop / temple offerings (strictly below the boss's drop yield)
 * plus Void Power on every invocation instead of allowing unlimited free summoning.
 */
public class BossSummonItem extends Item {
    public enum TargetBoss {
        GRAND_ENVOY(false,
            "tooltip.templenihility.envoy_edict",
            "tooltip.templenihility.envoy_edict_cost",
            "message.templenihility.envoy_edict_summoned",
            "message.templenihility.envoy_edict_duplicate",
            "message.templenihility.envoy_edict_missing_offering"),
        NIHILITY_SAINT(true,
            "tooltip.templenihility.saint_covenant",
            "tooltip.templenihility.saint_covenant_cost",
            "message.templenihility.saint_covenant_summoned",
            "message.templenihility.saint_covenant_duplicate",
            "message.templenihility.saint_covenant_missing_offering");

        private final boolean saint;
        private final String tooltipKey;
        private final String costTooltipKey;
        private final String summonedKey;
        private final String duplicateKey;
        private final String missingOfferingKey;

        TargetBoss(boolean saint, String tooltipKey, String costTooltipKey,
                   String summonedKey, String duplicateKey, String missingOfferingKey) {
            this.saint = saint;
            this.tooltipKey = tooltipKey;
            this.costTooltipKey = costTooltipKey;
            this.summonedKey = summonedKey;
            this.duplicateKey = duplicateKey;
            this.missingOfferingKey = missingOfferingKey;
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
        BossProgressionPolicy.SummonCost baseCost = BossProgressionPolicy.summonCost(targetBoss.saint, false);
        BossProgressionPolicy.SummonCost altarCost = BossProgressionPolicy.summonCost(targetBoss.saint, true);
        tooltip.accept(aspect.line());
        tooltip.accept(Component.translatable(targetBoss.tooltipKey).withStyle(aspect.detailStyle()));
        if (targetBoss.saint) {
            tooltip.accept(Component.translatable(
                targetBoss.costTooltipKey,
                baseCost.crystals(),
                baseCost.shards(),
                baseCost.catalystCount(),
                baseCost.voidPower(),
                BossProgressionPolicy.ALTAR_RESONANCE_HORIZONTAL_RADIUS,
                altarCost.shards(),
                altarCost.voidPower()
            ).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.accept(Component.translatable(
                targetBoss.costTooltipKey,
                baseCost.crystals(),
                baseCost.shards(),
                baseCost.voidPower(),
                BossProgressionPolicy.ALTAR_RESONANCE_HORIZONTAL_RADIUS,
                altarCost.shards(),
                altarCost.voidPower()
            ).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            PlayerWeaponActions.notifyClientSkillStart(player, hand, "ARTIFACT_CAST");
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

        boolean nearAltar = hasBuiltAltarNearby(serverLevel, player.blockPosition());
        BossProgressionPolicy.SummonCost cost = BossProgressionPolicy.summonCost(targetBoss.saint, nearAltar);
        boolean creative = player.getAbilities().instabuild;
        if (!creative) {
            int crystals = countItem(player.getInventory(), ModItems.NIHILITY_CRYSTAL.get());
            int shards = countItem(player.getInventory(), ModItems.NIHILITY_SHARD.get());
            int catalysts = targetBoss.saint ? countSaintCatalysts(player.getInventory()) : 0;
            if (!BossProgressionPolicy.hasRequiredOfferings(cost, crystals, shards, catalysts)) {
                player.sendOverlayMessage(Component.translatable(targetBoss.missingOfferingKey));
                return InteractionResult.FAIL;
            }
            int effectiveEnergy = VoidPower.effectiveCost(player, cost.voidPower());
            if (!VoidPower.canAfford(player, cost.voidPower())) {
                player.sendOverlayMessage(Component.translatable(
                    "message.templenihility.not_enough_void_power",
                    effectiveEnergy, VoidPower.get(player), VoidPower.getMax(player)));
                return InteractionResult.FAIL;
            }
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
        int prevEnergy = 0;
        if (!creative) {
            prevEnergy = VoidPower.get(player);
            int effectiveEnergy = VoidPower.effectiveCost(player, cost.voidPower());
            if (!VoidPower.tryConsume(player, cost.voidPower())) {
                boss.discard();
                player.sendOverlayMessage(Component.translatable(
                    "message.templenihility.not_enough_void_power",
                    effectiveEnergy, VoidPower.get(player), VoidPower.getMax(player)));
                return InteractionResult.FAIL;
            }
        }
        if (!serverLevel.addFreshEntity(boss)) {
            if (!creative) {
                VoidPower.set(player, prevEnergy);
            }
            boss.discard();
            return InteractionResult.FAIL;
        }
        if (!creative) {
            consumeItem(player.getInventory(), ModItems.NIHILITY_CRYSTAL.get(), cost.crystals());
            consumeItem(player.getInventory(), ModItems.NIHILITY_SHARD.get(), cost.shards());
            if (targetBoss.saint && cost.catalystCount() > 0) {
                consumeSaintCatalyst(player.getInventory(), cost.catalystCount());
            }
            player.getInventory().setChanged();
        }
        boss.becomeHostileImmediately(player);

        byte domeKind = targetBoss.saint ? SpatialDistortionPolicy.KIND_COLLAPSE : SpatialDistortionPolicy.KIND_DOMAIN;
        VoidStasisManager.addTimedZone(
            serverLevel,
            spawnCenter.add(0.0, 1.2, 0.0),
            BossProgressionPolicy.summonDomeRadius(targetBoss.saint),
            BossProgressionPolicy.summonDomeTicks(targetBoss.saint),
            domeKind
        );
        NihilityVisualEffects.bossSummonRitual(serverLevel, spawnCenter, targetBoss.saint);

        serverLevel.playSound(null, spawnCenter.x, spawnCenter.y, spawnCenter.z,
            ModSounds.BOSS_DOMAIN_SHIFT.get(),
            SoundSource.HOSTILE, 1.15F, targetBoss.saint ? 0.85F : 1.05F);
        if (targetBoss.saint) {
            NihilityNetwork.sendCombatFeedback(player, CombatFeedbackPolicy.Kind.SPATIAL_COLLAPSE, 0, "");
        }
        if (nearAltar) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ALTAR_RITUAL_CHIME.get(), SoundSource.BLOCKS, 0.9F, 1.05F);
        }
        player.sendOverlayMessage(Component.translatable(targetBoss.summonedKey));
        player.getCooldowns().addCooldown(stack, 80);
        return InteractionResult.SUCCESS;
    }

    private static int countItem(Inventory inv, Item target) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(target)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static int countSaintCatalysts(Inventory inv) {
        return countItem(inv, ModItems.ORDER_ASTROLABE_CORE.get())
            + countItem(inv, ModItems.SAINT_HEART.get())
            + countItem(inv, ModItems.NIHILITY_CORE.get());
    }

    private static void consumeItem(Inventory inv, Item target, int amount) {
        int remaining = amount;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(target)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }

    private static void consumeSaintCatalyst(Inventory inv, int amount) {
        Item[] priority = {
            ModItems.ORDER_ASTROLABE_CORE.get(),
            ModItems.SAINT_HEART.get(),
            ModItems.NIHILITY_CORE.get()
        };
        int remaining = amount;
        for (Item item : priority) {
            int avail = countItem(inv, item);
            if (avail > 0 && remaining > 0) {
                int take = Math.min(remaining, avail);
                consumeItem(inv, item, take);
                remaining -= take;
            }
        }
    }

    private static boolean hasBuiltAltarNearby(ServerLevel level, BlockPos origin) {
        int r = BossProgressionPolicy.ALTAR_RESONANCE_HORIZONTAL_RADIUS;
        int vr = BossProgressionPolicy.ALTAR_RESONANCE_VERTICAL_RADIUS;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -vr; dy <= vr; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (level.getBlockEntity(p) instanceof NihilityAltarBlockEntity altar
                        && altar.refreshStructure().tier() >= 1) {
                        return true;
                    }
                }
            }
        }
        return false;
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
