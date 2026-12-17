# Civilizaciones — ciclo económico agregado

Se agrega CivilizationEconomyCycle y se integra en CivilizationService.simulateElapsedTime().

Cada ciclo calcula:
- Producción de alimentos por población y hora.
- Consumo de alimentos.
- Ingresos del tesoro.
- Estabilidad según disponibilidad de alimentos.
- Límite de recuperación offline configurable (simulation.max-offline-catchup-hours).

Configuración:
- economy.food-production-per-capita-hour (por defecto 0.025).
- economy.treasury-income-per-capita-hour (por defecto 0.01).

La simulación se realiza por lotes y con saturación numérica, no ejecutando una IA por NPC en cada tick. Todavía no representa rutas comerciales, precios por mercado ni decisiones autónomas de gobernantes.