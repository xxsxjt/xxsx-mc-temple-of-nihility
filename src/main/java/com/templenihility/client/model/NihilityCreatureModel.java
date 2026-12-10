package com.templenihility.client.model;

import com.templenihility.TempleNihilityMod;
import com.templenihility.action.CreatureActionPolicy.ActionType;
import com.templenihility.action.CreatureActionPolicy.Phase;
import com.templenihility.client.AnimationCurvePolicy;
import com.templenihility.client.renderer.NihilityRenderState;
import java.util.HashMap;
import java.util.Map;
import com.templenihility.entity.CreatureDispositionPolicy.Disposition;
import com.templenihility.entity.NihilityFollower;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class NihilityCreatureModel extends EntityModel<NihilityRenderState> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "nihility_creature"), "main");

    protected final ModelPart head;
    protected final ModelPart hood;
    protected final ModelPart body;
    protected final ModelPart robeSkirt;
    protected final ModelPart cape;
    protected final ModelPart rightArm;
    protected final ModelPart leftArm;
    protected final ModelPart halberd;
    protected final ModelPart rightLeg;
    protected final ModelPart leftLeg;
    protected final ModelPart leftPauldron;
    protected final ModelPart rightPauldron;

    // Tier-specific floating relics, shield pillars, 6 blade-wings, astrolabe halo, twin greatswords
    protected final ModelPart focusOrb;
    protected final ModelPart orbitLeft;
    protected final ModelPart orbitRight;
    protected final ModelPart shield0;
    protected final ModelPart shield1;
    protected final ModelPart shield2;
    protected final ModelPart shield3;
    protected final ModelPart wingUL;
    protected final ModelPart wingUR;
    protected final ModelPart wingML;
    protected final ModelPart wingMR;
    protected final ModelPart wingLL;
    protected final ModelPart wingLR;
    protected final ModelPart haloGroup;
    protected final ModelPart haloOuterL;
    protected final ModelPart haloOuterR;
    protected final ModelPart haloTop;
    protected final ModelPart haloBot;
    protected final ModelPart crownSpire;
    protected final ModelPart outerCollapseRing;
    private final Map<Integer, SmoothedPose> poseCache = new HashMap<>();
    protected final ModelPart envoyOrderRing;
    protected final ModelPart swordLeft;
    protected final ModelPart swordRight;

    public NihilityCreatureModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.hood = this.head.getChild("hood");
        this.body = root.getChild("body");
        this.robeSkirt = this.body.getChild("robe_skirt");
        this.cape = this.body.getChild("cape");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.halberd = this.rightArm.getChild("halberd");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.leftPauldron = root.getChild("left_pauldron");
        this.rightPauldron = root.getChild("right_pauldron");

        this.focusOrb = root.getChild("focus_orb");
        this.orbitLeft = root.getChild("orbit_left");
        this.orbitRight = root.getChild("orbit_right");
        this.shield0 = root.getChild("shield_0");
        this.shield1 = root.getChild("shield_1");
        this.shield2 = root.getChild("shield_2");
        this.shield3 = root.getChild("shield_3");
        this.wingUL = root.getChild("wing_ul");
        this.wingUR = root.getChild("wing_ur");
        this.wingML = root.getChild("wing_ml");
        this.wingMR = root.getChild("wing_mr");
        this.wingLL = root.getChild("wing_ll");
        this.wingLR = root.getChild("wing_lr");
        this.haloGroup = root.getChild("halo_group");
        this.haloOuterL = this.haloGroup.getChild("halo_outer_l");
        this.haloOuterR = this.haloGroup.getChild("halo_outer_r");
        this.haloTop = this.haloGroup.getChild("halo_top");
        this.haloBot = this.haloGroup.getChild("halo_bot");
        this.crownSpire = this.haloGroup.getChild("crown_spire");
        this.outerCollapseRing = this.haloGroup.getChild("outer_collapse_ring");
        this.envoyOrderRing = this.haloGroup.getChild("envoy_order_ring");
        this.swordLeft = root.getChild("sword_left");
        this.swordRight = root.getChild("sword_right");
    }

    public static LayerDefinition createBodyLayer() {
        return createLayer(0.0f);
    }

    public static LayerDefinition createLayer(float inflate) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeDeformation def = new CubeDeformation(inflate);
        CubeDeformation hoodDef = new CubeDeformation(inflate + 0.12f);

        // Head & deeply sculpted architectural cowl + recessed faceless visor brow
        PartDefinition head = root.addOrReplaceChild("head",
            CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0f, -7.0f, -3.0f, 6.0f, 7.0f, 6.0f, def)
                .texOffs(0, 0).addBox(-2.6f, -6.2f, -3.35f, 5.2f, 5.6f, 0.5f, def),
            PartPose.offset(0.0f, 0.5f, 0.0f));
        head.addOrReplaceChild("hood",
            CubeListBuilder.create()
                .texOffs(24, 0).addBox(-3.6f, -7.8f, -3.6f, 7.2f, 8.2f, 7.2f, hoodDef)
                .texOffs(24, 0).addBox(-3.9f, -8.2f, -4.4f, 7.8f, 2.2f, 5.0f, def)
                .texOffs(24, 0).addBox(-2.4f, -9.2f, -3.2f, 4.8f, 1.4f, 6.6f, def)
                .texOffs(24, 0).addBox(-4.0f, -6.2f, -3.9f, 1.0f, 6.4f, 3.2f, def)
                .texOffs(24, 0).addBox(3.0f, -6.2f, -3.9f, 1.0f, 6.4f, 3.2f, def)
                .texOffs(24, 0).addBox(-4.2f, -0.4f, -3.2f, 8.4f, 1.6f, 6.4f, def),
            PartPose.ZERO);

        // Sculpted ceremonial torso + layered mantle sternum + split architectural robe skirt + draped cape
        PartDefinition body = root.addOrReplaceChild("body",
            CubeListBuilder.create()
                .texOffs(0, 16).addBox(-3.2f, 0.0f, -2.1f, 6.4f, 11.0f, 4.2f, def)
                .texOffs(0, 16).addBox(-2.2f, 0.8f, -2.65f, 4.4f, 6.2f, 0.8f, def)
                .texOffs(20, 16).addBox(-3.6f, 8.8f, -2.5f, 7.2f, 2.2f, 5.0f, def),
            PartPose.offset(0.0f, 0.5f, 0.0f));
        body.addOrReplaceChild("robe_skirt",
            CubeListBuilder.create()
                .texOffs(20, 16).addBox(-4.0f, 10.2f, -2.9f, 8.0f, 11.4f, 5.8f, def)
                .texOffs(20, 16).addBox(-2.1f, 10.4f, -3.35f, 4.2f, 10.6f, 0.7f, def)
                .texOffs(20, 16).addBox(-4.45f, 10.4f, -2.2f, 0.8f, 9.6f, 4.4f, def)
                .texOffs(20, 16).addBox(3.65f, 10.4f, -2.2f, 0.8f, 9.6f, 4.4f, def),
            PartPose.ZERO);
        body.addOrReplaceChild("cape",
            CubeListBuilder.create()
                .texOffs(52, 0).addBox(-4.8f, -1.2f, 2.2f, 9.6f, 13.6f, 1.4f, def)
                .texOffs(52, 0).addBox(-3.6f, 11.8f, 2.5f, 7.2f, 4.2f, 1.0f, def),
            PartPose.offsetAndRotation(0.0f, 0.5f, 0.0f, 0.14f, 0.0f, 0.0f));

        // Articulated arms + T2 Follower Sheared Pole-Blade STRICTLY anchored inside right hand fist (ZERO floating!)
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
            CubeListBuilder.create()
                .texOffs(0, 32).addBox(-2.0f, -1.0f, -1.5f, 3.0f, 11.0f, 3.0f, def)
                .texOffs(24, 34).addBox(-2.3f, 4.8f, -1.8f, 3.6f, 4.4f, 3.6f, def),
            PartPose.offset(-4.4f, 1.8f, 0.0f));
        rightArm.addOrReplaceChild("halberd",
            CubeListBuilder.create()
                .texOffs(100, 36).addBox(-0.55f, -14.5f, -0.55f, 1.1f, 22.0f, 1.1f, def)
                .texOffs(100, 36).addBox(-0.85f, -1.6f, -0.85f, 1.7f, 3.2f, 1.7f, def)
                .texOffs(100, 36).addBox(-0.85f, 6.8f, -0.85f, 1.7f, 1.6f, 1.7f, def)
                .texOffs(100, 8).addBox(-0.6f, -19.2f, -0.45f, 1.2f, 4.4f, 0.9f, def)
                .texOffs(100, 8).addBox(-3.6f, -15.6f, -0.4f, 3.1f, 5.8f, 0.8f, def)
                .texOffs(100, 8).addBox(-4.4f, -14.6f, -0.3f, 0.9f, 3.8f, 0.6f, def)
                .texOffs(100, 36).addBox(0.55f, -14.0f, -0.45f, 1.8f, 1.3f, 0.9f, def),
            PartPose.offsetAndRotation(-0.5f, 9.0f, -0.2f, 1.42f, 0.0f, 0.0f));

        root.addOrReplaceChild("left_arm",
            CubeListBuilder.create()
                .texOffs(0, 32).mirror().addBox(-1.0f, -1.0f, -1.5f, 3.0f, 11.0f, 3.0f, def)
                .texOffs(24, 34).mirror().addBox(-1.3f, 4.8f, -1.8f, 3.6f, 4.4f, 3.6f, def),
            PartPose.offset(4.4f, 1.8f, 0.0f));

        // Tucked greave legs beneath the floating robe
        root.addOrReplaceChild("right_leg",
            CubeListBuilder.create().texOffs(12, 32).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 10.0f, 3.0f, def),
            PartPose.offset(-1.7f, 12.0f, 0.0f));
        root.addOrReplaceChild("left_leg",
            CubeListBuilder.create().texOffs(12, 32).mirror().addBox(-1.5f, 0.0f, -1.5f, 3.0f, 10.0f, 3.0f, def),
            PartPose.offset(1.7f, 12.0f, 0.0f));

        // Multi-tiered beveled slate pauldrons (T2, T4, T5)
        root.addOrReplaceChild("left_pauldron",
            CubeListBuilder.create()
                .texOffs(24, 34).addBox(-1.2f, -1.6f, -3.0f, 5.0f, 3.4f, 6.0f, def)
                .texOffs(24, 34).addBox(-0.4f, -2.5f, -2.4f, 4.6f, 1.2f, 4.8f, def),
            PartPose.offsetAndRotation(3.8f, 1.2f, 0.0f, 0.0f, 0.0f, -0.22f));
        root.addOrReplaceChild("right_pauldron",
            CubeListBuilder.create()
                .texOffs(24, 34).mirror().addBox(-3.8f, -1.6f, -3.0f, 5.0f, 3.4f, 6.0f, def)
                .texOffs(24, 34).mirror().addBox(-4.2f, -2.5f, -2.4f, 4.6f, 1.2f, 4.8f, def),
            PartPose.offsetAndRotation(-3.8f, 1.2f, 0.0f, 0.0f, 0.0f, 0.22f));

        // T1 Believer suspended spatial-shard prism
        root.addOrReplaceChild("focus_orb",
            CubeListBuilder.create()
                .texOffs(88, 8).addBox(-1.2f, -2.8f, -1.0f, 2.4f, 5.6f, 2.0f, def)
                .texOffs(88, 0).addBox(-0.6f, -4.4f, -0.5f, 1.2f, 1.2f, 1.0f, def)
                .texOffs(88, 0).addBox(-0.6f, 3.2f, -0.5f, 1.2f, 1.2f, 1.0f, def),
            PartPose.offset(-7.2f, 6.0f, -1.5f));

        // T3 Envoy twin orbiting sheared monolith tablets
        root.addOrReplaceChild("orbit_left",
            CubeListBuilder.create()
                .texOffs(88, 8).addBox(-1.4f, -4.8f, -0.9f, 2.8f, 5.4f, 1.8f, def)
                .texOffs(88, 8).addBox(-1.1f, 1.5f, -0.75f, 2.2f, 3.8f, 1.5f, def),
            PartPose.offset(8.0f, 4.0f, 1.5f));
        root.addOrReplaceChild("orbit_right",
            CubeListBuilder.create()
                .texOffs(88, 8).addBox(-1.4f, -4.8f, -0.9f, 2.8f, 5.4f, 1.8f, def)
                .texOffs(88, 8).addBox(-1.1f, 1.5f, -0.75f, 2.2f, 3.8f, 1.5f, def),
            PartPose.offset(-8.0f, 4.0f, 1.5f));

        // T4 Grand Envoy 4 orbiting sheared stasis obelisk slabs (upper crest + sheared body + anchor tip)
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("shield_" + i,
                CubeListBuilder.create()
                    .texOffs(88, 0).addBox(-1.1f, -6.7f, -0.55f, 2.2f, 1.0f, 1.1f, def)
                    .texOffs(88, 8).addBox(-1.6f, -5.0f, -0.8f, 3.2f, 6.2f, 1.6f, def)
                    .texOffs(88, 8).addBox(-1.2f, 2.1f, -0.65f, 2.4f, 3.2f, 1.3f, def)
                    .texOffs(88, 0).addBox(-0.65f, 5.95f, -0.45f, 1.3f, 1.1f, 0.9f, def),
                PartPose.offset(0.0f, 5.0f, 0.0f));
        }

        // T5 Saint 6 Sculpted Spatial-Shear Monolith Arcs (multi-segment split by crisp spatial-shear air gaps!)
        root.addOrReplaceChild("wing_ul",
            CubeListBuilder.create()
                .texOffs(76, 0).addBox(-0.55f, -8.2f, -1.2f, 1.1f, 9.2f, 2.4f, def)
                .texOffs(76, 0).addBox(0.35f, -15.6f, -1.0f, 1.0f, 6.3f, 2.0f, def)
                .texOffs(88, 0).addBox(0.95f, -19.2f, -0.6f, 0.7f, 2.8f, 1.2f, def),
            PartPose.offset(3.8f, 1.2f, 5.4f));
        root.addOrReplaceChild("wing_ur",
            CubeListBuilder.create()
                .texOffs(76, 0).mirror().addBox(-0.55f, -8.2f, -1.2f, 1.1f, 9.2f, 2.4f, def)
                .texOffs(76, 0).mirror().addBox(-1.35f, -15.6f, -1.0f, 1.0f, 6.3f, 2.0f, def)
                .texOffs(88, 0).mirror().addBox(-1.65f, -19.2f, -0.6f, 0.7f, 2.8f, 1.2f, def),
            PartPose.offset(-3.8f, 1.2f, 5.4f));
        root.addOrReplaceChild("wing_ml",
            CubeListBuilder.create()
                .texOffs(76, 0).addBox(-0.5f, -7.2f, -1.1f, 1.0f, 8.2f, 2.2f, def)
                .texOffs(76, 0).addBox(0.35f, -13.8f, -0.9f, 0.9f, 5.5f, 1.8f, def)
                .texOffs(88, 0).addBox(0.85f, -16.8f, -0.55f, 0.65f, 2.3f, 1.1f, def),
            PartPose.offset(4.2f, 4.6f, 5.7f));
        root.addOrReplaceChild("wing_mr",
            CubeListBuilder.create()
                .texOffs(76, 0).mirror().addBox(-0.5f, -7.2f, -1.1f, 1.0f, 8.2f, 2.2f, def)
                .texOffs(76, 0).mirror().addBox(-1.25f, -13.8f, -0.9f, 0.9f, 5.5f, 1.8f, def)
                .texOffs(88, 0).mirror().addBox(-1.5f, -16.8f, -0.55f, 0.65f, 2.3f, 1.1f, def),
            PartPose.offset(-4.2f, 4.6f, 5.7f));
        root.addOrReplaceChild("wing_ll",
            CubeListBuilder.create()
                .texOffs(76, 0).addBox(-0.45f, -6.2f, -1.0f, 0.9f, 7.0f, 2.0f, def)
                .texOffs(76, 0).addBox(0.3f, -11.6f, -0.8f, 0.8f, 4.4f, 1.6f, def)
                .texOffs(88, 0).addBox(0.75f, -14.2f, -0.5f, 0.6f, 1.9f, 1.0f, def),
            PartPose.offset(3.6f, 8.2f, 6.0f));
        root.addOrReplaceChild("wing_lr",
            CubeListBuilder.create()
                .texOffs(76, 0).mirror().addBox(-0.45f, -6.2f, -1.0f, 0.9f, 7.0f, 2.0f, def)
                .texOffs(76, 0).mirror().addBox(-1.1f, -11.6f, -0.8f, 0.8f, 4.4f, 1.6f, def)
                .texOffs(88, 0).mirror().addBox(-1.35f, -14.2f, -0.5f, 0.6f, 1.9f, 1.0f, def),
            PartPose.offset(-3.6f, 8.2f, 6.0f));

        // T4/T5 Sculpted Octagonal Refraction Ring + Compact Non-Reflective Dark Event-Horizon Core
        PartDefinition halo = root.addOrReplaceChild("halo_group",
            CubeListBuilder.create()
                .texOffs(64, 24).addBox(-1.5f, -1.5f, -0.7f, 3.0f, 3.0f, 1.4f, def),
            PartPose.offset(0.0f, -8.4f, 5.4f));
        halo.addOrReplaceChild("halo_top",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-3.0f, -7.2f, -0.45f, 6.0f, 0.9f, 0.9f, def)
                .texOffs(88, 0).addBox(3.4f, -6.4f, -0.4f, 2.4f, 0.85f, 0.8f, def)
                .texOffs(88, 0).addBox(-5.8f, -6.4f, -0.4f, 2.4f, 0.85f, 0.8f, def),
            PartPose.ZERO);
        halo.addOrReplaceChild("halo_bot",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-3.0f, 6.3f, -0.45f, 6.0f, 0.9f, 0.9f, def)
                .texOffs(88, 0).addBox(3.4f, 5.55f, -0.4f, 2.4f, 0.85f, 0.8f, def)
                .texOffs(88, 0).addBox(-5.8f, 5.55f, -0.4f, 2.4f, 0.85f, 0.8f, def),
            PartPose.ZERO);
        halo.addOrReplaceChild("halo_outer_l",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-3.2f, -0.45f, -0.45f, 6.4f, 0.9f, 0.9f, def),
            PartPose.offsetAndRotation(6.6f, 0.0f, 0.0f, 0.0f, 0.0f, Mth.HALF_PI));
        halo.addOrReplaceChild("halo_outer_r",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-3.2f, -0.45f, -0.45f, 6.4f, 0.9f, 0.9f, def),
            PartPose.offsetAndRotation(-6.6f, 0.0f, 0.0f, 0.0f, 0.0f, Mth.HALF_PI));
        // T5 Sovereign 3-tiered sheared void crown spire (central monolith + flanking prongs + floating apex)
        halo.addOrReplaceChild("crown_spire",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-0.55f, -12.4f, -0.45f, 1.1f, 4.0f, 0.9f, def)
                .texOffs(88, 0).addBox(-2.25f, -10.8f, -0.4f, 0.75f, 2.6f, 0.8f, def)
                .texOffs(88, 0).addBox(1.50f, -10.8f, -0.4f, 0.75f, 2.6f, 0.8f, def)
                .texOffs(64, 24).addBox(-0.6f, -14.2f, -0.45f, 1.2f, 1.1f, 0.9f, def),
            PartPose.offset(0.0f, -0.4f, 0.0f));
        // T4 Grand Envoy Order Astrolabe Command Ring (counter-tilted cardinal compass frame)
        halo.addOrReplaceChild("envoy_order_ring",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-3.6f, -9.2f, -0.4f, 7.2f, 0.7f, 0.8f, def)
                .texOffs(88, 0).addBox(-9.2f, -3.2f, -0.4f, 0.7f, 6.4f, 0.8f, def)
                .texOffs(88, 0).addBox(8.5f, -3.2f, -0.4f, 0.7f, 6.4f, 0.8f, def)
                .texOffs(64, 24).addBox(-0.55f, -11.1f, -0.45f, 1.1f, 1.3f, 0.9f, def)
                .texOffs(64, 24).addBox(-10.8f, -0.55f, -0.45f, 1.1f, 1.1f, 0.9f, def)
                .texOffs(64, 24).addBox(9.7f, -0.55f, -0.45f, 1.1f, 1.1f, 0.9f, def),
            PartPose.ZERO);
        // Phase 2 Spatial Collapse: counter-rotating outer colorless refraction ring
        halo.addOrReplaceChild("outer_collapse_ring",
            CubeListBuilder.create()
                .texOffs(88, 0).addBox(-4.2f, -11.2f, -0.4f, 8.4f, 0.75f, 0.8f, def)
                .texOffs(88, 0).addBox(-4.2f, 10.45f, -0.4f, 8.4f, 0.75f, 0.8f, def)
                .texOffs(88, 0).addBox(-11.2f, -4.2f, -0.4f, 0.75f, 8.4f, 0.8f, def)
                .texOffs(88, 0).addBox(10.45f, -4.2f, -0.4f, 0.75f, 8.4f, 0.8f, def)
                .texOffs(64, 24).addBox(-8.6f, -8.6f, -0.45f, 2.2f, 2.2f, 0.9f, def)
                .texOffs(64, 24).addBox(6.4f, -8.6f, -0.45f, 2.2f, 2.2f, 0.9f, def)
                .texOffs(64, 24).addBox(-8.6f, 6.4f, -0.45f, 2.2f, 2.2f, 0.9f, def)
                .texOffs(64, 24).addBox(6.4f, 6.4f, -0.45f, 2.2f, 2.2f, 0.9f, def),
            PartPose.ZERO);

        // T5 Saint Twin Hovering Sheared Monolith Greatblades
        root.addOrReplaceChild("sword_left",
            CubeListBuilder.create()
                .texOffs(100, 36).addBox(-0.55f, 4.0f, -0.55f, 1.1f, 4.8f, 1.1f, def)
                .texOffs(100, 36).addBox(-2.6f, 2.8f, -0.7f, 5.2f, 1.2f, 1.4f, def)
                .texOffs(100, 8).addBox(-1.15f, -10.8f, -0.45f, 2.3f, 13.6f, 0.9f, def)
                .texOffs(100, 8).addBox(-0.85f, -16.8f, -0.38f, 1.7f, 4.8f, 0.76f, def),
            PartPose.offset(14.5f, 2.0f, 2.8f));
        root.addOrReplaceChild("sword_right",
            CubeListBuilder.create()
                .texOffs(100, 36).addBox(-0.55f, 4.0f, -0.55f, 1.1f, 4.8f, 1.1f, def)
                .texOffs(100, 36).addBox(-2.6f, 2.8f, -0.7f, 5.2f, 1.2f, 1.4f, def)
                .texOffs(100, 8).mirror().addBox(-1.15f, -10.8f, -0.45f, 2.3f, 13.6f, 0.9f, def)
                .texOffs(100, 8).mirror().addBox(-0.85f, -16.8f, -0.38f, 1.7f, 4.8f, 0.76f, def),
            PartPose.offset(-14.5f, 2.0f, 2.8f));

        return LayerDefinition.create(mesh, 128, 64);
    }

    private static float easeOutExpo(float t) {
        float x = Mth.clamp(t, 0.0f, 1.0f);
        return x >= 1.0f ? 1.0f : 1.0f - (float) Math.pow(2.0, -9.0 * x);
    }

    @Override
    public void setupAnim(NihilityRenderState state) {
        super.setupAnim(state);
        int tier = Math.max(1, Math.min(5, state.tier));
        float age = state.ageInTicks;
        float walk = state.walkAnimationPos;
        float speed = Math.min(state.walkAnimationSpeed, 1.0f);

        // Tier-exclusive silhouette toggles
        this.hood.visible = true;
        this.robeSkirt.visible = true;
        this.cape.visible = tier >= 3;
        this.leftPauldron.visible = tier == 2 || tier >= 4;
        this.rightPauldron.visible = tier == 2 || tier >= 4;
        this.focusOrb.visible = tier == 1;
        this.halberd.visible = tier == 2;
        boolean envoyMonolithsDocked = tier == 3 && !state.envoyMonolithsDeployed;
        this.orbitLeft.visible = envoyMonolithsDocked;
        this.orbitRight.visible = envoyMonolithsDocked;

        boolean showShields = tier == 4;
        int dockedShields = Math.max(0, 4 - state.grandEnvoyDeployedShields);
        this.shield0.visible = showShields && dockedShields >= 1;
        this.shield1.visible = showShields && dockedShields >= 2;
        this.shield2.visible = showShields && dockedShields >= 3;
        this.shield3.visible = showShields && dockedShields >= 4;

        boolean isSaint = tier >= 5;
        this.wingUL.visible = isSaint;
        this.wingUR.visible = isSaint;
        this.wingML.visible = isSaint;
        this.wingMR.visible = isSaint;
        this.wingLL.visible = isSaint;
        this.wingLR.visible = isSaint;
        boolean saintSwordsDocked = isSaint && !state.saintSwordsDeployed;
        this.swordLeft.visible = saintSwordsDocked;
        this.swordRight.visible = saintSwordsDocked;

        this.haloGroup.visible = tier >= 4;
        this.haloBot.visible = isSaint;
        this.crownSpire.visible = isSaint;
        this.envoyOrderRing.visible = tier == 4;
        this.outerCollapseRing.visible = isSaint && (state.saintSwordLiberation || state.saintAstrolabeCharge >= 4);

        // Clean baseline reset
        float hover = isSaint
            ? Mth.sin(age * 0.085f) * (state.saintSwordLiberation ? 1.15f : 0.85f) - (state.saintSwordLiberation ? 1.4f : 0.6f)
            : (tier >= 3 ? Mth.sin(age * 0.09f) * 0.55f : Mth.sin(age * 0.08f) * 0.18f);
        this.head.y = 0.5f + hover;
        this.body.y = 0.5f + hover;
        this.rightArm.y = 1.8f + hover;
        this.leftArm.y = 1.8f + hover;
        this.leftPauldron.y = 1.2f + hover;
        this.rightPauldron.y = 1.2f + hover;

        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.zRot = Mth.sin(age * 0.05f) * 0.03f;

        this.body.xRot = Mth.sin(age * 0.045f) * 0.03f;
        this.body.yRot = 0.0f;
        this.body.zRot = 0.0f;
        this.cape.xRot = 0.18f + speed * 0.35f + Mth.sin(age * 0.11f) * 0.08f;
        this.robeSkirt.xRot = speed * 0.18f + Mth.sin(age * 0.08f) * 0.04f;
        this.halberd.xRot = 0.0f;
        this.halberd.yRot = 0.0f;
        this.halberd.zRot = 0.0f;

        if (tier >= 3) {
            // Tiers 3..5 (Envoy / Grand Envoy / Saint): True aerial levitation — tucked drifting legs, flowing cape, zero villager walking!
            float legDrift = Mth.sin(age * 0.08f) * 0.09f;
            this.rightLeg.y = 12.2f + hover * 0.65f;
            this.leftLeg.y = 12.2f + hover * 0.65f;
            this.rightLeg.xRot = (tier == 3 ? 0.32f : 0.24f) + speed * 0.36f + legDrift;
            this.leftLeg.xRot = (tier == 3 ? 0.46f : 0.38f) + speed * 0.40f - legDrift;
            this.rightLeg.zRot = 0.06f;
            this.leftLeg.zRot = -0.06f;
            this.body.xRot = (tier == 3 ? 0.14f : 0.07f) + speed * 0.22f + Mth.sin(age * 0.055f) * 0.04f;
            this.cape.xRot = 0.42f + speed * 0.55f + Mth.sin(age * 0.13f) * 0.14f;
            this.robeSkirt.xRot = 0.26f + speed * 0.32f + Mth.sin(age * 0.10f) * 0.08f;
            this.rightArm.xRot = -0.34f + Mth.sin(age * 0.09f) * 0.09f;
            this.leftArm.xRot = -0.34f - Mth.sin(age * 0.09f) * 0.09f;
            this.rightArm.yRot = 0.0f;
            this.leftArm.yRot = 0.0f;
            this.rightArm.zRot = (isSaint ? 0.30f : 0.22f) + Mth.sin(age * 0.08f) * 0.07f;
            this.leftArm.zRot = -(isSaint ? 0.30f : 0.22f) - Mth.sin(age * 0.08f) * 0.07f;
        } else if (tier == 2) {
            // Tier 2 Follower: Grounded heavy armored halberd vanguard — powerful wide stride & couched polearm stance!
            this.rightLeg.y = 12.0f;
            this.leftLeg.y = 12.0f;
            this.rightLeg.zRot = 0.05f;
            this.leftLeg.zRot = -0.05f;
            this.rightLeg.xRot = Mth.cos(walk * 0.6662f) * 0.72f * speed;
            this.leftLeg.xRot = Mth.cos(walk * 0.6662f + Mth.PI) * 0.72f * speed;
            this.body.xRot = 0.08f + speed * 0.14f;
            this.rightArm.xRot = -0.62f + Mth.cos(walk * 0.6662f + Mth.PI) * speed * 0.28f;
            this.rightArm.yRot = -0.20f;
            this.rightArm.zRot = 0.14f;
            this.leftArm.xRot = -0.45f + Mth.cos(walk * 0.6662f) * speed * 0.32f;
            this.leftArm.yRot = 0.22f;
            this.leftArm.zRot = -0.14f;
        } else {
            // Tier 1 Believer: Light robe-gliding crystal caster — graceful reduced leg swing & conducting hand!
            this.rightLeg.y = 12.0f;
            this.leftLeg.y = 12.0f;
            this.rightLeg.zRot = 0.0f;
            this.leftLeg.zRot = 0.0f;
            this.rightLeg.xRot = Mth.cos(walk * 0.6662f) * 0.28f * speed + 0.08f;
            this.leftLeg.xRot = Mth.cos(walk * 0.6662f + Mth.PI) * 0.28f * speed + 0.08f;
            this.rightArm.xRot = -0.48f + Mth.sin(age * 0.11f) * 0.08f;
            this.rightArm.yRot = 0.14f;
            this.rightArm.zRot = 0.12f;
            this.leftArm.xRot = -0.35f;
            this.leftArm.yRot = -0.22f;
            this.leftArm.zRot = -0.10f;
        }

        // T1 Focus Crystal baseline orbit (resets cleanly every frame)
        this.focusOrb.x = -7.2f + Mth.cos(age * 0.10f) * 0.9f;
        this.focusOrb.y = 5.2f + Mth.sin(age * 0.14f) * 1.1f;
        this.focusOrb.z = -1.5f + Mth.sin(age * 0.10f) * 0.9f;
        this.focusOrb.xRot = 0.0f;
        this.focusOrb.yRot = age * 0.11f;
        this.focusOrb.zRot = 0.25f;

        // T3 Envoy twin orbiting runic tablets
        float orbPhase = age * 0.085f;
        this.orbitLeft.x = 7.6f + Mth.cos(orbPhase) * 1.2f;
        this.orbitLeft.y = 4.5f + hover + Mth.sin(orbPhase * 1.3f) * 1.6f;
        this.orbitLeft.z = 1.5f;
        this.orbitLeft.xRot = 0.0f;
        this.orbitLeft.yRot = orbPhase * 1.4f;
        this.orbitLeft.zRot = 0.14f;
        this.orbitRight.x = -7.6f - Mth.cos(orbPhase) * 1.2f;
        this.orbitRight.y = 4.5f + hover - Mth.sin(orbPhase * 1.3f) * 1.6f;
        this.orbitRight.z = 1.5f;
        this.orbitRight.xRot = 0.0f;
        this.orbitRight.yRot = -orbPhase * 1.4f;
        this.orbitRight.zRot = -0.14f;

        // T4 Grand Envoy 4 orbiting Aegis Shield Pillars (expand wide in Domain, tighten in Ritual Shield!)
        float shieldSpeed = state.grandEnvoyDomainActive ? 0.115f : (state.ritualShieldCharges > 0 ? 0.095f : 0.055f);
        float shieldRadius = state.grandEnvoyDomainActive ? 14.8f : (state.ritualShieldCharges > 0 ? 10.6f : 9.8f);
        ModelPart[] shields = { this.shield0, this.shield1, this.shield2, this.shield3 };
        for (int i = 0; i < 4; i++) {
            float a = age * shieldSpeed + i * Mth.HALF_PI;
            shields[i].x = Mth.cos(a) * shieldRadius;
            shields[i].z = Mth.sin(a) * shieldRadius;
            shields[i].y = 4.5f + hover + Mth.sin(age * 0.11f + i * 1.4f) * 1.3f;
            shields[i].yRot = -a + Mth.HALF_PI;
            shields[i].xRot = 0.1f * Mth.sin(age * 0.09f + i);
        }

        // T4/T5 Celestial Astrolabe Halo — spin & overhead crown tilt reflect Domain/Shields (T4) & Astrolabe/Liberation (T5)
        float envoyHaloRate = state.grandEnvoyDomainActive ? 0.135f : (state.ritualShieldCharges > 0 ? 0.085f : 0.036f);
        float saintHaloRate = 0.048f + state.saintAstrolabeCharge * 0.045f + (state.saintSwordLiberation ? 0.06f : 0.0f);
        this.haloGroup.y = -8.4f + hover - (isSaint && state.saintSwordLiberation ? 1.8f : (isSaint ? state.saintAstrolabeCharge * 0.20f : (state.grandEnvoyDomainActive ? 0.9f : 0.0f)));
        this.haloGroup.zRot = age * (isSaint ? saintHaloRate : envoyHaloRate);
        this.haloGroup.xRot = isSaint && state.saintSwordLiberation
            ? 0.48f + 0.08f * Mth.sin(age * 0.09f)
            : (isSaint ? 0.10f + state.saintAstrolabeCharge * 0.04f + 0.06f * Mth.sin(age * 0.06f)
                : (state.grandEnvoyDomainActive ? 0.26f : 0.08f) + 0.06f * Mth.sin(age * 0.06f));
        this.crownSpire.zRot = -this.haloGroup.zRot; // Keeps spire vertical!
        this.crownSpire.y = -1.0f + Mth.sin(age * 0.12f) * 0.45f;
        if (this.envoyOrderRing.visible) {
            // T4 Commander counter-rotating astrolabe compass frame
            this.envoyOrderRing.zRot = -this.haloGroup.zRot * 1.55f;
            this.envoyOrderRing.xRot = (state.grandEnvoyDomainActive ? 0.34f : 0.18f) + 0.07f * Mth.sin(age * 0.08f);
            this.envoyOrderRing.yRot = 0.22f * Mth.cos(age * 0.06f);
        }
        if (this.outerCollapseRing.visible) {
            // Counter-rotate smoothly against inner octagonal ring; intensifies from Astrolabe >= 4 into Phase 2 Liberation
            float ringMult = state.saintSwordLiberation ? 1.95f : 1.25f;
            this.outerCollapseRing.zRot = -this.haloGroup.zRot * ringMult;
            this.outerCollapseRing.xRot = (state.saintSwordLiberation ? 0.32f : 0.16f) + 0.10f * Mth.sin(age * 0.08f);
            this.outerCollapseRing.yRot = (state.saintSwordLiberation ? 0.22f : 0.12f) * Mth.cos(age * 0.07f);
        }

        // T5 Saint 6 Seraphic Blade-Wings baseline
        float wingBreath = Mth.sin(age * 0.1f) * 0.09f;
        float wingSpread = state.saintSwordLiberation ? 1.24f : 1.0f;
        float wingSweepBack = state.saintSwordLiberation ? 0.16f : 0.28f;
        float wingYawFold = 0.0f;
        float wingZShift = 0.0f;

        // T5 Saint Twin Hovering Void Greatswords baseline (tighter, aggressive forward cant in Sword Liberation)
        float swordOrbitX = state.saintSwordLiberation ? 12.2f : 14.5f;
        float swordOrbitZ = state.saintSwordLiberation ? -1.4f : 2.8f;
        float swordForwardPitch = state.saintSwordLiberation ? 0.42f : 0.08f;
        this.swordLeft.x = swordOrbitX + Mth.sin(age * 0.07f) * 0.85f;
        this.swordLeft.y = 3.2f + hover + Mth.sin(age * 0.12f) * 1.15f;
        this.swordLeft.z = swordOrbitZ;
        this.swordLeft.xRot = swordForwardPitch + Mth.sin(age * 0.08f) * 0.07f;
        this.swordLeft.yRot = -0.22f;
        this.swordLeft.zRot = state.saintSwordLiberation ? 0.36f : 0.26f;

        this.swordRight.x = -swordOrbitX - Mth.sin(age * 0.07f) * 0.85f;
        this.swordRight.y = 3.2f + hover + Mth.cos(age * 0.12f) * 1.15f;
        this.swordRight.z = swordOrbitZ;
        this.swordRight.xRot = swordForwardPitch + Mth.cos(age * 0.08f) * 0.07f;
        this.swordRight.yRot = 0.22f;
        this.swordRight.zRot = state.saintSwordLiberation ? -0.36f : -0.26f;

        // Disposition stances
        if (state.disposition == Disposition.TRADING) {
            this.rightArm.xRot = -0.58f;
            this.leftArm.xRot = -0.58f;
            this.rightArm.yRot = 0.25f;
            this.leftArm.yRot = -0.25f;
        } else if (state.disposition == Disposition.ALERT) {
            this.body.xRot -= 0.08f;
            this.rightArm.xRot = -0.85f;
            this.leftArm.xRot = -0.85f;
        } else if (state.disposition == Disposition.CHALLENGE) {
            wingSpread = 1.28f;
            this.haloGroup.zRot = age * 0.11f;
            this.crownSpire.zRot = -this.haloGroup.zRot;
            this.rightArm.xRot = -1.25f;
            this.leftArm.xRot = -1.25f;
            this.rightArm.zRot = 0.55f;
            this.leftArm.zRot = -0.55f;
        } else if (state.disposition == Disposition.HOSTILE) {
            wingSpread = 1.18f;
            this.body.xRot -= 0.12f;
            this.rightArm.xRot = -1.05f + Mth.sin(age * 0.22f) * 0.14f;
            this.leftArm.xRot = -0.95f - Mth.sin(age * 0.22f) * 0.14f;
        }

        // Expressive Tier-Specific Melee Swing Choreography (4-phase anticipation -> expo strike -> hold -> follow-through)
        if (state.attackSwing > 0.001f) {
            float swingSin = AnimationCurvePolicy.combatSwingEnvelope(state.attackSwing);
            float follow = AnimationCurvePolicy.easeOutExpo(Mth.clamp((state.attackSwing - 0.16f) / 0.56f, 0.0f, 1.0f))
                * (1.0f - AnimationCurvePolicy.easeInOutCubic(Mth.clamp((state.attackSwing - 0.58f) / 0.42f, 0.0f, 1.0f)));
            this.body.yRot += swingSin * 0.42f;
            this.body.xRot += swingSin * 0.16f;
            if (tier == 1) {
                this.rightArm.xRot = -1.65f * swingSin - 0.35f;
                this.rightArm.yRot = -0.45f * follow;
                this.leftArm.xRot = -1.1f * swingSin;
                this.focusOrb.z -= 4.2f * swingSin;
                this.focusOrb.y -= 2.0f * swingSin;
            } else if (tier == 2) {
                // Full heavy Halberd overhead diagonal cleave!
                this.rightArm.xRot = -2.15f + 2.45f * follow;
                this.rightArm.yRot = -0.58f * swingSin;
                this.rightArm.zRot = 0.25f * swingSin;
                this.leftArm.xRot = -1.25f * swingSin;
            } else if (tier == 3) {
                // Twin runic monolith pincer lunge!
                this.rightArm.xRot = -1.45f * swingSin;
                this.leftArm.xRot = -1.45f * swingSin;
                this.orbitLeft.z -= 7.5f * swingSin;
                this.orbitRight.z -= 7.5f * swingSin;
                this.orbitLeft.xRot += 0.95f * swingSin;
                this.orbitRight.xRot += 0.95f * swingSin;
            } else if (tier == 4) {
                // Grand Envoy 4-shield slam outward + forward!
                this.rightArm.xRot = -1.55f * swingSin;
                this.leftArm.xRot = -1.55f * swingSin;
                for (int i = 0; i < 4; i++) {
                    shields[i].z -= 4.0f * swingSin;
                    shields[i].xRot += 0.65f * swingSin;
                }
            } else {
                // Saint twin greatswords scissor cross-cleave!
                this.rightArm.xRot = -1.75f * swingSin;
                this.leftArm.xRot = -1.75f * swingSin;
                wingSpread += 0.35f * swingSin;
                this.swordLeft.z -= 10.5f * swingSin;
                this.swordRight.z -= 10.5f * swingSin;
                this.swordLeft.xRot = 1.45f * swingSin;
                this.swordRight.xRot = 1.45f * swingSin;
                this.swordLeft.zRot = 0.95f * follow;
                this.swordRight.zRot = -0.95f * follow;
            }
        }

        // Reactive Projectile Guard (T2) & Deflect (T3)
        if (state.projectileGuarding && tier == 2) {
            this.rightArm.xRot = -1.18f;
            this.rightArm.yRot = 0.72f;
            this.rightArm.zRot = -0.52f;
            this.leftArm.xRot = -0.92f;
        }
        if (state.projectileDeflecting && tier == 3) {
            this.rightArm.xRot = -1.45f;
            this.leftArm.xRot = -1.45f;
            this.rightArm.zRot = 0.55f;
            this.leftArm.zRot = -0.55f;
            this.orbitLeft.x = 3.2f; this.orbitLeft.z = -7.2f; this.orbitLeft.zRot = 0.72f;
            this.orbitRight.x = -3.2f; this.orbitRight.z = -7.2f; this.orbitRight.zRot = -0.72f;
        }

        // Action Choreography (Snappy Anticipation -> Explosive Strike -> Elastic Recovery)
        float windup = state.action != ActionType.NONE && state.action.windupTicks() > 0
            ? Mth.clamp(state.actionElapsed / state.action.windupTicks(), 0.0f, 1.0f)
            : 0.0f;
        float snap = state.actionPhase == Phase.ACTIVE ? 1.0f
            : state.actionPhase == Phase.RECOVERY
                ? Math.max(0.0f, 1.0f - (state.actionElapsed - state.action.windupTicks()) / Math.max(1.0f, state.action.totalTicks() - state.action.windupTicks()))
                : 0.0f;
        float snapEase = easeOutExpo(snap);

        if (state.action == ActionType.FOLLOWER_INTERCEPT) {
            if (state.actionPhase == Phase.WINDUP) {
                this.body.yRot = -0.45f * windup;
                this.rightArm.xRot = -1.95f * windup - 0.35f;
                this.rightArm.zRot = 0.35f * windup;
            } else {
                this.body.xRot = 0.32f * snapEase;
                this.body.yRot = 0.55f * snapEase;
                this.rightArm.xRot = -0.15f + 1.15f * snapEase;
                this.rightArm.yRot = -0.55f * snapEase;
            }
        } else if (state.action == ActionType.ENVOY_RIFT_DIRECTION) {
            float power = state.actionPhase == Phase.WINDUP ? windup : snapEase;
            this.head.y -= 1.5f * power;
            this.body.y -= 1.5f * power;
            this.rightArm.xRot = -1.65f * power - 0.3f;
            this.leftArm.xRot = -1.65f * power - 0.3f;
            this.rightArm.zRot = 0.78f * power;
            this.leftArm.zRot = -0.78f * power;
            this.orbitLeft.x = 11.0f * (1.0f - 0.55f * snapEase);
            this.orbitRight.x = -11.0f * (1.0f - 0.55f * snapEase);
            this.orbitLeft.z = -3.0f - 7.5f * power;
            this.orbitRight.z = -3.0f - 7.5f * power;
            this.orbitLeft.yRot = age * 0.45f;
            this.orbitRight.yRot = -age * 0.45f;
        } else if (state.action == ActionType.ENVOY_BACKSTEP) {
            float p = state.actionPhase == Phase.WINDUP ? windup : snapEase;
            this.body.xRot = -0.34f * p;
            this.rightArm.xRot = -0.75f * p;
            this.leftArm.xRot = -0.75f * p;
            this.cape.xRot += 0.55f * p;
        } else if (state.action == ActionType.GRAND_ENVOY_RECALL) {
            float p = state.actionPhase == Phase.WINDUP ? windup : snapEase;
            this.rightArm.xRot = -2.25f * p;
            this.leftArm.xRot = -2.25f * p;
            this.rightArm.zRot = 0.55f * p;
            this.leftArm.zRot = -0.55f * p;
            this.haloGroup.zRot = age * 0.28f;
            for (int i = 0; i < 4; i++) {
                float a = age * 0.3f + i * Mth.HALF_PI;
                shields[i].x = Mth.cos(a) * (12.0f + p * 5.0f);
                shields[i].z = Mth.sin(a) * (12.0f + p * 5.0f);
                shields[i].y = 1.0f - p * 4.0f;
            }
        } else if (state.action == ActionType.GRAND_ENVOY_DOMAIN || state.action == ActionType.GRAND_ENVOY_SHIELD) {
            float lift = state.actionPhase == Phase.WINDUP ? windup : snapEase;
            this.rightArm.xRot = -1.65f * lift - 0.4f;
            this.leftArm.xRot = -1.65f * lift - 0.4f;
            this.rightArm.zRot = 0.65f * lift;
            this.leftArm.zRot = -0.65f * lift;
            this.haloGroup.zRot = age * 0.18f;
            this.crownSpire.zRot = -this.haloGroup.zRot;
            for (int i = 0; i < 4; i++) {
                float a = age * 0.22f + i * Mth.HALF_PI;
                shields[i].x = Mth.cos(a) * (10.5f + lift * 4.5f);
                shields[i].z = Mth.sin(a) * (10.5f + lift * 4.5f);
                shields[i].y = 2.5f - lift * 3.0f;
            }
        } else if (state.action == ActionType.SAINT_ERASURE_LINE) {
            if (state.actionPhase == Phase.WINDUP) {
                // Coil back & aim twin greatswords forward along the erasure line
                this.body.yRot = -0.55f * windup;
                this.rightArm.xRot = -1.75f * windup - 0.3f;
                this.leftArm.xRot = -0.9f * windup;
                wingSpread = 0.85f - 0.15f * windup;
                this.swordRight.x = -9.0f;
                this.swordRight.z = -5.5f - 6.0f * windup;
                this.swordRight.xRot = 1.55f;
                this.swordLeft.x = 9.0f;
                this.swordLeft.z = -5.5f - 6.0f * windup;
                this.swordLeft.xRot = 1.55f;
                this.haloGroup.zRot = age * 0.22f;
                this.crownSpire.zRot = -this.haloGroup.zRot;
            } else {
                // Explosive cross-slash follow-through!
                this.body.yRot = 0.68f * snapEase;
                this.rightArm.xRot = -0.2f + 1.1f * snapEase;
                this.leftArm.xRot = -1.4f * snapEase;
                wingSpread = 1.55f * snapEase + 0.85f * (1.0f - snapEase);
                this.swordRight.x = -3.0f + 9.0f * snapEase;
                this.swordRight.z = -12.0f * snapEase - 2.0f;
                this.swordRight.xRot = 1.65f;
                this.swordRight.zRot = -1.25f * snapEase;
                this.swordLeft.x = 3.0f - 9.0f * snapEase;
                this.swordLeft.z = -12.0f * snapEase - 2.0f;
                this.swordLeft.xRot = 1.65f;
                this.swordLeft.zRot = 1.25f * snapEase;
            }
        } else if (state.action == ActionType.SAINT_MISSING_ZONE) {
            float power = state.actionPhase == Phase.WINDUP ? windup : snapEase;
            this.head.y -= power * 2.4f;
            this.body.y -= power * 2.4f;
            this.rightArm.xRot = -1.45f - power * 0.45f;
            this.leftArm.xRot = -1.45f - power * 0.45f;
            this.rightArm.zRot = 0.85f * power;
            this.leftArm.zRot = -0.85f * power;
            wingSpread = 1.38f;
            this.swordLeft.y = -5.0f - power * 4.0f;
            this.swordRight.y = -5.0f - power * 4.0f;
            this.swordLeft.xRot = 3.14f; // Blade points straight down for judgment drop!
            this.swordRight.xRot = 3.14f;
        } else if (state.action == ActionType.SAINT_VOID_TERMINUS) {
            // Ultimate Sovereign Ascension: float skyward, 6 wings flare max width, halo spins wildly, swords cross overhead
            float power = state.actionPhase == Phase.WINDUP ? windup : snapEase;
            float rise = 3.8f * power;
            this.head.y -= rise;
            this.body.y -= rise;
            this.rightArm.y -= rise;
            this.leftArm.y -= rise;
            this.haloGroup.y -= rise;
            this.rightArm.xRot = -2.25f * power - 0.35f;
            this.leftArm.xRot = -2.25f * power - 0.35f;
            this.rightArm.zRot = 0.95f * power;
            this.leftArm.zRot = -0.95f * power;
            wingSpread = 1.65f;
            wingSweepBack = 0.1f;
            this.haloGroup.zRot = age * 0.34f;
            this.crownSpire.zRot = -this.haloGroup.zRot;
            this.swordLeft.x = 13.5f - 6.0f * snapEase;
            this.swordLeft.y = -2.0f - rise;
            this.swordLeft.z = -4.5f - 7.0f * snapEase;
            this.swordLeft.xRot = 0.85f + 0.8f * snapEase;
            this.swordLeft.zRot = 0.72f;
            this.swordRight.x = -13.5f + 6.0f * snapEase;
            this.swordRight.y = -2.0f - rise;
            this.swordRight.z = -4.5f - 7.0f * snapEase;
            this.swordRight.xRot = 0.85f + 0.8f * snapEase;
            this.swordRight.zRot = -0.72f;
        }

        // Tier 1 Believer: Focus-Crystal Salvo Channel & Void Repulsion Pulse!
        if (tier == 1) {
            if (state.believerPulseTicks > 0) {
                this.rightArm.xRot = -1.25f;
                this.leftArm.xRot = -1.25f;
                this.rightArm.zRot = 1.05f;
                this.leftArm.zRot = -1.05f;
                this.focusOrb.x = 0.0f;
                this.focusOrb.y = 3.5f;
                this.focusOrb.z = -9.5f;
                this.focusOrb.yRot = age * 0.95f;
            } else if (state.believerCastingTicks > 0) {
                this.body.xRot = -0.10f;
                this.rightArm.xRot = -1.52f + Mth.sin(age * 0.55f) * 0.12f;
                this.rightArm.yRot = 0.18f;
                this.leftArm.xRot = -0.78f;
                this.leftArm.yRot = -0.35f;
                this.focusOrb.x = -2.4f + Mth.sin(age * 0.45f) * 0.8f;
                this.focusOrb.y = 2.8f + Mth.cos(age * 0.45f) * 0.6f;
                this.focusOrb.z = -8.6f;
                this.focusOrb.yRot = age * 0.68f;
                this.focusOrb.zRot = 0.0f;
            }
        }

        // Tier 2 Follower: Heavy Halberd Sweep, Parry Block & Counter-Cleave Choreography!
        if (tier == 2 && state.followerHalberdStance != NihilityFollower.STANCE_IDLE) {
            if (state.followerHalberdStance == NihilityFollower.STANCE_SWEEP_WINDUP) {
                // Coil torso far back-right loading a 160-degree horizontal halberd cleave!
                this.body.yRot = -0.62f;
                this.body.xRot = 0.12f;
                this.rightArm.xRot = -1.45f;
                this.rightArm.yRot = -0.85f;
                this.rightArm.zRot = 0.95f;
                this.leftArm.xRot = -0.95f;
                this.leftArm.yRot = 0.55f;
                this.halberd.xRot = -0.32f;
                this.halberd.zRot = 0.24f;
            } else if (state.followerHalberdStance == NihilityFollower.STANCE_SWEEP_ACTIVE) {
                // Controlled forward-across horizontal pole-blade sweep (keeps shaft locked cleanly in front!)
                this.body.yRot = 0.52f;
                this.body.xRot = 0.18f;
                this.rightArm.xRot = -1.18f;
                this.rightArm.yRot = 0.68f;
                this.rightArm.zRot = -0.36f;
                this.leftArm.xRot = -0.88f;
                this.leftArm.yRot = -0.45f;
                this.halberd.xRot = 0.42f;
                this.halberd.zRot = -0.35f;
            } else if (state.followerHalberdStance == NihilityFollower.STANCE_GUARD_PARRY) {
                // Brace halberd horizontally across chest in armored parry stance!
                this.body.xRot = -0.06f;
                this.rightArm.xRot = -1.18f;
                this.rightArm.yRot = 0.85f;
                this.rightArm.zRot = -0.82f;
                this.leftArm.xRot = -1.08f;
                this.leftArm.yRot = -0.58f;
                this.leftArm.zRot = 0.35f;
                this.halberd.xRot = -0.18f;
                this.halberd.zRot = 0.42f;
            } else if (state.followerHalberdStance == NihilityFollower.STANCE_COUNTER_SLAM) {
                // Crushing overhead vertical halberd counter-cleave!
                this.body.xRot = 0.38f;
                this.rightArm.xRot = 0.48f;
                this.rightArm.yRot = -0.25f;
                this.rightArm.zRot = 0.12f;
                this.leftArm.xRot = -1.25f;
                this.leftArm.zRot = -0.45f;
                this.halberd.xRot = 0.58f;
            }
        }

        // Tier 3 Envoy: Spatial Backstab Twin-Monolith Forward Cross-Thrust!
        if (tier == 3 && state.envoyBackstabTicks > 0) {
            this.body.xRot = 0.36f;
            this.rightArm.xRot = -1.48f;
            this.leftArm.xRot = -1.48f;
            this.rightArm.zRot = 0.35f;
            this.leftArm.zRot = -0.35f;
            if (envoyMonolithsDocked) {
                this.orbitLeft.x = 3.2f;
                this.orbitLeft.z = -9.2f;
                this.orbitLeft.xRot = 1.38f;
                this.orbitLeft.zRot = 0.55f;
                this.orbitRight.x = -3.2f;
                this.orbitRight.z = -9.2f;
                this.orbitRight.xRot = 1.38f;
                this.orbitRight.zRot = -0.55f;
            }
        }

        // Tier 4 Grand Envoy: Commanding Palm-Thrust when hurling Aegis Shield Pillars!
        if (tier == 4 && state.grandEnvoyCommandTicks > 0) {
            this.rightArm.xRot = -1.58f;
            this.rightArm.yRot = 0.18f;
            this.rightArm.zRot = 0.28f;
            this.leftArm.xRot = -0.95f;
            this.leftArm.zRot = -0.32f;
            this.haloGroup.zRot = age * 0.22f;
        }

        // Saint Live Armament States — each floating piece visibly performs its exact combat role!
        if (isSaint) {
            if (state.saintSwordsGuardTicks > 0 && saintSwordsDocked) {
                // Close-quarters X-Guard Sword Counter: both swords snap forward in front of Saint and whirl in a scissor cross!
                float guardSpin = age * 0.78f;
                this.rightArm.xRot = -1.32f;
                this.rightArm.yRot = 0.52f;
                this.leftArm.xRot = -1.32f;
                this.leftArm.yRot = -0.52f;
                this.swordLeft.x = 3.2f + Mth.cos(guardSpin) * 2.2f;
                this.swordLeft.y = 2.0f + hover + Mth.sin(guardSpin) * 1.6f;
                this.swordLeft.z = -9.6f;
                this.swordLeft.xRot = 1.48f;
                this.swordLeft.zRot = 0.88f + Mth.sin(guardSpin) * 0.65f;
                this.swordRight.x = -3.2f - Mth.cos(guardSpin) * 2.2f;
                this.swordRight.y = 2.0f + hover - Mth.sin(guardSpin) * 1.6f;
                this.swordRight.z = -9.6f;
                this.swordRight.xRot = 1.48f;
                this.swordRight.zRot = -0.88f - Mth.sin(guardSpin) * 0.65f;
            }
            if (state.saintWingShieldTicks > 0) {
                // 「六翼合拢 · 相位折射茧」: all 6 obsidian wings fold tightly forward around torso forming a prism cocoon!
                wingSpread = 0.24f;
                wingSweepBack = -1.08f;
                wingYawFold = 0.92f;
                wingZShift = -2.4f;
                wingBreath = Mth.sin(age * 0.9f) * 0.035f;
                this.head.xRot = 0.18f;
                this.rightArm.xRot = -1.08f;
                this.rightArm.yRot = 0.68f;
                this.rightArm.zRot = -0.18f;
                this.leftArm.xRot = -1.08f;
                this.leftArm.yRot = -0.68f;
                this.leftArm.zRot = 0.18f;
            } else if (state.saintWingSalvoTicks > 0) {
                // 「六翼齐射 · 归零羽刃」: all 6 wings flare wide & cant forward, vibrating with staggered feather launches!
                wingSpread = 1.56f;
                wingSweepBack = -0.34f;
                wingYawFold = 0.22f;
                wingBreath = Mth.sin(age * 1.45f) * 0.14f;
                this.rightArm.xRot = -1.42f;
                this.leftArm.xRot = -1.42f;
                this.rightArm.zRot = 0.78f;
                this.leftArm.zRot = -0.78f;
            }
        }

        // Apply final 6-wing seraphic spread, fold, & breathing!
        this.wingUL.y = 1.5f + hover;
        this.wingUR.y = 1.5f + hover;
        this.wingML.y = 4.5f + hover;
        this.wingMR.y = 4.5f + hover;
        this.wingLL.y = 7.8f + hover;
        this.wingLR.y = 7.8f + hover;

        this.wingUL.z = 5.4f + wingZShift;
        this.wingUR.z = 5.4f + wingZShift;
        this.wingML.z = 5.7f + wingZShift;
        this.wingMR.z = 5.7f + wingZShift;
        this.wingLL.z = 6.0f + wingZShift;
        this.wingLR.z = 6.0f + wingZShift;

        // Staggered organic wave across upper/middle/lower wing pairs (shoulder-outward ripple)
        float wingFreq = state.saintWingSalvoTicks > 0 ? 0.55f : (state.saintSwordLiberation ? 0.14f : 0.10f);
        float wingAmp = state.saintWingShieldTicks > 0 ? 0.035f
            : (state.saintWingSalvoTicks > 0 ? 0.15f : (state.saintSwordLiberation ? 0.12f : 0.09f));
        float waveU = AnimationCurvePolicy.staggeredWingWave(age, 0, wingFreq, wingAmp);
        float waveM = AnimationCurvePolicy.staggeredWingWave(age, 1, wingFreq, wingAmp * 1.12f);
        float waveL = AnimationCurvePolicy.staggeredWingWave(age, 2, wingFreq, wingAmp * 0.96f);

        this.wingUL.zRot = (0.58f + waveU) * wingSpread;
        this.wingUR.zRot = -(0.58f + waveU) * wingSpread;
        this.wingUL.xRot = -wingSweepBack + waveU * 0.35f;
        this.wingUR.xRot = -wingSweepBack + waveU * 0.35f;
        this.wingUL.yRot = wingYawFold + waveU * 0.25f;
        this.wingUR.yRot = -wingYawFold - waveU * 0.25f;

        this.wingML.zRot = (1.08f + waveM) * wingSpread;
        this.wingMR.zRot = -(1.08f + waveM) * wingSpread;
        this.wingML.xRot = -wingSweepBack * 0.85f + waveM * 0.42f;
        this.wingMR.xRot = -wingSweepBack * 0.85f + waveM * 0.42f;
        this.wingML.yRot = wingYawFold * 0.9f + waveM * 0.28f;
        this.wingMR.yRot = -wingYawFold * 0.9f - waveM * 0.28f;

        this.wingLL.zRot = (1.62f + waveL) * wingSpread;
        this.wingLR.zRot = -(1.62f + waveL) * wingSpread;
        this.wingLL.xRot = -wingSweepBack * 0.7f + waveL * 0.48f;
        this.wingLR.xRot = -wingSweepBack * 0.7f + waveL * 0.48f;
        this.wingLL.yRot = wingYawFold * 0.75f + waveL * 0.30f;
        this.wingLR.yRot = -wingYawFold * 0.75f - waveL * 0.30f;

        // Velocity-driven body bank on turns & aerodynamic cape/skirt trailing
        float bankRoll = Mth.clamp(-state.bodyYawRate * 0.018f, -0.22f, 0.22f);
        float velPitch = Mth.clamp(state.forwardSpeed * 0.38f - state.verticalVelocity * 0.16f, -0.18f, 0.28f);
        this.body.zRot += bankRoll;
        this.body.xRot += velPitch * (tier >= 3 ? 0.55f : 0.28f);
        this.cape.xRot += Mth.clamp(state.forwardSpeed * 0.55f - state.verticalVelocity * 0.25f, -0.10f, 0.45f);
        this.cape.zRot = bankRoll * 1.45f;
        this.robeSkirt.zRot = bankRoll * 0.65f;

        // Articulated shoulder pauldrons track breathing & arm elevation cleanly
        float breathLift = Mth.sin(age * 0.09f + tier) * 0.045f;
        this.leftPauldron.zRot = -0.10f + this.leftArm.zRot * 0.28f - breathLift;
        this.rightPauldron.zRot = 0.10f + this.rightArm.zRot * 0.28f + breathLift;
        this.leftPauldron.xRot = this.leftArm.xRot * 0.18f;
        this.rightPauldron.xRot = this.rightArm.xRot * 0.18f;

        // Articulated halberd wrist whip during normal Follower melee swings
        if (tier == 2 && state.attackSwing > 0.001f && state.followerHalberdStance == NihilityFollower.STANCE_IDLE) {
            float whip = AnimationCurvePolicy.combatSwingEnvelope(state.attackSwing);
            this.halberd.xRot += whip * 0.55f;
            this.halberd.zRot += whip * 0.22f;
        }

        // Expressive Hit-Recoil Choreography: sharp snap-back torso/head flinch + wing/arm flare on damage!
        if (state.hurtProgress > 0.01f) {
            float recoil = (float) Math.sin(state.hurtProgress * Math.PI);
            float dir = state.hurtSign == 0.0f ? 1.0f : state.hurtSign;
            this.body.xRot -= recoil * 0.24f;
            this.body.zRot += recoil * 0.14f * dir;
            this.head.xRot -= recoil * 0.30f;
            this.head.zRot -= recoil * 0.18f * dir;
            this.rightArm.zRot += recoil * 0.26f;
            this.leftArm.zRot -= recoil * 0.26f;
            this.cape.xRot += recoil * 0.34f;
            if (isSaint) {
                this.wingUL.zRot += recoil * 0.22f;
                this.wingUR.zRot -= recoil * 0.22f;
                this.wingML.zRot += recoil * 0.18f;
                this.wingMR.zRot -= recoil * 0.18f;
            }
        }

        // Graceful Death Collapse Choreography: wings fold inward, head bows, arms slacken
        if (state.deathProgress > 0.01f) {
            float d = AnimationCurvePolicy.easeInOutCubic(state.deathProgress);
            this.head.xRot = Mth.lerp(d, this.head.xRot, 0.62f);
            this.body.xRot = Mth.lerp(d, this.body.xRot, 0.42f);
            this.rightArm.xRot = Mth.lerp(d, this.rightArm.xRot, 0.25f);
            this.leftArm.xRot = Mth.lerp(d, this.leftArm.xRot, 0.25f);
            this.rightArm.zRot = Mth.lerp(d, this.rightArm.zRot, 0.08f);
            this.leftArm.zRot = Mth.lerp(d, this.leftArm.zRot, -0.08f);
            if (isSaint) {
                this.wingUL.zRot = Mth.lerp(d, this.wingUL.zRot, 0.25f);
                this.wingUR.zRot = Mth.lerp(d, this.wingUR.zRot, -0.25f);
                this.wingML.zRot = Mth.lerp(d, this.wingML.zRot, 0.20f);
                this.wingMR.zRot = Mth.lerp(d, this.wingMR.zRot, -0.20f);
                this.wingLL.zRot = Mth.lerp(d, this.wingLL.zRot, 0.18f);
                this.wingLR.zRot = Mth.lerp(d, this.wingLR.zRot, -0.18f);
            }
        }

        // Per-entity exponential pose blending: eliminates ALL frame-snapping across stances, guards, wings, and attacks!
        applySmoothedPose(state, shields);
    }

    private void applySmoothedPose(NihilityRenderState state, ModelPart[] shields) {
        if (state.entityId == 0) {
            return;
        }
        if (poseCache.size() > 256) {
            poseCache.clear();
        }
        ModelPart[] tracked = {
            this.head, this.body, this.rightArm, this.leftArm,
            this.rightLeg, this.leftLeg, this.cape, this.robeSkirt,
            this.focusOrb, this.orbitLeft, this.orbitRight,
            shields[0], shields[1], shields[2], shields[3],
            this.swordLeft, this.swordRight,
            this.wingUL, this.wingUR, this.wingML, this.wingMR, this.wingLL, this.wingLR,
            this.halberd, this.leftPauldron, this.rightPauldron
        };
        SmoothedPose cached = poseCache.get(state.entityId);
        float age = state.ageInTicks;
        if (cached == null || age < cached.lastAge || age - cached.lastAge > 30.0F) {
            cached = new SmoothedPose(tracked.length);
            cached.capture(tracked, age);
            poseCache.put(state.entityId, cached);
            return;
        }
        float dt = Math.max(0.0F, (age - cached.lastAge) * 0.05F);
        if (dt <= 1.0E-5F) {
            cached.applyTo(tracked);
            return;
        }
        boolean fastCombat = state.attackSwing > 0.001f
            || state.hurtProgress > 0.05f
            || state.action != ActionType.NONE
            || state.envoyBackstabTicks > 0
            || state.saintSwordsGuardTicks > 0;
        for (int i = 0; i < tracked.length; i++) {
            float lambda;
            if (i == 0) {
                lambda = 28.0F; // Head tracks target cleanly without lag
            } else if (i == 6 || i == 7) {
                lambda = 7.5F;  // Cape & robe skirt lag softly for genuine cloth inertia
            } else if (i >= 8 && i <= 16) {
                lambda = fastCombat ? 20.0F : 10.5F; // Floating crystal, monoliths, shields, twin greatswords
            } else if (i >= 17) {
                lambda = fastCombat ? 18.0F : 11.0F; // 6 seraphic wings fold & flare organically
            } else {
                lambda = fastCombat ? 24.0F : 13.5F; // Torso, arms, legs
            }
            cached.blendAndApply(i, tracked[i], lambda, dt);
        }
        cached.lastAge = age;
    }

    private static final class SmoothedPose {
        private final float[] vals; // 6 floats per bone: x, y, z, xRot, yRot, zRot
        private float lastAge;

        private SmoothedPose(int boneCount) {
            this.vals = new float[boneCount * 6];
        }

        private void capture(ModelPart[] parts, float age) {
            for (int i = 0; i < parts.length; i++) {
                int o = i * 6;
                ModelPart p = parts[i];
                vals[o] = p.x;
                vals[o + 1] = p.y;
                vals[o + 2] = p.z;
                vals[o + 3] = p.xRot;
                vals[o + 4] = p.yRot;
                vals[o + 5] = p.zRot;
            }
            this.lastAge = age;
        }

        private void applyTo(ModelPart[] parts) {
            for (int i = 0; i < parts.length; i++) {
                int o = i * 6;
                ModelPart p = parts[i];
                p.x = vals[o];
                p.y = vals[o + 1];
                p.z = vals[o + 2];
                p.xRot = vals[o + 3];
                p.yRot = vals[o + 4];
                p.zRot = vals[o + 5];
            }
        }

        private void blendAndApply(int i, ModelPart p, float lambda, float dt) {
            int o = i * 6;
            vals[o]     = AnimationCurvePolicy.damp(vals[o],     p.x,    lambda, dt);
            vals[o + 1] = AnimationCurvePolicy.damp(vals[o + 1], p.y,    lambda, dt);
            vals[o + 2] = AnimationCurvePolicy.damp(vals[o + 2], p.z,    lambda, dt);
            vals[o + 3] = AnimationCurvePolicy.damp(vals[o + 3], p.xRot, lambda, dt);
            vals[o + 4] = AnimationCurvePolicy.damp(vals[o + 4], p.yRot, lambda, dt);
            vals[o + 5] = AnimationCurvePolicy.damp(vals[o + 5], p.zRot, lambda, dt);
            p.x = vals[o];
            p.y = vals[o + 1];
            p.z = vals[o + 2];
            p.xRot = vals[o + 3];
            p.yRot = vals[o + 4];
            p.zRot = vals[o + 5];
        }
    }
}
