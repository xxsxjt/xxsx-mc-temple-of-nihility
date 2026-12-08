package com.templenihility.init;

import com.templenihility.TempleNihilityMod;
import com.templenihility.item.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TempleNihilityMod.MOD_ID);

    // 刷怪蛋 - 五级虚无生物
    public static final DeferredItem<SpawnEggItem> NIHILITY_BELIEVER_SPAWN_EGG =
        spawnEgg("nihility_believer_spawn_egg", ModEntities.NIHILITY_BELIEVER);

    public static final DeferredItem<SpawnEggItem> NIHILITY_FOLLOWER_SPAWN_EGG =
        spawnEgg("nihility_follower_spawn_egg", ModEntities.NIHILITY_FOLLOWER);

    public static final DeferredItem<SpawnEggItem> NIHILITY_ENVOY_SPAWN_EGG =
        spawnEgg("nihility_envoy_spawn_egg", ModEntities.NIHILITY_ENVOY);

    public static final DeferredItem<SpawnEggItem> NIHILITY_GRAND_ENVOY_SPAWN_EGG =
        spawnEgg("nihility_grand_envoy_spawn_egg", ModEntities.NIHILITY_GRAND_ENVOY);

    public static final DeferredItem<SpawnEggItem> NIHILITY_SAINT_SPAWN_EGG =
        spawnEgg("nihility_saint_spawn_egg", ModEntities.NIHILITY_SAINT);

    // 游戏内指导书 - 低阶材料即可制作
    public static final DeferredItem<Item> NIHILITY_GUIDE = ITEMS.register("nihility_guide",
        id -> new NihilityGuideItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON)));

    // 虚无残片 - 基础材料
    public static final DeferredItem<Item> NIHILITY_SHARD = ITEMS.register("nihility_shard",
        id -> new NihilityShard(itemProperties(id).stacksTo(64)));

    // 空相结晶 - 虚空系高级材料
    public static final DeferredItem<Item> NIHILITY_CRYSTAL = ITEMS.register("nihility_crystal",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(64).rarity(Rarity.UNCOMMON),
            false, "tooltip.templenihility.nihility_crystal", NihilityAspect.VOID));

    // 归尘 - 虚无系基础加工材料
    public static final DeferredItem<Item> NIHILITY_DUST = ITEMS.register("nihility_dust",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(64),
            false, "tooltip.templenihility.nihility_dust", NihilityAspect.NIHILITY));

    // 圣殿符文 - 祭坛与结构材料
    public static final DeferredItem<Item> NIHILITY_RUNE = ITEMS.register("nihility_rune",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(64).rarity(Rarity.UNCOMMON),
            false, "tooltip.templenihility.nihility_rune", NihilityAspect.NIHILITY));

    // 圣殿封印 - 高级仪式材料
    public static final DeferredItem<Item> TEMPLE_SEAL = ITEMS.register("temple_seal",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(64).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.temple_seal", NihilityAspect.NIHILITY));

    // 虚无核心 - 核心材料
    public static final DeferredItem<Item> NIHILITY_CORE = ITEMS.register("nihility_core",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_core", NihilityAspect.NIHILITY));

    // 遗物级材料
    public static final DeferredItem<Item> NIHILITY_RELIC_FRAGMENT = ITEMS.register("nihility_relic_fragment",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(64).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_relic_fragment", NihilityAspect.ABYSS));

    public static final DeferredItem<Item> NIHILITY_RESONANCE_CORE = ITEMS.register("nihility_resonance_core",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_resonance_core", NihilityAspect.CHAOS));

    public static final DeferredItem<Item> SAINT_HEART = ITEMS.register("saint_heart",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.saint_heart", NihilityAspect.ABYSS));

    // 物质压缩与基础资源平衡链（0.5.0-beta.5）
    public static final DeferredItem<Item> VOID_FORGED_ALLOY = ITEMS.register("void_forged_alloy",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(64).rarity(Rarity.COMMON),
            false, "tooltip.templenihility.void_forged_alloy", NihilityAspect.ABYSS));

    public static final DeferredItem<Item> COMPRESSED_MATTER_MATRIX = ITEMS.register("compressed_matter_matrix",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.compressed_matter_matrix", NihilityAspect.VOID));

    public static final DeferredItem<Item> NIHILITY_SINGULARITY = ITEMS.register("nihility_singularity",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_singularity", NihilityAspect.VOID));

    public static final DeferredItem<Item> ABYSSAL_CATALYST = ITEMS.register("abyssal_catalyst",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.abyssal_catalyst", NihilityAspect.CHAOS));

    public static final DeferredItem<Item> NIHILITY_ZEROING_SEAL = ITEMS.register("nihility_zeroing_seal",
        id -> new NihilityZeroingSealItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> STASIS_LENS = ITEMS.register("stasis_lens",
        id -> new StasisLensItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> ZERO_PENDULUM = ITEMS.register("zero_pendulum",
        id -> new ZeroPendulumItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON)));

    // Boss 召唤与专属掉落闭环（0.5.0-beta.3）
    public static final DeferredItem<Item> ENVOY_EDICT = ITEMS.register("envoy_edict",
        id -> new BossSummonItem(BossSummonItem.TargetBoss.GRAND_ENVOY,
            itemProperties(id).stacksTo(16).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> ORDER_ASTROLABE_CORE = ITEMS.register("order_astrolabe_core",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.order_astrolabe_core", NihilityAspect.VOID));

    public static final DeferredItem<Item> SAINT_COVENANT = ITEMS.register("saint_covenant",
        id -> new BossSummonItem(BossSummonItem.TargetBoss.NIHILITY_SAINT,
            itemProperties(id).stacksTo(16).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> TERMINUS_HALO_SHARD = ITEMS.register("terminus_halo_shard",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.terminus_halo_shard", NihilityAspect.NIHILITY));

    public static final DeferredItem<Item> COLLAPSE_SIGIL = ITEMS.register("collapse_sigil",
        id -> new CollapseSigilItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> NIHILITY_NEGATIVE_MASS_CHARM = ITEMS.register("nihility_negative_mass_charm",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_negative_mass_charm", NihilityAspect.CHAOS));

    // 宝库升级件
    public static final DeferredItem<Item> NIHILITY_VAULT_EXPANSION = ITEMS.register("nihility_vault_expansion",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(16).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_vault_expansion"));

    // 低阶武器与工具（空寂/归尘阶）
    public static final DeferredItem<Item> ASHEN_SWORD = ITEMS.register("ashen_sword",
        id -> new AshenSword(itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> ASHEN_AXE = ITEMS.register("ashen_axe",
        id -> new AshenAxe(itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> ASHEN_PICKAXE = ITEMS.register("ashen_pickaxe",
        id -> new AshenPickaxe(itemProperties(id).rarity(Rarity.COMMON)));

    // 中阶武器与工具（裂隙/虚影阶）
    public static final DeferredItem<Item> RIFT_BLADE = ITEMS.register("rift_blade",
        id -> new RiftBlade(itemProperties(id).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> RIFT_AXE = ITEMS.register("rift_axe",
        id -> new RiftAxe(itemProperties(id).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> RIFT_PICKAXE = ITEMS.register("rift_pickaxe",
        id -> new RiftPickaxe(itemProperties(id).rarity(Rarity.UNCOMMON)));

    // 高阶终局武器（圣殿遗物阶）
    public static final DeferredItem<Item> NIHILITY_SWORD = ITEMS.register("nihility_sword",
        id -> new NihilitySword(itemProperties(id).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> NIHILITY_DAGGER = ITEMS.register("nihility_dagger",
        id -> new NihilityDagger(itemProperties(id).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> NIHILITY_GREATSWORD = ITEMS.register("nihility_greatsword",
        id -> new NihilityGreatsword(itemProperties(id).rarity(Rarity.COMMON)));

    // 工具
    public static final DeferredItem<Item> NIHILITY_PICKAXE = ITEMS.register("nihility_pickaxe",
        id -> new NihilityPickaxe(itemProperties(id).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> NIHILITY_AXE = ITEMS.register("nihility_axe",
        id -> new NihilityAxe(itemProperties(id).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> NIHILITY_SHOVEL = ITEMS.register("nihility_shovel",
        id -> new NihilityShovel(itemProperties(id).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> NIHILITY_HOE = ITEMS.register("nihility_hoe",
        id -> new NihilityHoe(itemProperties(id).rarity(Rarity.UNCOMMON)));

    // 功能道具
    public static final DeferredItem<Item> NIHILITY_LANTERN = ITEMS.register("nihility_lantern",
        id -> new NihilityTooltipItem(
            itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true,
            "tooltip.templenihility.nihility_lantern"));

    public static final DeferredItem<Item> NIHILITY_RECOVERY_ORB = ITEMS.register("nihility_recovery_orb",
        id -> new NihilityTooltipItem(
            itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true,
            "tooltip.templenihility.nihility_recovery_orb"));

    public static final DeferredItem<Item> NIHILITY_SHADOW_SIGIL = ITEMS.register("nihility_shadow_sigil",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.SHADOW_SIGIL,
            itemProperties(id).stacksTo(16).rarity(Rarity.UNCOMMON),
            "tooltip.templenihility.nihility_shadow_sigil"));

    public static final DeferredItem<Item> NIHILITY_PURIFYING_BELL = ITEMS.register("nihility_purifying_bell",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.PURIFYING_BELL,
            itemProperties(id).stacksTo(1).durability(96).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_purifying_bell"));

    public static final DeferredItem<Item> NIHILITY_ECHO_LENS = ITEMS.register("nihility_echo_lens",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.ECHO_LENS,
            itemProperties(id).stacksTo(1).durability(128).rarity(Rarity.UNCOMMON),
            "tooltip.templenihility.nihility_echo_lens"));

    public static final DeferredItem<Item> NIHILITY_BARRIER_CORE = ITEMS.register("nihility_barrier_core",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.BARRIER_CORE,
            itemProperties(id).stacksTo(1).durability(80).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_barrier_core"));

    public static final DeferredItem<Item> NIHILITY_PHASE_FEATHER = ITEMS.register("nihility_phase_feather",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.PHASE_FEATHER,
            itemProperties(id).stacksTo(1).durability(96).rarity(Rarity.UNCOMMON),
            "tooltip.templenihility.nihility_phase_feather"));

    public static final DeferredItem<Item> NIHILITY_GRAVITY_SIGIL = ITEMS.register("nihility_gravity_sigil",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.GRAVITY_SIGIL,
            itemProperties(id).stacksTo(1).durability(80).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_gravity_sigil"));

    public static final DeferredItem<Item> NIHILITY_WAR_HORN = ITEMS.register("nihility_war_horn",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.WAR_HORN,
            itemProperties(id).stacksTo(1).durability(64).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_war_horn"));

    public static final DeferredItem<Item> NIHILITY_SOUL_FLASK = ITEMS.register("nihility_soul_flask",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.SOUL_FLASK,
            itemProperties(id).stacksTo(16).rarity(Rarity.UNCOMMON),
            "tooltip.templenihility.nihility_soul_flask"));

    public static final DeferredItem<Item> NIHILITY_NULL_SCROLL = ITEMS.register("nihility_null_scroll",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.NULL_SCROLL,
            itemProperties(id).stacksTo(16).rarity(Rarity.UNCOMMON),
            "tooltip.templenihility.nihility_null_scroll"));

    public static final DeferredItem<Item> NIHILITY_STASIS_WATCH = ITEMS.register("nihility_stasis_watch",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.STASIS_WATCH,
            itemProperties(id).stacksTo(1).durability(96).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_stasis_watch"));

    public static final DeferredItem<Item> NIHILITY_RIFT_SNARE = ITEMS.register("nihility_rift_snare",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.RIFT_SNARE,
            itemProperties(id).stacksTo(1).durability(72).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_rift_snare"));

    public static final DeferredItem<Item> NIHILITY_ABYSSAL_DRUM = ITEMS.register("nihility_abyssal_drum",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.ABYSSAL_DRUM,
            itemProperties(id).stacksTo(1).durability(96).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_abyssal_drum"));

    public static final DeferredItem<Item> NIHILITY_VOID_BEACON = ITEMS.register("nihility_void_beacon",
        id -> new NihilityEffectItem(NihilityEffectItem.Kind.VOID_BEACON,
            itemProperties(id).stacksTo(1).durability(80).rarity(Rarity.COMMON),
            "tooltip.templenihility.nihility_void_beacon"));

    // Curios 饰品；未安装 Curios 时仍作为普通物品存在
    public static final DeferredItem<Item> NIHILITY_RING = ITEMS.register("nihility_ring",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.nihility_ring"));

    public static final DeferredItem<Item> NIHILITY_AMULET = ITEMS.register("nihility_amulet",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.nihility_amulet"));

    public static final DeferredItem<Item> NIHILITY_BELT = ITEMS.register("nihility_belt",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.nihility_belt"));

    public static final DeferredItem<Item> NIHILITY_CLOAK = ITEMS.register("nihility_cloak",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_cloak"));

    public static final DeferredItem<Item> NIHILITY_CHARM = ITEMS.register("nihility_charm",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.nihility_charm"));

    public static final DeferredItem<Item> NIHILITY_MAGNET = ITEMS.register("nihility_magnet",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_magnet"));

    public static final DeferredItem<Item> NIHILITY_REGENERATOR = ITEMS.register("nihility_regenerator",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_regenerator"));

    public static final DeferredItem<Item> NIHILITY_MINER_CHARM = ITEMS.register("nihility_miner_charm",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.nihility_miner_charm"));

    public static final DeferredItem<Item> NIHILITY_WARD = ITEMS.register("nihility_ward",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_ward"));

    public static final DeferredItem<Item> NIHILITY_GAUNTLET = ITEMS.register("nihility_gauntlet",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_gauntlet"));

    public static final DeferredItem<Item> NIHILITY_HOURGLASS = ITEMS.register("nihility_hourglass",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_hourglass"));

    public static final DeferredItem<Item> NIHILITY_SOUL_ANCHOR = ITEMS.register("nihility_soul_anchor",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_soul_anchor"));

    public static final DeferredItem<Item> NIHILITY_RIFT_RING = ITEMS.register("nihility_rift_ring",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_rift_ring"));

    public static final DeferredItem<Item> NIHILITY_ECLIPSE_AMULET = ITEMS.register("nihility_eclipse_amulet",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_eclipse_amulet"));

    public static final DeferredItem<Item> NIHILITY_AEGIS_CHARM = ITEMS.register("nihility_aegis_charm",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_aegis_charm"));

    public static final DeferredItem<Item> NIHILITY_WAYFINDER = ITEMS.register("nihility_wayfinder",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.UNCOMMON),
            true, "tooltip.templenihility.nihility_wayfinder"));

    public static final DeferredItem<Item> NIHILITY_STAR_COMPASS = ITEMS.register("nihility_star_compass",
        id -> new NihilityStarCompassItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_star_compass"));

    public static final DeferredItem<Item> NIHILITY_CROWN = ITEMS.register("nihility_crown",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_crown"));

    public static final DeferredItem<Item> NIHILITY_ABYSS_MANTLE = ITEMS.register("nihility_abyss_mantle",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_abyss_mantle"));

    public static final DeferredItem<Item> NIHILITY_SIPHON_RING = ITEMS.register("nihility_siphon_ring",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_siphon_ring"));

    public static final DeferredItem<Item> NIHILITY_PEARL_BELT = ITEMS.register("nihility_pearl_belt",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_pearl_belt"));

    public static final DeferredItem<Item> NIHILITY_SENTINEL_EYE = ITEMS.register("nihility_sentinel_eye",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_sentinel_eye"));

    public static final DeferredItem<Item> NIHILITY_TRADER_SEAL = ITEMS.register("nihility_trader_seal",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_trader_seal"));

    public static final DeferredItem<Item> NIHILITY_TERMINAL = ITEMS.register("nihility_terminal",
        id -> new NihilityTerminalItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> NIHILITY_WAYSTONE = ITEMS.register("nihility_waystone",
        id -> NihilityWaystoneItemFactory.create(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON)));

    public static final DeferredItem<Item> NIHILITY_POWER_CHARM = ITEMS.register("nihility_power_charm",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_power_charm"));

    public static final DeferredItem<Item> NIHILITY_CONDUIT_CHARM = ITEMS.register("nihility_conduit_charm",
        id -> new NihilityTooltipItem(itemProperties(id).stacksTo(1).rarity(Rarity.COMMON),
            true, "tooltip.templenihility.nihility_conduit_charm"));

    // 低阶护甲（空寂护甲）
    public static final DeferredItem<Item> STILLSTONE_HELMET = ITEMS.register("stillstone_helmet",
        id -> new NihilityArmor(NihilityArmor.Tier.STILLSTONE, ArmorType.HELMET, itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> STILLSTONE_CHESTPLATE = ITEMS.register("stillstone_chestplate",
        id -> new NihilityArmor(NihilityArmor.Tier.STILLSTONE, ArmorType.CHESTPLATE, itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> STILLSTONE_LEGGINGS = ITEMS.register("stillstone_leggings",
        id -> new NihilityArmor(NihilityArmor.Tier.STILLSTONE, ArmorType.LEGGINGS, itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> STILLSTONE_BOOTS = ITEMS.register("stillstone_boots",
        id -> new NihilityArmor(NihilityArmor.Tier.STILLSTONE, ArmorType.BOOTS, itemProperties(id).rarity(Rarity.COMMON)));

    // 中阶护甲（虚影护甲）
    public static final DeferredItem<Item> SHADE_HELMET = ITEMS.register("shade_helmet",
        id -> new NihilityArmor(NihilityArmor.Tier.SHADE, ArmorType.HELMET, itemProperties(id).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> SHADE_CHESTPLATE = ITEMS.register("shade_chestplate",
        id -> new NihilityArmor(NihilityArmor.Tier.SHADE, ArmorType.CHESTPLATE, itemProperties(id).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> SHADE_LEGGINGS = ITEMS.register("shade_leggings",
        id -> new NihilityArmor(NihilityArmor.Tier.SHADE, ArmorType.LEGGINGS, itemProperties(id).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> SHADE_BOOTS = ITEMS.register("shade_boots",
        id -> new NihilityArmor(NihilityArmor.Tier.SHADE, ArmorType.BOOTS, itemProperties(id).rarity(Rarity.UNCOMMON)));

    // 高阶终局护甲（虚无护甲）
    public static final DeferredItem<Item> NIHILITY_HELMET = ITEMS.register("nihility_helmet",
        id -> new NihilityArmor(NihilityArmor.Tier.NIHILITY, ArmorType.HELMET, itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> NIHILITY_CHESTPLATE = ITEMS.register("nihility_chestplate",
        id -> new NihilityArmor(NihilityArmor.Tier.NIHILITY, ArmorType.CHESTPLATE, itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> NIHILITY_LEGGINGS = ITEMS.register("nihility_leggings",
        id -> new NihilityArmor(NihilityArmor.Tier.NIHILITY, ArmorType.LEGGINGS, itemProperties(id).rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> NIHILITY_BOOTS = ITEMS.register("nihility_boots",
        id -> new NihilityArmor(NihilityArmor.Tier.NIHILITY, ArmorType.BOOTS, itemProperties(id).rarity(Rarity.COMMON)));

    static Item.Properties itemProperties(Identifier id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    private static DeferredItem<SpawnEggItem> spawnEgg(
            String name, DeferredHolder<EntityType<?>, ? extends EntityType<?>> entityType) {
        return ITEMS.register(name,
            id -> new SpawnEggItem(itemProperties(id).spawnEgg(entityType.get())));
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
