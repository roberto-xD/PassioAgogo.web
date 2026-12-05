# Listas de deseos · reglas, decisiones y plan

Estado: **en definición**. Nada de esto está implementado todavía.
Última revisión: 5 de diciembre de 2026.

Las listas son un **formato aparte**, no una variante de la solicitud de compra. Reglas
propias, términos propios, pantalla propia y un interruptor para apagarlo entero.

---

## 1. Decidido

| Tema | Decisión |
|---|---|
| Código postal | La lista guarda el CP **en claro**, para cotizar en el servidor. Se actualiza solo cuando cambia la dirección cifrada. Se informa en los términos de la lista. |
| Dónde vive el dinero | `order_requests`, con tres columnas nuevas. Tablas propias solo para el dominio de listas. Ver §2. |
| Envío, lista de evento | **Siempre gratis.** |
| Envío, personal y de socio | Lo paga quien compra; gratis a partir de **$1,000** en esa compra. Umbral exclusivo del formato: el general de la tienda sigue en $1,500. |
| Envío agrupado | Tablas propias, con los pagos acumulándose contra un grupo y la orden cerrándose desde la app de control. |
| Después de entregado | Es **devolución**, con la política general: retracto mientras siga sellado, exclusión por higiene al abrirse. |
| Fecha tope de lista de evento | **60 días.** Muy por dentro de los 180 en que Mercado Pago admite reembolso. |
| Regalo por cada $1,000 | Solo lista de evento. Se evalúa **al vencer**, sobre lo realmente cobrado. Viaja en el mismo paquete. Quien cancela antes del envío no cuenta para el umbral. Enviado ya no se cancela y el regalo se otorga. Una devolución posterior no lo recupera: costo hundido, presupuestado. |
| Piezas por producto | Personal: **una variante y una pieza**; no se puede pedir dos tallas del mismo. Evento: hasta 5 piezas por variante. |
| Topes de productos | Personal 20, evento 50, socio sin tope. |
| Cupones | **No.** Las promociones del catálogo **sí** se respetan. |
| Dónde se compra | Entero desde la pantalla de la lista. No se mezcla con el carrito. |
| Cuenta para comprar | **Obligatoria.** |
| Anónimo | Se puede regalar en anónimo, pero con cuenta. |
| Entrega | Se marca **a mano** desde la app de control. Es lo que destapa el regalo en el historial de A. |
| Id público | Autogenerado, salvo la lista de socio, que elige el suyo. |
| Consentimiento | Casilla expresa al crear la lista. |
| Interruptor | Bandera en `site_settings`, como la ruleta y los eventos. Esconde las entradas y cierra las compras nuevas; **no** toca lo que esté en vuelo. Apagarlo nunca deja un paquete sin salir. |

---

## 2. Dónde vive el dinero

El formato va separado, pero hay una línea donde separar sale caro: el cobro.

Sobre `order_requests` ya funcionan y están probados el webhook de pago —que es quien
verifica la firma—, `reembolsar`, `fn_pagos_admin` y `fn_envios_admin`, de las que vive la
app de control, `fn_cancelar_solicitud` con sus tres respuestas, el historial y el acuse.
Duplicar eso son cinco superficies nuevas por donde el dinero puede irse mal.

Así queda:

```
origen         'tienda' | 'lista'      de dónde salió
lista_id       uuid, nulo si es tienda
grupo_envio_id uuid, nulo hasta que se agrupa
```

Tablas nuevas para el dominio de listas —listas, artículos, reservas, grupos de envío—.
Las reglas que cambian se bifurcan por `origen`; las que no, no se tocan. La pantalla y el
estado de compra son nuevos y no comparten nada con el carrito.

---

## 3. El mínimo para despachar una lista de evento · **abierto**

El mecanismo es fácil: un `monto_minimo_despacho` en la configuración del formato, y al
vencer se suma lo realmente cobrado. El final no es fácil, porque solo hay tres y los tres
ya los descartamos o duelen:

- **A paga el envío.** Es el bloqueo que acabamos de quitar: no hay forma de cobrarle
  después, haría falta un flujo nuevo, y llega en el peor momento, cuando ya tiene
  regalos pagados esperando.
