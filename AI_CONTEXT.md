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
- ✅ Documentación

Listo para compilar, testear y usar en producción.
