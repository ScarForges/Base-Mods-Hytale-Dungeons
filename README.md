# ScarForges Instances

> Mod de **portales de instancia y mundo** para Hytale.

---

## Qué hace este mod?

Añade **dos bloques portal** al juego:

| Bloque | Función | Destino |
|--------|---------|---------|
| **Scar_InstancePortal** | Crea una dungeon privada temporal | Instancia `ScarForges_Dungeon_01` (5 min) |
| **Scar_WorldPortal** | Teletransporta a otro mundo | Mundo `MUNDOSCAR` |

**Sin comandos. Sin configuración. Solo dos bloques.**

---

## Cómo funciona cada portal

### Portal de Instancia (`Scar_InstancePortal`)

1. El jugador pisa el bloque
2. Se crea una **copia privada** de la dungeon `ScarForges_Dungeon_01`
3. El jugador se teletransporta dentro
4. Aparece un título en pantalla: "Dungeon ScarForges — Tiempo: 5 minutos"
5. A los 4 min (60s restantes) aparece un aviso en chat
6. A los 4:50 (10s restantes) otro aviso
7. A los 5 min, la dungeon se cierra y el jugador vuelve a su posición original
8. Si el jugador re-pisa el portal antes de que expire, **reutiliza** su instancia activa

### Portal de Mundo (`Scar_WorldPortal`)

1. El jugador pisa el bloque
2. El código busca el mundo `MUNDOSCAR` en el servidor
3. **Si existe** → teletransporta al jugador (posición 0, 65, 0)
4. **Si no existe** → muestra un mensaje de error en chat: *"El mundo 'MUNDOSCAR' no existe"*

---

## Estructura del proyecto

```
src/main/java/com/scarforges/instances/
├── InstancesTutorialPlugin.java    ← Punto de entrada del mod
├── PortalInteraction.java          ← Lógica del portal de instancia
├── WorldPortalInteraction.java     ← Lógica del portal de mundo
└── InstanceManager.java            ← Creación y gestión de instancias

src/main/resources/
├── manifest.json                   ← Manifiesto del mod
└── Server/
    ├── Item/Items/
    │   ├── Scar_InstancePortal.json      ← Bloque portal (dungeon, violeta)
    │   ├── Scar_WorldPortal.json         ← Bloque portal (mundo, verde)
    │   └── Scar_PortalKey_Tutorial.json  ← Llave vanilla (opcional)
    ├── Instances/
    │   └── ScarForges_Dungeon_01/        ← Template de la dungeon
    ├── PortalTypes/
    │   └── Scar_DungeonTutorial.json     ← Config vanilla del portal type
    └── Languages/
        ├── fallback.lang
        ├── en-US/server.lang
        └── es-ES/server.lang
```

---

## Cómo funciona el código

### InstancesTutorialPlugin.java

Punto de entrada. En `setup()` registra las dos interacciones e inicializa el `InstanceManager`:

```java
PortalInteraction.register(this);        // "Scar_InstancePortal"
WorldPortalInteraction.register(this);   // "Scar_WorldPortal"
InstanceManager.initialize();
```

### PortalInteraction.java

Cuando un jugador pisa un bloque con `"Type": "Scar_InstancePortal"` en su `CollisionEnter`, Hytale llama a `firstRun()`:

```java
@Override
protected void firstRun(...) {
    // Verificar: es CollisionEnter, es jugador, no está ya teleportándose
    // Delegar al InstanceManager
    InstanceManager.getInstance().enterDungeon(playerId, player, playerRef, entityRef, cmd);
}
```

### WorldPortalInteraction.java

Mismo patrón pero para el mundo `MUNDOSCAR`:

```java
@Override
protected void firstRun(...) {
    World target = Universe.get().getWorld("MUNDOSCAR");
    if (target == null) {
        player.sendMessage("El mundo no existe");
        return;
    }
    cmd.addComponent(entityRef, Teleport.createForPlayer(target, spawnPos));
}
```

### InstanceManager.java

