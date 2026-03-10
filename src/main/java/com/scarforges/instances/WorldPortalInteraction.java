package com.scarforges.instances;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.teleport.PendingTeleport;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.logging.Logger;

/**
 * WorldPortalInteraction — Bloque portal de mundo (Scar_WorldPortal).
 *
 * Cuando un jugador pisa este bloque, se teletransporta al mundo
 * "MUNDOSCAR". Si el mundo no existe, muestra un mensaje de error.
 *
 * Autor: ScarForges
 */
public class WorldPortalInteraction extends SimpleInstantInteraction {

    private static final Logger LOGGER = Logger.getLogger("ScarInstances-WorldPortal");

    /** Nombre del mundo destino */
    public static final String TARGET_WORLD = "MUNDOSCAR";

    /** Posición de spawn en el mundo destino */
    private static final Vector3d SPAWN_POS = new Vector3d(0, 65, 0);

    public static final BuilderCodec<WorldPortalInteraction> CODEC =
        BuilderCodec.builder(WorldPortalInteraction.class, WorldPortalInteraction::new,
            SimpleInstantInteraction.CODEC).build();

    public WorldPortalInteraction() { super(); }

    /** Registra la interacción "Scar_WorldPortal" en el plugin. */
    public static void register(JavaPlugin plugin) {
        plugin.getCodecRegistry(Interaction.CODEC)
              .register("Scar_WorldPortal", WorldPortalInteraction.class, CODEC);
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

        // Buscar el mundo destino
        World targetWorld = Universe.get().getWorld(TARGET_WORLD);

        if (targetWorld == null || !targetWorld.isAlive()) {
            player.sendMessage(Message.join(
                Message.raw("[Portal] ").color("#E74C3C").bold(true),
                Message.raw("El mundo '" + TARGET_WORLD + "' no existe o no está cargado.")
                       .color("#F5B7B1")
            ));
            LOGGER.warning("Mundo '" + TARGET_WORLD + "' no encontrado.");
            return;
        }

        LOGGER.fine("World portal: " + playerRef.getUsername() + " → " + TARGET_WORLD);

        // Teletransportar al mundo destino
        Transform destination = new Transform(SPAWN_POS.clone(), Vector3f.NaN);
        Teleport teleport = Teleport.createForPlayer(targetWorld, destination);
        cmd.addComponent(entityRef, Teleport.getComponentType(), teleport);
    }
}
