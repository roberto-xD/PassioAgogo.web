-- ============================================================
-- 56 · Showrooms: puntos de venta de terceros
-- Passion à gogo · Supabase (PostgreSQL)
-- Ejecutar después de 21_events_widget · Idempotente
--
-- Espacios **ajenos a la marca** donde se venden algunos artículos del
-- catálogo. No son tiendas nuestras, y eso cambia dos cosas:
--
--   · La ficha no se marca como una sede de la tienda en los datos
--     estructurados del sitio. Declarar la dirección de un tercero como
--     local propio es una afirmación falsa ante un buscador, y además
--     repartiría la señal de marca entre direcciones que no controlamos.
--   · El horario y el surtido los decide quien lleva el espacio. Por eso
--     cada campo es texto libre y opcional: lo que no sepamos, no se
--     inventa, se deja vacío y la web no lo pinta.
--
-- Tabla propia y no una etiqueta de otra cosa, igual que con los eventos:
-- un showroom tiene dirección, horario y surtido, y nada de eso cabe en
-- una tabla pensada para otra cosa.
-- ============================================================

begin;

-- ------------------------------------------------------------
-- 1. Showrooms
-- ------------------------------------------------------------
create table if not exists showrooms (
  id          uuid primary key default gen_random_uuid(),
  nombre      text not null check (length(trim(nombre)) between 1 and 120),

  -- Alcaldía o colonia: el rótulo de encima del nombre. Es lo primero que
  -- lee quien busca «cuál me queda cerca».
  zona        text check (zona is null or length(trim(zona)) <= 80),

  -- Dos o tres líneas: cómo es el espacio y qué se puede comprar ahí.
  descripcion text check (descripcion is null or length(trim(descripcion)) <= 600),

  -- Calle, número, colonia y código postal, en una sola línea.
  direccion   text check (direccion is null or length(trim(direccion)) <= 240),

  -- Texto libre: «Lunes a sábado, 11:00 a 20:00». Libre y no un par de
  -- columnas de hora porque el horario de un tercero no siempre es una
  -- rejilla («fines de semana y días festivos», «consulta antes de ir»).
  horario     text check (horario is null or length(trim(horario)) <= 160),

  -- Cómo se entra. Con valor por omisión porque es el caso normal; un
  -- espacio con cita previa solo tiene que cambiar este texto, sin tocar
  -- la web.
  acceso      text not null default 'Abierto al público'
              check (length(trim(acceso)) between 1 and 60),

  -- «Qué encontrarás aquí»: las etiquetas de surtido. Texto libre y no
  -- referencias a `categories` a propósito: lo que tiene un tercero en el
  -- mostrador no es una sección de nuestro catálogo, y atarlo a una
  -- obligaría a mentir en cuanto el surtido no encaje.
  categorias  text[] not null default '{}',

  -- Rutas del bucket público o URLs absolutas, como en `events.imagenes`.
  -- La primera es la que se muestra; el resto queda para cuando la ficha
  -- crezca.
  imagenes    text[] not null default '{}',

  -- El `src` del iframe que da Google Maps en «Compartir → Insertar un
  -- mapa». Esa dirección no lleva clave de API: la alternativa (Maps
  -- Embed API) obligaría a publicar una clave dentro del bundle.
  --
  -- La restricción no es decorativa. Este valor acaba siendo el `src` de
  -- un iframe en la página; sin acotar el destino, una fila mal escrita
  -- —o escrita por alguien con acceso de staff que no debería— metería
  -- contenido ajeno dentro del sitio. La web vuelve a comprobarlo antes
  -- de pintarlo: esto es el primero de los dos cierres, no el único.
  mapa_embed  text check (
                mapa_embed is null
                or mapa_embed ~ '^https://www\.google\.com/maps/embed'
              ),

  -- Destino del botón «Cómo llegar»: el enlace normal de Google Maps, o
  -- el de cualquier otro mapa.
  mapa_enlace text check (mapa_enlace is null or mapa_enlace ~ '^https://'),

  -- Número en formato internacional, solo dígitos (52 + diez dígitos).
  -- NULL = se usa el de la tienda. Un showroom con su propio contacto
  -- atiende sus dudas; el resto las atendemos nosotros.
  whatsapp    text check (whatsapp is null or whatsapp ~ '^[0-9]{10,15}$'),

  orden       integer not null default 0,
  activo      boolean not null default true,
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now()
);

