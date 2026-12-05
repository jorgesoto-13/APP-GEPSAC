# GEPSAC · Modelo de datos: conceptual, lógico y físico

Los tres niveles describen **la misma base de datos** con distinto detalle:

| Nivel | Pregunta que responde | Cómo se dibuja | Depende de un motor |
|---|---|---|---|
| **Conceptual** | ¿Qué información maneja el negocio y cómo se relaciona? | Notación de Chen: entidades (rectángulo), atributos (óvalo), relaciones (rombo) | No |
| **Lógico** | ¿Cómo se organiza en entidades con sus atributos y relaciones, sin claves foráneas? | Estilo Oracle SQL Developer Data Modeler: `#` identificador, `*` obligatorio, `o` opcional, patas de gallo | No |
| **Físico** | ¿Cómo queda en tablas reales, con tipos de dato y restricciones? | Tablas con tipo de dato, PK/FK/UK y script SQL | Sí |

El proyecto tiene **dos físicos**: el **relacional** (tablas y script SQL, como piden en clase) y el de **Cloud Firestore**, que es el que la app usa de verdad.

Diagramas editables: [`MODELOS_CONCEPTUAL_LOGICO_FISICO.drawio`](MODELOS_CONCEPTUAL_LOGICO_FISICO.drawio), **4 páginas**:
1. Conceptual · 2. Lógico · 3. Físico (relacional) · 4. Físico (Firestore).

El modelo lógico detallado, al estilo Oracle Data Modeler, está en [`MODELO_LOGICO.drawio`](MODELO_LOGICO.drawio). También existe como **diagrama de clases UML** en [`MODELO_LOGICO_UML.drawio`](MODELO_LOGICO_UML.drawio).

### Cardinalidades (revisadas contra el código y el negocio)

| Relación | Cardinalidad | Por qué |
|---|---|---|
| usuario **guarda** dirección_guardada | 1 : 0..5 | Máximo 5 direcciones por usuario (la más reciente primero) |
| usuario **realiza** pedido | 1 : 0..N | Un pedido tiene un solo `clienteId`; un usuario puede no tener pedidos. `creadoPor` (cliente o administrador) es un atributo más del pedido en el conceptual |
| etapa **actual de** pedido | 1 : 0..N | Cada pedido tiene un `estado`; una etapa puede no tener pedidos |
| marca **agrupa** producto | 1 : 0..N | Cada producto tiene una marca |
| pedido **contiene** detalle_pedido | 1 : **1..N** | Un pedido **debe** tener al menos un ítem (regla `items.size() > 0`) |
| producto **aparece en** detalle_pedido | 1 : 0..N | Un producto puede estar en muchos pedidos o en ninguno |
| pedido **pasa por** historial_etapa | 1 : **1..N** | Al crearse ya tiene al menos la etapa 0 en `tiempos` |
| etapa **registrada en** historial_etapa | 1 : 0..N | |
| pedido **se paga con** pago | 1 : **0..1** | Un pedido sin pagar no tiene pago; pagado, exactamente uno (con su comprobante si no es Tarjeta) |

En el diagrama, las relaciones hacia `direccion_guardada`, `detalle_pedido` e `historial_etapa` van con **línea sólida** (identificadoras: esas entidades dependen de su dueño), y las demás con **línea punteada** (no identificadoras).

Scripts SQL del físico relacional: [`sql/modelo_fisico_oracle.sql`](sql/modelo_fisico_oracle.sql) (Oracle 12c) y [`sql/modelo_fisico_postgresql.sql`](sql/modelo_fisico_postgresql.sql).
Detalle de campos y reglas del físico de Firestore: [`MODELO_FIRESTORE.md`](MODELO_FIRESTORE.md).

---

## 1. Modelo conceptual

### Entidades y atributos principales

| Entidad | Atributos | Descripción |
|---|---|---|
| **USUARIO** | nombre, correo, teléfono, rol, *direcciones guardadas* (multivaluado, opcional, máx. 5) | Persona con cuenta. El rol es *cliente* o *administrador* |
| **PRODUCTO** | nombre, presentación, precio, activo, imagen | Café que se vende (ej. "Caffe Blend 250 gr") |
| **MARCA** | nombre | Caffe o Kaphiy |
| **PEDIDO** | número, dirección, teléfono, fecha de entrega, observación, total, fecha de creación, *ubicación en el mapa* (compuesto opcional: latitud y longitud) | Compra de un cliente. La ubicación es el punto que el cliente marca en el mapa (OpenStreetMap) |
| **PAGO** | método, monto, referencia, fecha, *comprobante* (opcional), estado de revisión, *observación del admin* y *fecha de revisión* (opcionales) | Pago del pedido (Yape, Plin, Transferencia, Tarjeta). El comprobante es la captura del pago: obligatorio salvo con Tarjeta; el administrador lo revisa |
| **ETAPA** | nombre, orden | Registrado, Pagado, En preparación, Despachado, Entregado |

