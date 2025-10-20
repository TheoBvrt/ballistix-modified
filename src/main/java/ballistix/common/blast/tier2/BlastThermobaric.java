package ballistix.common.blast.tier2;

import java.util.Iterator;

import ballistix.api.blast.IHasCustomRender;
import ballistix.api.event.BlastDamageEvent;
import ballistix.client.particle.ParticleOptionsBlastSmoke;
import ballistix.client.particle.ParticleOptionsShockwave;
import ballistix.client.shake.CameraShakeEffect;
import ballistix.client.shake.CameraShakeManager;
import ballistix.common.blast.util.thread.raycast.ThreadDynamicRaycastBlast;
import ballistix.common.blast.util.BlastLasting;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.packet.type.client.particle.BlastParticleSpawnType;
import ballistix.common.packet.type.client.particle.PacketSpawnBlastParticle;
import ballistix.common.settings.BallistixConstants;
import ballistix.compatibility.griefdefender.GriefDefenderHandler;
import ballistix.prefab.utils.ParticleUtilities;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public class BlastThermobaric extends BlastLasting implements IHasCustomRender {

    public BlastThermobaric(Level world, BlockPos position) {
        super(world, position);
    }

    @Override
    public void doPreExplode() {
        if (!world.isClientSide) {
            thread = new ThreadDynamicRaycastBlast(world, position, (int) BallistixConstants.EXPLOSIVE_THERMOBARIC_SIZE, (float) BallistixConstants.EXPLOSIVE_THERMOBARIC_ENERGY, null);
            thread.start();
        }

    }

    private ThreadDynamicRaycastBlast thread;
    private int pertick = -1;
    private Iterator<BlockPos> cachedIterator;


    @Override
    public boolean doExplode(int callCount) {
        super.doExplode(callCount);
        hasStarted = true;
        if (!world.isClientSide) {
            float radius = (float) 20;

            // Explosion vanilla pour le son / particules / knockback
            Explosion explosion = world.explode(
                    null,
                    position.getX() + 0.5,
                    position.getY() + 2,
                    position.getZ() + 0.5,
                    radius / 2,
                    Level.ExplosionInteraction.NONE // ou BLOCK si tu veux casser
            );

            var aabb = new net.minecraft.world.phys.AABB(
                    position.getX() + 0.5 - radius, position.getY() + 2 - radius, position.getZ() + 0.5 - radius,
                    position.getX() + 0.5 + radius, position.getY() + 2 + radius, position.getZ() + 0.5 + radius
            );

            Vec3 center = new Vec3(position.getX() + 0.5, position.getY() + 2, position.getZ() + 0.5);
            double radiusSquared = radius * radius;

            for (Entity e : world.getEntities(null, aabb)) {
                if (!(e instanceof LivingEntity living)) continue;
                if (!living.isAlive()) continue;

                double dx = e.getX() - center.x;
                double dy = e.getY() - center.y;
                double dz = e.getZ() - center.z;
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq > radiusSquared) continue; // trop loin → aucun dégât

                float fixedDamage = 50;
                DamageSource source = world.damageSources().explosion(explosion);
                living.hurt(source, fixedDamage);
                NeoForge.EVENT_BUS.post(
                        new BlastDamageEvent.BlastDamageMissileEvent(
                                world, living
                        )
                );
            }


        } else {
            produceParticles();
        }
        return true;
    }
    private boolean hasShaken = false;

    @Override
    @OnlyIn(Dist.CLIENT)
    public void produceParticles() {
        double x = position.getX() + 0.5;
        double y = position.getY() + 0.5;
        double z = position.getZ() + 0.5;

        double initialSpeed = 1.5;

        if (ticksSinceBlastStart < 5) {
            // Fireball (inchangé)
            ParticleOptions particle = new ParticleOptionsBlastSmoke()
                    .setParameters(1.0f, 1.0f, 1.0f, 3f, -0.045f, 1500, true, true, 200, 0.97);
            ParticleUtilities.spawnParticleSphere(particle, x, y, z, 250, 10, 90, initialSpeed, true);

            // === Centersmokes fast falling — étale plus, reste court ===
            initialSpeed = 1.3;
            particle = new ParticleOptionsBlastSmoke()
                    .setParameters(0.50f, 0.50f, 0.50f, 2.6f, 0.050f, 640, true, 0.948);
            ParticleUtilities.spawnParticleSphere(particle, x, y, z,
                    135,   // count
                    14, 38, // angles bas → s’étale
                    initialSpeed, true);

            // === Centersmokes very slow falling — planage court mais large ===
            initialSpeed = 1.2;
            particle = new ParticleOptionsBlastSmoke()
                    .setParameters(0.48f, 0.48f, 0.48f, 2.6f, 0.014f, 700, true, 0.950);
            ParticleUtilities.spawnParticleSphere(particle, x, y, z,
                    170,
                    16, 40,
                    initialSpeed, true);

            // === Centersmokes rising — volume central sans fuite ===
            initialSpeed = 1.05;
            particle = new ParticleOptionsBlastSmoke()
                    .setParameters(0.52f, 0.52f, 0.52f, 2.5f, -0.015f, 940, true, 0.968);
            ParticleUtilities.spawnParticleSphere(particle, x, y, z,
                    120,
                    20, 75,
                    initialSpeed, true);

            // === GROUND SKIRT — large ceinture très basse et courte ===
            // Anneau interne
            initialSpeed = 1.35;
            particle = new ParticleOptionsBlastSmoke()
                    .setParameters(0.44f, 0.44f, 0.44f, 2.4f, 0.060f, 520, true, 0.940);
            ParticleUtilities.spawnParticleSphere(particle, x, y + 0.1, z,
                    160,
                    8, 22,
                    initialSpeed, true);

            // Anneau externe
            initialSpeed = 1.45;
            particle = new ParticleOptionsBlastSmoke()
                    .setParameters(0.42f, 0.42f, 0.42f, 2.3f, 0.065f, 460, true, 0.938);
            ParticleUtilities.spawnParticleSphere(particle, x, y + 0.1, z,
                    140,
                    6, 18,
                    initialSpeed, true);

            // Shockwave (inchangé)
            if (ticksSinceBlastStart == 2) {
                initialSpeed = 1.5;
                particle = new ParticleOptionsShockwave().setParameters(1, 1, 1, 1, 3, 150, false, 1);
                ParticleUtilities.spawnParticleRing(particle, x, y + 25, z, 200, initialSpeed, false);
            }
        } else if (ticksSinceBlastStart < 1500) {
            // Centersmokes rising (inchangé)
            initialSpeed = 0.7;
            ParticleOptions particle = new ParticleOptionsBlastSmoke()
                    .setParameters(0.40625f / 0.8f, 0.40625f / 0.8f, 0.40625f / 0.8f, 3f, -0.045f,
                            Mth.clamp(1500 - ticksSinceBlastStart, 1, 1500), true, 0.975);
            ParticleUtilities.spawnParticleSphere(particle, x, y + 0.024f * ticksSinceBlastStart, z, 1, -20, 20, initialSpeed, true);

            if (ticksSinceBlastStart < 1250) {
                // Centerfire rising (inchangé)
                initialSpeed = 0.5;
                particle = new ParticleOptionsBlastSmoke()
                        .setParameters(1.0f, 1.0f, 1.0f, 3f, -0.045f,
                                Mth.clamp(1250 - ticksSinceBlastStart, 1, 1250), true, true, 500, 0.97);
                ParticleUtilities.spawnParticleSphere(particle, x, y + 0.033f * ticksSinceBlastStart, z, 1, -20, 20, initialSpeed, true);
            }
        }

        // Shockwave guard (inchangé)
        double spawnSize = 3;
        double endSize = BallistixConstants.EXPLOSIVE_THERMOBARIC_SIZE * 5;
        int diff = (int) (endSize - spawnSize);
        if (ticksSinceBlastStart > diff) return;
    }


    // 1) Utilitaire: récupère la hauteur de surface (sol) à (x,z)
    private static double findSurfaceY(Level level, double x, double z) {
        int sx = Mth.floor(x);
        int sz = Mth.floor(z);

        // Heightmap qui considère les blocs solides (y compris feuilles/fluids selon config)
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sx, sz);

        // Petit epsilon pour éviter les collisions immédiates avec le bloc
        return y + 0.01;
    }


    @Override
    public boolean isInstantaneous() {
        return false;
    }

    @Override
    public SubtypeBlast getBlastType() {
        return SubtypeBlast.thermobaric;
    }
    // TODO: Finish block model

    @Override
    public boolean isDoneCalculating() {
        if (world.isClientSide) {
            return shouldRenderCustomClient;
        }
        return thread == null || thread.isComplete;
    }

    @Override
    public boolean shouldRender() {
        return pertick > 0;
    }

}
