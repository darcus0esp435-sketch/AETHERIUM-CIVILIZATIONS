# AETHERIUM-CIVILIZATIONS

Sistema Paper 1.21.4 / Java 21 para simular civilizaciones visitantes de otros mundos, conectadas mediante portales interdimensionales.

## Decisiones del diseño
- Simulación viva: economía autónoma, familias, nacimientos, migraciones, profesiones, asentamientos, política, cultura y conflictos.
- Crecimiento natural y también intervención directa de las constelaciones.
- Las constelaciones tienen autoridad variable: gobernantes, protectoras, consejeras o figuras espirituales. Los habitantes mantienen voluntad y autonomía.
- Diplomacia avanzada: alianzas, tratados, comercio, pactos militares, espionaje, embargos, traiciones, matrimonios políticos, dinastías, sucesión, conspiraciones y cambios de régimen.
- Guerras oficiales y conflictos autónomos. Las conquistas pueden producir anexión, vasallaje, gobierno subordinado o independencia negociada.
- Los jugadores pueden integrarse en las sociedades, comerciar, trabajar, ser nobles, comandantes o gobernantes, y alterar su historia.
- Los habitantes son NPC simulados; no necesitan cuentas ni conexiones reales de Minecraft.
- Las ciudades lejanas avanzan por ciclos discretos y eventos programados, no mediante IA individual cada tick.

## Integraciones
AETHERIUM-NPC-LIFE materializa y controla NPC; AETHERIUM-PORTALES-DEL-MUNDO conecta mundos; AETHERIUM-ECONOMY-AC administra dinero y transacciones; AETHERIUM-DIVINIDADES aporta constelaciones; AETHERIUM-VISUALS y Aetherium-3D presentan diálogos, modelos y animaciones.

## Base 0.1.0
Implementa el registro persistente de civilizaciones y un ciclo de simulación agregado de población/economía, además de una vía de intervención de constelaciones. La diplomacia, familias detalladas, tiendas físicas y construcción automática se añadirán por subsistemas.
