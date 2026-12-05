# Listas de deseos · reglas, conflictos y plan

Estado: **en definición**. Nada de esto está implementado todavía.
Última revisión: 5 de diciembre de 2026.

Este documento recoge las reglas de negocio tal y como se plantearon, lo que choca
con el sistema que ya existe, y el plan por etapas. Las preguntas abiertas están
numeradas para poder contestarlas de una en una.

---

## 1. Lo que bloquea

### B1 · La cotización automática contra una dirección cifrada

La dirección de un cliente está cifrada extremo a extremo (`31_direcciones_cifradas.sql`).
La base **no puede leerla**. Solo la abren dos partes: el propio cliente en su navegador,
con la clave derivada de su contraseña, y administración, con la clave privada, que no
vive en ningún servidor.

La regla dice dos cosas a la vez:

- cotizar el envío automáticamente con el código postal del usuario A;
- que el usuario N no vea nunca la dirección ni el código postal.

Hoy `cotizar-envio` recibe el código postal **del navegador** y no lo guarda. Para una
lista eso no sirve: el navegador de N tendría que conocer el CP de A, que es justo lo
que la regla prohíbe.

La única salida sin mover el modelo de cifrado es que la cotización ocurra entera en el
servidor: N manda el id de la lista y los artículos, y la Edge Function lee el CP de la
fila de la lista con `service_role`. Eso obliga a **guardar en claro el código postal y
la clave de estado de A en la lista**, en columnas que ningún cliente puede seleccionar.

Es un debilitamiento deliberado y acotado de «la base no sabe dónde vives»: un CP
identifica una colonia, no un domicilio, y no va acompañado de calle ni número. Pero es
una decisión tuya, no mía.

Consecuencia que viene con ello: si A cambia de dirección, hay que refrescar el CP de
sus listas, y el único sitio donde se puede leer la dirección nueva es el navegador de A.
Se resuelve actualizando el CP de las listas en el mismo paso en que se guarda la
dirección.

> **Pregunta 1.** ¿Aceptas guardar el CP y la clave de estado de A en claro en la lista,
> ilegibles para cualquier cliente, para poder cotizar sin enseñárselos a N?

### B2 · Quién paga el envío de una lista de evento que no llega a $1,000

En una lista con fecha, el envío se procesa al vencer. Para entonces los usuarios N ya
pagaron y se fueron: no hay a quién cobrarle el envío salvo a A. Y no tenemos forma de
cobrarle a A después del hecho —no guardamos tarjetas, y cada cobro de Mercado Pago nace
de una preferencia creada para ese pedido—.

Opciones:

1. **Cobro aparte a A al vencer.** Se le genera un enlace de pago por el envío cotizado y
   el paquete sale cuando lo cubre. Es lo más limpio y lo que recomiendo. Trabajo extra:
   un flujo de cobro nuevo, con su aviso y su caducidad.
2. **Recoge en persona.** Si no llega a $1,000, A recoge. Choca de frente con «para la
   compra desde una lista no va a estar disponible la entrega personal», aunque esa regla
   hablaba de la compra de N, no de la entrega a A.
3. **Lo absorbe la tienda.** Simple, y conocido el costo real de un envío, caro.

Y falta la regla del caso feo: si A no paga el envío, ¿cuánto esperamos y qué pasa
después?

> **Pregunta 2.** ¿Cuál de las tres? Y si es la 1, ¿cuántos días tiene A para pagar el
> envío, y qué hacemos si no paga?

### B3 · Un envío que agrupa varias compras

Hoy la cadena es de uno a uno: una solicitud, un pago, una guía
(`36_order_requests_guia.sql`, `generar-guia`, `fn_envios_admin`). Una lista de evento
rompe eso: ocho personas compran ocho regalos a lo largo de dos meses y al vencer sale
**un paquete**.

Esto no es un ajuste, es una pieza nueva: un grupo de envío al que se enlazan varias
solicitudes, con una sola guía, un solo peso y un solo costo, y que la app de control
tiene que saber manejar. Es, con diferencia, el trozo más grande del trabajo, y es la
razón por la que en el plan las listas de evento van al final.

> **Pregunta 3.** ¿Confirmas que la lista de evento puede esperar a una segunda fase, y
> arrancamos con la personal, que sí encaja en el flujo de uno a uno que ya existe?

---

## 2. Lo que contradice algo ya publicado

### C1 · $1,000 contra $1,500

El envío gratis por monto está publicado en tres sitios —términos, preguntas frecuentes
y «Conócenos»— y en los tres dice **$1,500.00 MXN**. La regla de las listas dice $1,000.

Dos umbrales distintos en la misma tienda se leen como un error, y el que está por
escrito en los términos es el que vale si alguien reclama.

> **Pregunta 4.** ¿Bajamos el general a $1,000, subimos el de listas a $1,500, o dejamos
> $1,000 solo para listas y lo escribimos como excepción en los tres textos?

### C2 · «Si ya fue entregado, A pide la cancelación»

Dos problemas:

- Después de entregado ya no es una cancelación, es una **devolución**, y le aplica la
  política que escribimos: se respeta el derecho de retracto mientras el producto siga
  sellado, y hay exclusión por higiene en cuanto se abre. La mayoría de este catálogo cae
  ahí. Si A abre el regalo, no hay devolución que valga.
- Quien contrató fue N, no A. Que A dispare un reembolso sobre la compra de otra persona
  hay que escribirlo en los términos, no dejarlo implícito.

El reembolso a quien pagó sí es correcto y ya funciona así.

> **Pregunta 5.** ¿Lo reformulamos como «A puede solicitar una devolución según la
> política general, y el reembolso se emite a quien pagó»?

