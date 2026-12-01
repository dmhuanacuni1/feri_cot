-- Uyustus Cotizador · Módulo 04: Búsqueda y filtros (R18–R21)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql, mod01_usuarios_roles.sql, mod02_negocios_puestos.sql
-- y mod03_catalogo_productos.sql ya aplicados.
-- Permite consultas públicas de lectura (anon y authenticated) con respuesta <= 3 s (RNF-01).

-- ---------------------------------------------------------------------------
-- 1. Índices para búsqueda por palabra clave, categoría, rango de precio y estado
-- ---------------------------------------------------------------------------
create extension if not exists pg_trgm;

create index if not exists productos_nombre_trgm_idx
  on public.productos using gin (nombre gin_trgm_ops);

create index if not exists productos_activos_categoria_idx
  on public.productos (id_categoria, estado);

create index if not exists negocios_activos_estado_idx
  on public.negocios (estado, id_negocio);

create index if not exists publicaciones_activas_precio_idx
  on public.publicaciones (estado, precio, stock);

create index if not exists publicaciones_producto_precio_idx
  on public.publicaciones (id_producto, estado, precio);

-- ---------------------------------------------------------------------------
-- 2. Permisos mínimos de lectura para comprador anónimo y autenticado
-- ---------------------------------------------------------------------------
grant select on public.categorias, public.productos, public.imagenes_producto,
  public.negocios, public.publicaciones to anon, authenticated;
