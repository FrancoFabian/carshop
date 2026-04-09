# Carshop — cambios requeridos para soportar reconciliación de precio/stock antes de checkout

> Documento 1 de la serie.
> Este documento se enfoca solo en `carshop`, pero deja explícitas las dependencias y contratos que deberán implementarse en `catalog-service` y `checkout-service` para mantener coherencia end-to-end.
>
> Base de diseño:
> - `carshop` hoy ya trabaja con snapshot de producto/precio dentro del carrito y no debería absorber checkout ni payment. fileciteturn0file0
> - `catalog-service` hoy mezcla catálogo local y detalle vivo desde SYSCOM, por lo que ya existe una distinción real entre snapshot local y dato fresco. fileciteturn0file3
> - La API de SYSCOM tiene endpoints de producto individual y generación de pedido, lo que refuerza que la validación viva debe ocurrir antes del pedido, no durante browsing normal. fileciteturn0file4

---

## 1. Objetivo de este cambio

Evolucionar `carshop` para que deje de ser solo un carrito CRUD con snapshot estático y se convierta en un **carrito con reconciliación controlada** de precio y disponibilidad, sin convertirlo en `checkout-service` ni en `payment-service`.

El cambio debe resolver el problema real actual:

- el usuario puede agregar un producto desde el listado con precio/stock de snapshot local;
- luego puede ver el mismo producto en PDP con precio/stock vivos desde SYSCOM;
- después puede volver a interactuar con ese mismo producto en carrito;
- si `carshop` no tiene lógica de reconciliación, puede terminar con un mismo `producto_id` representado con información vieja o inconsistente respecto a la información fresca.

---

## 2. Problema actual

## 2.1 Situación funcional actual

Hoy el ecosistema tiene dos fuentes de verdad operativas para el mismo producto:

### A. Snapshot local
Usado en:
- listado de productos / PLP
- navegación general
- data batch o sincronizada al catálogo local

### B. Snapshot vivo
Usado en:
- vista detalle / PDP
- llamada live al producto vía `catalog-service` contra SYSCOM

Esto provoca una asimetría:

- un producto agregado desde PLP puede entrar al carrito con snapshot viejo;
- el mismo producto, consultado después desde PDP, puede revelar precio/stock más frescos;
- hoy `carshop` no tiene una política explícita fuerte para reconciliar ambos escenarios.

---

## 2.2 Síntoma principal

**El mismo `producto_id` puede vivir en el carrito con un snapshot que ya no es el más fresco disponible dentro del propio flujo del usuario.**

Eso genera problemas como:

- total del carrito inconsistente;
- badges/precios UI que no reflejan la mejor información conocida;
- mezcla de stock viejo con precio nuevo o viceversa;
- imposibilidad de explicar con claridad al usuario por qué cambió el total;
- lógica difusa entre carrito y checkout.

---

## 2.3 Qué no debe hacerse

Para resolver esto, **no** se debe:

- mover esta lógica a `payment-service`;
- crear múltiples líneas para el mismo `producto_id` con snapshots distintos;
- confiar en el snapshot del carrito como verdad final de compra;
- mutar automáticamente el carrito solo porque el usuario abrió un PDP, sin una acción explícita de carrito;
- usar `carshop` para generar pedidos directamente hacia SYSCOM.

Eso rompería el bounded context actual de `carshop`, que debe seguir enfocado en estado del carrito y reconciliación previa, no en cierre transaccional de compra. fileciteturn0file0

---

## 3. Decisión funcional propuesta

## Regla canónica principal

**1 `producto_id` = 1 sola línea de carrito**

Y además:

**si llega información más fresca del mismo producto, la línea existente se reconcilia; no se duplica.**

### Prioridad de frescura recomendada

```text
SYSCOM_LIVE > CATALOG_REFRESHED > CATALOG_BATCH
```

Esto implica:

- si un producto entra desde PLP con snapshot batch;
- y después se vuelve a agregar desde PDP con snapshot live;
- entonces debe ganar el snapshot live y actualizar la misma línea existente.

---

## 4. Alcance exacto del cambio en `carshop`

`carshop` debe quedar responsable de:

- guardar snapshot de producto/precio/stock al agregar al carrito;
- identificar el origen y frescura del snapshot;
- reconciliar la línea si entra un snapshot más fresco del mismo producto;
- registrar si precio o disponibilidad cambiaron;
- exponer flags para UI;
- permitir refresh explícito del carrito o de un item;
- seguir dejando la validación final obligatoria a `checkout-service`.

