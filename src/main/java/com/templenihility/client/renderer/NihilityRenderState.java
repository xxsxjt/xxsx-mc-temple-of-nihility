package com.templenihility.client.renderer;

import com.templenihility.action.CreatureActionPolicy.ActionType;
import com.templenihility.action.CreatureActionPolicy.Phase;
import com.templenihility.entity.CreatureDispositionPolicy.Disposition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class NihilityRenderState extends LivingEntityRenderState {
    public int entityId;
    public int tier;
    public float forwardSpeed;
    public float verticalVelocity;
    public float bodyYawRate;
    public Disposition disposition = Disposition.CALM;
    public ActionType action = ActionType.NONE;
    public Phase actionPhase = Phase.IDLE;
    public float actionElapsed;
    public float attackSwing;
    public float hurtProgress;
    public float deathProgress;
    public float hurtSign;
    public boolean alert;
    public int ritualShieldCharges;
    public boolean projectileGuarding;
    public boolean projectileDeflecting;

    // Tier 1 Believer (Focus-Crystal Caster)
    public int believerCastingTicks;
    public int believerPulseTicks;

    // Tier 2 Follower (Heavy Halberd Vanguard)
    public int followerHalberdStance;
    public int followerStanceTicks;

    // Tier 3 Envoy (Spatial Monolith Assassin)
    public boolean envoyMonolithsDeployed;
    public int envoyBackstabTicks;

    // Tier 4 Grand Envoy (Quad-Aegis Commander)
    public int grandEnvoyDeployedShields;
    public int grandEnvoyCommandTicks;
    public boolean grandEnvoyDomainActive;

    // Tier 5 Saint (Floating Armament Sovereign)
    public boolean saintSwordsDeployed;
    public int saintSwordsGuardTicks;
    public int saintWingShieldTicks;
    public int saintWingSalvoTicks;
    public int saintAstrolabeCharge;
    public boolean saintSwordLiberation;
}
