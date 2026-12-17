# Civilizations 0.2.0 — diplomacia persistente

- Relaciones simétricas entre civilizaciones.
- Tratados persistentes en `diplomacy.yml`, con duración opcional y expiración.
- Tipos: TRADE, NON_AGGRESSION, MILITARY_ALLIANCE, OPEN_BORDERS, VASSALAGE y PEACE.
- Comandos administrativos: `/aeciv treaty <tipo> <civ1> <civ2> [horas]` y `/aeciv relation <civ1> <civ2>`.
- El comando valida que ambas civilizaciones existan.
- Los IDs de tratados son UUID para evitar rutas YAML ambiguas.
- Pruebas de simetría de pares diplomáticos y validación.

**Alcance:** se implementaron el modelo, persistencia y administración. La IA autónoma de gobernantes, guerras, embargos y diplomacia offline aún requieren integración posterior.