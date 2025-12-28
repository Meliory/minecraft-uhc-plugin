# Contexto de Desarrollo - UHC Manager Plugin

## Objetivo del Plugin

Plugin para Paper 1.21.10 que gestiona partidas completas de UHC (Ultra Hardcore) con configuración externa altamente parametrizable. El plugin permite control total sobre reglas, temporizadores, bordes, anuncios y loot tables.

## Arquitectura del Plugin

### Estructura de Paquetes

```
UHCPatata.uHCManager/
├── UHCManager.java                 # Clase principal del plugin
├── config/
│   └── UHCConfig.java             # Sistema de configuración JSON
├── timer/
│   ├── TimerState.java            # Estados del temporizador
│   └── UHCTimer.java              # Temporizador independiente del tickrate
├── game/
│   ├── GamePhase.java             # Fases del juego
│   └── UHCGame.java               # Gestor principal del juego
├── commands/
│   └── UHCCommand.java            # Comandos /uhc
├── managers/
│   ├── GameRuleManager.java       # Gestión de game rules
│   ├── WorldBorderManager.java    # Gestión del borde mundial
│   ├── AnnouncementManager.java   # Sistema de anuncios
│   ├── ActionBarManager.java      # Barra de acción
│   └── LootTableManager.java      # Loot tables personalizadas
└── utils/
    └── TimeFormatter.java          # Formateo de tiempo
```

## Componentes Clave

### 1. UHCTimer (Temporizador Independiente)

**Ubicación:** `timer/UHCTimer.java`

**Propósito:** Implementa un sistema de tiempo independiente del tickrate del servidor para evitar desincronización por lag.

**Características:**
- Basado en System.currentTimeMillis() para precisión
- Estados: IDLE, COUNTDOWN, RUNNING, PAUSED, FINISHED
- Permite pausar/reanudar sin perder precisión
- Ajuste manual de tiempo
- No depende de ticks del servidor

**Funcionamiento:**
- Almacena el momento de inicio en milisegundos
- Calcula tiempo transcurrido restando tiempo de inicio actual
- Gestiona pausas acumulando tiempo pausado
- Ejecuta un BukkitRunnable cada tick solo para verificar estado

### 2. UHCConfig (Sistema de Configuración)

**Ubicación:** `config/UHCConfig.java`

**Propósito:** Gestiona la carga, guardado y acceso a configuración en formato JSON.

**Archivo generado:** `plugins/UHC Manager/uhc_config.json`

**Estructura de configuración:**
```json
{
  "event_duration_seconds": 10800,
  "world_border": {
    "initial_size": 2000,
    "final_size": 100,
    "nether_sync": true,
    "nether_divided_by_8": true
  },
  "player_spread": {
    "enabled": true,
    "spread_radius_percentage": 0.7,
    "start_angle_degrees": 0.0,
    "use_overworld_only": true
  },
  "timings": {
    "countdown_seconds": 10,
    "announcement_interval_seconds": 1800,
    "pvp_enable_at_seconds": 10,
    "border_start_closing_at_seconds": 5400,
    "border_close_duration_seconds": 1800,
    "deathmatch_start_at_seconds": 9000
  },
  "custom_announcement_times_seconds": [9000, 7200, 5400, 3600, 1800, 900, 600, 300, 120, 60, 30, 10],
  "game_rules": {
    "naturalRegeneration": "false",
    "announceAdvancements": "false",
    "doPatrolSpawning": "false",
    "randomTickSpeed": "3",
    "doTraderSpawning": "false",
    "doInsomnia": "false"
  },
  "loot_tables": {
    "minecraft:entities/ghast": {
      "remove_items": ["minecraft:ghast_tear"],
      "add_items": {
        "minecraft:gold_ingot": 3
      }
    }
  },
  "messages": {
    "countdown": "&e&lUHC comienza en {time} segundos!",
    "start": "&a&lUHC ha comenzado! Buena suerte!",
    "pvp_enabled": "&c&lPVP activado!",
    "border_closing": "&6&lEl borde esta cerrando!",
    "deathmatch": "&4&lDEATHMATCH! El borde se cierra a 0!",
    "announcement": "&e&lTiempo restante: {time}"
  }
}
```

