package com.scarforges.instances;

import com.hypixel.hytale.builtin.instances.InstancesPlugin;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.EventTitleUtil;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * InstanceManager — Gestión sencilla de instancias de dungeon.
 *
 * Cada jugador que pise el portal de instancia obtiene su propia copia
 * privada de "ScarForges_Dungeon_01" con un límite de 5 minutos.
 *
 * Autor: ScarForges
 */
public class InstanceManager {

    private static final Logger LOGGER = Logger.getLogger("ScarInstances");

    // ── Configuración (hardcoded, sin portals.json) ──
    public static final String INSTANCE_ID       = "ScarForges_Dungeon_01";
    public static final String DISPLAY_NAME      = "Dungeon ScarForges";
    public static final int    TIME_LIMIT_SECONDS = 300;  // 5 minutos

    private static InstanceManager instance;

    private static final ScheduledExecutorService SCHEDULER =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ScarInstances-Cleanup");
            t.setDaemon(true);
            return t;
        });

    /** Instancias privadas activas:  playerUUID → World */
    private final Map<String, World> activeInstances = new ConcurrentHashMap<>();

    // ── Singleton ──

    private InstanceManager() {}

    public static InstanceManager getInstance() {
        if (instance == null) instance = new InstanceManager();
        return instance;
    }

    public static void initialize() {
        getInstance();
        LOGGER.info("InstanceManager inicializado.");
    }

    // ======================== ENTRADA ========================

    /**
     * Crea (o reutiliza) una instancia privada de dungeon para el jugador.
     */
    public void enterDungeon(UUID playerId, Player player, PlayerRef playerRef,
                              Ref<EntityStore> entityRef,
                              ComponentAccessor<EntityStore> accessor) {

        // Verificar que la plantilla existe
        if (!InstancesPlugin.doesInstanceAssetExist(INSTANCE_ID)) {
            sendMsg(player, "¡Template '" + INSTANCE_ID + "' no encontrado!");
            LOGGER.warning("Template de instancia no encontrado: " + INSTANCE_ID);
            return;
        }

        String key = playerId.toString();

        // Si el jugador ya tiene una instancia viva, reutilizarla
        World existing = activeInstances.get(key);
        if (existing != null && existing.isAlive()) {
            Transform returnPt = buildReturnPoint(entityRef, accessor);
            InstancesPlugin.teleportPlayerToInstance(entityRef, accessor, existing, returnPt);
            sendMsg(player, "Volviendo a " + DISPLAY_NAME + "...");
            scheduleTitle(playerRef, existing, 3);
            return;
        }
        // Limpiar referencia muerta
        if (existing != null) activeInstances.remove(key);

        // Crear nueva instancia
        sendMsg(player, "Creando " + DISPLAY_NAME + "... ¡Tienes 5 minutos!");

        World currentWorld = accessor.getExternalData().getWorld();
        Transform returnPt = buildReturnPoint(entityRef, accessor);

        CompletableFuture<World> future =
            InstancesPlugin.get().spawnInstance(INSTANCE_ID, currentWorld, returnPt);

        InstancesPlugin.teleportPlayerToLoadingInstance(entityRef, accessor, future, returnPt);

        future.thenAccept(world -> {
            activeInstances.put(key, world);
            scheduleSafeRemove(world);
            scheduleTitle(playerRef, world, 3);
            LOGGER.info("Instancia creada: " + world.getName()
                + " para " + playerRef.getUsername());
        }).exceptionally(ex -> {
            LOGGER.log(Level.WARNING, "Error creando instancia", ex);
            return null;
        });
    }

    // ==================== RETURN POINT ====================

    private Transform buildReturnPoint(Ref<EntityStore> entityRef,
                                        ComponentAccessor<EntityStore> accessor) {
        TransformComponent tc =
            accessor.getComponent(entityRef, TransformComponent.getComponentType());
        if (tc != null) {
            Transform t = tc.getTransform().clone();
            t.getPosition().add(new Vector3d(0, 0, 3));
            return t;
        }
        return new Transform(new Vector3d(0, 65, 0), Vector3f.NaN);
    }

    // ==================== TIMER / LIMPIEZA ====================

    private void scheduleSafeRemove(World world) {
        // Marcar para auto-destrucción cuando se vacíe
        SCHEDULER.schedule(() -> {
            try {
                if (world.isAlive()) InstancesPlugin.safeRemoveInstance(world);
            } catch (Exception e) {
                LOGGER.warning("Error en safeRemove: " + e.getMessage());
            }
        }, 15, TimeUnit.SECONDS);

        // Aviso a 60s
        if (TIME_LIMIT_SECONDS > 60) {
            SCHEDULER.schedule(() -> broadcastToWorld(world,
                    "¡La dungeon se cierra en 60 segundos!"),
                TIME_LIMIT_SECONDS - 60, TimeUnit.SECONDS);
        }
        // Aviso a 10s
        if (TIME_LIMIT_SECONDS > 10) {
            SCHEDULER.schedule(() -> broadcastToWorld(world,
                    "¡La dungeon se cierra en 10 segundos!"),
                TIME_LIMIT_SECONDS - 10, TimeUnit.SECONDS);
        }
        // Cierre forzado
        SCHEDULER.schedule(() -> {
            try {
                if (world.isAlive()) {
                    broadcastToWorld(world, "¡Tiempo agotado! Cerrando dungeon...");
                    Universe.get().removeWorld(world.getName());
                    activeInstances.values().removeIf(w ->
                        world.getName().equals(w.getName()));
                    LOGGER.info("Instancia cerrada: " + world.getName());
                }
            } catch (Exception e) {
                LOGGER.warning("Error cerrando instancia: " + e.getMessage());
            }
        }, TIME_LIMIT_SECONDS, TimeUnit.SECONDS);
    }

    // ==================== TITLE POPUP ====================

    private void scheduleTitle(PlayerRef playerRef, World world, int delaySecs) {
        SCHEDULER.schedule(() -> {
            try {
                if (!world.isAlive()) return;
                EventTitleUtil.showEventTitleToPlayer(
                    playerRef,
                    Message.raw(DISPLAY_NAME),
                    Message.raw("Tiempo: 5 minutos"),
                    true, null, 3.0f, 0.5f, 0.5f
                );
            } catch (Exception e) {
                LOGGER.fine("Error mostrando título: " + e.getMessage());
            }
        }, delaySecs, TimeUnit.SECONDS);
    }

    // ==================== BROADCAST ====================

    private void broadcastToWorld(World world, String text) {
        try {
            UUID worldUuid = world.getWorldConfig().getUuid();
            for (PlayerRef pRef : Universe.get().getPlayers()) {
                if (worldUuid.equals(pRef.getWorldUuid())) {
                    pRef.sendMessage(Message.join(
                        Message.raw("[Dungeon] ").color("#8B5CF6").bold(true),
                        Message.raw(text).color("#D4BFFF")
                    ));
                }
            }
        } catch (Exception e) {
            LOGGER.fine("Error de broadcast: " + e.getMessage());
        }
    }

    // ==================== UTIL ====================

    private void sendMsg(Player player, String text) {
        try {
            player.sendMessage(Message.join(
                Message.raw("[Dungeon] ").color("#8B5CF6").bold(true),
                Message.raw(text).color("#D4BFFF")
            ));
        } catch (Exception e) {
            LOGGER.fine("Error enviando mensaje: " + e.getMessage());
        }
    }
}
