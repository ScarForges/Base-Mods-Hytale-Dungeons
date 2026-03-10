package com.scarforges.instances;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.teleport.PendingTeleport;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.logging.Logger;

/**
 * PortalInteraction — Bloque portal de instancia (Scar_InstancePortal).
 *
 * Cuando un jugador pisa este bloque, se crea una instancia privada
 * de dungeon (ScarForges_Dungeon_01) con timer de 5 minutos.
 *
 * Autor: ScarForges
 */
public class PortalInteraction extends SimpleInstantInteraction {

    private static final Logger LOGGER = Logger.getLogger("ScarInstances-Portal");

    public static final BuilderCodec<PortalInteraction> CODEC =
        BuilderCodec.builder(PortalInteraction.class, PortalInteraction::new,
            SimpleInstantInteraction.CODEC).build();

    public PortalInteraction() { super(); }

    /** Registra la interacción "Scar_InstancePortal" en el plugin. */
    public static void register(JavaPlugin plugin) {
        plugin.getCodecRegistry(Interaction.CODEC)
              .register("Scar_InstancePortal", PortalInteraction.class, CODEC);
    }

    @Override
    public WaitForDataFrom getWaitForDataFrom() {
        return WaitForDataFrom.Server;
    }

    @Override
    protected void firstRun(@Nonnull InteractionType interactionType,
                            @Nonnull InteractionContext context,
                            @Nonnull CooldownHandler cooldownHandler) {

        if (interactionType != InteractionType.CollisionEnter) return;

        Ref<EntityStore> entityRef = context.getEntity();
        if (entityRef == null || !entityRef.isValid()) return;

        CommandBuffer<EntityStore> cmd = context.getCommandBuffer();
        if (cmd == null) return;

        // Evitar doble teletransporte
        Archetype<EntityStore> arch = cmd.getArchetype(entityRef);
        if (arch.contains(Teleport.getComponentType())
         || arch.contains(PendingTeleport.getComponentType())) return;

        // Solo jugadores
        Player player       = cmd.getComponent(entityRef, Player.getComponentType());
        PlayerRef playerRef = cmd.getComponent(entityRef, PlayerRef.getComponentType());
        if (player == null || playerRef == null) return;

        LOGGER.fine("Instance portal triggered by " + playerRef.getUsername());

        // Delegar directamente al InstanceManager
        InstanceManager.getInstance().enterDungeon(
            playerRef.getUuid(), player, playerRef, entityRef, cmd
        );
    }
}