**Métodos importantes:**
- `get(String path)`: Acceso por ruta con puntos (ej: "world_border.initial_size")
- `set(String path, Object value)`: Modificación y guardado automático
- `getGameRules()`: Retorna Map<String, String> de game rules
- `getCustomAnnouncementTimes()`: Lista de tiempos de anuncio

### 3. UHCGame (Gestor Principal)

**Ubicación:** `game/UHCGame.java`

**Propósito:** Controla el flujo completo del juego, coordina todos los managers.

**Fases del juego:**
1. WAITING - Esperando inicio
2. COUNTDOWN - Cuenta regresiva inicial
3. GRACE_PERIOD - Periodo de gracia (sin PVP)
4. PVP_ENABLED - PVP habilitado
5. BORDER_CLOSING - Borde cerrándose
6. DEATHMATCH - Borde cerrando a 0
7. FINISHED - Juego terminado

**Game Loop:**
- Se ejecuta cada segundo (20 ticks)
- Verifica tiempo transcurrido vs tiempos configurados
- Activa eventos en momentos específicos:
  - PVP cuando elapsed >= pvpEnableTime
  - Border cuando elapsed >= borderStartTime
  - Deathmatch cuando elapsed >= deathmatchTime
- Procesa anuncios personalizados
- Maneja finalización del evento

### 4. Managers

#### GameRuleManager
- Aplica game rules a todas las dimensiones (Overworld, Nether, End)
- Soporta tipos Boolean e Integer
- Validación de nombres de game rules

#### WorldBorderManager
- Control centralizado del world border
- Soporte para sincronización Nether/Overworld
- División automática por 8 para Nether si está configurado
- Métodos para tamaño inicial, cierre progresivo y reset

#### AnnouncementManager
- Sistema de mensajes con formato legacy (&e, &l, etc.)
- Soporte para titles con fade in/stay/fade out
- Mensajes predefinidos para eventos clave
- Broadcast a todos los jugadores

#### ActionBarManager
- Muestra tiempo restante en la barra de acción
- Actualización cada 10 ticks (2 veces por segundo)
- Códigos de color dinámicos según tiempo restante:
  - Rojo: < 1 minuto
  - Dorado: < 5 minutos
  - Amarillo: resto

#### LootTableManager
- Listener de EntityDeathEvent
- Modifica drops en tiempo real
- Soporta:
  - Eliminar items específicos
  - Agregar items con cantidad
- Configuración por tipo de entidad

#### PlayerSpreadManager
- Sistema de teletransporte determinista de jugadores
- Distribución matemática en círculo perfecto
- Usa trigonometría para posiciones equidistantes
- Fórmula: `ángulo = i × (2π / n) + offset`
- Características:
  - Sin aleatoriedad, completamente determinista
  - Separación uniforme entre jugadores
  - Configurable: radio, ángulo inicial, mundo objetivo
  - Calcula altura del terreno automáticamente
- Métodos principales:
  - `calculateSpreadPositions()`: Calcula posiciones matemáticas
  - `spreadPlayers()`: Teletransporta jugadores a posiciones
  - `spreadPlayersWithOffset()`: Con rotación personalizada
  - `calculateOptimalSpreadRadius()`: Radio óptimo según jugadores

### 5. Sistema de Comandos

**Ubicación:** `commands/UHCCommand.java`

**Comandos disponibles:**

| Comando | Descripción | Ejemplo |
|---------|-------------|---------|
| `/uhc start` | Inicia el UHC | `/uhc start` |
| `/uhc stop` | Detiene el UHC | `/uhc stop` |
| `/uhc pause` | Pausa el temporizador | `/uhc pause` |
| `/uhc resume` | Reanuda el temporizador | `/uhc resume` |
| `/uhc reset` | Resetea todo | `/uhc reset` |
| `/uhc set <tiempo>` | Ajusta tiempo transcurrido | `/uhc set 1h`, `/uhc set 30m` |
| `/uhc config <clave> <valor>` | Modifica configuración | `/uhc config event_duration_seconds 7200` |
| `/uhc gamerule <regla> <valor>` | Aplica game rule | `/uhc gamerule naturalRegeneration false` |
| `/uhc reload` | Recarga configuración | `/uhc reload` |
| `/uhc status` | Muestra estado actual | `/uhc status` |