---

## 5. Flujo objetivo

```mermaid
flowchart TD
    A[Usuario navega PLP] --> B[Catalog local snapshot]
    B --> C[Add to cart desde PLP]
    C --> D[Carshop crea o actualiza item con snapshot local]

    E[Usuario entra a PDP] --> F[Catalog live contra SYSCOM]
    F --> G[Add to cart desde PDP]
    G --> H[Carshop busca item existente por producto_id]

    H --> I{Existe item?}
    I -- No --> J[Crear item con snapshot live]
    I -- Sí --> K[Comparar frescura snapshot actual vs snapshot entrante]
    K --> L{Entrante es mas fresco?}
    L -- Sí --> M[Reconciliar item existente]
    L -- No --> N[Conservar snapshot actual]
    M --> O[Incrementar cantidad si aplica]
    N --> O

    O --> P[Responder carrito con flags de cambio]

    P --> Q[Usuario abre carrito]
    Q --> R[Opcional: price-check o refresh explicito]
    R --> S[Checkout-service valida nuevamente antes de generar pedido]
```

---

## 6. Cambios requeridos en modelo de dominio

## 6.1 Cambios en `CartItem`

Hoy `CartItem` ya contiene snapshot de producto y precios. Debe extenderse para representar reconciliación y frescura. fileciteturn0file0

### Nuevos campos propuestos

#### Identidad y frescura
- `snapshotSource`
- `snapshotValidatedAt`
- `snapshotLastSeenAt`
- `snapshotFreshnessRank`

#### Estado de precio
- `priceStatus`
- `previousUnitAmountCents`
- `currentUnitAmountCents`
- `priceChangedAt`

#### Estado de disponibilidad
- `stockStatus`
- `previousAvailableQuantity`
- `currentAvailableQuantity`
- `stockChangedAt`

#### Control de validación
- `requiresCheckoutValidation`
- `requiresUserAttention`

### Enumeraciones propuestas

#### `SnapshotSource`
- `CATALOG_BATCH`
- `CATALOG_REFRESHED`
- `SYSCOM_LIVE`

#### `PriceStatus`
- `NOT_VALIDATED`
- `CURRENT`
- `CHANGED_UP`
- `CHANGED_DOWN`

#### `StockStatus`
- `NOT_VALIDATED`
- `CURRENT`
- `REDUCED`
- `OUT_OF_STOCK`

---

## 6.2 Regla de reconciliación en dominio

Agregar una operación de dominio tipo:

```text
CartItem.reconcileWith(newSnapshot)
```

### Reglas internas

1. comparar frescura del snapshot actual vs entrante;
2. si el entrante es más fresco:
   - actualizar snapshot visible del item;
   - guardar valores previos si hubo cambio;
   - recalcular flags de precio/stock;
3. si no es más fresco:
   - no degradar el item;
4. nunca crear una segunda línea del mismo `producto_id`.

---

## 7. Cambios requeridos en persistencia

## 7.1 Tabla `shopping_cart_item`

La tabla actual ya guarda snapshots de producto y varios campos de precio. Debe crecer para soportar reconciliación. fileciteturn0file0

### Columnas nuevas sugeridas

```sql
snapshot_source varchar(32) not null default 'CATALOG_BATCH',
snapshot_validated_at timestamp null,
snapshot_last_seen_at timestamp null,
snapshot_freshness_rank integer not null default 1,

price_status varchar(32) not null default 'NOT_VALIDATED',
previous_unit_amount_cents bigint null,
current_unit_amount_cents bigint null,
price_changed_at timestamp null,

stock_status varchar(32) not null default 'NOT_VALIDATED',
previous_available_quantity integer null,
current_available_quantity integer null,
stock_changed_at timestamp null,

requires_checkout_validation boolean not null default true,
requires_user_attention boolean not null default false
```

### Nota
`current_unit_amount_cents` y `current_available_quantity` pueden ser redundantes respecto al snapshot visible, pero simplifican consultas y UI. Si prefieres menos redundancia, estos se pueden derivar del snapshot actual. La decisión debe ser consistente con cómo ya modelas `PriceSnapshot`.

---

## 7.2 Mantener unicidad por producto

Debe mantenerse la restricción:

```sql
unique (cart_id, product_id)
```

Eso es clave para sostener la regla:

> un producto no se duplica en carrito por tener snapshots distintos.

---

## 8. Cambios requeridos en capa de aplicación

## 8.1 Cambiar el caso de uso `add item`

Hoy agregar item resuelve producto y precio snapshot al agregar. Debe evolucionar para soportar resolución explícita por estrategia. fileciteturn0file0

### Nuevo input sugerido

```json
{
  "productId": "213937",
  "quantity": 1,
  "resolutionMode": "SNAPSHOT"
}
```

### Valores de `resolutionMode`
- `SNAPSHOT`
- `LIVE`

### Reglas

#### Si `resolutionMode = SNAPSHOT`
Usar snapshot local del catálogo.

Escenario esperado:
- add to cart desde PLP
- add rápido desde widgets/listados

#### Si `resolutionMode = LIVE`
Usar snapshot fresco vía `catalog-service`.

Escenario esperado:
- add to cart desde PDP
- refresh manual del item
- validaciones previas especiales

---

## 8.2 Nueva lógica del add

```mermaid
flowchart TD
    A[POST /api/cart/items] --> B[Resolver snapshot segun resolutionMode]
    B --> C[Buscar carrito con lock]
    C --> D[Buscar item por producto_id]

    D --> E{Existe?}
    E -- No --> F[Crear item con snapshot]
    E -- Si --> G[Comparar snapshot actual vs entrante]
    G --> H{Entrante mas fresco?}
    H -- Si --> I[Reconciliar item]
    H -- No --> J[Conservar item actual]
    I --> K[Incrementar cantidad]
    J --> K
    F --> L[Persistir]
    K --> L
    L --> M[Recalcular totales]
    M --> N[Responder carrito enriquecido]
```

---

## 8.3 Nuevo caso de uso `price-check`

Agregar un caso de uso explícito para verificar items sin mutar o con mutación controlada.

### Opción recomendada
`price-check` no persiste por default.

### Objetivo
- consultar estado fresco de productos únicos del carrito;
- comparar contra snapshots actuales;
- devolver diffs;
- permitir que el frontend muestre qué cambió.

---

## 8.4 Nuevo caso de uso `price-refresh`

Agregar un caso de uso explícito que sí persiste reconciliación.

### Objetivo
- resolver productos únicos del carrito en modo live;
- reconciliar items existentes;
- persistir nuevos snapshots;
- recalcular totales;
- devolver carrito actualizado.

Esto ya es consistente con la dirección de evolución previamente planteada para `carshop`. fileciteturn0file0

---

## 9. Cambios requeridos en API pública de `carshop`

## 9.1 Cambiar `POST /api/cart/items`

### Request nuevo sugerido

```json
{
  "productId": "213937",
  "quantity": 1,
  "resolutionMode": "SNAPSHOT"
}
```

### Semántica
- no crea líneas duplicadas por `producto_id`;
- si ya existe, reconcilia e incrementa cantidad según corresponda.

---

## 9.2 Agregar `POST /api/cart/price-check`

### Objetivo
Verificar cambios de precio/stock sin persistir o en modo dry-run.

### Response sugerido

```json
{
  "hasPriceChanges": true,
  "hasStockChanges": true,
  "requiresUserAttention": true,
  "items": [
    {
      "productId": "213937",
      "priceStatus": "CHANGED_UP",
      "stockStatus": "REDUCED",
      "snapshotUnitAmountCents": 179000,
      "currentUnitAmountCents": 185000,
      "previousAvailableQuantity": 10,
      "currentAvailableQuantity": 6
    }
  ]
}
```

---

## 9.3 Agregar `POST /api/cart/price-refresh`

### Objetivo
Persistir reconciliación de snapshots en el carrito.

### Reglas
- deduplicar productos únicos antes de consultar `catalog-service`;
- actualizar cada línea afectada;
- recalcular totales backend;
- marcar `requiresCheckoutValidation = true` aun después del refresh, porque checkout debe validar otra vez.

---

## 9.4 Enriquecer `GET /api/cart`

La respuesta del carrito debe incluir metadata por item y a nivel carrito.

### A nivel item
- `snapshotSource`
- `snapshotValidatedAt`
- `priceStatus`
- `stockStatus`
- `previousUnitAmountCents`
- `currentUnitAmountCents`
- `previousAvailableQuantity`
- `currentAvailableQuantity`
- `requiresUserAttention`

