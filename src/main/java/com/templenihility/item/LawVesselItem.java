package com.templenihility.item;

import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModParticles;
import com.templenihility.init.ModSounds;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Fourfold Law Vessel ("四律拓胚"): Temple-of-Nihility native imprint vessel.
 * Right-click inside any active Void Stasis field suspending at least one frozen entity
 * or projectile (costs 40 Void Power) to capture a Zero-State Imprint ("零界残印") directly,
 * or Sneak + Right-Click a Tier III Zeroing Altar for a 4-stage stripping ritual (60 VP).
 */
public class LawVesselItem extends NihilityTooltipItem {
    public LawVesselItem(Properties properties) {
        super(properties, true, "tooltip.templenihility.compressed_matter_matrix", NihilityAspect.VOID);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            PlayerWeaponActions.notifyClientSkillStart(player, hand, "ARTIFACT_CAST");
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        VoidStasisPolicy.StasisImprintResult result = VoidStasisManager.tryStasisImprint(serverLevel, player);
        switch (result) {
            case SUCCESS -> {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                ItemStack imprint = new ItemStack(ModItems.NIHILITY_SINGULARITY.get());
                if (!player.getInventory().add(imprint)) {
                    player.drop(imprint, false);
                }
                player.getCooldowns().addCooldown(stack, 20);
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.ALTAR_STRIPPING_COMPLETE.get(), SoundSource.PLAYERS, 0.85F, 1.25F);
                NihilityNetwork.broadcastLineVfx(serverLevel, LineVfxPayload.KIND_ZERO_EXECUTE,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    player.getX(), player.getY() + 1.0, player.getZ(), 1.65F, 22, (byte) 0);
                NihilityNetwork.broadcastLineVfx(serverLevel, LineVfxPayload.KIND_STASIS_RELEASE,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    player.getX(), player.getY() + 1.0, player.getZ(), 1.35F, 16, (byte) 0);
                player.sendOverlayMessage(Component.translatable("message.templenihility.stasis_imprint_success"));
                return InteractionResult.SUCCESS;
            }
            case NOT_IN_STASIS -> {
                player.sendOverlayMessage(Component.translatable("message.templenihility.stasis_imprint_need_field"));
                return InteractionResult.FAIL;
            }
            case NO_FROZEN_ENTITY -> {
                player.sendOverlayMessage(Component.translatable("message.templenihility.stasis_imprint_need_target"));
                return InteractionResult.FAIL;
            }
            case INSUFFICIENT_ENERGY -> {
                player.sendOverlayMessage(Component.translatable(
                    "message.templenihility.stasis_imprint_need_energy",
                    VoidStasisPolicy.STASIS_IMPRINT_ENERGY_COST));
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }
}
