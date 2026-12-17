# Civilizations 0.3.3 — registro de comerciantes

El registro de mercados ahora permite localizar tiendas por mundo o por identidad de NPC, además de por civilización.

- `markets.forWorld(worldId)`
- `markets.forMerchantNpc(npcId)`
- `/aeciv market info <shopId>`

El ID del NPC se mantiene como identidad externa; el mercado no crea ni simula una entidad Minecraft por sí mismo. NPC-LIFE enlaza el perfil físico con el `shopId`. Economy sigue siendo autoridad sobre AC, precios, stock vendido y recibos.
