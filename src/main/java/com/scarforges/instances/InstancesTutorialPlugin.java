package com.scarforges.instances;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.logging.Level;

/**
 * ScarForges Instances v1.0.0
 *
 * Mod con dos bloques portal:
 *   - Scar_InstancePortal → crea dungeon privada (5 min)
 *   - Scar_WorldPortal    → teletransporta al mundo MUNDOSCAR
 *
 * Autor: ScarForges
 */
public class InstancesTutorialPlugin extends JavaPlugin {

    private static InstancesTutorialPlugin instance;

    public InstancesTutorialPlugin(@NonNullDecl JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        super.setup();
        instance = this;

        getLogger().at(Level.INFO).log("=============================================");
        getLogger().at(Level.INFO).log("   ScarForges Instances v1.0.0");
        getLogger().at(Level.INFO).log("=============================================");

        // Registrar interacciones de los dos portales
        PortalInteraction.register(this);
        getLogger().at(Level.INFO).log("Registrado: Scar_InstancePortal");

        WorldPortalInteraction.register(this);
        getLogger().at(Level.INFO).log("Registrado: Scar_WorldPortal");

        // Inicializar gestor de instancias
        InstanceManager.initialize();

        getLogger().at(Level.INFO).log("Plugin cargado correctamente.");
    }

    @Override
    protected void start() {
        getLogger().at(Level.INFO).log("Plugin start() completado.");
    }

    public static InstancesTutorialPlugin getInstance() {
        return instance;
    }
}
