-- Uyustus Cotizador · Módulo 03: Catálogo de productos (R12–R17)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql, mod01_usuarios_roles.sql y mod02_negocios_puestos.sql.
-- La app solo usa la publishable key; el JWT de Auth0 se valida en Supabase.

-- ---------------------------------------------------------------------------
-- 1. Categorías
-- ---------------------------------------------------------------------------
create table if not exists public.categorias (
  id_categoria uuid primary key default gen_random_uuid(),
  nombre text not null unique,
  descripcion text
);

create index if not exists categorias_nombre_idx on public.categorias (nombre);

-- ---------------------------------------------------------------------------
-- 2. Productos: especificaciones JSONB y estado (conserva caracteristicas legada)
-- ---------------------------------------------------------------------------
create table if not exists public.productos (
  id_producto uuid primary key default gen_random_uuid(),
  id_categoria uuid references public.categorias(id_categoria),
  nombre text not null,
  descripcion text,
  caracteristicas jsonb not null default '{}'::jsonb,
  especificaciones jsonb not null default '{}'::jsonb,
  estado text not null default 'Activo',
  creado_en timestamptz not null default now()
);

alter table public.productos
  add column if not exists especificaciones jsonb not null default '{}'::jsonb;
alter table public.productos
  add column if not exists caracteristicas jsonb not null default '{}'::jsonb;
alter table public.productos
  add column if not exists estado text not null default 'Activo';

update public.productos
   set especificaciones = caracteristicas
 where especificaciones = '{}'::jsonb
   and caracteristicas is not null
   and caracteristicas <> '{}'::jsonb;

alter table public.productos drop constraint if exists productos_estado_check;

update public.productos
   set estado = 'Activo'
 where estado = 'ACTIVO';
update public.productos
   set estado = 'Inactivo'
 where estado = 'INACTIVO';

alter table public.productos add constraint productos_estado_check
  check (estado in ('Activo', 'Inactivo', 'ACTIVO', 'INACTIVO'));

create index if not exists productos_id_categoria_idx on public.productos (id_categoria);
create index if not exists productos_estado_idx on public.productos (estado);

-- ---------------------------------------------------------------------------
-- 3. Imágenes de producto
-- ---------------------------------------------------------------------------
create table if not exists public.imagenes_producto (
  id_imagen uuid primary key default gen_random_uuid(),
  id_producto uuid not null references public.productos(id_producto) on delete cascade,
  ruta_storage text not null,
  orden integer not null default 0
);

create index if not exists imagenes_producto_id_producto_idx
  on public.imagenes_producto (id_producto, orden);

-- ---------------------------------------------------------------------------
-- 4. Publicaciones: precio >= 0, stock >= 0 y estados Activa / Suspendida / Agotada
-- ---------------------------------------------------------------------------
create table if not exists public.publicaciones (
  id_publicacion uuid primary key default gen_random_uuid(),
  id_negocio uuid not null references public.negocios(id_negocio) on delete cascade,
  id_producto uuid not null references public.productos(id_producto) on delete cascade,
  precio numeric(12,2) not null,
  stock integer not null default 0,
  estado text not null default 'Activa',
  verificado boolean not null default false,
  actualizado_en timestamptz not null default now(),
  unique (id_negocio, id_producto)
);

alter table public.publicaciones drop constraint if exists publicaciones_precio_check;
alter table public.publicaciones add constraint publicaciones_precio_check
  check (precio >= 0);

alter table public.publicaciones drop constraint if exists publicaciones_stock_check;
alter table public.publicaciones add constraint publicaciones_stock_check
  check (stock >= 0);

alter table public.publicaciones drop constraint if exists publicaciones_estado_check;

update public.publicaciones set estado = 'Activa'     where estado = 'ACTIVO';
update public.publicaciones set estado = 'Suspendida' where estado = 'INACTIVO';