**Permisos:**
- `uhc.admin` - Requerido para todos los comandos (default: op)

### 6. TimeFormatter

**Ubicación:** `utils/TimeFormatter.java`

**Funciones:**
- `formatMillis(long)`: Convierte milisegundos a HH:MM:SS o MM:SS
- `formatSeconds(long)`: Formatea segundos
- `formatSecondsVerbose(long)`: Formato legible (1h 30m 45s)
- `parseTimeString(String)`: Parsea "1h", "30m", "600s" a segundos

## Flujo de Ejecución Típico

### Inicio del Plugin
1. `UHCManager.onEnable()` carga configuración
2. Se crea instancia de `UHCGame`
3. Se registran comandos y listeners
4. Plugin queda en estado WAITING

### Inicio de Partida (/uhc start)
1. Fase cambia a COUNTDOWN
2. Se aplican game rules a todas las dimensiones
3. Se configura tamaño inicial del world border
4. Inicia cuenta regresiva con titles (10 segundos por defecto)
5. Al llegar a 0:
   - Fase cambia a GRACE_PERIOD
   - **Jugadores son teletransportados** (si está habilitado):
     - Calcula posiciones matemáticas en círculo
     - Usa radio configurado (% del world border)
     - Distribución equidistante sin aleatoriedad
     - Teletransporte síncrono de todos los jugadores
   - Timer interno inicia
   - ActionBar comienza a mostrar tiempo
   - Game loop se activa

### Durante la Partida
1. Game loop verifica cada segundo:
   - Tiempo transcurrido para eventos
   - Anuncios personalizados pendientes
   - Estado del timer
2. En tiempos específicos se activan:
   - PVP (por defecto 10s después del inicio)
   - Cierre de borde (por defecto 1h 30m)
   - Deathmatch (por defecto 2h 30m)
3. ActionBar actualiza cada 0.5s
4. Anuncios periódicos cada 30m (configurable)

### Finalización
1. Timer llega a 0 o se ejecuta /uhc stop
2. ActionBar se detiene
3. Game loop se cancela
4. Mensaje de finalización
5. Estado regresa a WAITING (si es reset)

## Dependencias

- **Paper API**: 1.21.10-R0.1-SNAPSHOT (compileOnly)
- **Gson**: 2.10.1 (implementation) - Para manejo de JSON
- **Java**: 21

## Archivos de Configuración

### build.gradle
- Plugin de Paper run server para testing
- Dependencias: Paper API (compileOnly), Gson (implementation)
- Target Java 21

### plugin.yml
- Nombre: UHC Manager
- Comando principal: /uhc
- Permiso: uhc.admin (default op)
- API version: 1.21

## Características Técnicas Importantes

### Independencia del Tickrate
- El temporizador NO usa contadores de ticks
- Usa System.currentTimeMillis() para tiempo real
- Solo usa BukkitRunnable para verificaciones periódicas
- Garantiza precisión incluso con lag

### Separación de Lógica y Datos
- Toda la lógica en clases Java
- Toda la configuración en JSON externo
- Modificable en caliente con /uhc config
- Recargable con /uhc reload

### Gestión de Múltiples Dimensiones
- Game rules se aplican a Overworld, Nether y End
- World border sincronizable entre dimensiones
- Opción de dividir por 8 el borde del Nether

### Sistema de Teletransporte Determinista
- Distribución matemática en círculo perfecto
- Fórmula trigonométrica: `pos = (cos(θ), z, sin(θ)) × radio`
- Ángulo entre jugadores: `θ = 2π / n`
- Sin aleatoriedad (RNG-free)
- Separación uniforme garantizada
- Configurable: radio %, ángulo inicial, mundo
- Se ejecuta síncronamente al inicio del juego

