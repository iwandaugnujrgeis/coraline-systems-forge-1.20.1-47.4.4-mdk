package net.zharok01.coralinesystems.event.static_portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.zharok01.coralinesystems.CoralineSystems;
import net.zharok01.coralinesystems.block.MirrorBlock;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = CoralineSystems.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MirrorPortalManager {

    private static final Map<UUID, PortalState> SERVER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, PortalState> CLIENT_STATES = new ConcurrentHashMap<>();
    private MirrorPortalManager() {
    }

    private static final class PortalState {
        private boolean inPortalThisTick;
        private int ticksInPortal;
        private boolean justTeleported;
        private BlockPos contactPos;
        private Direction.Axis portalAxis;
    }

    private static PortalState coraline$getState(Player player) {
        Map<UUID, PortalState> states = player.level().isClientSide() ? CLIENT_STATES : SERVER_STATES;
        return states.computeIfAbsent(player.getUUID(), id -> new PortalState());
    }

    public static void setInPortal(Player player, BlockPos contactPos, Direction.Axis portalAxis) {
        PortalState state = coraline$getState(player);
        state.inPortalThisTick = true;
        if (state.contactPos == null) {
            state.contactPos = contactPos;
            state.portalAxis = portalAxis;
        }
    }

    public static int getTicksInPortal(Player player) {
        return coraline$getState(player).ticksInPortal;
    }

    @SubscribeEvent
    public static void coraline$onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Player player = event.player;
        if (player.level().isClientSide() && !player.isLocalPlayer()) {
            return;
        }
        PortalState state = coraline$getState(player);

        if (state.inPortalThisTick) {
            if (state.justTeleported || player.isOnPortalCooldown()) {
                if (!player.level().isClientSide()) {
                    player.setPortalCooldown(MirrorBlock.PORTAL_COOLDOWN_TICKS);
                }
            } else if (!state.justTeleported) {
                state.ticksInPortal = Math.min(state.ticksInPortal + 1, MirrorBlock.PORTAL_TICKS_REQUIRED);
                if (state.ticksInPortal >= MirrorBlock.PORTAL_TICKS_REQUIRED) {
                    state.justTeleported = true;
                    if (player instanceof ServerPlayer serverPlayer && player.level() instanceof ServerLevel serverLevel) {
                        if (MirrorBlock.coraline$teleportToReflection(
                                serverPlayer, serverLevel, state.contactPos, state.portalAxis)) {
                            player.setPortalCooldown(MirrorBlock.PORTAL_COOLDOWN_TICKS);
                        }
                    }
                }
            }
        } else {
            state.justTeleported = false;
            if (state.ticksInPortal > 0) {
                state.ticksInPortal = Math.max(state.ticksInPortal - 4, 0);
            }
        }

        state.inPortalThisTick = false;
        state.contactPos = null;
        state.portalAxis = null;
    }

    @SubscribeEvent
    public static void coraline$onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SERVER_STATES.remove(id);
        CLIENT_STATES.remove(id);
    }
}