alter table public.publicaciones add constraint publicaciones_estado_check
  check (estado in ('Activa', 'Suspendida', 'Agotada', 'ACTIVO', 'INACTIVO'));
alter table public.publicaciones alter column estado set default 'Activa';

create index if not exists publicaciones_id_negocio_idx on public.publicaciones (id_negocio);
create index if not exists publicaciones_id_producto_idx on public.publicaciones (id_producto);
create index if not exists publicaciones_estado_idx on public.publicaciones (estado);
create index if not exists publicaciones_precio_idx on public.publicaciones (precio);

-- ---------------------------------------------------------------------------
-- 5. Funciones de propiedad (security definer evita recursión con RLS)
-- ---------------------------------------------------------------------------
create or replace function public.es_dueno_producto(p_id uuid)
returns boolean language plpgsql security definer stable set search_path = public as $$
begin
  return exists (
    select 1
      from public.publicaciones p
      join public.negocios n on n.id_negocio = p.id_negocio
      join public.usuarios u on u.id_usuario = n.id_usuario
     where p.id_producto = p_id
       and u.auth0_sub = public.auth0_sub()
  );
end;
$$;

create or replace function public.es_dueno_publicacion(p_id uuid)
returns boolean language plpgsql security definer stable set search_path = public as $$
begin
  return exists (
    select 1
      from public.publicaciones p
      join public.negocios n on n.id_negocio = p.id_negocio
      join public.usuarios u on u.id_usuario = n.id_usuario
     where p.id_publicacion = p_id
       and u.auth0_sub = public.auth0_sub()
  );
end;
$$;