### Relaciones

| Relación | Entidades | Cardinalidad | Atributos de la relación |
|---|---|---|---|
| **realiza** | USUARIO – PEDIDO | 1 : N | Quién creó el pedido (cliente o administrador) va como atributo `creado por` del pedido |
| **contiene** | PEDIDO – PRODUCTO | **M : N** | cantidad, precio unitario al comprar |
| **agrupa** | MARCA – PRODUCTO | 1 : N | |
| **se paga con** | PEDIDO – PAGO | 1 : 0..1 | |
| **pasa por** | PEDIDO – ETAPA | **M : N** | fecha en que llegó a la etapa |

**Diagrama (notación de Chen):** página 1 del [`.drawio`](MODELOS_CONCEPTUAL_LOGICO_FISICO.drawio).
Las entidades van en rectángulos naranjas, los atributos en óvalos grises (el identificador va **subrayado**), y cada relación
es un **rombo verde** entre las dos entidades, con su cardinalidad (1, N, M) en cada extremo. Los atributos de una relación
(cantidad y precio al comprar en *contiene*, fecha en *pasa por*) se unen al rombo y no a una entidad. **Pago** es una
*entidad débil* (doble borde): no se identifica por sí sola, depende del pedido. Los atributos **opcionales** van con
línea punteada y el **multivaluado** (direcciones guardadas) con doble borde.

**Reglas de negocio** (no se ven en el diagrama):
- Un pedido nace en *Registrado* al confirmar la compra.
- Desde *Registrado* no se avanza hasta que el cliente paga. Desde *Pagado* no se retrocede.
- Solo se elimina un pedido que aún no está pagado.
- Cantidad por producto: 1 a 100. Precio: mayor a 0 y hasta 9999.
- Teléfono: exactamente 9 dígitos y empieza en 9. El cliente puede guardar hasta 5 direcciones.
- Con Yape, Plin o Transferencia el cliente **debe adjuntar el comprobante**; el administrador lo revisa y recién ahí aprueba el pago.
- No son parte de la base de datos: el carrito, el tema claro/oscuro y los avisos (viven en el teléfono).

---

## 2. Modelo lógico (relacional, 3FN)

Se resuelven las relaciones M:N con tablas intermedias (`detalle_pedido` e `historial_etapa`), el atributo multivaluado *direcciones guardadas* pasa a su propia tabla (`direccion_guardada`) y se separa cada dato en su tabla.

**Diagrama:** página 2 del [`.drawio`](MODELOS_CONCEPTUAL_LOGICO_FISICO.drawio), al estilo de Oracle SQL Developer Data Modeler. Cada
entidad muestra solo sus atributos propios (`#` identificador único, `*` obligatorio, `o` opcional) y las relaciones se dibujan con
patas de gallo (línea punteada = opcional). Las **claves foráneas no aparecen** en el diagrama lógico: se agregan al pasar al
físico (página 3). La tabla de abajo sí las lista, para que se vea cómo queda cada relación.

| Tabla | Columnas | Claves y restricciones |
|---|---|---|
| **usuario** | id_usuario, nombre, email, telefono, rol, creado_en | PK id_usuario · UK email · rol ∈ {cliente, admin} · telefono ^9\d{8}$ |
| **direccion_guardada** | id_direccion, id_usuario, direccion | PK id_direccion · FK id_usuario → usuario (ON DELETE CASCADE) · UK (id_usuario, direccion) · largo ≥ 8 · máx. 5 por usuario (lo aplica la app) |
| **marca** | id_marca, nombre | PK id_marca · UK nombre |
| **producto** | id_producto, id_marca, nombre, presentacion, precio, activo, imagen, actualizado_en | PK id_producto · FK id_marca → marca · UK (id_marca, nombre, presentacion) · 0 < precio ≤ 9999 |
| **etapa** | id_etapa, nombre | PK id_etapa (0 a 4) · UK nombre |
| **pedido** | id_pedido, numero, id_cliente, id_creador, telefono, direccion, latitud, longitud, fecha_entrega, observacion, total, id_etapa_actual, creado_en | PK id_pedido · UK numero · FK id_cliente → usuario · FK id_creador → usuario · FK id_etapa_actual → etapa · latitud y longitud opcionales, pero juntas y válidas (−90..90 / −180..180) |
| **detalle_pedido** | id_pedido, id_producto, nombre_producto, precio_unitario, cantidad | PK (id_pedido, id_producto) · FK id_pedido → pedido · FK id_producto → producto · 1 ≤ cantidad ≤ 100 |
| **historial_etapa** | id_pedido, id_etapa, fecha | PK (id_pedido, id_etapa) · FK id_pedido → pedido · FK id_etapa → etapa |
| **pago** | id_pago, id_pedido, metodo, monto, referencia, comprobante, fecha, estado_revision, observacion_admin, fecha_revision | PK id_pago · UK id_pedido (1 pago por pedido) · FK id_pedido → pedido · metodo ∈ {Yape, Plin, Transferencia, Tarjeta} · comprobante obligatorio si metodo ≠ Tarjeta · estado_revision ∈ {Pendiente, Aprobado, Observado} |

