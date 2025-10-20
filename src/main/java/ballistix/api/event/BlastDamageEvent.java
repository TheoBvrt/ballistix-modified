package ballistix.api.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public class BlastDamageEvent extends Event implements ICancellableEvent {
    public static class BlastDamageMissileEvent extends BlastDamageEvent {
        public Level level;
        public LivingEntity entity;
        public BlastDamageMissileEvent(Level world, LivingEntity entity) {
            this.level = world;
            this.entity = entity;
        }
    }
}
