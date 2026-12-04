# Ñande Mercadito — Contrato Compartido de Sincronización Android ↔ Windows PC

Este documento define el contrato exacto de backend, base de datos, autenticación, reglas de seguridad, formatos JSON y reglas de negocio compartido entre la aplicación **Android** y la aplicación **Windows PC** de **Ñande Mercadito**.

> **Importante:** No se utilizan servidores ni endpoints REST inventados. Ambas plataformas se conectan directamente al mismo proyecto **Firebase** y a la misma instancia nombrada de **Cloud Firestore** protegida por `firestore.rules`.

---

## 1. Infraestructura Compartida (Firebase)

| Parámetro | Valor | Notas |
|---|---|---|
| **Firebase Project ID** | `com-mercadoverde-pos-pap-b9131` | Mismo proyecto en Google Cloud / Firebase Console |
| **Firebase Project Number** | `443923376792` | Identificador numérico del proyecto |
| **Firestore Database ID** | `ai-studio-android-mercadov-c96b4f3d-d809-4a75-9826-ecadd61ff3f6` | **CRÍTICO:** Usar esta base nombrada. **NO usar `(default)`**, ya que no está aprovisionada. |
| **Web Client ID (OAuth)** | `443923376792-g99ev2a4f7e88gk9mjbivgqsdbchjjt5.apps.googleusercontent.com` | Usado por Android Credential Manager; Windows debe usar credenciales OAuth de escritorio/web registradas en este mismo proyecto Firebase (sin secretos hardcodeados en el código fuente). |
| **Moneda** | `PYG` (`₲`, Guaraní paraguayo) | Valores enteros redondeados (`roundGuaranies`), sin decimales de moneda. |