```mermaid
erDiagram
  USUARIO ||--o{ DIRECCION_GUARDADA : "id_usuario"
  USUARIO ||--o{ PEDIDO : "id_cliente"
  USUARIO ||--o{ PEDIDO : "id_creador"
  MARCA ||--|{ PRODUCTO : "id_marca"
  ETAPA ||--o{ PEDIDO : "id_etapa_actual"
  PEDIDO ||--|{ DETALLE_PEDIDO : "id_pedido"
  PRODUCTO ||--o{ DETALLE_PEDIDO : "id_producto"
  PEDIDO ||--|{ HISTORIAL_ETAPA : "id_pedido"
  ETAPA ||--o{ HISTORIAL_ETAPA : "id_etapa"
  PEDIDO ||--o| PAGO : "id_pedido"
  USUARIO {
    texto id_usuario PK
    texto nombre
    texto email UK
    texto telefono
    texto rol
  }
  DIRECCION_GUARDADA {
    entero id_direccion PK
    texto id_usuario FK
    texto direccion
  }
  MARCA {
    entero id_marca PK
    texto nombre UK
  }
  PRODUCTO {
    texto id_producto PK
    entero id_marca FK
    texto nombre
    texto presentacion
    decimal precio
    booleano activo
    texto imagen
  }
  ETAPA {
    entero id_etapa PK
    texto nombre UK
  }
  PEDIDO {
    texto id_pedido PK
    entero numero UK
    texto id_cliente FK
    texto id_creador FK
    entero id_etapa_actual FK
    texto telefono
    texto direccion
    decimal latitud
    decimal longitud
    fecha fecha_entrega
    texto observacion
    decimal total
  }
  DETALLE_PEDIDO {
    texto id_pedido PK
    texto id_producto PK
    texto nombre_producto
    decimal precio_unitario
    entero cantidad
  }
  HISTORIAL_ETAPA {
    texto id_pedido PK
    entero id_etapa PK
    fecha fecha
  }
  PAGO {
    entero id_pago PK
    texto id_pedido FK
    texto metodo
    decimal monto
    texto referencia
    texto comprobante
    fecha fecha
    texto estado_revision
    texto observacion_admin
    fecha fecha_revision
  }
```

### Normalización

- **1FN:** no hay listas dentro de un campo. Los productos de un pedido van en `detalle_pedido` y las fechas de cada etapa en `historial_etapa`.
- **2FN:** en `detalle_pedido` y `historial_etapa` todo atributo depende de la clave completa (pedido + producto, pedido + etapa).
- **3FN:** el nombre y el correo del cliente no se repiten en `pedido`; se obtienen por `id_cliente`.
- **Excepción deliberada:** `detalle_pedido.nombre_producto` y `precio_unitario` guardan una *foto* del momento de la compra. No son redundancia: si luego cambia el precio del producto, los pedidos viejos no deben cambiar.

---

## 3. Modelo físico

### 3A. Físico relacional (tablas, tipos de dato y script SQL)

Página 3 del `.drawio`. Es el modelo lógico con tipos de dato reales, claves foráneas (FK) y restricciones. Los tipos del
diagrama son de **Oracle** (`VARCHAR2`, `NUMBER`), como el ejemplo de clase; el script PostgreSQL usa su equivalente.