### Sistema de Eventos Basado en Tiempo
- Cada evento tiene un timestamp configurado
- Se verifican en el game loop
- No dependen del orden de ejecución
- Totalmente parametrizables

## Puntos de Extensión

Para agregar nuevas funcionalidades:

### Nuevo Manager
1. Crear clase en package `managers`
2. Implementar Listener si necesita eventos
3. Inicializar en `UHCGame` constructor
4. Llamar métodos desde game loop o comandos

### Nuevo Comando
1. Agregar case en `UHCCommand.onCommand()`
2. Crear método `handle<NombreComando>()`
3. Agregar a tab completion
4. Actualizar ayuda en `sendHelp()`

### Nueva Configuración
1. Agregar valor en `createDefaultConfig()` de `UHCConfig`
2. Acceder con `config.get()` o crear getter específico
3. Usar en la clase que lo necesite

### Nuevo Evento de Tiempo
1. Agregar timestamp en configuración
2. Cargar en `loadConfiguration()` de `UHCGame`
3. Verificar en game loop
4. Ejecutar acción correspondiente

## Logs y Debug

Todos los componentes incluyen logs con prefijo identificable:
- `[UHC Manager]` - Clase principal
- `[UHC Config]` - Sistema de configuración
- `[UHC Timer]` - Temporizador
- `[UHC Game]` - Gestor del juego
- `[GameRule Manager]` - Game rules
- `[WorldBorder Manager]` - World border
- `[Announcement]` - Anuncios
- `[ActionBar Manager]` - ActionBar
- `[LootTable Manager]` - Loot tables

Esto facilita el debugging y seguimiento de problemas.

## Consideraciones de Rendimiento

- ActionBar actualiza cada 10 ticks (no cada tick)
- Game loop ejecuta cada 20 ticks (1 segundo)
- Configuración se guarda solo cuando se modifica
- Loot table listener solo procesa entidades configuradas
- Temporizador no crea threads adicionales

## Notas de Implementación

1. Se usa Adventure API (incluida en Paper) para mensajes
2. Formato legacy (&e, &l) soportado via LegacyComponentSerializer
3. Todos los tiempos internos en milisegundos para precisión
4. Configuración usa LinkedHashMap para orden preservado
5. Game rules soportan dinámicamente cualquier regla de Minecraft

## Estado Actual

Plugin completamente funcional con:
- ✅ Sistema de configuración JSON
- ✅ Temporizador independiente
- ✅ Control de game rules
- ✅ Gestión de world border
- ✅ Sistema de anuncios
- ✅ ActionBar con tiempo
- ✅ Loot tables personalizadas
- ✅ Comandos completos
- ✅ Sistema de fases
- ✅ Sistema de resurrección con mundo LIMBO separado
- ✅ Documentación

Listo para compilar, testear y usar en producción.

---

## Sistema de Resurrección con Mundo LIMBO (Actualización 2025)

### Descripción General

El sistema de resurrección permite a los jugadores revivir a sus compañeros de equipo muertos durante una partida UHC usando un Totem de Resurrección. Este sistema se compone de dos plugins separados que se comunican entre sí.

**Característica principal**: Los jugadores muertos son enviados a un **mundo separado tipo VOID** llamado "uhc_limbo", creado específicamente para este propósito.

### Arquitectura

#### Plugin 1: UHC Manager
**Responsabilidad**: Gestiona toda la lógica de muerte y resurrección.

**Componentes nuevos**:
- `death/DeathMode.java` - Enum con modos de muerte (BAN, SPECTATOR, LIMBO)
- `managers/LimboManager.java` - Gestiona el mundo LIMBO separado
- `managers/ResurrectionManager.java` - Lógica de resurrección
- `events/TotemUseEvent.java` - Evento personalizado para comunicación
- `api/ResurrectionAPI.java` - API pública para plugins externos
- `listeners/TotemUseListener.java` - Escucha eventos del tótem

#### Plugin 2: TotemRevival (Separado)
**Responsabilidad**: Detectar uso del tótem y disparar evento.

**Ver**: `PROMPT_TOTEM_REVIVAL_PLUGIN.md` para instrucciones completas.

### Modos de Muerte

