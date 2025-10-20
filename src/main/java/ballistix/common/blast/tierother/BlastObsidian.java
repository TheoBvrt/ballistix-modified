package ballistix.common.blast.tierother;

import ballistix.api.blast.IHasCustomRender;
import ballistix.api.event.BlastDamageEvent;
import ballistix.client.particle.ParticleOptionsBlastSmoke;
import ballistix.client.shake.CameraShakeEffect;
import ballistix.client.shake.CameraShakeManager;
import ballistix.common.blast.util.Blast;
import ballistix.common.block.subtype.SubtypeBlast;
import ballistix.common.settings.BallistixConstants;
import ballistix.prefab.utils.ParticleUtilities;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.logging.log4j.core.jmx.Server;

public class BlastObsidian extends Blast implements IHasCustomRender {

    public BlastObsidian(Level world, BlockPos position) {
        super(world, position);
    }

    @Override
    public boolean doExplode(int callCount) {
        super.doExplode(callCount);
        hasStarted = true;
        if (!world.isClientSide) {
            float radius = (float) BallistixConstants.EXPLOSIVE_OBSIDIAN_SIZE;

            Explosion explosion = world.explode(
                    null,
                    position.getX() + 0.5,
                    position.getY() + 2,
                    position.getZ() + 0.5,
                    radius,
                    Level.ExplosionInteraction.NONE // ou BLOCK si tu veux casser
            );
            // portée des dégâts
            var aabb = new net.minecraft.world.phys.AABB(
                    position.getX() + 0.5 - radius, position.getY() + 2 - radius, position.getZ() + 0.5 - radius,
                    position.getX() + 0.5 + radius, position.getY() + 2 + radius, position.getZ() + 0.5 + radius
            );

            Vec3 center = new Vec3(position.getX() + 0.5, position.getY() + 2, position.getZ() + 0.5);

            for (Entity e : world.getEntities(null, aabb)) {
                if (!(e instanceof LivingEntity living)) continue;
                if (!living.isAlive()) continue;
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
    @Override
    public float getBlastRadius() {
        return (float) BallistixConstants.EXPLOSIVE_OBSIDIAN_SIZE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void produceParticles() {
        double x = position.getX() + 0.5;
        double y = position.getY() + 2;
        double z = position.getZ() + 0.5;

        // === Fireball (plus longue et un poil plus large) ===
        ParticleOptions particle = new ParticleOptionsBlastSmoke().setParameters(
                1.0f, 1.0f, 1.0f, 1.2f,  -0.045f,  680,  true, true,  40, 0.96);
        ParticleUtilities.spawnParticleSphere(particle, x, y, z,
                120, 40 + 4, 90 + 4, 0.5, true);

        // === Center smokes (durée ↑, maintien proche) ===
        particle = new ParticleOptionsBlastSmoke().setParameters(
                0.85f, 0.85f, 0.85f, 1.1f,   0.000f, 720,  true, 0.962);
        ParticleUtilities.spawnParticleSphere(particle, x, y, z,
                180, 0, 20 + 4, 0.45, true);

        // === Plume montante qui s’étend (TRAIL) ===
        // On empile plusieurs "étages" légèrement plus hauts, taille croissante, légère gravité négative
        final int steps = 8;
        for (int i = 0; i < steps; i++) {
            float t = i / (float)(steps - 1);                 // 0 → 1
            float size = 1.0f + 1.6f * t;                     // s’étend progressivement
            int lifetime = 700 + (int)(480 * t);              // vit plus longtemps en haut
            double yOff = y + 0.32 * i;                       // élève chaque palier
            double speed = 0.38 + 0.06 * t;                   // un chouïa plus de poussée
            float r = 0.75f, g = 0.75f, b = 0.75f;            // gris doux pour la traînée

            ParticleOptions plume = new ParticleOptionsBlastSmoke().setParameters(
                    r, g, b, size,  -0.020f,  lifetime,  true, 0.967f);
            // angles élevés pour monter (et un peu de spread), même “+4” que ton élargissement
            ParticleUtilities.spawnParticleSphere(plume, x, yOff, z,
                    28, 35 + 4, 85 + 4, speed, true);
        }

        // === Shockwave au sol (inchangé sauf “+4” déjà present) ===
        double spawnSize = 3 + 4;
        double endSize = (BallistixConstants.EXPLOSIVE_OBSIDIAN_SIZE * 5) + 4;
        ParticleUtilities.progressGroundShockwave(world, x, z, 0.5, spawnSize, endSize, 0.2);
    }

    @Override
    public SubtypeBlast getBlastType() {
        return SubtypeBlast.obsidian;
    }
}