---

## 3. Privacidad: esto necesita consentimiento expreso

Una lista pública de productos para adultos, atada al nombre de una persona y con una URL
que se comparte, es **dato personal sensible** en México: revela preferencias de la esfera
sexual. La ley pide consentimiento **expreso y por escrito** para tratarlos, y aquí además
los publica la propia persona.

Lo que hace falta:

- una casilla de aceptación al crear la lista, con un texto que diga sin rodeos que
  cualquiera con el enlace verá su nombre y lo que pidió;
- `noindex` en la ruta de las listas, y fuera del sitemap;
- que los ids no se puedan enumerar: alfabeto amplio y freno por conexión en la búsqueda,
  como ya hacen `contact` y `cotizar-envio`;
- una sección nueva en el aviso de privacidad.

> **Pregunta 6.** ¿De acuerdo? Si sí, redacto el texto de la casilla y la sección del
> aviso antes de tocar la pantalla, para que lo revises como hicimos con los otros cuatro.

---

## 4. Preguntas menores

7. **«Máximo una variante por lista»** en la personal: ¿significa una sola pieza por
   producto (no puedes pedir dos tallas del mismo), o algo distinto?
8. **El umbral de envío gratis en lista indefinida** se mide sobre lo que N selecciona en
   esa compra, no sobre el total de la lista, ¿correcto?
9. **El regalo por cada $1,000**: ¿solo en listas de evento? ¿Acumulado de la lista
   entera? ¿Se evalúa al vencer? ¿Y si alguien cancela y el total baja de los $1,000?
10. **Lista de socio**: ¿«visible solo para ciertos usuarios» quiere decir que solo
    ciertos usuarios pueden **tener** una lista de socio, y la lista en sí es pública como
    las demás? Lo doy por hecho, porque si no la URL con nombre no tendría sentido.
11. **Socio por correo**: el correo cambia. ¿Lo resolvemos a id de usuario la primera vez
    que entra, como una invitación?
12. **¿Puede N comprar sin cuenta?** Pedir registro para regalar cuesta ventas, pero sin
    cuenta N no tiene historial ni puede cancelar. Mi recomendación es exigir cuenta en la
    primera versión.
13. **Cupones en una compra de lista**: ¿se permiten? Recomiendo que no de entrada: el
    umbral de envío, el descuento y el regalo juntos son tres reglas de dinero pisándose.
14. **Precio**: el de la lista es el del catálogo **en el momento de comprar**, no el de
    cuando A lo agregó. ¿De acuerdo?
15. **«Se muestra en el historial de A después de que reciba el envío»**: hoy no
    registramos la entrega en ninguna parte. ¿Lo marca administración a mano en la app de
    control, o lo mostramos en cuanto se genera la guía?
16. **El nombre de N en el historial de A**: ¿damos opción de regalar en anónimo?

---

## 5. Riesgo con fecha: el plazo de reembolso

Mercado Pago permite reembolsar **hasta 180 días después de aprobado el pago**. Una lista
de evento a nueve meses crea compras que, cuando alguien quiera cancelar, ya no se podrán
devolver por la vía normal.

Propongo **limitar la fecha de una lista de evento a 150 días**, que deja un mes de margen
para el envío y una devolución posterior.

> **Pregunta 17.** ¿Ponemos ese tope?

---

## 6. Lo que decido yo salvo que digas otra cosa

- El id público usa el alfabeto de `codigo_pedido` (`CDFGHJKMNPQRTVWXYZ34679`: sin vocales,
  sin caracteres que se confundan al dictarlos), con **6 caracteres**. 23⁶ ≈ 148 millones.
- El socio puede elegir su propio id: minúsculas, números y guiones, de 5 a 30 caracteres,
  en el mismo espacio de nombres y con una lista de palabras reservadas.
- La compra desde una lista fuerza `metodo_entrega = 'domicilio'`.
- La solicitud de N **no** lleva copia del sobre de la dirección de A: lleva el id de la
  lista, y la dirección se resuelve al generar la guía. Así en la fila de N no hay ni
  rastro del domicilio de A, ni siquiera cifrado.
- Las piezas se reservan al crear la preferencia de pago, no al seleccionarlas, y la
  reserva caduca si el pago no llega.

---

## 7. Plan por etapas

Cada etapa se prueba sola y deja el sitio en un estado coherente.

**Etapa 0 · Textos.** La casilla de consentimiento, la sección del aviso de privacidad y
las bases de la lista de evento. Como los otros cuatro textos: primero el borrador, luego
el código.

**Etapa 1 · La lista personal, sin comprar.** Tabla, id público, RLS, el tab en «Mi
cuenta», alta y pausa, la casilla «agregar a» en la ficha de producto, el tope de 20. Se
prueba que A crea una lista, agrega y quita productos, y que la URL abre.

**Etapa 2 · La pantalla pública y la búsqueda por id.** Ver una lista ajena, con freno por
conexión y sin poder enumerar. Todavía sin comprar.

**Etapa 3 · Comprar de una lista indefinida.** Cotización en el servidor desde el id de la
lista, umbral de envío gratis, pago, y la solicitud marcada como regalo. Los dos
historiales. Aquí se cierra el circuito por primera vez.

**Etapa 4 · Cancelación y devolución.** N cancela antes de la guía —reusa lo que ya hay—,
y A pide devolución después de entregado.

**Etapa 5 · Lista de socio.** Alta desde la app de control, id propio, sin tope.

**Etapa 6 · Lista de evento.** El grupo de envío, el vencimiento, el cobro del envío a A,
el regalo por cada $1,000. Es la etapa larga, y por eso va al final.