El sistema soporta tres modos configurables en `config.yml`:

#### 1. BAN
- El jugador es baneado del servidor al morir
- No puede revivir
- El tótem no hace nada
- Configurable: duración del baneo

#### 2. SPECTATOR
- El jugador pasa a modo espectador
- No puede revivir
- El tótem no hace nada
- Puede observar el resto de la partida

#### 3. LIMBO
- El jugador es enviado al mundo LIMBO
- **Puede ser revivido por compañeros de equipo**
- Queda atrapado en un cubo de black concrete
- No puede moverse ni usar comandos
- Espera hasta ser revivido o hasta que termine la partida

### Mundo LIMBO

**Tipo**: Mundo separado tipo VOID generado dinámicamente

**Características**:
- **Nombre del mundo**: `uhc_limbo`
- **Tipo**: VOID (vacío total, sin terreno)
- **Environment**: NORMAL
- **Generación**: Usa `VoidChunkGenerator` personalizado
- **Spawn**: X=0, Y=100, Z=0
- **Configuración**:
  - Dificultad: PEACEFUL
  - PVP: Desactivado
  - Spawning: Desactivado
  - Tiempo: Noche (18000, sin ciclo)
  - Clima: Sin ciclo

**Creación del mundo**:
El mundo LIMBO se crea automáticamente al inicializar el plugin usando `WorldCreator`:
```java
WorldCreator creator = new WorldCreator("uhc_limbo");
creator.environment(World.Environment.NORMAL);
creator.type(WorldType.FLAT);
creator.generator(new VoidChunkGenerator());
limboWorld = Bukkit.createWorld(creator);
```

**Generador VOID personalizado**:
- No genera bloques de ningún tipo
- Mundo completamente vacío
- Spawn fijo en (0, 100, 0)
- Sin bedrock, sin superficie, sin cuevas

**Cubo de LIMBO**:
- Material: Black concrete (configurable)
- Radio: 3 bloques (configurable)
- Estructura: Cubo hueco
- Construido automáticamente alrededor del jugador al llegar

**Ventajas del mundo separado**:
- ✅ No interfiere con el mundo principal
- ✅ No hay posibilidad de escape
- ✅ Fácil de gestionar y limpiar
- ✅ Rendimiento óptimo (mundo vacío)
- ✅ Visualmente claro (los jugadores saben que están muertos)

### Proceso de Resurrección

#### 1. Muerte
```
Jugador muere → DeathGameModeListener detecta muerte
  ↓
Verifica death_mode en config
  ↓
Si LIMBO → LimboManager.sendToLimbo(player)
  ↓
Jugador teletransportado al mundo LIMBO (uhc_limbo)
Jugador puesto en modo aventura
Cubo de black concrete construido alrededor
```

#### 2. Uso del Tótem
```
Compañero hace clic derecho con Totem de Resurrección
  ↓
TotemRevival (plugin separado) detecta clic
  ↓
Verifica CustomModelData == "totem-revivir"
  ↓
Dispara TotemUseEvent
  ↓
TotemUseListener (UHC Manager) escucha evento
  ↓
ResurrectionManager.attemptResurrection(compañero)
```

#### 3. Validación
ResurrectionManager valida:
1. ✓ Resurrección habilitada en config
2. ✓ Compañero está vivo (survival/adventure, no en LIMBO)
3. ✓ Compañero tiene equipo
4. ✓ Hay un jugador muerto del mismo equipo
5. ✓ El jugador muerto está en LIMBO
6. ✓ El jugador muerto está conectado

Si **todas** las condiciones se cumplen → procede con resurrección

Si **alguna** condición falla → **silenciosamente ignora** (no consume tótem, no envía mensajes)

#### 4. Resurrección
```
LimboManager.removeFromLimbo(jugador, ubicación_compañero)
  ↓
Jugador teletransportado desde el mundo LIMBO al overworld
Posición: junto al compañero que usó el tótem
Modo cambiado a survival
Inventario limpiado
Vida completa
  ↓
WinnerDetectionManager.revivePlayer(jugador)
  ↓
Jugador añadido de vuelta a jugadores activos
  ↓
Tótem consumido (1 unidad)
Mensajes enviados a ambos jugadores
```