### A nivel carrito
- `hasPriceChanges`
- `hasStockChanges`
- `requiresCheckoutValidation`
- `requiresUserAttention`
- `lastPriceCheckAt`

---

## 10. Cambios requeridos en UI contract

`carshop` debe volverse capaz de explicarle a la UI qué pasó, no solo devolver números.

### Casos UX que la respuesta debe soportar

1. producto agregado desde PLP con snapshot local;
2. mismo producto luego agregado desde PDP con snapshot live;
3. precio subió;
4. precio bajó;
5. stock bajó;
6. producto quedó sin stock;
7. carrito requiere refresh;
8. checkout requiere revalidación obligatoria.

### Regla visual recomendada
- si `priceStatus = CHANGED_UP`, mostrar aviso claro;
- si `stockStatus = REDUCED`, advertir disponibilidad reducida;
- si `stockStatus = OUT_OF_STOCK`, impedir continuar con ese item sin resolverlo;
- si `requiresUserAttention = true`, mostrar banner general en carrito.

---

## 11. Reglas de negocio obligatorias en `carshop`

## 11.1 Un producto nunca debe degradarse a snapshot menos fresco

Ejemplo:
- item actual = `SYSCOM_LIVE`
- add posterior desde PLP = `CATALOG_BATCH`

Resultado:
- conservar snapshot live;
- solo incrementar cantidad si aplica.

---

## 11.2 Ver PDP no debe mutar carrito por sí solo

Abrir detalle no debe actualizar el carrito automáticamente.

Razones:
- una lectura no debería mutar estado de carrito sin intención explícita;
- genera side effects difíciles de explicar;
- dispara llamadas live innecesarias.

La mutación debe ocurrir cuando el usuario hace una acción de carrito:
- agregar;
- actualizar cantidad;
- price-refresh explícito.

---

## 11.3 `carshop` no valida compra final

Aunque el item se haya refrescado en carrito, la compra final no debe depender solo de ese estado.

`checkout-service` debe volver a validar antes de generar el pedido. Ese requisito debe quedar explícito también en los flags de `carshop`.

---

## 12. Qué requiere este cambio en otros servicios

## 12.1 Requerimientos para `catalog-service`

`carshop` no debería hablar directo con SYSCOM. Debe seguir pasando por `catalog-service`.

### Contratos mínimos requeridos

#### A. Resolver snapshot local
Contrato interno para snapshot rápido, orientado a PLP/carrito.

Ejemplo conceptual:
```text
GET /internal/catalog/products/{id}/snapshot
```

Debe devolver:
- `productId`
- título
- imagen
- precio local MXN
- stock local
- `source`
- `lastSyncedAt`

#### B. Resolver snapshot live
Contrato interno para reconciliación.

Ejemplo conceptual:
```text
GET /internal/catalog/products/{id}/live
```

Debe devolver:
- `productId`
- precio actual
- stock actual
- `source = SYSCOM_LIVE`
- `validatedAt`

### Requisito adicional importante
`catalog-service` debería soportar resolución **bulk** para reducir llamadas en `price-check` y `price-refresh`.

Ejemplo conceptual:
```text
POST /internal/catalog/products/live-resolve
```

Body:
```json
{
  "productIds": ["213937", "213938", "213939"]
}
```

Esto es especialmente importante porque la API de SYSCOM tiene límites operativos, y el catálogo ya funciona como capa anti-corrupción frente al proveedor. fileciteturn0file3 fileciteturn0file4

---

## 12.2 Requerimientos para `checkout-service`

`checkout-service` deberá consumir el carrito ya reconciliado, pero sin asumir que eso equivale a validación final.

### Requisitos mínimos

- cargar carrito consolidado;
- validar productos únicos una vez más antes de pedido;
- rechazar continuar si hay `OUT_OF_STOCK` o inconsistencias no aceptadas;
- registrar qué cambió entre último snapshot de carrito y validación final;
- ser el único servicio que llama al flujo de pedido hacia SYSCOM.

---

## 12.3 Requerimientos para `authentication-service`

Ningún cambio estructural fuerte es obligatorio por este ajuste, pero `carshop` debe seguir operando sobre usuario autenticado y preservar su modelo actual de ownership por `ownerId`. Eso ya está alineado con cómo hoy valida y particiona carritos. fileciteturn0file1turn0file0

---

## 13. Lo que explícitamente no se implementa aquí

Este documento **no** mete en `carshop`:

- generación de pedido hacia SYSCOM;
- selección de dirección, fletera, CFDI o método de pago;
- reserva de stock;
- cobro;
- orquestación de payment;
- webhook handling;
- conciliación financiera.

La API de SYSCOM sí tiene un endpoint de generación de pedido y metadata relacionada de entrega/pago, pero eso corresponde a `checkout-service`, no a `carshop`. fileciteturn0file4

---

## 14. Riesgos si no se hace este cambio

1. el carrito seguirá mezclando snapshots de distinta frescura sin regla canónica;
2. el usuario verá cambios “mágicos” de total sin explicación estructurada;
3. la UI tendrá que inventar lógica de diff fuera del backend;
4. `checkout-service` recibirá un carrito ambiguo;
5. el mismo producto podrá comportarse distinto según si entró por PLP o PDP;
6. crecerá la tentación de meter lógica de reconciliación en checkout o payment, rompiendo separación de responsabilidades.

---

## 15. Plan de implementación sugerido

## Fase 1 — base de datos y dominio
- agregar columnas nuevas a `shopping_cart_item`;
- agregar enums/VOs de snapshot source, price status y stock status;
- agregar operación de reconciliación al dominio.

## Fase 2 — add-to-cart con `resolutionMode`
- extender contrato de `POST /api/cart/items`;
- implementar resolución por snapshot vs live;
- evitar degradación de frescura.

## Fase 3 — price-check y price-refresh
- agregar endpoints/casos de uso;
- integrar deduplicación de `productIds`;
- exponer diffs claros al frontend.

## Fase 4 — respuesta enriquecida
- enriquecer `GET /api/cart`;
- agregar flags a nivel item y carrito;
- soportar UX de avisos consistentes.

## Fase 5 — integración con checkout
- acordar contrato con `checkout-service`;
- asegurar que checkout revalida siempre.

---

## 16. Criterios de aceptación

Un cambio a `carshop` se considera correcto si cumple todos estos puntos:

1. un mismo `producto_id` nunca genera dos líneas por diferencia de snapshot;
2. agregar desde PDP puede refrescar la línea creada previamente desde PLP;
3. agregar desde PLP nunca degrada un item ya reconciliado con snapshot más fresco;
4. el carrito puede indicar explícitamente si precio o stock cambiaron;
5. existe `price-check` y `price-refresh`;
6. el carrito sigue sin asumir responsabilidad de checkout ni payment;
7. la respuesta del carrito permite a la UI explicar cualquier cambio sin lógica adivinada;
8. queda explícito que checkout validará otra vez antes de generar pedido.

---

## 17. Mapa de responsabilidades final

```mermaid
flowchart LR
    A[Catalog Service] -->|snapshot local| B[Carshop]
    A -->|snapshot live| B
    B -->|cart state reconciliado| C[Frontend]
    B -->|cart final previo| D[Checkout Service]
    D -->|validacion final y pedido| E[SYSCOM]
    F[Payment Service] -. no participa .-> B
```

---

## 18. Conclusión

El cambio correcto en `carshop` no es “hacer checkout antes de tiempo”, sino **volver explícita la reconciliación de snapshots** dentro del propio contexto de carrito.

La idea central es simple y debe quedar congelada como regla del sistema:

> `carshop` conserva una sola línea por producto, siempre privilegia el snapshot más fresco conocido, registra el diff y expone ese estado al frontend, pero deja la validación final obligatoria a `checkout-service`.

---

## 19. Siguiente documento recomendado

El siguiente documento de la serie debería ser:

**`catalog-service — cambios requeridos para exponer snapshot local, snapshot live y resolución bulk para carrito/checkout`**

Ese documento debe amarrarse a este, porque `carshop` no puede implementar reconciliación limpia si `catalog-service` no expone contratos consistentes para resolver frescura.
## Reglas de evolución de contrato

Este servicio (`carshop`) puede cambiar su contrato actual si es necesario para alinearse con:

- catalog-service (snapshot/live/bulk)
- integration-contracts
- futuros requerimientos de checkout-service

Sin embargo:

- NO debe implementar lógica de checkout
- NO debe implementar lógica de payment
- NO debe hablar directo con SYSCOM
- NO debe romper la responsabilidad del carrito como snapshot + reconciliación

El objetivo es evolucionar el contrato hacia uno correcto para el sistema final,
no mantener compatibilidad con el contrato anterior.