| Tabla | Clave primaria | Claves foráneas | Únicas |
|---|---|---|---|
| usuario | id_usuario | | email |
| direccion_guardada | id_direccion | id_usuario → usuario | (id_usuario, direccion) |
| marca | id_marca | | nombre |
| producto | id_producto | id_marca → marca | (id_marca, nombre, presentacion) |
| etapa | id_etapa | | nombre |
| pedido | id_pedido | id_cliente → usuario · id_creador → usuario · id_etapa_actual → etapa | numero |
| detalle_pedido | (id_pedido, id_producto) | id_pedido → pedido · id_producto → producto | |
| historial_etapa | (id_pedido, id_etapa) | id_pedido → pedido · id_etapa → etapa | |
| pago | id_pago | id_pedido → pedido | id_pedido |

- **Scripts:** [`sql/modelo_fisico_oracle.sql`](sql/modelo_fisico_oracle.sql) y [`sql/modelo_fisico_postgresql.sql`](sql/modelo_fisico_postgresql.sql).
  **Ninguno se ha ejecutado en una base real**; probarlos antes de entregar.
- **Diferencias entre motores:** Oracle no tiene `BOOLEAN` (se usa `NUMBER(1)`), guarda la cadena vacía como `NULL` (por eso `observacion`, `imagen` y `comprobante` aceptan `NULL`) y no tiene `ON DELETE RESTRICT` (es el comportamiento por defecto).
- **Reglas de cambio de etapa** (no avanzar desde *Registrado*, no retroceder desde *Pagado*): en SQL harían falta un `TRIGGER`; en la app las aplican el código y las reglas de Firestore.

### 3B. Físico en Cloud Firestore (el que usa la app)

Página 4 del `.drawio`. Firestore es NoSQL de documentos: no tiene tablas, joins ni claves foráneas obligatorias. Por eso el modelo lógico se **transforma** al implementarlo:

| Modelo lógico | Implementación en Firestore | Decisión |
|---|---|---|
| usuario | colección `usuarios/{uid}` | El id es el `uid` de Firebase Auth. La contraseña vive en Auth, no aquí |
| direccion_guardada | **arreglo `direcciones`** dentro del usuario (máx. 5) | Siempre se leen con el usuario; la más reciente va primero |
| producto | colección `productos/{id}` | La imagen va en Base64 dentro del documento (evita Firebase Storage) |
| marca | **colección `marcas/{id}`** (catálogo) y valor `marca` (texto) en el producto | La app la lee al abrir; las reglas validan "Caffe" o "Kaphiy" |
| etapa | **colección `etapas/{id}`** (catálogo) y número `estado` (0 a 4) en el pedido | La app la lee al abrir; 5 valores |
| pedido | colección `pedidos/{id}` | Copia `clienteNombre` y `clienteEmail` para que el administrador no lea `usuarios` |
| detalle_pedido | **arreglo `items`** dentro del pedido | Siempre se leen juntos; es la foto del momento de compra |
| historial_etapa | **mapa `tiempos`** dentro del pedido (clave "0" a "5") | Retroceder borra la clave de la etapa |
| pago | **mapa `pago`** dentro del pedido | Relación 1 a 1. El `comprobante` es una imagen JPEG reducida en Base64 (evita Firebase Storage) |
| (secuencia de `numero`) | colección `contadores/pedidos` con `{ultimo}` | Se incrementa en una transacción al crear el pedido, así no se repite |

```
usuarios/{uid}      nombre, email, telefono, rol, creadoEn, direcciones[ string, máx. 5 ]
productos/{id}      nombre, marca, presentacion, precio, activo, imagen, actualizadoEn
pedidos/{id}        numero, clienteId, creadoPor, clienteNombre, clienteEmail, telefono, direccion,
                    latitud?, longitud?, fechaEntrega, observacion, total, estado, creadoEn,
                    tiempos{ "0".."5": timestamp },
                    pago{ metodo, monto, referencia, fecha, comprobante?, estadoRevision, observacionAdmin, fechaRevision }, versionEstado,
                    items[ {productoId, nombre, precio, cantidad} ]
contadores/pedidos  ultimo
marcas/{id}         nombre, orden        (catálogo: caffe, kaphiy)
etapas/{id}         nombre, orden        (catálogo: 0 a 4)
```

- **Tipos:** `string`, `number` (entero o decimal), `boolean`, `timestamp`, `map`, `array`.
- **Integridad:** al no haber claves foráneas, la cuidan las **reglas de seguridad** ([`firebase/firestore.rules`](../firebase/firestore.rules)) y la app.
- **Índices:** ninguno adicional. La consulta del cliente es `clienteId == uid` sin ordenar.
- **Límite del documento:** 1 MiB. Un pedido (hasta 50 ítems) y una foto reducida caben de sobra.

Detalle por campo: [`MODELO_FIRESTORE.md`](MODELO_FIRESTORE.md).
