# Civilizations 0.3.1 — catálogo persistente de comerciantes

`CivilizationMarketService` añade un registro persistente de tiendas NPC vinculadas a una civilización.

Cada tienda conserva:
- ID de la tienda y de la civilización.
- ID del NPC comerciante y mundo.
- Nombre visible.
- Stock por material.

El catálogo se guarda en `civilization-markets.yml` y expone consultas por tienda o civilización para que NPC-LIFE y Economy puedan consumirlo. El saldo, el precio final y el checkout siguen perteneciendo a AETHERIUM-ECONOMY-AC; este módulo no crea dinero ni cobra por su cuenta.

El catálogo no genera NPC físicos todavía: la vinculación con la entidad viva de NPC-LIFE es una integración posterior.
