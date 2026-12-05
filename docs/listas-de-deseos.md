# Listas de deseos · reglas, decisiones y plan

Estado: **en definición**. Nada de esto está implementado todavía.
Última revisión: 5 de diciembre de 2026.

Las listas son un **formato aparte**, no una variante de la solicitud de compra. Reglas
propias, términos propios, pantalla propia y un interruptor para apagarlo entero. Lo que
sigue recoge lo decidido, lo que queda abierto y el plan por etapas.

---

## 1. Decidido

| Tema | Decisión |
|---|---|
| Código postal | La lista guarda el CP **en claro**, para cotizar en el servidor. Se actualiza solo cuando cambia la dirección cifrada. Se informa en los términos de la lista. |
| Envío gratis | Umbral de **$1,000** exclusivo del formato de listas, como incentivo. El general sigue en $1,500. |
| Envío de lista de evento | **Siempre gratis.** Desaparece el problema de a quién cobrarle al vencer. |
| Envío agrupado | Base nueva y propia, con los pagos acumulándose contra un grupo y la orden cerrándose desde la app de control. |
| Después de entregado | Es **devolución**, con la política general: retracto mientras siga sellado, exclusión por higiene al abrirse. |
| Fecha tope de lista de evento | **60 días.** Muy por dentro de los 180 días en que Mercado Pago admite reembolso. |
| Regalo por cada $1,000 | Solo lista de evento. Se evalúa **al vencer**, sobre los pagos realmente cobrados. Viaja en el mismo paquete. Quien cancela antes del envío no cuenta para el umbral. Enviado ya no se puede cancelar y el regalo se otorga. Una devolución posterior no lo recupera: costo hundido, presupuestado. |
| Cupones | **No.** Las promociones del catálogo **sí** se respetan. |
| Dónde se compra | Entero desde la pantalla de la lista. No se mezcla con el carrito. |
| Id público | Autogenerado, salvo la lista de socio, que elige el suyo. |
| Consentimiento | Casilla expresa al crear la lista. |
| Interruptor | Bandera en `site_settings`, como la ruleta y los eventos. |

---

## 2. La decisión que falta: dónde vive el dinero

Quieres el formato lo más separado posible. Estoy de acuerdo con la separación, pero hay
una línea donde separar cuesta caro, y es el cobro.

Hoy, sobre `order_requests`, ya funcionan y están probados:

- `pago-webhook`, que es quien escribe que un pago entró, **verificando la firma**;
- `reembolsar`, que devuelve el dinero por Mercado Pago;
- `fn_pagos_admin` y `fn_envios_admin`, de las que vive la app de control;
- `fn_cancelar_solicitud`, con sus tres respuestas según en qué punto esté el pedido;
- el historial del cliente y el acuse de «gracias».

Duplicar eso para las listas son cinco superficies nuevas por donde el dinero puede
irse mal, y la peor de todas es el webhook: si se escribe dos veces, se escribe dos
veces mal.

**Lo que recomiendo.** Tablas nuevas para todo lo que es *lista* —las listas, sus
artículos, las reservas, los grupos de envío— y `order_requests` sigue siendo dueña
**del cobro y del envío**, con tres columnas nuevas:

```
origen         'tienda' | 'lista'      de dónde salió
lista_id       uuid, nulo si es tienda
grupo_envio_id uuid, nulo hasta que se agrupa
```

Las reglas que cambian se bifurcan por `origen`, y las que no cambian no se tocan. La
pantalla, el ViewModel y el estado de compra sí son nuevos y no comparten nada con el
carrito: la separación que pides queda donde importa —las reglas y lo que ve la gente—
sin partir en dos la vía por la que entra el dinero.

La alternativa, tabla de pagos propia para listas, es más limpia de leer y bastante más
peligrosa de operar. Si la prefieres la hago, pero quiero que la elijas sabiendo eso.

> **Pregunta A.** ¿`order_requests` con `origen`, o tabla de pagos aparte?

---

## 3. Preguntas abiertas

**B · El envío gratis, ¿siempre o con umbral?** Dijiste dos cosas que conviven mal:
el umbral de $1,000 es el incentivo del formato, y el envío siempre es gratis. Lo leo
así, dime si es correcto:

- **Lista de evento:** siempre gratis. Sale un solo paquete al vencer, así que el costo
  se reparte entre todo lo que se compró.
- **Lista personal y de socio:** el envío lo paga quien compra, y es gratis a partir de
  $1,000 en esa compra.

Si fuera «siempre gratis» también en las indefinidas, el umbral de $1,000 no pintaría
nada, y cada regalo de $150 saldría con un envío a nuestra costa.

**C · «Máximo una variante por lista»** en la personal: ¿una sola pieza por producto, es
decir, que no puedas pedir dos tallas del mismo? ¿O algo distinto?

**D · ¿Puede comprar quien no tiene cuenta?** Pedir registro para regalar cuesta ventas;
sin cuenta no hay historial ni forma de cancelar. Recomiendo exigir cuenta en la primera
versión y revisarlo con datos.

**E · ¿Cómo sabemos que ya se entregó**, que es cuando aparece en el historial de A? Hoy
no registramos la entrega. ¿Lo marca administración a mano en la app de control, o lo
damos por bueno al generar la guía?

**F · ¿Se puede regalar en anónimo?** El historial de A diría «Regalo de» con el nombre
que N escribió al pagar.

**G · Socio:** doy por hecho que «visible solo para ciertos usuarios» quiere decir que
solo ciertos usuarios pueden **tener** una lista de socio, y que la lista en sí es pública
como las demás. ¿Correcto? Y como el correo cambia, propongo resolverlo a id de usuario
la primera vez que entra, como una invitación.

**H · El interruptor, ¿qué apaga exactamente?** Mi propuesta: esconde las entradas y
cierra las compras nuevas, pero **no** toca lo que ya está en vuelo —pagos cobrados,
envíos pendientes, devoluciones—. Apagarlo nunca debe dejar un paquete sin salir.

**I · Caso feo:** una lista de evento donde solo se compró un artículo de $150. Sale un
paquete con envío gratis y el envío se come el margen. ¿Lo absorbemos, o pedimos un
mínimo para que la lista despache?

---

## 4. Decidido por omisión

Salvo que digas lo contrario:

- Id público con el alfabeto de `codigo_pedido` (`CDFGHJKMNPQRTVWXYZ34679`: sin vocales,
  sin caracteres que se confundan al dictarse), **6 caracteres**. 23⁶ ≈ 148 millones.
- Id de socio: minúsculas, números y guiones, de 5 a 30 caracteres, mismo espacio de
  nombres y con palabras reservadas apartadas.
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
después de entregado.

**Etapa 5 · Lista de socio.** Alta desde la app de control, id propio, sin tope.

**Etapa 6 · Lista de evento.** Grupo de envío, vencimiento a 60 días, envío gratis, el
regalo por cada $1,000 y el cierre de la orden desde la app de control. La etapa larga.