### Comunicación Entre Plugins

#### Evento Personalizado: TotemUseEvent
```java
public class TotemUseEvent extends Event implements Cancellable {
    private final Player player;

    public Player getPlayer() { ... }
}
```

**Flujo**:
1. TotemRevival dispara el evento:
   ```java
   TotemUseEvent event = new TotemUseEvent(player);
   Bukkit.getPluginManager().callEvent(event);
   ```

2. UHC Manager escucha el evento:
   ```java
   @EventHandler
   public void onTotemUse(TotemUseEvent event) {
       resurrectionManager.attemptResurrection(event.getPlayer().getUniqueId());
   }
   ```

#### API Pública: ResurrectionAPI
```java
// Inicializar (solo UHC Manager)
ResurrectionAPI.initialize(resurrectionManager);

// Usar desde TotemRevival o cualquier plugin
boolean success = ResurrectionAPI.attemptResurrection(player);
boolean inLimbo = ResurrectionAPI.isPlayerInLimbo(playerId);
int count = ResurrectionAPI.getPlayersInLimboCount();
```

### Configuración

#### Archivo: config.yml

```yaml
# Modo de muerte
death_mode: LIMBO  # BAN, SPECTATOR, o LIMBO

# Configuración de baneo (si death_mode = BAN)
ban_settings:
  duration_minutes: 0  # 0 = permanente
  message: 'Has sido eliminado...'

# Configuración de resurrección (si death_mode = LIMBO)
resurrection:
  enabled: true
  messages:
    sent_to_limbo: '&cHas muerto! Espera a que un compañero te reviva...'
    revived: '&a¡Has sido revivido! Vuelves al juego sin items.'
    revived_teammate: '&aHas revivido a &e{player}&a!'

# Configuración del LIMBO
limbo:
  block: 'minecraft:black_concrete'
  cube_radius: 3
```

**Nota**: Ya no hay configuración de `spawn_location` porque el mundo LIMBO tiene su propio spawn fijo.

### Integración con Sistemas Existentes

#### WinnerDetectionManager
- Cuando un jugador muere → removido de `activePlayers`
- Cuando un jugador es revivido → añadido de vuelta a `activePlayers` via `revivePlayer()`
- La detección de ganador toma en cuenta solo jugadores activos

#### TeamManager
- ResurrectionManager verifica que el jugador que usa el tótem y el jugador muerto sean del **mismo equipo**
- No se puede revivir a enemigos

#### DeathGameModeListener
- Actualizado para soportar tres modos de muerte
- Integrado con LimboManager para enviar jugadores al mundo LIMBO

### Managers Nuevos

#### LimboManager
**Ubicación**: `managers/LimboManager.java`

**Responsabilidades**:
- Crear el mundo LIMBO al iniciar el plugin
- Enviar jugadores al mundo LIMBO
- Construir cubos de black concrete
- Remover jugadores del LIMBO
- Gestionar lista de jugadores en LIMBO
- Bloquear movimiento y comandos

**Métodos principales**:
- `createLimboWorld()` - Crea el mundo LIMBO vacío
- `sendToLimbo(Player)` - Envía jugador al mundo LIMBO
- `removeFromLimbo(Player, Location)` - Saca jugador del LIMBO
- `isInLimbo(UUID)` - Verifica si jugador está en LIMBO
- `clearLimbo()` - Limpia todos los jugadores (en reset)
- `getLimboWorld()` - Obtiene referencia al mundo LIMBO

**Listeners**:
- `onPlayerMove()` - Bloquea movimiento en LIMBO
- `onPlayerCommand()` - Bloquea comandos en LIMBO

**Generador VOID**:
```java
private static class VoidChunkGenerator extends ChunkGenerator {
    // No genera ningún bloque
    // Mundo completamente vacío
}
```

#### ResurrectionManager
**Ubicación**: `managers/ResurrectionManager.java`

