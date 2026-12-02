-- Uyustus Cotizador · Módulo 05: Comparación de precios (R22–R25)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01–mod04 ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Índices de apoyo para comparar precios del mismo producto entre puestos
-- ---------------------------------------------------------------------------
create index if not exists productos_nombre_lower_idx
  on public.productos (lower(nombre));

create index if not exists publicaciones_comp_producto_idx
  on public.publicaciones (id_producto, estado, precio)
  where stock > 0;

-- ---------------------------------------------------------------------------
-- 2. Función de consulta comparativa ordenada por precio ascendente
-- ---------------------------------------------------------------------------
create or replace function public.comparar_publicaciones_producto(
  p_id_producto uuid,
  p_nombre text default null
)
returns table (
  id_publicacion uuid,
  id_negocio uuid,
  nombre_negocio text,
  direccion text,
  latitud numeric,
  longitud numeric,
  id_producto uuid,
  nombre_producto text,
  precio numeric,
  stock integer,
  verificado boolean
)
language sql stable security invoker set search_path = public as $$
  select pub.id_publicacion,
         neg.id_negocio,
         neg.nombre as nombre_negocio,
         coalesce(nullif(neg.direccion, ''), neg.referencia, '') as direccion,
         neg.latitud,
         neg.longitud,
         prod.id_producto,
         prod.nombre as nombre_producto,
         pub.precio,
         pub.stock,
         pub.verificado
    from public.publicaciones pub
    join public.negocios neg on neg.id_negocio = pub.id_negocio
    join public.productos prod on prod.id_producto = pub.id_producto
   where pub.estado in ('Activa', 'ACTIVO')
     and neg.estado in ('Activo', 'APROBADO')
     and prod.estado in ('Activo', 'ACTIVO')
     and pub.stock > 0
     and (
       (p_id_producto is not null and pub.id_producto = p_id_producto)
       or (p_nombre is not null and trim(p_nombre) <> ''
           and prod.nombre ilike ('%' || trim(p_nombre) || '%'))
     )
   order by pub.precio asc, neg.nombre asc;
$$;

grant execute on function public.comparar_publicaciones_producto(uuid, text)
  to anon, authenticated;