create index if not exists idx_showrooms_publicos
  on showrooms (orden, nombre)
  where activo;

alter table showrooms enable row level security;

grant select on showrooms to anon, authenticated;

-- El público ve los activos; el staff, todos, para poder preparar uno
-- antes de anunciarlo. Las políticas permisivas se suman, igual que en
-- `events` y en `products`.
drop policy if exists showrooms_select_anon on showrooms;
create policy showrooms_select_anon on showrooms for select to anon
  using (activo);

drop policy if exists showrooms_select_auth on showrooms;
create policy showrooms_select_auth on showrooms for select to authenticated
  using (activo or is_staff());

drop policy if exists showrooms_write on showrooms;
create policy showrooms_write on showrooms for all to authenticated
  using (is_staff()) with check (is_staff());

drop trigger if exists trg_showrooms_updated_at on showrooms;
create trigger trg_showrooms_updated_at
  before update on showrooms
  for each row execute function fn_set_updated_at();

-- ------------------------------------------------------------
-- 2. Interruptor del acceso desde la portada
-- ------------------------------------------------------------
-- Mismo mecanismo que `ruleta_visible` y `widget_eventos_visible`: apagar
-- esto quita el banner de la portada sin tener que desactivar las fichas
-- una por una.
--
-- `do nothing`: re-ejecutar el script no vuelve a encender algo que hayas
-- apagado a mano.
insert into site_settings (clave, valor, descripcion) values
  ('showrooms_visible', 'true',
   'Muestra u oculta el banner de showrooms en la portada. true/false.')
on conflict (clave) do nothing;

commit;

-- ============================================================
-- Apagar o encender el banner
-- ============================================================
-- update site_settings set valor = 'false' where clave = 'showrooms_visible';
-- update site_settings set valor = 'true'  where clave = 'showrooms_visible';

-- ============================================================
-- Alta de un showroom (plantilla)
-- ============================================================
-- El `mapa_embed` se saca de Google Maps: busca el lugar, «Compartir →
-- Insertar un mapa», y copia SOLO lo que va entre comillas en src="…".
--
-- insert into showrooms
--   (nombre, zona, descripcion, direccion, horario, categorias,
--    imagenes, mapa_embed, mapa_enlace, whatsapp, orden)
-- values
--   ('Nombre del espacio',
--    'Roma Sur',
--    'Tienda de barrio con un rincón dedicado a nuestras marcas. '
--      || 'Puedes ver y comprar ahí mismo parte del catálogo.',
--    'Calle y número, Col. Roma Sur, 06760',
--    'Lunes a sábado, 11:00 a 20:00',
--    array['Lencería', 'Juguetería', 'Lubricantes'],
--    array['showrooms/roma-sur-1.jpg'],
--    'https://www.google.com/maps/embed?pb=…',
--    'https://maps.app.goo.gl/…',
--    null,
--    1);

-- ============================================================
-- Revisión: qué publicaría la web ahora mismo
-- ============================================================
select
  (select valor from site_settings where clave = 'showrooms_visible') as banner_encendido,
  s.nombre,
  s.zona,
  coalesce(s.direccion, '— sin dirección —')          as direccion,
  coalesce(s.horario, '— sin horario —')              as horario,
  cardinality(s.categorias)                           as etiquetas,
  cardinality(s.imagenes)                             as fotos,
  s.mapa_embed is not null                            as tiene_mapa,
  s.mapa_enlace is not null                           as tiene_como_llegar,
  s.activo
from showrooms s
order by s.activo desc, s.orden, s.nombre;