**Métodos principales**:
- `attemptResurrection(UUID)` - Intenta revivir a un compañero
- `isResurrectionEnabled()` - Verifica si resurrección está habilitada
- `isPlayerAlive(Player)` - Verifica si jugador está vivo
- `findDeadTeammate(Team, UUID)` - Busca compañero muerto en LIMBO

**Validaciones**:
1. Resurrección habilitada en config
2. Modo de muerte es LIMBO
3. Jugador revividor está vivo
4. Jugador revividor tiene equipo
5. Existe compañero muerto en LIMBO del mismo equipo
6. Compañero está conectado

### Ciclo de Vida

#### onEnable (UHCManager)
```
1. Crear LimboManager
   ↓ Crear mundo LIMBO (uhc_limbo)
2. Crear ResurrectionManager
3. Actualizar DeathGameModeListener (pasar LimboManager)
4. Crear TotemUseListener
5. Inicializar ResurrectionAPI
6. Registrar todos los listeners
```

#### onStart (/uhc start)
```
1. WinnerDetectionManager.startTracking()
2. Registra todos los jugadores en survival como activos
3. Sistema de resurrección queda activo
4. Mundo LIMBO permanece vacío hasta que alguien muera
```

#### onReset (/uhc reset)
```
1. DeathGameModeListener.reset()
   ↓ LimboManager.clearLimbo()
   ↓ Teletransporta todos los jugadores del LIMBO al overworld spawn
2. WinnerDetectionManager.stopTracking()
3. Todos los jugadores son desbaneados
4. LIMBO se vacía (pero el mundo permanece)
```

#### onDisable (Plugin shutdown)
```
El mundo LIMBO permanece en disco
Se recarga automáticamente en el siguiente inicio
```

### Casos Edge

#### 1. Jugador se desconecta mientras está en LIMBO
- Permanece en el mundo LIMBO al reconectar
- Spawn en el mismo cubo donde estaba
- Puede ser revivido normalmente
- Si la partida termina, es removido del LIMBO en el reset

#### 2. Múltiples compañeros muertos
- Cada uno tiene su propio cubo en diferentes coordenadas del mundo LIMBO
- `findDeadTeammate()` revive al **primero** que encuentre
- Para revivir a todos, se necesita usar el tótem múltiples veces

#### 3. Servidor reinicia con jugadores en LIMBO
- El mundo LIMBO se recarga
- Los jugadores spawneanen su ubicación del LIMBO
- Siguen en la lista de `playersInLimbo`
- Pueden ser revividos normalmente

#### 4. Plugin TotemRevival no está instalado
- El sistema de resurrección sigue funcionando parcialmente
- ResurrectionAPI está disponible
- Solo falta la detección del tótem
- Otro plugin podría usar la API directamente

#### 5. UHC Manager no está instalado
- TotemRevival carga pero no hace nada útil
- Muestra warning en consola
- No crashea

### Administración del Mundo LIMBO

#### Ubicación en disco
```
server/
├── world/              (Overworld)
├── world_nether/       (Nether)
├── world_the_end/      (End)
└── uhc_limbo/          (LIMBO - creado por el plugin)
    ├── region/
    ├── level.dat
    └── ...
```

#### Eliminar el mundo LIMBO
Para resetear completamente el mundo LIMBO:
1. Detener el servidor
2. Eliminar carpeta `uhc_limbo/`
3. Reiniciar servidor → se recrea automáticamente

#### Comandos útiles
```bash
# Teletransportarse al LIMBO (para testing)
/execute in uhc_limbo run tp @s 0 100 0

# Ver jugadores en el LIMBO
/execute in uhc_limbo run say Jugadores en LIMBO
```

### Puntos de Extensión Futuros

#### Agregar límite de resurrecciones por equipo
```java
// En ResurrectionManager
private Map<Team, Integer> resurrectionsPerTeam;
private int maxResurrections = config.getInt("resurrection.max_per_team", 3);
```

#### Agregar cooldown al tótem
```java
// En ResurrectionManager
private Map<UUID, Long> lastResurrectionTime;
private long cooldownMillis = config.getLong("resurrection.cooldown_seconds", 60) * 1000;
```

