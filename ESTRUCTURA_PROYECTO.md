# Estructura del Proyecto UHC Manager

## Árbol de Archivos

```
UHC Manager/
├── build.gradle                          # Configuración de Gradle
├── settings.gradle                       # Settings de Gradle
├── gradle.properties                     # Propiedades de Gradle
├── gradle/
│   └── wrapper/
│       └── gradle-wrapper.properties    # Wrapper de Gradle
│
├── src/
│   └── main/
│       ├── java/
│       │   └── UHCPatata/
│       │       └── uHCManager/
│       │           ├── UHCManager.java                    # Clase principal del plugin
│       │           │
│       │           ├── config/
│       │           │   └── UHCConfig.java                # Sistema de configuración JSON
│       │           │
│       │           ├── timer/
│       │           │   ├── TimerState.java               # Estados del temporizador
│       │           │   └── UHCTimer.java                 # Temporizador independiente
│       │           │
│       │           ├── game/
│       │           │   ├── GamePhase.java                # Fases del juego
│       │           │   └── UHCGame.java                  # Gestor principal del juego
│       │           │
│       │           ├── commands/
│       │           │   └── UHCCommand.java               # Comandos /uhc
│       │           │
│       │           ├── managers/
│       │           │   ├── GameRuleManager.java          # Gestión de game rules
│       │           │   ├── WorldBorderManager.java       # Gestión de world border
│       │           │   ├── AnnouncementManager.java      # Sistema de anuncios
│       │           │   ├── ActionBarManager.java         # Gestión de ActionBar
│       │           │   └── LootTableManager.java         # Loot tables personalizadas
│       │           │
│       │           └── utils/
│       │               └── TimeFormatter.java            # Utilidades de formateo de tiempo
│       │
│       └── resources/
│           └── plugin.yml                              # Descriptor del plugin
│
├── README.md                             # Documentación completa para usuarios
├── AI_CONTEXT.md                         # Contexto técnico para desarrollo con IA
└── COMPILACION.md                        # Instrucciones de compilación

[Generado al compilar]
└── build/
    └── libs/
        └── UHC Manager-1.0.0.jar        # Plugin compilado

[Generado en runtime]
└── plugins/
    └── UHC Manager/
        └── uhc_config.json              # Configuración generada automáticamente
```

## Descripción de Componentes

### Clase Principal
- **UHCManager.java** (12 líneas): Punto de entrada del plugin, inicializa todos los componentes

### Configuración
- **UHCConfig.java** (200 líneas): Maneja carga/guardado de configuración JSON con Gson

### Sistema de Tiempo
- **TimerState.java** (7 líneas): Enum con estados del temporizador
- **UHCTimer.java** (138 líneas): Temporizador independiente del tickrate del servidor

### Lógica del Juego
- **GamePhase.java** (9 líneas): Enum con fases del juego
- **UHCGame.java** (298 líneas): Controlador principal que coordina todo el flujo del juego

### Comandos
- **UHCCommand.java** (227 líneas): Implementa todos los comandos /uhc con tab completion

### Gestores Especializados
- **GameRuleManager.java** (75 líneas): Aplica game rules a todas las dimensiones
- **WorldBorderManager.java** (65 líneas): Controla el world border con sincronización de dimensiones
- **AnnouncementManager.java** (81 líneas): Sistema de anuncios con titles y mensajes
- **ActionBarManager.java** (74 líneas): Muestra tiempo restante en ActionBar
- **LootTableManager.java** (67 líneas): Modifica drops de entidades en tiempo real

### Utilidades
- **TimeFormatter.java** (59 líneas): Funciones de formateo y parseo de tiempo

### Configuración
- **plugin.yml** (20 líneas): Descriptor del plugin para Paper
- **build.gradle** (56 líneas): Configuración de dependencias y compilación

### Documentación
- **README.md** (380 líneas): Guía completa para usuarios finales
- **AI_CONTEXT.md** (450 líneas): Documentación técnica para desarrollo con IA
- **COMPILACION.md** (85 líneas): Instrucciones de compilación y deployment

## Estadísticas del Proyecto

- **Total de clases Java**: 13
- **Total de líneas de código**: ~1,480
- **Paquetes**: 6 (main, config, timer, game, commands, managers, utils)
- **Dependencias externas**: Paper API, Gson
- **Archivos de configuración**: 3 (plugin.yml, build.gradle, uhc_config.json)
- **Archivos de documentación**: 3 (README.md, AI_CONTEXT.md, COMPILACION.md)

## Patrones de Diseño Utilizados

1. **Singleton implícito**: UHCManager es único por servidor
2. **Manager Pattern**: Separación de responsabilidades en managers especializados
3. **State Pattern**: Uso de enums para estados (TimerState, GamePhase)
4. **Observer Pattern**: Listeners de eventos (LootTableManager)
5. **Command Pattern**: Sistema de comandos con ejecutor y tab completer
6. **Facade Pattern**: UHCGame como fachada de todos los managers

## Tecnologías y APIs

- **Java**: 21
- **Paper API**: 1.21.10-R0.1-SNAPSHOT
- **Gson**: 2.10.1 (JSON parsing)
- **Adventure API**: Incluida en Paper (componentes de texto)
- **Bukkit Scheduler**: Para tareas asíncronas

## Características Técnicas

### Temporizador Independiente
- No depende de ticks del servidor
- Usa `System.currentTimeMillis()` para precisión
- Soporta pausa/reanudación sin pérdida de precisión

### Configuración Dinámica
- Formato JSON legible y editable
- Recargable en caliente con `/uhc reload`
- Modificable mediante comandos
- Valores por defecto automáticos

### Sistema Modular
- Cada manager es independiente
- Fácil de extender con nuevas funcionalidades
- Separación clara entre lógica y datos

### Multi-dimensión
- Game rules aplicadas a todas las dimensiones
- World border sincronizado entre Overworld/Nether
- Configuración de división por 8 para Nether

## Archivos Generados en Runtime

Al iniciar el plugin por primera vez:
1. Se crea el directorio `plugins/UHC Manager/`
2. Se genera `uhc_config.json` con valores por defecto
3. Los logs se escriben en la consola del servidor

## Compilación y Deployment

1. **Desarrollo**: Editar archivos .java en `src/main/java/`
2. **Compilación**: `gradle build` → genera JAR en `build/libs/`
3. **Testing**: `gradle runServer` → servidor de pruebas automático
4. **Deployment**: Copiar JAR a `plugins/` del servidor Paper

## Mantenimiento Futuro

### Para agregar nueva funcionalidad:
1. Crear nueva clase en el paquete apropiado
2. Si es manager, inicializar en `UHCGame`
3. Si es comando, agregar case en `UHCCommand`
4. Si requiere config, agregar en `createDefaultConfig()`
5. Actualizar documentación en README.md

### Para modificar comportamiento:
1. Editar configuración en `uhc_config.json`
2. O modificar lógica en la clase correspondiente
3. Recompilar si cambió código
4. Reiniciar servidor

## Notas Importantes

- El plugin REQUIERE Paper 1.21.10+, no funciona en Spigot vanilla
- Gson se incluye en el JAR final (no requiere instalación separada)
- Los game rules se aplican a TODAS las dimensiones automáticamente
- El temporizador es inmune al lag del servidor
- Toda la configuración es hot-reloadable excepto la estructura de código

## Contacto y Soporte

- **Autor**: Meliory
- **Website**: albertsanchez.es
- **Versión**: 1.0.0

---

**Última actualización**: 2025-12-09