Gestiona instancias privadas con timer:

- `enterDungeon()` — Crea o reutiliza una instancia por jugador
- `scheduleSafeRemove()` — Programa avisos a 60s/10s y cierre a 5 min
- `broadcastToWorld()` — Envía mensajes a todos los jugadores en la instancia
- `buildReturnPoint()` — Calcula el punto de retorno del jugador

---

## Los bloques JSON

### Scar_InstancePortal.json (violeta)

```json
{
  "BlockType": {
    "HitboxType": "Pad_Portal",
    "Light": { "Color": "#8B5CF6", "Radius": 4 },
    "Interactions": {
      "CollisionEnter": {
        "Interactions": [{ "Type": "Scar_InstancePortal" }]
      }
    }
  }
}
```

### Scar_WorldPortal.json (verde)

```json
{
  "BlockType": {
    "HitboxType": "Pad_Portal",
    "Light": { "Color": "#2ECC71", "Radius": 4 },
    "Interactions": {
      "CollisionEnter": {
        "Interactions": [{ "Type": "Scar_WorldPortal" }]
      }
    }
  }
}
```

La diferencia visual:
- **Instancia** = luz violeta (`#8B5CF6`), textura azul
- **Mundo** = luz verde (`#2ECC71`), textura azul

Ambos usan la misma textura (`Platform_Magic_Blue2.png`) pero se distinguen por el color de la luz.

---

## Instalación

### Requisitos
- Hytale Server (versión actual)
- Java 25+

### Pasos

1. **Compilar**:
   ```bash
   ./gradlew build
   ```

2. **Copiar** `build/libs/ScarInstancesTutorial-1.0.0.jar` a la carpeta `mods/` del servidor

3. **Crear tu dungeon** en WorldBuilder y exportarla a `Server/Instances/ScarForges_Dungeon_01/`

4. **Colocar los bloques** en el mundo:
   ```
   /give @s Scar_InstancePortal    ← Portal violeta (dungeon)
   /give @s Scar_WorldPortal       ← Portal verde (mundo)
   ```

5. **Pisar el portal** y listo

---

## Conceptos clave de Hytale

| Concepto | Descripción |
|----------|-------------|
| **Instance Template** | Carpeta en `Server/Instances/<id>/` con mapa pre-fabricado |
| **CollisionEnter** | Evento que se dispara cuando un jugador pisa un bloque |
| **CommandBuffer** | Obligatorio para modificar componentes ECS durante procesamiento |
| **Teleport component** | Componente ECS que teletransporta al jugador al siguiente tick |
| **safeRemoveInstance** | Marca un mundo para auto-destruirse cuando quede vacío |
| **SimpleInstantInteraction** | Clase base para interacciones custom de un solo paso |
| **TranslationProperties** | Objeto en el JSON del item que define nombre y descripción directos |

---

## Traducciones

Hytale resuelve nombres de items así:
1. Si el item tiene `TranslationProperties.Name` → usa ese texto directo
2. Si no → genera la clave `server.items.<ItemId>.name` y busca en los `.lang`

Este mod usa `TranslationProperties` con texto directo en los JSON de cada item.
Los archivos `.lang` sirven como fallback adicional con claves `server.items.<Id>.name`.

---

## Personalización

Para cambiar los valores por defecto, edita las constantes en los archivos Java:

| Constante | Archivo | Valor por defecto |
|-----------|---------|-------------------|
| `INSTANCE_ID` | InstanceManager.java | `"ScarForges_Dungeon_01"` |
| `DISPLAY_NAME` | InstanceManager.java | `"Dungeon ScarForges"` |
| `TIME_LIMIT_SECONDS` | InstanceManager.java | `300` (5 minutos) |
| `TARGET_WORLD` | WorldPortalInteraction.java | `"MUNDOSCAR"` |
| `SPAWN_POS` | WorldPortalInteraction.java | `(0, 65, 0)` |

---

## Créditos

- **ScarForges** — Código y documentación
- Hytale Modding API por Hypixel Studios