### Acceso desde Windows PC
- El cliente Windows PC (C#/.NET, Electron/Web SDK, Python o C++) debe conectarse usando **Firebase Auth (Google Sign-In)** con la misma cuenta Google que usa Android, obteniendo el mismo `uid`.
- Todas las lecturas y escrituras van a la base nombrada:
  - En Firebase JS/Web SDK v10+: `getFirestore(app, "ai-studio-android-mercadov-c96b4f3d-d809-4a75-9826-ecadd61ff3f6")`
  - En .NET / C++ / REST oficial de Firestore: apuntar el recurso de base de datos a `projects/com-mercadoverde-pos-pap-b9131/databases/ai-studio-android-mercadov-c96b4f3d-d809-4a75-9826-ecadd61ff3f6/documents`.
- **Aislamiento por cuenta:** Todos los datos del negocio viven bajo `/users/{userId}/...`, donde `request.auth.uid == userId`. Ningún usuario puede leer ni escribir documentos de otro `userId`.
- **Reglas de ID de documento (`isValidId`):** Todo ID de documento (`productId`, `transactionId`, `customerId`, `supplierId`, `logId`, `categoryId`, `templateId`, `deviceId`) debe cumplir la expresión regular `^[a-zA-Z0-9_\-]+$` con longitud entre `1` y `128` caracteres.

---

## 2. Reglas de Timestamps, Concurrencia y Presencia Offline

1. **Timestamps del servidor obligatorios:**
   - En **creación**, enviar `createdAt = SERVER_TIMESTAMP` y `updatedAt = SERVER_TIMESTAMP`. `firestore.rules` exige `data.createdAt is timestamp && data.createdAt <= request.time` y `data.updatedAt is timestamp && data.updatedAt <= request.time`.
   - En **actualización**, enviar `updatedAt = SERVER_TIMESTAMP` y **NO modificar ni eliminar `userId` ni `createdAt`** (`incoming().userId == existing().userId && incoming().createdAt == existing().createdAt`).
2. **Resolución de conflictos (Offline-First / Last-Write-Wins):**
   - Cada documento mutable incluye `clientUpdatedAtMillis` (entero Epoch ms UTC, `>= 0`).
   - Al recibir un snapshot remoto, el cliente solo sobrescribe el almacenamiento local si el documento no tiene escrituras locales pendientes y `remote.clientUpdatedAtMillis >= local.updatedAtMillis`.
3. **Presencia del dispositivo (`/users/{uid}/devices/{deviceId}`):**
   - Windows PC debe registrar su propio `deviceId` (por ejemplo `win-<uuid-persistente>`) con:
     - `userId`, `deviceName` (ej. nombre del equipo Windows), `userName` (sin carácter `@` si se muestra en UI de privacidad), `appVersionName`, `appVersionCode` (`int >= 1`), `isOnline` (`bool`), `syncStatus` (`"SYNCED" | "SYNCING" | "OFFLINE"`), `lastSeenAtMillis` (`int`), `createdAt`, `updatedAt`.

---

## 3. Colecciones Compartidas y Esquemas Exactos

### 3.1 Productos — `/users/{userId}/products/{productId}`

**Campos requeridos (`hasAll`):**
- `userId` (`string` == `uid`)
- `name` (`string`, 1..100)
- `barcode` (`string`, 0..64)
- `category` (`string`, 1..80 — ej. `FRUTAS_VERDURAS`, `ALMACEN`, `COSAS_FRIAS`, `LIMPIEZA`, `OTROS`, o ID/nombre personalizado)
- `description` (`string`, 0..500)
- `unit` (`string` enum: `KG`, `GRAM`, `LITER`, `ML`, `UNID`, `PACK`, `BOX`, `DOCENA`, `MEDIA_DOCENA`)
- `salePrice` (`number`, 0..1_000_000_000) — precio de venta en `₲` de la unidad base
- `costPrice` (`number`, 0..1_000_000_000) — costo en `₲` de la unidad base
- `stock` (`number`, -1_000_000..1_000_000) — **siempre expresado en la unidad base `unit`**
- `minStock` (`number`, 0..1_000_000) — **en la unidad base `unit`**
- `suggestedImageKey` (`string`, 1..60)
- `entryDateMillis` (`int >= 0`)
- `clientUpdatedAtMillis` (`int >= 0`)
- `createdAt`, `updatedAt` (`timestamp <= request.time`)

**Campos opcionales permitidos (`hasOnly`):**
- `customCategoryName` (`string`, 0..80)
- `imageUrl` (`string`, 0..1000)
- `expirationDateMillis` (`int >= 0`)
- `supplierId` (`string`, 0..128)
- `supplierName` (`string`, 0..100)
- `presentationsJson` (`string`, 0..30_000)

> **Importante al actualizar (`update`):** Para borrar un campo opcional (`expirationDateMillis`, `imageUrl`, `supplierId`, etc.) en Firestore, enviar `DELETE_FIELD` / `FieldValue.delete()`, **nunca** enviar `null` (las reglas rechazan tipos nulos en campos tipados como `string`/`int`). En **creación**, simplemente omitir las claves opcionales vacías o nulas.

#### Contrato JSON de `presentationsJson`
Arreglo JSON (`"[]"` si no hay presentaciones). Ejemplo para **Huevo** (`unit = "UNID"`, `stock = 300.0`):
```json
[
  {
    "id": "pres_cubeta_30",
    "name": "Una cubeta (30 unidades)",
    "unitsEquivalent": 30.0,
    "salePrice": 36000.0,
    "costPrice": 27000.0,
    "barcode": "",
    "isDefault": true
  },
  {
    "id": "pres_media_cubeta_15",
    "name": "Media cubeta (15 unidades)",
    "unitsEquivalent": 15.0,
    "salePrice": 18000.0,
    "costPrice": 13500.0,
    "barcode": "",
    "isDefault": false
  },
  {
    "id": "pres_docena_12",
    "name": "Una docena (12 unidades)",
    "unitsEquivalent": 12.0,
    "salePrice": 15000.0,
    "costPrice": 10800.0,
    "barcode": "",
    "isDefault": false
  },
  {
    "id": "pres_media_docena_6",
    "name": "Media docena (6 unidades)",
    "unitsEquivalent": 6.0,
    "salePrice": 8000.0,
    "costPrice": 5400.0,
    "barcode": "",
    "isDefault": false
  },
  {
    "id": "pres_unidad_1",
    "name": "Por unidad",
    "unitsEquivalent": 1.0,
    "salePrice": 1500.0,
    "costPrice": 900.0,
    "barcode": "",
    "isDefault": false
  }
]
```
- **Regla de stock base:** Si el producto tiene `stock = 300.0` (huevos) y se vende `1` unidad de la presentación `"Una cubeta (30 unidades)"`, el descuento en stock es `quantity * unitsEquivalent = 1 * 30.0 = 30.0`, quedando `270.0` huevos en inventario.

---

### 3.2 Transacciones y Ventas — `/users/{userId}/transactions/{transactionId}`

**Campos requeridos (`hasAll`):**
- `userId` (`string` == `uid`)
- `type` (`string` enum: `SALE`, `EXPENSE`, `DEBT_PAYMENT`, `PURCHASE`, `RETURN`, `SUPPLIER_PAYMENT`)
- `totalAmount` (`number`, 0..1_000_000_000) — total neto en `₲` (después de descuento)
- `discountAmount` (`number`, 0..1_000_000_000)
- `costTotal` (`number`, 0..1_000_000_000)
- `paymentMethod` (`string` enum: `CASH`, `TRANSFER`, `CARD`, `CREDIT`)
- `description` (`string`, 1..300)
- `itemsJson` (`string`, 0..20_000)
- `itemCount` (`int`, 0..10_000)
- `isReturned` (`bool`)
- `clientCreatedAtMillis` (`int >= 0`)
- `createdAt`, `updatedAt` (`timestamp <= request.time`)

**Campos opcionales (`hasOnly`):**
- `customerId` (`string`, 0..128)
- `customerName` (`string`, 0..100)
- `supplierId` (`string`, 0..128)
- `supplierName` (`string`, 0..100)
- `operationId` (`string`, 0..128) — UUID idempotente por operación de checkout

**Campos permitidos al actualizar (`update`):**
`firestore.rules` permite modificar únicamente `['description', 'paymentMethod', 'isReturned', 'updatedAt']` (por ejemplo, marcar `isReturned = true` al anular una venta).

#### Contrato JSON de `itemsJson` (`SaleLineItem[]`)
```json
[
  {
    "productId": "prod_123",
    "productName": "Huevo",
    "unitLabel": "unid",
    "quantity": 1.0,
    "unitSalePrice": 36000.0,
    "unitCostPrice": 27000.0,
    "subtotal": 36000.0,
    "presentationId": "pres_cubeta_30",
    "presentationName": "Una cubeta (30 unidades)",
    "unitsEquivalent": 30.0,
    "baseUnitsDeducted": 30.0
  }
]
```
- **Idempotencia (`operationId`):** Generar un UUID por intento de venta. Antes de insertar/aplicar una venta recibida o reintentada, verificar que no exista otra transacción con el mismo `operationId` para evitar ventas duplicadas o doble descuento de stock.

#### Reglas atómicas al confirmar Venta o Anulación (Batch / Transacción)
1. **Confirmar Venta (`SALE`):** En un único `WriteBatch` de Firestore:
   - Crear `/users/{uid}/transactions/{txId}` con `operationId`.
   - Crear `/users/{uid}/audit_logs/{logId}` (`action = "SALE"`).
   - **Agrupar por `productId`** todos los renglones del carrito y sumar `baseUnitsDeducted` (si se vendió 1 cubeta + 1 docena del mismo producto Huevo, el delta total agregado es `-42.0`). Aplicar `FieldValue.increment(-totalBaseUnits)` sobre `products/{productId}` junto con `clientUpdatedAtMillis` y `updatedAt`.
   - Si `paymentMethod == "CREDIT"` (Fiado) y `customerId` no está vacío, aplicar `FieldValue.increment(roundGuaranies(totalAmount))` sobre `customers/{customerId}.totalDebt`.
2. **Anular / Devolver Venta (`RETURN`):** En un único `WriteBatch`:
   - Verificar previamente que la venta original tenga `isReturned == false`.
   - Actualizar la venta original con `{ isReturned: true, updatedAt: SERVER_TIMESTAMP }`.
   - Crear una nueva transacción de tipo `RETURN` con los mismos ítems y `totalAmount`.
   - Aplicar `FieldValue.increment(+totalBaseUnits)` por `productId` para reponer exactamente las unidades base descontadas.
   - Si la venta original fue `CREDIT` con `customerId`, aplicar `FieldValue.increment(-roundGuaranies(totalAmount))` sobre `customers/{customerId}.totalDebt`.
   - Crear entrada en `audit_logs` (`action = "RETURN"`).

---

### 3.3 Clientes y Fiados — `/users/{userId}/customers/{customerId}`
- **Requeridos:** `userId`, `name` (1..100), `phone` (0..40), `documentId` (0..40), `totalDebt` (`number >= 0`), `clientUpdatedAtMillis` (`int >= 0`), `createdAt`, `updatedAt`.
- **Cobro de fiado (`DEBT_PAYMENT`):** Crear transacción `type = "DEBT_PAYMENT"`, decrementar `customers/{customerId}.totalDebt` con `FieldValue.increment(-amount)` (cuidando de no quedar negativo en la lógica cliente) y registrar en `audit_logs`.

### 3.4 Proveedores — `/users/{userId}/suppliers/{supplierId}`
- **Requeridos:** `userId`, `name` (1..100), `phone` (0..40), `address` (0..200), `suppliedProductsNote` (0..300), `totalDebt` (`number >= 0`), `clientUpdatedAtMillis` (`int >= 0`), `createdAt`, `updatedAt`.
- **Compras a proveedor (`PURCHASE`):** Aumentan `products/{productId}.stock` en `WriteBatch`, crean transacción `PURCHASE` y, si es a crédito, incrementan `suppliers/{supplierId}.totalDebt`.
- **Pagos a proveedor (`SUPPLIER_PAYMENT`):** Crean transacción `SUPPLIER_PAYMENT` y decrementan `suppliers/{supplierId}.totalDebt`.

### 3.5 Historial de Movimientos / Auditoría — `/users/{userId}/audit_logs/{logId}`
- **Inmutable (`allow update: if false`):** Solo se crean o eliminan.
- **Requeridos:** `userId`, `action` (1..60 — ej. `SALE`, `RETURN`, `EXPENSE`, `PURCHASE`, `PRODUCT_CREATED`, `PRODUCT_UPDATED`, `PRODUCT_DELETED`, `STOCK_ADJUSTED`, `DEBT_PAYMENT`, `SUPPLIER_PAYMENT`), `title` (1..150), `description` (0..300), `clientCreatedAtMillis` (`int >= 0`), `createdAt`, `updatedAt`.
- **Opcional:** `relatedId` (`string`, 0..128 — ej. ID de producto, cliente o transacción para filtrar movimientos por producto).

### 3.6 Categorías Personalizadas — `/users/{userId}/custom_categories/{categoryId}`
- **Requeridos:** `userId`, `name` (1..80), `iconKey` (1..40), `clientCreatedAtMillis` (`int >= 0`), `createdAt`, `updatedAt`.

### 3.7 Plantillas Rápidas Personalizadas — `/users/{userId}/custom_quick_templates/{templateId}`
- **Requeridos:** `userId`, `name` (1..100), `category` (1..80), `unit` (`SaleUnit`), `suggestedImageKey` (1..60), `defaultSalePrice`, `defaultCostPrice`, `defaultStock`, `defaultMinStock`, `clientCreatedAtMillis`, `createdAt`, `updatedAt`.
- **Opcional:** `presentationsJson` (`string`, 0..30_000).

### 3.8 Configuración Compartida del Negocio — `/users/{userId}/store_config/main`
- **Requeridos:** `userId`, `createdAt`, `updatedAt`.
- **Campos sincronizados:** `storeName`, `storeSubtitle`, `receiptFooterNote`, `defaultMinStock`, `expiryAlertDays`, `useDarkTheme`, `storePhone`, `storeAddress`, `enabledPaymentMethodsJson` (lista separada por comas de `CASH,TRANSFER,CARD,CREDIT`), `allowDiscounts`, `maxDiscountPercent`, `showLogoOnReceipt`, `ticketPaperWidth` (`MM_58` | `MM_80`), `lowStockAlertsEnabled`, `expiryAlertsEnabled`, `appearanceJson`, `savedCustomThemesJson`, `currencyCode` (`"PYG"`), `currencyMigrationReviewed`.

---

## 4. Reglas de Balance Compartido

Tanto Android como Windows deben calcular los totales del balance con exactamente las mismas definiciones sobre `transactions`:
- **Ingresos por ventas:** suma de `totalAmount` de `type == "SALE" && isReturned == false`.
- **Costo de mercadería vendida (COGS):** suma de `costTotal` de `type == "SALE" && isReturned == false`.
- **Ganancia bruta:** `totalSales - totalCogs`.
- **Gastos operativos:** suma de `totalAmount` de `type == "EXPENSE"`.
- **Ganancia neta:** `grossProfit - totalExpenses`.
- **Compras a proveedores:** `type == "PURCHASE"`.
- **Cobros de fiados:** `type == "DEBT_PAYMENT"`.
- **Pagos a proveedores:** `type == "SUPPLIER_PAYMENT"`.

> **Regla importante:** Al anular una venta (`isReturned = true` + creación de transacción `RETURN`), las fórmulas filtran `isReturned == false` para `SALE`, evitando restar dos veces y conservando la trazabilidad completa de devoluciones.
