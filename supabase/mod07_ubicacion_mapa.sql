-- Uyustus Cotizador · Módulo 07: Ubicación geográfica (mapa) (R30–R33)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01–mod06 ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Índices para filtrar rápidamente puestos activos con coordenadas válidas
-- ---------------------------------------------------------------------------
create index if not exists negocios_mapa_activos_idx
  on public.negocios (estado, latitud, longitud)
  where estado in ('Activo', 'APROBADO');

create index if not exists publicaciones_mapa_producto_idx
  on public.publicaciones (id_producto, id_negocio, estado)
  where stock > 0;

-- ---------------------------------------------------------------------------
-- 2. RPC pública de apoyo: ubicaciones de puestos que ofrecen el producto
-- ---------------------------------------------------------------------------
create or replace function public.ubicaciones_producto_mod07(
  p_id_producto uuid,
  p_nombre text default null
)
returns table (
  id_publicacion uuid,
  id_negocio uuid,
  nombre_negocio text,
  descripcion_negocio text,
  direccion text,
  latitud numeric(10,8),
  longitud numeric(11,8),
  id_producto uuid,
  nombre_producto text,
  precio numeric(12,2),
  stock integer
)
language sql stable security invoker set search_path = public as $$
  select pub.id_publicacion,
         neg.id_negocio,
         neg.nombre as nombre_negocio,
         coalesce(neg.descripcion, '') as descripcion_negocio,
         coalesce(nullif(neg.direccion, ''), neg.referencia, '') as direccion,
         neg.latitud,
         neg.longitud,
         prod.id_producto,
         prod.nombre as nombre_producto,
         pub.precio,
         pub.stock
    from public.publicaciones pub
    join public.negocios neg on neg.id_negocio = pub.id_negocio
    join public.productos prod on prod.id_producto = pub.id_producto
   where pub.estado in ('Activa', 'ACTIVO')
     and neg.estado in ('Activo', 'APROBADO')
     and prod.estado in ('Activo', 'ACTIVO')
     and pub.stock > 0
     and neg.latitud between -90 and 90
     and neg.longitud between -180 and 180
     and not (neg.latitud = 0 and neg.longitud = 0)
     and (
       (p_id_producto is not null and pub.id_producto = p_id_producto)
       or (p_nombre is not null and trim(p_nombre) <> ''
           and prod.nombre ilike ('%' || trim(p_nombre) || '%'))
     )
   order by pub.precio asc, neg.nombre asc;
$$;

grant execute on function public.ubicaciones_producto_mod07(uuid, text)
  to anon, authenticated;
