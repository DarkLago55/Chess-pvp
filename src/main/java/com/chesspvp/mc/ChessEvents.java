package com.chesspvp.mc;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Hooks the game events the mod listens to. */
public final class ChessEvents {
    private ChessEvents() {}

    public static void register() {
        ServerPlayerEvents.JOIN.register(ChessManager::onJoin);
        ServerPlayerEvents.LEAVE.register(player -> ChessManager.forget(player.getUUID()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> ChessManager.onRespawn(newPlayer, alive));
        ServerTickEvents.END_SERVER_TICK.register(ChessManager::serverTick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(PerkEngine::allowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(PerkEngine::afterDamage);
        ServerLivingEntityEvents.AFTER_DEATH.register(ChessManager::afterDeath);
    }
}
