package com.templenihility.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ModConfig {
    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    // 结构生成权重
    public static final ModConfigSpec.IntValue SHRINE_WEIGHT;
    public static final ModConfigSpec.IntValue WAYSTATION_WEIGHT;
    public static final ModConfigSpec.IntValue CRYPT_WEIGHT;
    public static final ModConfigSpec.IntValue OBSERVATORY_WEIGHT;
    public static final ModConfigSpec.IntValue TEMPLE_WEIGHT;
    public static final ModConfigSpec.IntValue COMPLEX_WEIGHT;

    // 生物生成概率
    public static final ModConfigSpec.IntValue BELIEVER_SPAWN_CHANCE;
    public static final ModConfigSpec.IntValue FOLLOWER_SPAWN_CHANCE;
    public static final ModConfigSpec.IntValue ENVOY_SPAWN_CHANCE;

    // 交易配置
    public static final ModConfigSpec.DoubleValue TRADE_PRICE_MULTIPLIER;
    public static final ModConfigSpec.IntValue TRADE_COOLDOWN;

    // 虚空宝库网络配置
    public static final ModConfigSpec.IntValue VAULT_MAX_NETWORK_BLOCKS;
    public static final ModConfigSpec.IntValue VAULT_MAX_FORCED_CHUNKS;

    // 虚空传输核心配置
    public static final ModConfigSpec.IntValue TRANSPORT_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue TRANSPORT_ITEMS_PER_OPERATION;
    public static final ModConfigSpec.IntValue TRANSPORT_FLUID_PER_OPERATION;
    public static final ModConfigSpec.IntValue TRANSPORT_ENERGY_PER_OPERATION;

    // 空间错切后处理渲染配置（客户端）
    public static final ModConfigSpec.EnumValue<SpatialPostMode> SPATIAL_POST_MODE;
    public static final ModConfigSpec.DoubleValue SPATIAL_POST_STRENGTH;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("圣殿生成配置").push("structure");
        SHRINE_WEIGHT = builder
            .comment("神龛生成权重 (越大越常见)")
            .defineInRange("shrine_weight", 24, 0, 100);
        WAYSTATION_WEIGHT = builder
            .comment("守望哨塔生成权重")
            .defineInRange("waystation_weight", 20, 0, 100);
        CRYPT_WEIGHT = builder
            .comment("虚空地窖生成权重")
            .defineInRange("crypt_weight", 18, 0, 100);
        OBSERVATORY_WEIGHT = builder
            .comment("星盘观星台生成权重")
            .defineInRange("observatory_weight", 14, 0, 100);
        TEMPLE_WEIGHT = builder
            .comment("圣殿生成权重")
            .defineInRange("temple_weight", 16, 0, 100);
        COMPLEX_WEIGHT = builder
            .comment("圣殿群生成权重")
            .defineInRange("complex_weight", 8, 0, 100);
        builder.pop();

        builder.comment("生物生成配置").push("entity");
        BELIEVER_SPAWN_CHANCE = builder
            .comment("信徒生成概率 (%)")
            .defineInRange("believer_spawn_chance", 65, 1, 100);
        FOLLOWER_SPAWN_CHANCE = builder
            .comment("从者生成概率 (%)")
            .defineInRange("follower_spawn_chance", 55, 1, 100);
        ENVOY_SPAWN_CHANCE = builder
            .comment("令使生成概率 (%)")
            .defineInRange("envoy_spawn_chance", 45, 1, 100);
        builder.pop();

        builder.comment("交易配置").push("trade");
        TRADE_PRICE_MULTIPLIER = builder
            .comment("交易价格倍率")
            .defineInRange("trade_price_multiplier", 1.0, 0.1, 10.0);
        TRADE_COOLDOWN = builder
            .comment("交易冷却时间 (tick)")
            .defineInRange("trade_cooldown", 20, 0, 200);
        builder.pop();

        builder.comment("虚空宝库安全配置").push("vault");
        VAULT_MAX_NETWORK_BLOCKS = builder
            .comment("单个相连宝库网络允许扫描的最大宝库方块数")
            .defineInRange("max_network_blocks", 256, 1, 4096);
        VAULT_MAX_FORCED_CHUNKS = builder
            .comment("单个宝库网络允许常加载的最大区块数，设为 0 可禁用常加载")
            .defineInRange("max_forced_chunks", 9, 0, 64);
        builder.pop();

        builder.comment("虚空传输核心性能与吞吐配置").push("transport");
        TRANSPORT_INTERVAL_TICKS = builder
            .comment("传输核心执行一次搬运的间隔 tick；20 tick 约为 1 秒")
            .defineInRange("interval_ticks", 20, 5, 200);
        TRANSPORT_ITEMS_PER_OPERATION = builder
            .comment("每次搬运最多传输的物品数量")
            .defineInRange("items_per_operation", 16, 1, 1024);
        TRANSPORT_FLUID_PER_OPERATION = builder
            .comment("每次搬运最多传输的流体量，单位 mB")
            .defineInRange("fluid_per_operation", 250, 1, 64000);
        TRANSPORT_ENERGY_PER_OPERATION = builder
            .comment("每次搬运最多传输的 NeoForge 能量")
            .defineInRange("energy_per_operation", 256, 1, 1000000);
        builder.pop();

        COMMON_SPEC = builder.build();

        ModConfigSpec.Builder clientBuilder = new ModConfigSpec.Builder();
        clientBuilder.comment("空间错切后处理渲染配置（仅客户端）").push("spatial_post");
        SPATIAL_POST_MODE = clientBuilder
            .comment("空间错切后处理后端模式：AUTO（光影激活时自动降级几何提示）、ON（强制启用）、OFF（完全禁用）")
            .defineEnum("mode", SpatialPostMode.AUTO);
        SPATIAL_POST_STRENGTH = clientBuilder
            .comment("空间错切后处理强度倍率（0.0 = 静默，1.0 = 默认，1.5 = 上限）")
            .defineInRange("strength", 1.0, 0.0, 1.5);
        clientBuilder.pop();

        CLIENT_SPEC = clientBuilder.build();
    }
}
