# Carshop API

## Resumen

`carshop` es el backend de carrito autenticado del proyecto.

Actualmente hace lo siguiente:

- Mantiene un carrito por usuario usando el claim JWT `userId`.
- Permite obtener, agregar, actualizar, eliminar y vaciar items.
- Calcula en backend:
  - `subtotal`
  - `shipping`
  - `tax`
  - `discount`
  - `total`
- Consulta `catalog-service` al agregar un producto.
- Persiste un snapshot parcial del producto y del precio para evitar consultar catálogo en cada lectura.
- Permite aplicar y remover cupones.
- Consulta `authentication-accel-global` solo para validar la capacidad `CAN_APPLY_COUPON`.

Fuera de alcance actual:

- checkout
- pagos
- carrito anónimo
- reserva de inventario
- sincronización en vivo de cambios de precio al leer el carrito

## Autenticación

Todos los endpoints de carrito requieren:

```http
Authorization: Bearer <access-token>
```

Reglas actuales:

- Solo se aceptan tokens con `typ=access`.
- El dueño del carrito se resuelve con el claim JWT `userId`.
- Si se envía `X-Client-Id` o `X-Client`, el servicio valida `aud` contra ese valor.
- No existe FK ni dependencia de negocio con tablas internas de auth.

## Endpoints

### GET `/api/cart`

Obtiene el carrito actual del usuario autenticado.

#### Response `200`

```json
{
  "items": [
    {
      "producto_id": "SKU-1",
      "titulo": "Laptop",
      "marca": "Dell",
      "modelo": "XPS",
      "img_portada": "https://img",
      "quantity": 1,
      "precios": {
        "precio_1": 999.99,
        "precio_especial": 1100.00,
        "precio_descuento": 999.99,
        "precio_lista": 1200.00
      },
      "unitAmountCents": 99999,
      "subtotalAmountCents": 99999
    }
  ],
  "count": 1,
  "totals": {
    "currency": "MXN",
    "subtotalAmountCents": 99999,
    "shippingAmountCents": 14900,
    "taxAmountCents": 15848,
    "discountAmountCents": 0,
    "totalAmountCents": 114899
  },
  "coupon": null
}
```

Si el usuario no tiene carrito todavía, responde `200` con carrito vacío.

---

### POST `/api/cart/items`

Agrega un producto al carrito. Si el producto ya existe, incrementa la cantidad.

#### Request

```json
{
  "producto_id": "144598",
  "quantity": 1
}
```

#### Response `200`

Devuelve el carrito actualizado con el mismo contrato de `GET /api/cart`.

#### Errores esperados

- `400` cantidad inválida
- `404` producto inexistente
- `502` error de integración con catálogo

---

### PUT `/api/cart/items/{productoId}`

Actualiza la cantidad de un item existente.

#### Ejemplo

`PUT /api/cart/items/144598`

#### Request

```json
{
  "quantity": 3
}
```

#### Response `200`

Devuelve el carrito actualizado.

#### Errores esperados

- `400` cantidad inválida
- `404` item no encontrado

---

### DELETE `/api/cart/items/{productoId}`

Elimina un item del carrito.

#### Ejemplo

`DELETE /api/cart/items/144598`

#### Response `200`

Devuelve el carrito actualizado.

#### Errores esperados

- `404` item no encontrado

---

### DELETE `/api/cart`

Vacía el carrito completo.

#### Response `200`

Devuelve el carrito vacío.

#### Nota

Si el carrito no existía, actualmente también responde `200` con carrito vacío.

---

### POST `/api/cart/coupon`

Aplica un cupón al carrito.

#### Request

```json
{
  "code": "WELCOME10"
}
```

#### Response `200`

Devuelve el carrito actualizado.

Ejemplo de bloque `coupon`:

```json
{
  "code": "WELCOME10",
  "discountType": "PERCENT",
  "discountValue": 10,
  "applied": true,
  "message": "Cupon aplicado"
}
```

#### Errores esperados

- `403` el usuario no tiene `CAN_APPLY_COUPON`
- `404` cupón no encontrado
- `400` cupón inválido, expirado o que no cumple subtotal mínimo
- `502` error consultando auth

#### Nota

El cupón debe existir en la tabla `shopping_coupon`.

---

### DELETE `/api/cart/coupon`

Quita el cupón aplicado del carrito.

#### Response `200`

Devuelve el carrito actualizado sin cupón.

---

### GET `/actuator/health`

Healthcheck básico del servicio.

## Contrato de respuesta

### Root