- **A recoge en persona.** Solo sirve en Perisur, San Lázaro o Roma Sur. Para alguien de
  Monterrey no es salida.
- **El paquete espera.** Inaceptable: N ya pagó y A ya sabe que tiene regalos.

Dicho de otro modo: **cualquier mínimo vuelve a abrir la pregunta de quién paga.** La
decisión real no es el número, es si el envío se absorbe o se cobra.

**Recomendación:** envío siempre gratis, y construir la perilla con el mínimo **en cero**.
Se puede encender después sin migración, el grupo guarda el costo real de la guía para que
la app de control enseñe cuánto costó y cuánto se cobró cada lista, y en dos o tres meses
hay datos para decidir en vez de un número inventado hoy. Una lista de evento que cierra
en $150 es una lista fallida y son pocas; lo que no está acotado es el daño de pedirle
dinero a quien ya recibió regalos, o de retenérselos.

Dos apuntes: aunque el envío sea gratis, la lista de evento **se cotiza igual** al vencer,
porque hace falta para generar la guía y para saber qué costó. Y para que ese costo sea
real hace falta `ENVIA_CARRIERS`, que sigue pendiente de antes.

---

## 4. Decidido por omisión

- Id público con el alfabeto de `codigo_pedido` (`CDFGHJKMNPQRTVWXYZ34679`: sin vocales,
  sin caracteres que se confundan al dictarse), **6 caracteres**. 23⁶ ≈ 148 millones.
- Id de socio: minúsculas, números y guiones, de 5 a 30 caracteres, mismo espacio de
  nombres y con palabras reservadas apartadas.
- Socio: lo que se otorga es **poder tener** una lista de socio; la lista es pública como
  las demás. Se concede por correo desde la app de control y se resuelve a id de usuario
  la primera vez que entra, como una invitación.
- El precio es el del catálogo **al comprar**, con sus promociones vigentes, no el de
  cuando se agregó a la lista.
- La compra desde una lista fuerza entrega a domicilio.
- La fila de N no lleva copia del sobre de la dirección de A, **ni siquiera cifrada**:
  lleva el id de la lista, y la dirección se resuelve al generar la guía.
- Las piezas se reservan al crear la preferencia de pago, no al seleccionarlas, y la
  reserva caduca si el pago no llega.
- `noindex` en la ruta de las listas y fuera del sitemap.
- Freno por conexión en la búsqueda por id, como en `contact` y `cotizar-envio`.

---

## 5. Plan por etapas

Cada etapa se prueba sola y deja el sitio coherente.

**Etapa 0 · Textos.** Términos de las listas —con el aviso del CP en claro y, en la de
evento, el envío y el regalo por cada $1,000—, la casilla de consentimiento y la sección
nueva del aviso de privacidad. Primero el borrador, como los otros cuatro.

**Etapa 1 · La lista personal, sin comprar.** Tablas, id público, RLS, interruptor, el tab
en «Mi cuenta», alta y pausa, la casilla «agregar a» en la ficha de producto, el tope de
20, y el refresco del CP al cambiar la dirección. Se prueba que A crea, agrega, quita y
que la URL abre.

**Etapa 2 · La pantalla pública y la búsqueda por id.** Ver una lista ajena, sin poder
enumerarlas. Todavía sin comprar.

**Etapa 3 · Comprar de una lista indefinida.** Cotización en el servidor desde el id,
umbral de envío, reserva de piezas, pago y los dos historiales. Aquí se cierra el circuito
por primera vez y es donde hay que probar con calma.

**Etapa 4 · Cancelación y devolución.** N cancela antes de la guía; A pide devolución
después de entregado. Y la marca manual de entrega en la app de control, que es lo que
destapa el regalo en el historial de A.

**Etapa 5 · Lista de socio.** Alta desde la app de control, id propio, sin tope.

**Etapa 6 · Lista de evento.** Grupo de envío, vencimiento a 60 días, envío gratis, el
regalo por cada $1,000 y el cierre de la orden desde la app de control. La etapa larga.