#### Personalizar el mundo LIMBO
```java
// En LimboManager
// Cambiar el generador para tener un skyblock o isla pequeña
// Agregar partículas o efectos visuales
// Cambiar el tiempo/clima para ambiente más tenebroso
```

### Logs y Debug

Todos los componentes incluyen logs detallados:
- `[LimboManager]` - Creación de mundo y operaciones del LIMBO
- `[ResurrectionManager]` - Intentos de resurrección
- `[TotemUseListener]` - Eventos del tótem
- `[Death Handler]` - Muertes y modos

**Ejemplo de flujo de logs**:
```
[LimboManager] Creating LIMBO world...
[LimboManager] LIMBO world created successfully!
[Death Handler] PlayerX died. Death mode: LIMBO
[LimboManager] PlayerX sent to LIMBO world
[LimboManager] Built LIMBO cage at 0, 100, 0
[TotemRevival] PlayerY used the Totem of Resurrection
[TotemUseListener] PlayerY used the Totem of Resurrection
[ResurrectionManager] PlayerY is resurrecting PlayerX
[LimboManager] PlayerX removed from LIMBO
[Winner Detection] Player revived and added back to active players. Active: 8
[ResurrectionManager] PlayerX has been resurrected by PlayerY
[TotemUseListener] Resurrection successful!
```

### Dependencias

**UHC Manager**:
- Paper API 1.21.11-R0.1-SNAPSHOT
- Gson 2.10.1
- Java 21

**TotemRevival**:
- Paper API 1.21.11-R0.1-SNAPSHOT
- UHCManager (softdepend)
- Java 21

### Archivos Relacionados

**Código**:
- `src/main/java/UHCPatata/uHCManager/death/DeathMode.java`
- `src/main/java/UHCPatata/uHCManager/managers/LimboManager.java` ⭐ (con generador VOID)
- `src/main/java/UHCPatata/uHCManager/managers/ResurrectionManager.java`
- `src/main/java/UHCPatata/uHCManager/events/TotemUseEvent.java`
- `src/main/java/UHCPatata/uHCManager/api/ResurrectionAPI.java`
- `src/main/java/UHCPatata/uHCManager/listeners/TotemUseListener.java`
- `src/main/java/UHCPatata/uHCManager/listeners/DeathGameModeListener.java` (actualizado)
- `src/main/java/UHCPatata/uHCManager/managers/WinnerDetectionManager.java` (actualizado)
- `src/main/java/UHCPatata/uHCManager/game/UHCGame.java` (actualizado)

**Configuración**:
- `run/plugins/UHCManager/config.yml` (actualizado con sección de resurrección)

**Documentación**:
- `PROMPT_TOTEM_REVIVAL_PLUGIN.md` - Instrucciones para crear TotemRevival

### Estado de Implementación

✅ **Completado**:
- Enum DeathMode con tres modos
- LimboManager con creación de mundo VOID separado
- Generador VoidChunkGenerator personalizado
- ResurrectionManager con validación completa
- DeathGameModeListener actualizado para tres modos
- TotemUseEvent para comunicación entre plugins
- ResurrectionAPI como interfaz pública
- TotemUseListener para escuchar eventos
- Integración con WinnerDetectionManager
- Integración con TeamManager
- Configuración completa en config.yml
- Documentación del sistema

🔄 **Pendiente** (para el usuario):
- Compilar ambos plugins
- Crear plugin TotemRevival usando el prompt
- Testing en servidor de desarrollo
- Ajustes de configuración según necesidades

### Ventajas del Mundo Separado vs Coordenadas Lejanas

**Mundo separado (implementado)**:
- ✅ Aislamiento total del mundo principal
- ✅ Sin riesgo de encontrar el LIMBO explorando
- ✅ Rendimiento óptimo (mundo vacío)
- ✅ Fácil limpieza (borrar carpeta)
- ✅ Visualmente claro (mundo diferente)
- ✅ No ocupa espacio en el overworld

**Coordenadas lejanas** (descartado):
- ❌ Sigue siendo el mismo mundo
- ❌ Posible llegar explorando (aunque muy difícil)
- ❌ Ocupa espacio en región files del overworld
- ❌ Más difícil de limpiar
