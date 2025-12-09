# UHC Manager - Plugin para Paper 1.21.10

Plugin completo y altamente configurable para gestionar partidas de UHC (Ultra Hardcore) en servidores Paper.

## Características Principales

- **Temporizador independiente del tickrate**: Sistema de tiempo real que no se ve afectado por el lag del servidor
- **Configuración externa en JSON**: Todos los parámetros modificables sin tocar código
- **Comandos completos**: Control total de la partida mediante comandos
- **World Border automático**: Cierre progresivo configurable
- **Sistema de anuncios**: Mensajes automáticos en momentos clave
- **ActionBar con tiempo**: Contador regresivo visible para todos los jugadores
- **Loot Tables personalizadas**: Modifica drops de entidades
- **Game Rules automáticas**: Aplicación de reglas a todas las dimensiones
- **Fases del juego**: Sistema de fases con eventos automatizados

## Instalación

1. Descarga el archivo `.jar` del plugin
2. Coloca el archivo en la carpeta `plugins/` de tu servidor Paper 1.21.10
3. Reinicia el servidor
4. El plugin generará automáticamente el archivo de configuración en `plugins/UHC Manager/uhc_config.json`

## Configuración

### Archivo de Configuración (uhc_config.json)

El plugin genera automáticamente un archivo de configuración con valores por defecto. Puedes modificarlo directamente o usar comandos.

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
  }
}
```

### Parámetros de Configuración

#### Generales
- `event_duration_seconds`: Duración total del evento en segundos (default: 10800 = 3 horas)

#### World Border
- `initial_size`: Tamaño inicial del borde (default: 2000)
- `final_size`: Tamaño final del borde antes del deathmatch (default: 100)
- `nether_sync`: Si el borde del Nether se sincroniza con el Overworld (default: true)
- `nether_divided_by_8`: Si el borde del Nether se divide entre 8 (default: true)

#### Player Spread (Teletransporte Determinista)
- `enabled`: Activar/desactivar el spread automático de jugadores (default: true)
- `spread_radius_percentage`: Porcentaje del radio del borde a usar para el spread (default: 0.7 = 70%)
- `start_angle_degrees`: Ángulo inicial de rotación para la distribución (default: 0.0)
- `use_overworld_only`: Teletransportar solo en el Overworld (default: true)

**Cómo funciona**: El sistema distribuye a los jugadores de forma **determinista** y equitativa en un círculo perfecto usando matemáticas trigonométricas. Con 4 jugadores, cada uno estará a 90 grados (N, E, S, O). Con 8 jugadores, cada 45 grados. **Sin aleatoriedad**.

#### Timings (todos en segundos)
- `countdown_seconds`: Duración de la cuenta regresiva inicial (default: 10)
- `announcement_interval_seconds`: Intervalo entre anuncios periódicos (default: 1800 = 30 min)
- `pvp_enable_at_seconds`: Cuándo se activa el PVP después del inicio (default: 10)
- `border_start_closing_at_seconds`: Cuándo empieza a cerrarse el borde (default: 5400 = 1.5h)
- `border_close_duration_seconds`: Duración del cierre del borde (default: 1800 = 30 min)
- `deathmatch_start_at_seconds`: Cuándo comienza el deathmatch (default: 9000 = 2.5h)

#### Custom Announcements
- `custom_announcement_times_seconds`: Array de tiempos (en segundos restantes) para anuncios personalizados

#### Game Rules
- `game_rules`: Mapa de game rules a aplicar en todas las dimensiones
- Puedes agregar cualquier game rule válida de Minecraft

#### Loot Tables
- `loot_tables`: Modificaciones a las tablas de loot de entidades
- `remove_items`: Items a eliminar de los drops
- `add_items`: Items a agregar con cantidad

## Comandos

Todos los comandos requieren el permiso `uhc.admin` (default: op)

### Comando Principal: `/uhc`

| Comando | Descripción | Ejemplo |
|---------|-------------|---------|
| `/uhc start` | Inicia el evento UHC | `/uhc start` |
| `/uhc stop` | Detiene el evento UHC | `/uhc stop` |
| `/uhc pause` | Pausa el temporizador | `/uhc pause` |
| `/uhc resume` | Reanuda el temporizador | `/uhc resume` |
| `/uhc reset` | Resetea todo el sistema | `/uhc reset` |
| `/uhc set <tiempo>` | Ajusta el tiempo transcurrido | `/uhc set 1h`<br>`/uhc set 30m`<br>`/uhc set 600s` |
| `/uhc config <clave> <valor>` | Modifica un valor de configuración | `/uhc config event_duration_seconds 7200` |
| `/uhc gamerule <regla> <valor>` | Aplica una game rule a todas las dimensiones | `/uhc gamerule naturalRegeneration false` |
| `/uhc reload` | Recarga la configuración desde el archivo | `/uhc reload` |
| `/uhc status` | Muestra el estado actual del UHC | `/uhc status` |

### Formatos de Tiempo

Para comandos que aceptan tiempo (como `/uhc set`):
- `1h` = 1 hora
- `30m` = 30 minutos
- `600s` = 600 segundos
- `3600` = 3600 segundos (si no se especifica unidad, se asume segundos)

## Fases del Juego

El plugin gestiona automáticamente las siguientes fases:

1. **WAITING**: Estado inicial, esperando que se inicie el evento
2. **COUNTDOWN**: Cuenta regresiva inicial (configurable, default 10s)
3. **GRACE_PERIOD**: Periodo de gracia sin PVP después del inicio
4. **PVP_ENABLED**: PVP activado (configurable cuándo)
5. **BORDER_CLOSING**: El borde está cerrándose hacia el tamaño final
6. **DEATHMATCH**: Borde cerrando a 0, batalla final
7. **FINISHED**: Evento finalizado

## Flujo Típico de una Partida

1. **Preparación**
   - Configura los parámetros en `uhc_config.json` o usa comandos `/uhc config`
   - Ajusta game rules si es necesario con `/uhc gamerule`

2. **Inicio** (`/uhc start`)
   - Se aplican todas las game rules configuradas
   - Se establece el tamaño inicial del world border
   - Comienza cuenta regresiva de 10 segundos (configurable)
   - Aparecen titles en pantalla
   - Los jugadores son teletransportados automáticamente a posiciones equidistantes

3. **Durante la Partida**
   - El temporizador corre independientemente del tickrate
   - ActionBar muestra tiempo restante constantemente
   - Anuncios automáticos cada 30 minutos (configurable)
   - Anuncios especiales cuando quedan tiempos específicos
   - PVP se activa automáticamente en el momento configurado
   - El borde comienza a cerrarse en el momento configurado

4. **Deathmatch**
   - Se activa automáticamente en el tiempo configurado
   - El borde se cierra hasta 0
   - Mensaje especial para todos los jugadores

5. **Finalización**
   - Al acabar el tiempo, mensaje de finalización
   - ActionBar se detiene
   - Puedes usar `/uhc reset` para preparar otra partida

## Sistema de Teletransporte Determinista

Una de las características clave del plugin es su **sistema de distribución matemática de jugadores**.

### Cómo Funciona

Al iniciar el evento UHC (después de la cuenta regresiva), todos los jugadores online son teletransportados automáticamente a posiciones calculadas matemáticamente:

1. **Distribución en Círculo Perfecto**:
   - Los jugadores se distribuyen uniformemente en un círculo
   - La distancia angular entre jugadores es siempre: `360° / número_de_jugadores`

2. **Ejemplos de Distribución**:
   - **2 jugadores**: 180° (opuestos)
   - **4 jugadores**: 90° cada uno (Norte, Este, Sur, Oeste)
   - **8 jugadores**: 45° cada uno
   - **16 jugadores**: 22.5° cada uno

3. **Fórmula Matemática**:
   ```
   Para cada jugador i:
   ángulo = (i × 360° / total_jugadores) + ángulo_inicial
   x = centro_x + radio × cos(ángulo)
   z = centro_z + radio × sin(ángulo)
   y = altura_del_terreno + 1
   ```

4. **Completamente Determinista**:
   - **NO hay aleatoriedad**
   - Siempre produce el mismo patrón para el mismo número de jugadores
   - Totalmente predecible y justo

### Configuración del Spread

```json
"player_spread": {
  "enabled": true,                    // Activar/desactivar
  "spread_radius_percentage": 0.7,    // 70% del radio del borde
  "start_angle_degrees": 0.0,         // Rotación inicial (0° = Este)
  "use_overworld_only": true          // Solo Overworld
}
```

- **spread_radius_percentage**: Controla qué tan lejos del centro se teletransportan (0.7 = 70% del radio del borde)
- **start_angle_degrees**: Permite rotar todo el patrón (útil si quieres que el primer jugador mire hacia una dirección específica)
- **use_overworld_only**: Si está en true, solo teletransporta en el Overworld, ignorando Nether y End

### Ejemplos Visuales

Con `initial_size: 2000` y `spread_radius_percentage: 0.7`:
- Radio de teletransporte: 1000 × 0.7 = 700 bloques del spawn

**4 jugadores**:
```
           Jugador 1 (0°, Norte)
                   |
                   |