```json
{
  "items": [],
  "count": 0,
  "totals": {
    "currency": "MXN",
    "subtotalAmountCents": 0,
    "shippingAmountCents": 0,
    "taxAmountCents": 0,
    "discountAmountCents": 0,
    "totalAmountCents": 0
  },
  "coupon": null
}
```

### `items[]`

- `producto_id`: identificador del producto
- `titulo`: nombre a mostrar
- `marca`: marca
- `modelo`: modelo
- `img_portada`: imagen principal
- `quantity`: cantidad en carrito
- `precios.precio_1`: precio efectivo mostrado a UI
- `precios.precio_especial`: snapshot de precio especial
- `precios.precio_descuento`: snapshot de precio descuento
- `precios.precio_lista`: snapshot de precio lista
- `unitAmountCents`: precio unitario efectivo en centavos
- `subtotalAmountCents`: subtotal del item en centavos

### `totals`

- `currency`: hoy `MXN`
- `subtotalAmountCents`: suma de subtotales efectivos
- `shippingAmountCents`: costo de envío calculado por backend
- `taxAmountCents`: componente de IVA incluido
- `discountAmountCents`: descuento de cupón aplicado
- `totalAmountCents`: total final

### `coupon`

- `code`: código del cupón
- `discountType`: `PERCENT` o `FIXED`
- `discountValue`: valor de descuento
- `applied`: indica si aplica con el estado actual del carrito
- `message`: mensaje de estado

## Reglas actuales de pricing

La lógica vive en backend.

### Precio efectivo por item

Orden actual:

1. Si existe `precio_descuento` y es menor al base, se usa ese valor.
2. Si no, se usa `precio_1`.
3. Si no hay `precio_1`, se usa `precio_lista`.

### Subtotal

`subtotalAmountCents` es la suma de todos los subtotales efectivos de items.

### Shipping

Configurado por properties:

- `carshop.checkout.shipping.base-amount-cents`
- `carshop.checkout.shipping.free-threshold-cents`

Regla actual:

- Si el carrito está vacío, shipping = `0`
- Si el subtotal alcanza el umbral gratis, shipping = `0`
- Si no, shipping = tarifa base

### Tax

Configurado por:

- `carshop.checkout.tax.rate-bps`

Regla actual:

- El impuesto se reporta como IVA incluido.
- `taxAmountCents` se calcula como componente incluido del total.
- No se suma una segunda vez arriba del total.

### Discount

`discountAmountCents` hoy representa el descuento del cupón aplicado.

El descuento de producto ya viene absorbido en el precio efectivo del item.

### Total

```text
totalAmountCents = subtotalAmountCents + shippingAmountCents - discountAmountCents
```

## Persistencia

El esquema base se crea con Flyway.

Tablas principales:

- `shopping_cart`
- `shopping_cart_item`
- `shopping_coupon`

Qué se persiste:

- dueño del carrito (`owner_id`)
- items
- cantidades
- snapshot parcial de producto
- snapshot de precios
- cupón aplicado

Qué no se persiste:

- datos internos de auth
- shipping address
- pago
- checkout
- inventario reservado

## Integraciones

### Catalog service

Se usa al agregar un producto:

- query GraphQL `productById`
- se reenvía el bearer token recibido
- se persiste snapshot parcial para no depender de catálogo en cada lectura

### Auth service

Se usa solo para aplicar cupones:

- endpoint `/api/auth/me`
- se revisa `capabilities`
- si falta `CAN_APPLY_COUPON`, se rechaza con `403`

## Limitaciones actuales

- No existe carrito anónimo
- No existe checkout
- No existe validación en vivo de precio al leer carrito
- No existe validación de stock al leer carrito
- Los cupones deben cargarse en `shopping_coupon`
- El frontend puede requerir migración para dejar de depender de Redux/localStorage si aún no consume esta API

## Ubicación del código

- Controller: `src/main/java/com/syscom/car/carshop/adapter/in/web/CartController.java`
- Seguridad: `src/main/java/com/syscom/car/carshop/adapter/in/security`
- Servicio: `src/main/java/com/syscom/car/carshop/application/service`
- Persistencia: `src/main/java/com/syscom/car/carshop/adapter/out/persistence`
- Cliente catálogo: `src/main/java/com/syscom/car/carshop/adapter/out/catalog/CatalogGraphQlClient.java`
- Cliente auth: `src/main/java/com/syscom/car/carshop/adapter/out/auth/AuthCapabilityClient.java`
- Migración: `src/main/resources/db/migration/V1__create_shopping_cart_tables.sql`
- Configuración: `src/main/resources/application.yml`
- Variables de entorno: `ENVIRONMENT.md`
