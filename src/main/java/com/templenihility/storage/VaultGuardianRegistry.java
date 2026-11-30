package com.templenihility.storage;

import com.mojang.serialization.Codec;
import com.templenihility.TempleNihilityMod;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Defeated guardians are recorded in their own dimension, including unloaded vaults. */
public final class VaultGuardianRegistry extends SavedData {
    private static final Codec<VaultGuardianRegistry> CODEC = UUIDUtil.CODEC_SET
        .optionalFieldOf("DefeatedGuardians", Set.of())
        .xmap(VaultGuardianRegistry::new, registry -> registry.defeated).codec();
    private static final SavedDataType<VaultGuardianRegistry> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "templenihility_defeated_vault_guardians"),
        VaultGuardianRegistry::new, CODEC);

    private final Set<UUID> defeated;

    private VaultGuardianRegistry() {
        this(Set.of());
    }

    private VaultGuardianRegistry(Set<UUID> defeated) {
        this.defeated = new HashSet<>(defeated);
    }

    public static void markDefeated(ServerLevel level, UUID guardianUuid) {
        VaultGuardianRegistry registry = level.getDataStorage().computeIfAbsent(TYPE);
        if (registry.defeated.add(guardianUuid)) {
            registry.setDirty();
        }
    }

    public static boolean isDefeated(ServerLevel level, UUID guardianUuid) {
        return level.getDataStorage().computeIfAbsent(TYPE).defeated.contains(guardianUuid);
    }
}
