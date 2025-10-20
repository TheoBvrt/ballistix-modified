package ballistix.api.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public class LaunchEvent extends Event implements ICancellableEvent {
    public static class LaunchMissileEvent extends LaunchEvent {
        public Level world;
        public BlockPos startPos;
        public LaunchMissileEvent(Level world, BlockPos startPos) {
            this.world = world;
            this.startPos = startPos;
        }
    }
}