grant execute on function public.es_dueno_producto(uuid) to authenticated;
grant execute on function public.es_dueno_publicacion(uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- 6. Protección de campos sensibles en publicaciones
-- ---------------------------------------------------------------------------
create or replace function public.publicaciones_proteger_campos()
returns trigger language plpgsql as $$
begin
  if current_user in ('postgres', 'service_role', 'supabase_admin') then
    if tg_op = 'UPDATE' then
      new.actualizado_en := now();
    end if;
    return new;
  end if;

  if not public.es_admin() then
    if tg_op = 'INSERT' then
      new.verificado := false;
    elsif new.verificado is distinct from old.verificado then
      new.verificado := old.verificado;
    end if;
  end if;

  if tg_op = 'UPDATE' then
    new.actualizado_en := now();
  end if;
  return new;
end;
$$;

drop trigger if exists trg_proteger_publicacion on public.publicaciones;
drop trigger if exists publicaciones_proteger_campos on public.publicaciones;
create trigger publicaciones_proteger_campos
  before insert or update on public.publicaciones
  for each row execute function public.publicaciones_proteger_campos();

-- ---------------------------------------------------------------------------
-- 7. RPCs atómicas para crear y editar producto + publicación del vendedor
-- ---------------------------------------------------------------------------
create or replace function public.crear_producto_publicacion_mod03(
  p_id_negocio uuid,
  p_id_categoria uuid,
  p_nombre text,
  p_descripcion text,
  p_especificaciones jsonb,
  p_precio numeric,
  p_stock integer,
  p_estado text default 'Activa'
)
returns table (id_producto uuid, id_publicacion uuid)
language plpgsql security invoker set search_path = public as $$
declare
  v_producto uuid;
  v_publicacion uuid;
  v_especificaciones jsonb := coalesce(p_especificaciones, '{}'::jsonb);
  v_estado text := coalesce(nullif(trim(p_estado), ''), 'Activa');
begin
  if not (public.es_dueno_negocio(p_id_negocio) or public.es_admin()) then
    raise exception 'No tienes permiso para publicar en este negocio';
  end if;

  insert into public.productos (id_categoria, nombre, descripcion, caracteristicas, especificaciones, estado)
  values (p_id_categoria, p_nombre, p_descripcion, v_especificaciones, v_especificaciones, 'Activo')
  returning productos.id_producto into v_producto;

  insert into public.publicaciones (id_negocio, id_producto, precio, stock, estado)
  values (p_id_negocio, v_producto, p_precio, p_stock, v_estado)
  returning publicaciones.id_publicacion into v_publicacion;

  return query select v_producto, v_publicacion;
end;
$$;

create or replace function public.actualizar_producto_publicacion_mod03(
  p_id_producto uuid,
  p_id_publicacion uuid,
  p_id_categoria uuid,
  p_nombre text,
  p_descripcion text,
  p_especificaciones jsonb,
  p_precio numeric,
  p_stock integer,
  p_estado text default 'Activa'
)
returns void
language plpgsql security invoker set search_path = public as $$
declare
  v_especificaciones jsonb := coalesce(p_especificaciones, '{}'::jsonb);
  v_estado text := coalesce(nullif(trim(p_estado), ''), 'Activa');
begin
  if not (public.es_dueno_publicacion(p_id_publicacion) or public.es_admin()) then
    raise exception 'No tienes permiso para editar esta publicación';
  end if;

  update public.productos
     set id_categoria = p_id_categoria,
         nombre = p_nombre,
         descripcion = p_descripcion,
         caracteristicas = v_especificaciones,
         especificaciones = v_especificaciones
   where id_producto = p_id_producto;

  update public.publicaciones
     set precio = p_precio,
         stock = p_stock,
         estado = v_estado
   where id_publicacion = p_id_publicacion;
end;
$$;

grant execute on function public.crear_producto_publicacion_mod03(
  uuid, uuid, text, text, jsonb, numeric, integer, text) to authenticated;
grant execute on function public.actualizar_producto_publicacion_mod03(
  uuid, uuid, uuid, text, text, jsonb, numeric, integer, text) to authenticated;

-- ---------------------------------------------------------------------------
-- 8. RLS (se reemplazan las políticas legadas para evitar bypass por OR)
-- ---------------------------------------------------------------------------
alter table public.categorias enable row level security;
alter table public.productos enable row level security;
alter table public.imagenes_producto enable row level security;
alter table public.publicaciones enable row level security;

drop policy if exists categorias_select on public.categorias;
drop policy if exists categorias_insert on public.categorias;
drop policy if exists categorias_admin on public.categorias;
drop policy if exists productos_select on public.productos;
drop policy if exists productos_admin on public.productos;
drop policy if exists productos_vendedor on public.productos;
drop policy if exists productos_vendedor_update on public.productos;
drop policy if exists productos_vendedor_delete on public.productos;
drop policy if exists imagenes_select on public.imagenes_producto;
drop policy if exists imagenes_vendedor on public.imagenes_producto;
drop policy if exists imagenes_admin on public.imagenes_producto;
drop policy if exists publicaciones_select on public.publicaciones;
drop policy if exists publicaciones_insert on public.publicaciones;
drop policy if exists publicaciones_update on public.publicaciones;
drop policy if exists publicaciones_delete on public.publicaciones;

drop policy if exists categorias_select_mod03 on public.categorias;
create policy categorias_select_mod03 on public.categorias
  for select to anon, authenticated using (true);

drop policy if exists categorias_insert_mod03 on public.categorias;
create policy categorias_insert_mod03 on public.categorias
  for insert to authenticated
  with check (public.rol_actual() in ('Vendedor', 'Administrador'));

drop policy if exists categorias_admin_mod03 on public.categorias;
create policy categorias_admin_mod03 on public.categorias
  for all to authenticated
  using (public.es_admin()) with check (public.es_admin());

drop policy if exists productos_select_mod03 on public.productos;
create policy productos_select_mod03 on public.productos
  for select to anon, authenticated
  using (
    estado in ('Activo', 'ACTIVO')
    or public.es_dueno_producto(id_producto)
    or public.es_admin()
  );

drop policy if exists productos_insert_mod03 on public.productos;
create policy productos_insert_mod03 on public.productos
  for insert to authenticated
  with check (public.rol_actual() in ('Vendedor', 'Administrador'));

drop policy if exists productos_update_mod03 on public.productos;
create policy productos_update_mod03 on public.productos
  for update to authenticated
  using (public.es_dueno_producto(id_producto) or public.es_admin())
  with check (public.es_dueno_producto(id_producto) or public.es_admin());

drop policy if exists productos_delete_mod03 on public.productos;
create policy productos_delete_mod03 on public.productos
  for delete to authenticated
  using (public.es_dueno_producto(id_producto) or public.es_admin());

drop policy if exists imagenes_select_mod03 on public.imagenes_producto;
create policy imagenes_select_mod03 on public.imagenes_producto
  for select to anon, authenticated using (true);

drop policy if exists imagenes_vendedor_mod03 on public.imagenes_producto;
create policy imagenes_vendedor_mod03 on public.imagenes_producto
  for all to authenticated
  using (public.es_dueno_producto(id_producto) or public.es_admin())
  with check (public.es_dueno_producto(id_producto) or public.es_admin());

drop policy if exists publicaciones_select_mod03 on public.publicaciones;
create policy publicaciones_select_mod03 on public.publicaciones
  for select to anon, authenticated
  using (
    (
      estado in ('Activa', 'ACTIVO')
      and exists (
        select 1 from public.negocios n
         where n.id_negocio = publicaciones.id_negocio
           and n.estado in ('Activo', 'APROBADO', 'En revisión')
      )
    )
    or public.es_dueno_negocio(id_negocio)
    or public.es_admin()
  );

drop policy if exists publicaciones_insert_mod03 on public.publicaciones;
create policy publicaciones_insert_mod03 on public.publicaciones
  for insert to authenticated
  with check (public.es_dueno_negocio(id_negocio) or public.es_admin());

drop policy if exists publicaciones_update_mod03 on public.publicaciones;
create policy publicaciones_update_mod03 on public.publicaciones
  for update to authenticated
  using (public.es_dueno_negocio(id_negocio) or public.es_admin())
  with check (public.es_dueno_negocio(id_negocio) or public.es_admin());

drop policy if exists publicaciones_delete_mod03 on public.publicaciones;
create policy publicaciones_delete_mod03 on public.publicaciones
  for delete to authenticated
  using (public.es_dueno_negocio(id_negocio) or public.es_admin());

-- Storage público para fotos de productos: cada vendedor escribe solo en <id_usuario>/
insert into storage.buckets (id, name, public)
values ('productos', 'productos', true)
on conflict (id) do nothing;

drop policy if exists productos_storage_read on storage.objects;
create policy productos_storage_read on storage.objects for select
  using (bucket_id = 'productos');

drop policy if exists productos_storage_seller on storage.objects;
create policy productos_storage_seller on storage.objects for all
  using (
    bucket_id = 'productos'
    and exists (
      select 1 from public.usuarios u
       where u.auth0_sub = public.auth0_sub()
         and split_part(name, '/', 1) = u.id_usuario::text
    )
  )
  with check (
    bucket_id = 'productos'
    and exists (
      select 1 from public.usuarios u
       where u.auth0_sub = public.auth0_sub()
         and split_part(name, '/', 1) = u.id_usuario::text
    )
  );

drop policy if exists productos_storage_admin on storage.objects;
create policy productos_storage_admin on storage.objects for all
  using (bucket_id = 'productos' and public.es_admin())
  with check (bucket_id = 'productos' and public.es_admin());

-- ---------------------------------------------------------------------------
-- 9. Permisos mínimos
-- ---------------------------------------------------------------------------
grant select on public.categorias, public.productos, public.imagenes_producto, public.publicaciones
  to anon, authenticated;
grant insert on public.categorias to authenticated;
grant insert, update, delete on public.productos, public.imagenes_producto, public.publicaciones
  to authenticated;
