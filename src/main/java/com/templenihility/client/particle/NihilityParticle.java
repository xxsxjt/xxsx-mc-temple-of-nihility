package com.templenihility.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class NihilityParticle extends SingleQuadParticle {
    public enum Style {
        MOTE,
        RIPPLE,
        SHARD,
        ABYSS,
        CHAOS,
        VOID_SLASH,
        ZERO_SIGIL
    }

    private final SpriteSet sprites;
    private final Style style;
    private final float baseSize;
    private final float spin;
    private final float baseAlpha;
    private final double driftPhase;

    private NihilityParticle(ClientLevel level, double x, double y, double z,
                             double xSpeed, double ySpeed, double zSpeed,
                             RandomSource random, SpriteSet sprites, Style style) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites.get(random));
        this.sprites = sprites;
        this.style = style;
        this.hasPhysics = false;
        this.driftPhase = random.nextDouble() * Math.PI * 2.0;
        // Particle's velocity constructor adds vanilla random lift; preserve the emitter's intent.
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.roll = this.oRoll = (float) driftPhase;

        switch (style) {
            case MOTE -> {
                this.lifetime = 16 + random.nextInt(8);
                this.baseSize = 0.055F + random.nextFloat() * 0.028F;
                this.baseAlpha = 0.52F;
                this.spin = (random.nextFloat() - 0.5F) * 0.06F;
                this.friction = 0.93F;
                float tone = 0.78F + random.nextFloat() * 0.14F;
                setColor(tone - 0.02F, tone, tone + 0.03F);
            }
            case RIPPLE -> {
                this.lifetime = 18 + random.nextInt(6);
                this.baseSize = 0.12F + random.nextFloat() * 0.04F;
                this.baseAlpha = 0.54F;
                this.spin = 0.012F;
                this.friction = 0.72F;
                setColor(0.84F, 0.87F, 0.91F);
            }
            case SHARD -> {
                this.lifetime = 16 + random.nextInt(8);
                this.baseSize = 0.095F + random.nextFloat() * 0.035F;
                this.baseAlpha = 0.74F;
                this.spin = (random.nextBoolean() ? 1.0F : -1.0F) * (0.18F + random.nextFloat() * 0.10F);
                this.friction = 0.94F;
                this.xd *= 1.6;
                this.yd *= 1.6;
                this.zd *= 1.6;
                if (random.nextBoolean()) setColor(0.56F, 0.60F, 0.66F);
                else setColor(0.88F, 0.90F, 0.94F);
            }
            case ABYSS -> {
                this.lifetime = 20 + random.nextInt(10);
                this.baseSize = 0.095F + random.nextFloat() * 0.035F;
                this.baseAlpha = 0.78F;
                this.spin = (random.nextBoolean() ? 1.0F : -1.0F) * 0.10F;
                this.friction = 0.92F;
                if (random.nextBoolean()) setColor(0.14F, 0.16F, 0.20F);
                else setColor(0.64F, 0.68F, 0.73F);
            }
            case CHAOS -> {
                this.lifetime = 18 + random.nextInt(8);
                this.baseSize = 0.09F + random.nextFloat() * 0.035F;
                this.baseAlpha = 0.80F;
                this.spin = (random.nextFloat() - 0.5F) * 0.18F;
                this.friction = 0.86F;
                switch (random.nextInt(3)) {
                    case 0 -> setColor(0.92F, 0.94F, 0.96F);
                    case 1 -> setColor(0.48F, 0.52F, 0.57F);
                    default -> setColor(0.15F, 0.17F, 0.21F);
                }
            }
            case VOID_SLASH -> {
                this.lifetime = 9 + random.nextInt(5);
                this.baseSize = 0.22F + random.nextFloat() * 0.10F;
                this.baseAlpha = 0.86F;
                this.spin = (random.nextBoolean() ? 1.0F : -1.0F) * 0.24F;
                this.friction = 0.84F;
                if (random.nextBoolean()) setColor(0.90F, 0.92F, 0.95F);
                else setColor(0.24F, 0.27F, 0.32F);
            }
            case ZERO_SIGIL -> {
                this.lifetime = 14 + random.nextInt(6);
                this.baseSize = 0.18F + random.nextFloat() * 0.06F;
                this.baseAlpha = 0.82F;
                this.spin = (random.nextBoolean() ? 1.0F : -1.0F) * 0.018F;
                this.friction = 0.68F;
                this.roll = this.oRoll = (random.nextFloat() - 0.5F) * 0.18F;
                if (ySpeed < -0.001 || random.nextBoolean()) setColor(0.11F, 0.12F, 0.15F);
                else setColor(0.86F, 0.89F, 0.93F);
            }
            default -> throw new IllegalStateException("Unhandled style " + style);
        }
        this.quadSize = this.baseSize * switch (style) {
            case RIPPLE -> 0.65F;
            case ZERO_SIGIL -> 0.7F;
            case VOID_SLASH -> 0.75F;
            default -> 1.0F;
        };
        setAlpha(baseAlpha * cameraFade());
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime) {
            remove();
            return;
        }
        float progress = this.age / (float) this.lifetime;
        switch (style) {
            case MOTE -> {
                double angle = driftPhase + this.age * 0.22;
                this.xd += Math.cos(angle) * 0.0009;
                this.zd += Math.sin(angle) * 0.0009;
                this.yd += 0.0009;
                this.quadSize = baseSize * (0.78F + (float) Math.sin(progress * Math.PI) * 0.42F);
            }
            case RIPPLE -> {
                float smooth = progress * progress * (3.0F - 2.0F * progress);
                this.quadSize = baseSize * (0.62F + smooth * 0.95F);
            }
            case SHARD -> {
                this.yd -= 0.0012;
                this.quadSize = baseSize * (1.08F - progress * 0.45F);
            }
            case ABYSS -> {
                this.yd += 0.0042;
                this.xd += Math.sin(driftPhase + age * 0.2) * 0.0018;
                this.zd += Math.cos(driftPhase + age * 0.2) * 0.0018;
                this.quadSize = baseSize * (0.75F + (float) Math.sin(progress * Math.PI) * 0.55F);
            }
            case CHAOS -> {
                this.xd += Math.sin(driftPhase + age * 0.65) * 0.003;
                this.yd += Math.cos(driftPhase + age * 0.47) * 0.002;
                this.zd += Math.sin(driftPhase * 0.7 + age * 0.53) * 0.003;
                this.quadSize = baseSize * (0.65F + 0.35F * (float) Math.pow(Math.sin(age * 0.65 + driftPhase), 2));
            }
            case VOID_SLASH -> {
                this.quadSize = baseSize * (0.75F + (float) Math.sin(progress * Math.PI) * 0.55F);
            }
            case ZERO_SIGIL -> {
                this.quadSize = baseSize * (0.7F + progress * 1.15F);
            }
        }
        move(this.xd, this.yd, this.zd);
        this.xd *= this.friction;
        this.yd *= this.friction;
        this.zd *= this.friction;
        this.roll += spin;
        float fade = switch (style) {
            case MOTE, ABYSS -> (1.0F - progress) * (1.0F - progress * 0.35F);
            case RIPPLE, ZERO_SIGIL -> 1.0F - progress * progress;
            case SHARD, VOID_SLASH -> 1.0F - progress * progress * progress;
            case CHAOS -> (1.0F - progress) * (0.45F + 0.55F
                * (float) Math.pow(Math.sin(age * 0.65 + driftPhase), 2));
        };
        // Apply after motion every tick, including for third-person / spectator cameras.
        setAlpha(baseAlpha * fade * cameraFade());
        setSpriteFromAge(sprites);
    }

    private float cameraFade() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameRenderer == null) return 1.0F;
        var camera = minecraft.gameRenderer.getMainCamera();
        if (!camera.isInitialized()) return 1.0F;
        double dist = camera.position().distanceTo(new Vec3(this.x, this.y, this.z));
        if (dist <= 0.90) {
            return 0.0F;
        }
        return dist < 1.85
            ? Mth.clamp((float) ((dist - 0.90) / 0.95), 0.0F, 1.0F)
            : 1.0F;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return 0xF000F0;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Style style;

        public Provider(SpriteSet sprites, Style style) {
            this.sprites = sprites;
            this.style = style;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed,
                                       RandomSource random) {
            return new NihilityParticle(level, x, y, z, xSpeed, ySpeed, zSpeed,
                random, sprites, style);
        }
    }
}
