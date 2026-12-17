# AETHERIUM Civilizations 0.3.2 — puente de comerciantes

Civilizations declara Economy como dependencia opcional mediante `softdepend` y localiza `NpcMarketApi` en Bukkit ServicesManager.

- Cada tienda persistente tiene ID, civilización, NPC comerciante, mundo, precio base y stock objetivo.
- La cuenta receptora es un UUID estable derivado de la civilización.
- Crear una tienda registra su metadata y su stock inicial en Economy.
- Cambiar un artículo sincroniza solo ese artículo.
- Al reiniciar, se actualiza la metadata, pero no se restaura el stock desde YAML: el stock vivo de SQLite en Economy conserva las ventas ya realizadas.

Comandos administrativos:
- `/aeciv market create <shopId> <civId> <npcId> <worldId> <nombre> [precioBase] [stockObjetivo]`
- `/aeciv market stock <shopId> <MATERIAL> <cantidad>`
- `/aeciv market list <civId>`

Si Economy no está instalado, el catálogo sigue guardándose localmente y se sincroniza cuando el proveedor está disponible en el siguiente arranque. La vinculación con entidades físicas de NPC-LIFE y el retiro del tesoro de la civilización siguen siendo fases separadas.