Jugador 4 -------- ⊕ -------- Jugador 2 (90°, Este)
  (270°, Oeste)    |
                   |
           Jugador 3 (180°, Sur)
```

**8 jugadores**:
```
       J1
    J8    J2
  J7   ⊕    J3
    J6    J4
       J5
```

### Ventajas del Sistema

✅ **Justicia absoluta**: Todos los jugadores tienen la misma distancia al centro
✅ **Separación uniforme**: La distancia entre jugadores adyacentes es siempre la misma
✅ **Sin RNG**: No hay suerte/mala suerte con spawns
✅ **Reproducible**: Mismo resultado cada vez
✅ **Configurable**: Ajustable según preferencias

### Desactivar el Teletransporte

Si prefieres que los jugadores se queden en sus posiciones actuales:

```json
"player_spread": {
  "enabled": false
}
```

O por comando:
```
/uhc config player_spread.enabled false
```

## Sistema de Anuncios

### Anuncios Automáticos

- **Cuenta Regresiva**: Titles en pantalla durante los 10 segundos iniciales
- **Inicio del Juego**: Mensaje de inicio con title
- **PVP Activado**: Title y mensaje cuando se activa PVP
- **Borde Cerrando**: Aviso cuando el borde comienza a cerrarse
- **Deathmatch**: Title especial para la batalla final
- **Tiempo Restante**: Anuncios periódicos + anuncios en tiempos específicos

### Personalización

Todos los mensajes usan formato legacy de Minecraft:
- `&e` = Amarillo
- `&c` = Rojo
- `&a` = Verde
- `&l` = Negrita
- etc.

## ActionBar

El ActionBar muestra constantemente el tiempo restante con código de colores:
- **Amarillo**: Más de 5 minutos restantes
- **Dorado**: Entre 1 y 5 minutos restantes
- **Rojo**: Menos de 1 minuto restante

Se actualiza cada 0.5 segundos para mantener precisión sin sobrecargar.

## Loot Tables Personalizadas

Puedes modificar los drops de cualquier entidad:

```json
"loot_tables": {
  "minecraft:entities/ghast": {
    "remove_items": ["minecraft:ghast_tear"],
    "add_items": {
      "minecraft:gold_ingot": 3
    }
  },
  "minecraft:entities/zombie": {
    "add_items": {
      "minecraft:golden_apple": 1
    }
  }
}
```

Esto se aplica automáticamente cuando las entidades mueren.

## Game Rules

El plugin aplica automáticamente las game rules configuradas a **todas las dimensiones** (Overworld, Nether, End).

Game rules por defecto:
- `naturalRegeneration: false` - Sin regeneración natural
- `announceAdvancements: false` - Sin anuncio de logros
- `doPatrolSpawning: false` - Sin patrullas
- `randomTickSpeed: 3` - Velocidad de ticks
- `doTraderSpawning: false` - Sin comerciantes errantes
- `doInsomnia: false` - Sin phantoms

Puedes agregar cualquier game rule válida de Minecraft.

## Temporizador Independiente

Una de las características más importantes del plugin es su temporizador independiente:

- **No depende del tickrate**: Usa tiempo real del sistema
- **Preciso incluso con lag**: El servidor puede lagear sin afectar el temporizador
- **Pausable**: Puedes pausar y reanudar sin perder precisión
- **Ajustable**: Modifica el tiempo manualmente si es necesario
- **Estado visible**: Consulta el estado con `/uhc status`

## Permisos

| Permiso | Descripción | Default |
|---------|-------------|---------|
| `uhc.admin` | Permite usar todos los comandos /uhc | op |

## Compilación

### Requisitos
- Java 21
- Gradle

### Pasos
```bash
./gradlew build
```

El archivo .jar se generará en `build/libs/`

## Soporte y Contribuciones

- **Autor**: Meliory
- **Website**: albertsanchez.es
- **Versión**: 1.0.0
- **API**: Paper 1.21.10

## Licencia

Todos los derechos reservados.

## Créditos

Plugin desarrollado para gestionar eventos UHC de forma profesional y completamente configurable.

---

**Nota**: Este plugin está diseñado específicamente para Paper 1.21.10. No se garantiza compatibilidad con versiones anteriores o con Spigot/Bukkit vanilla.
