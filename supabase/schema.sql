-- Uyustus Cotizador: esquema Supabase + RLS
-- Ejecutar en Supabase Dashboard > SQL Editor.
-- Auth0 se conecta como proveedor third-party; el JWT es el ID token con role=authenticated.

create or replace function public.auth0_sub()
returns text language sql stable as $$
  select auth.jwt() ->> 'sub';
$$;

create or replace function public.es_admin()
returns boolean language sql stable as $$
  select coalesce(auth.jwt() ->> 'app_role' = 'Administrador', false)
      or coalesce((auth.jwt() -> 'app_metadata' ->> 'role') = 'Administrador', false);
$$;

create table if not exists public.roles (
  nombre text primary key,
  descripcion text
);

create table if not exists public.usuarios (
  id_usuario uuid primary key default gen_random_uuid(),
  auth0_sub text not null unique,
  correo text,
  id_rol text references public.roles(nombre) default 'Comprador',
  creado_en timestamptz not null default now()
);

create table if not exists public.negocios (
  id_negocio uuid primary key default gen_random_uuid(),
  id_usuario uuid not null references public.usuarios(id_usuario) on delete cascade,
  nombre text not null,
  descripcion text,
  latitud double precision not null,
  longitud double precision not null,
  referencia text,
  estado text not null default 'PENDIENTE' check (estado in ('PENDIENTE','APROBADO','RECHAZADO','SUSPENDIDO')),
  creado_en timestamptz not null default now()
);

create table if not exists public.categorias (
  id_categoria uuid primary key default gen_random_uuid(),
  nombre text not null unique,
  descripcion text
);

create table if not exists public.productos (
  id_producto uuid primary key default gen_random_uuid(),
  id_categoria uuid references public.categorias(id_categoria),
  nombre text not null,
  descripcion text,
  caracteristicas jsonb not null default '{}'::jsonb,
  creado_en timestamptz not null default now()
);

create table if not exists public.imagenes_producto (
  id_imagen uuid primary key default gen_random_uuid(),
  id_producto uuid not null references public.productos(id_producto) on delete cascade,
  ruta_storage text not null,
  orden integer not null default 0
);

create table if not exists public.publicaciones (
  id_publicacion uuid primary key default gen_random_uuid(),
  id_negocio uuid not null references public.negocios(id_negocio) on delete cascade,
  id_producto uuid not null references public.productos(id_producto) on delete cascade,
  precio numeric(12,2) not null check (precio > 0),
  stock integer not null default 0 check (stock >= 0),
  estado text not null default 'ACTIVO' check (estado in ('ACTIVO','INACTIVO')),
  verificado boolean not null default false,
  actualizado_en timestamptz not null default now(),
  unique (id_negocio, id_producto)
);

create table if not exists public.lista_deseos (
  id_lista uuid primary key default gen_random_uuid(),
  id_usuario uuid not null references public.usuarios(id_usuario) on delete cascade,
  creado_en timestamptz not null default now(),
  unique (id_usuario)
);

create table if not exists public.lista_deseo_items (
  id_item uuid primary key default gen_random_uuid(),
  id_lista uuid not null references public.lista_deseos(id_lista) on delete cascade,
  id_publicacion uuid not null references public.publicaciones(id_publicacion) on delete cascade,
  cantidad integer not null default 1 check (cantidad between 1 and 99),
  unique (id_lista, id_publicacion)
);

create table if not exists public.calificaciones (
  id_calificacion uuid primary key default gen_random_uuid(),
  id_usuario uuid not null references public.usuarios(id_usuario) on delete cascade,
  id_producto uuid not null references public.productos(id_producto) on delete cascade,
  puntaje integer not null check (puntaje between 1 and 5),
  creado_en timestamptz not null default now(),
  unique (id_usuario, id_producto)
);

create table if not exists public.comentarios (
  id_comentario uuid primary key default gen_random_uuid(),
  id_usuario uuid not null references public.usuarios(id_usuario) on delete cascade,
  id_producto uuid not null references public.productos(id_producto) on delete cascade,
  id_publicacion uuid references public.publicaciones(id_publicacion) on delete cascade,
  texto text not null,
  tipo text not null default 'VERACIDAD' check (tipo in ('PRECIO','EXISTENCIA','VERACIDAD')),
  creado_en timestamptz not null default now()
);

create table if not exists public.reportes (
  id_reporte uuid primary key default gen_random_uuid(),
  id_usuario uuid references public.usuarios(id_usuario) on delete set null,
  id_negocio uuid references public.negocios(id_negocio) on delete cascade,
  motivo text not null,
  estado text not null default 'PENDIENTE' check (estado in ('PENDIENTE','REVISADO','DESCARTADO')),
  creado_en timestamptz not null default now()
);

insert into public.roles (nombre, descripcion) values
  ('Administrador', 'Supervisa usuarios, negocios y reportes'),
  ('Vendedor', 'Gestiona su negocio y publicaciones'),
  ('Comprador', 'Explora y cotiza sin pagos')
on conflict (nombre) do nothing;

-- Storage público para fotos de productos (lectura abierta, escritura administrativa).
insert into storage.buckets (id, name, public)
values ('productos', 'productos', true)
on conflict (id) do nothing;

drop policy if exists productos_storage_read on storage.objects;
create policy productos_storage_read on storage.objects for select
  using (bucket_id = 'productos');

drop policy if exists productos_storage_admin on storage.objects;
create policy productos_storage_admin on storage.objects for all
  using (bucket_id = 'productos' and public.es_admin())
  with check (bucket_id = 'productos' and public.es_admin());

create index if not exists idx_publicaciones_precio on public.publicaciones(precio);
create index if not exists idx_publicaciones_producto on public.publicaciones(id_producto);
create index if not exists idx_publicaciones_negocio on public.publicaciones(id_negocio);
create index if not exists idx_negocios_usuario on public.negocios(id_usuario);
create index if not exists idx_usuarios_sub on public.usuarios(auth0_sub);

-- Funciones de propiedad (security definer para evitar recursión con RLS)
create or replace function public.es_dueno_negocio(p_id uuid)
returns boolean language plpgsql security definer stable set search_path = public as $$
begin
  return exists (
    select 1 from public.negocios n
    join public.usuarios u on u.id_usuario = n.id_usuario
    where n.id_negocio = p_id and u.auth0_sub = public.auth0_sub()
  );
end;
$$;

create or replace function public.es_dueno_lista(p_id uuid)
returns boolean language plpgsql security definer stable set search_path = public as $$
begin
  return exists (
    select 1 from public.lista_deseos l
    join public.usuarios u on u.id_usuario = l.id_usuario
    where l.id_lista = p_id and u.auth0_sub = public.auth0_sub()
  );
end;
$$;

grant execute on function public.auth0_sub() to anon, authenticated;
grant execute on function public.es_admin() to anon, authenticated;
grant execute on function public.es_dueno_negocio(uuid) to authenticated;
grant execute on function public.es_dueno_lista(uuid) to authenticated;

alter table public.roles enable row level security;
alter table public.usuarios enable row level security;
alter table public.negocios enable row level security;
alter table public.categorias enable row level security;
alter table public.productos enable row level security;
alter table public.imagenes_producto enable row level security;
alter table public.publicaciones enable row level security;
alter table public.lista_deseos enable row level security;
alter table public.lista_deseo_items enable row level security;
alter table public.calificaciones enable row level security;
alter table public.comentarios enable row level security;
alter table public.reportes enable row level security;

-- roles / catálogos maestros: lectura pública
drop policy if exists roles_select on public.roles;
create policy roles_select on public.roles for select using (true);
drop policy if exists categorias_select on public.categorias;
create policy categorias_select on public.categorias for select using (true);
drop policy if exists productos_select on public.productos;
create policy productos_select on public.productos for select using (true);
drop policy if exists imagenes_select on public.imagenes_producto;
create policy imagenes_select on public.imagenes_producto for select using (true);
drop policy if exists categorias_admin on public.categorias;
create policy categorias_admin on public.categorias for all using (public.es_admin()) with check (public.es_admin());
drop policy if exists productos_admin on public.productos;
create policy productos_admin on public.productos for all using (public.es_admin()) with check (public.es_admin());
drop policy if exists productos_vendedor on public.productos;
create policy productos_vendedor on public.productos for insert with check (auth.role() = 'authenticated');

-- usuarios: cada quien ve y crea su propio registro
drop policy if exists usuarios_select on public.usuarios;
create policy usuarios_select on public.usuarios for select
  using (auth0_sub = public.auth0_sub() or public.es_admin());
drop policy if exists usuarios_insert on public.usuarios;
create policy usuarios_insert on public.usuarios for insert
  with check (auth0_sub = public.auth0_sub());
drop policy if exists usuarios_admin on public.usuarios;
create policy usuarios_admin on public.usuarios for all using (public.es_admin());

-- negocios: el público solo ve aprobados; el dueño y el administrador gestionan
drop policy if exists negocios_select on public.negocios;
create policy negocios_select on public.negocios for select
  using (estado = 'APROBADO' or public.es_dueno_negocio(id_negocio) or public.es_admin());
drop policy if exists negocios_insert on public.negocios;
create policy negocios_insert on public.negocios for insert with check (
  exists (select 1 from public.usuarios u
          where u.id_usuario = id_usuario and u.auth0_sub = public.auth0_sub())
);
drop policy if exists negocios_update on public.negocios;
create policy negocios_update on public.negocios for update
  using (public.es_dueno_negocio(id_negocio) or public.es_admin())
  with check (public.es_dueno_negocio(id_negocio) or public.es_admin());
drop policy if exists negocios_delete on public.negocios;
create policy negocios_delete on public.negocios for delete
  using (public.es_dueno_negocio(id_negocio) or public.es_admin());

-- publicaciones: regla principal de la consulta del comprador
drop policy if exists publicaciones_select on public.publicaciones;
create policy publicaciones_select on public.publicaciones for select
  using (
    (estado = 'ACTIVO' and exists (
      select 1 from public.negocios n where n.id_negocio = id_negocio and n.estado = 'APROBADO'
    )) or public.es_dueno_negocio(id_negocio) or public.es_admin()
  );
drop policy if exists publicaciones_insert on public.publicaciones;
create policy publicaciones_insert on public.publicaciones for insert
  with check (public.es_dueno_negocio(id_negocio) or public.es_admin());
drop policy if exists publicaciones_update on public.publicaciones;
create policy publicaciones_update on public.publicaciones for update
  using (public.es_dueno_negocio(id_negocio) or public.es_admin())
  with check (public.es_dueno_negocio(id_negocio) or public.es_admin());
drop policy if exists publicaciones_delete on public.publicaciones;
create policy publicaciones_delete on public.publicaciones for delete
  using (public.es_dueno_negocio(id_negocio) or public.es_admin());

-- lista de deseos (no es carrito: no hay pedidos ni pagos)
drop policy if exists listas_select on public.lista_deseos;
create policy listas_select on public.lista_deseos for select
  using (public.es_dueno_lista(id_lista) or public.es_admin());
drop policy if exists listas_insert on public.lista_deseos;
create policy listas_insert on public.lista_deseos for insert with check (
  exists (select 1 from public.usuarios u
          where u.id_usuario = id_usuario and u.auth0_sub = public.auth0_sub())
);
drop policy if exists items_select on public.lista_deseo_items;
create policy items_select on public.lista_deseo_items for select
  using (public.es_dueno_lista(id_lista) or public.es_admin());
drop policy if exists items_insert on public.lista_deseo_items;
create policy items_insert on public.lista_deseo_items for insert
  with check (public.es_dueno_lista(id_lista));
drop policy if exists items_update on public.lista_deseo_items;
create policy items_update on public.lista_deseo_items for update
  using (public.es_dueno_lista(id_lista)) with check (public.es_dueno_lista(id_lista));
drop policy if exists items_delete on public.lista_deseo_items;
create policy items_delete on public.lista_deseo_items for delete
  using (public.es_dueno_lista(id_lista));

-- calificaciones y comentarios: solo usuarios autenticados
drop policy if exists calificaciones_select on public.calificaciones;
create policy calificaciones_select on public.calificaciones for select
  using (auth.role() = 'authenticated');
drop policy if exists calificaciones_insert on public.calificaciones;
create policy calificaciones_insert on public.calificaciones for insert with check (
  exists (select 1 from public.usuarios u
          where u.id_usuario = id_usuario and u.auth0_sub = public.auth0_sub())
);
drop policy if exists calificaciones_update on public.calificaciones;
create policy calificaciones_update on public.calificaciones for update
  using (
    exists (select 1 from public.usuarios u
            where u.id_usuario = id_usuario and u.auth0_sub = public.auth0_sub())
  );
drop policy if exists comentarios_select on public.comentarios;
create policy comentarios_select on public.comentarios for select
  using (auth.role() = 'authenticated');
drop policy if exists comentarios_insert on public.comentarios;
create policy comentarios_insert on public.comentarios for insert with check (
  exists (select 1 from public.usuarios u
          where u.id_usuario = id_usuario and u.auth0_sub = public.auth0_sub())
);
drop policy if exists comentarios_admin on public.comentarios;
create policy comentarios_admin on public.comentarios for delete using (public.es_admin());

-- reportes: comprador reporta, administrador revisa
drop policy if exists reportes_insert on public.reportes;
create policy reportes_insert on public.reportes for insert with check (auth.role() = 'authenticated');
drop policy if exists reportes_admin on public.reportes;
create policy reportes_admin on public.reportes for all using (public.es_admin()) with check (public.es_admin());

-- ============================================================
-- Fase 2 (misma migración que supabase/migracion_fase2.sql)
-- ============================================================
-- Uyustus Cotizador · Fase 2
-- Roles efectivos, gestión real de vendedor, calificaciones, comentarios,
-- reportes, Storage y RPCs atómicas para la lista de deseos y productos.
-- Es idempotente: se puede ejecutar varias veces en Supabase > SQL Editor.

-- ---------------------------------------------------------------------------
-- 1. Rol efectivo: claim de Auth0 o fila en public.usuarios
-- ---------------------------------------------------------------------------
create or replace function public.es_admin()
returns boolean language sql stable security definer set search_path = public as $$
  select coalesce(auth.jwt() ->> 'app_role' = 'Administrador', false)
      or coalesce((auth.jwt() -> 'app_metadata' ->> 'role') = 'Administrador', false)
      or exists (
        select 1 from public.usuarios u
        where u.auth0_sub = auth.jwt() ->> 'sub'
          and u.id_rol = 'Administrador'
      );
$$;

create or replace function public.es_vendedor()
returns boolean language sql stable security definer set search_path = public as $$
  select coalesce(auth.jwt() ->> 'app_role' = 'Vendedor', false)
      or exists (
        select 1 from public.usuarios u
        where u.auth0_sub = auth.jwt() ->> 'sub'
          and u.id_rol in ('Vendedor', 'Administrador')
      );
$$;

create or replace function public.id_usuario_actual()
returns uuid language sql stable security definer set search_path = public as $$
  select u.id_usuario
  from public.usuarios u
  where u.auth0_sub = auth.jwt() ->> 'sub'
  limit 1;
$$;

create or replace function public.es_dueno_producto(p_id uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1
    from public.publicaciones p
    join public.negocios n on n.id_negocio = p.id_negocio
    join public.usuarios u on u.id_usuario = n.id_usuario
    where p.id_producto = p_id
      and u.auth0_sub = auth.jwt() ->> 'sub'
  );
$$;

grant execute on function public.es_admin() to anon, authenticated;
grant execute on function public.es_vendedor() to anon, authenticated;
grant execute on function public.id_usuario_actual() to authenticated;
grant execute on function public.es_dueno_producto(uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- 2. Protecciones: un vendedor no puede autoaprobarse ni autoasignarse admin
--    El SQL Editor (postgres/service_role) sí puede hacerlo para el bootstrap.
-- ---------------------------------------------------------------------------
create or replace function public.proteger_rol_usuario()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if current_user in ('postgres', 'service_role', 'supabase_admin') then
    return new;
  end if;
  if not public.es_admin() then
    if tg_op = 'INSERT' then
      if new.id_rol is null or new.id_rol not in ('Comprador', 'Vendedor') then
        new.id_rol := 'Comprador';
      end if;
    elsif new.id_rol is distinct from old.id_rol then
      if new.id_rol is null or new.id_rol not in ('Comprador', 'Vendedor') then
        raise exception 'Solo un administrador puede asignar el rol %', new.id_rol;
      end if;
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_proteger_rol_usuario on public.usuarios;
create trigger trg_proteger_rol_usuario
before insert or update on public.usuarios
for each row execute function public.proteger_rol_usuario();

create or replace function public.proteger_estado_negocio()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if current_user in ('postgres', 'service_role', 'supabase_admin') then
    return new;
  end if;
  if not public.es_admin() then
    if tg_op = 'INSERT' then
      new.estado := 'PENDIENTE';
    elsif new.estado is distinct from old.estado then
      new.estado := old.estado;
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_proteger_estado_negocio on public.negocios;
create trigger trg_proteger_estado_negocio
before insert or update on public.negocios
for each row execute function public.proteger_estado_negocio();

create or replace function public.proteger_publicacion()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if current_user in ('postgres', 'service_role', 'supabase_admin') then
    if tg_op = 'UPDATE' then new.actualizado_en := now(); end if;
    return new;
  end if;
  if not public.es_admin() then
    if tg_op = 'INSERT' then
      new.verificado := false;
    elsif new.verificado is distinct from old.verificado then
      new.verificado := old.verificado;
    end if;
  end if;
  if tg_op = 'UPDATE' then new.actualizado_en := now(); end if;
  return new;
end;
$$;

drop trigger if exists trg_proteger_publicacion on public.publicaciones;
create trigger trg_proteger_publicacion
before insert or update on public.publicaciones
for each row execute function public.proteger_publicacion();

-- ---------------------------------------------------------------------------
-- 3. Políticas RLS que faltaban
-- ---------------------------------------------------------------------------
drop policy if exists usuarios_update on public.usuarios;
create policy usuarios_update on public.usuarios for update
  using (auth0_sub = public.auth0_sub())
  with check (auth0_sub = public.auth0_sub());

drop policy if exists categorias_insert on public.categorias;
create policy categorias_insert on public.categorias for insert
  with check (auth.role() = 'authenticated');

drop policy if exists productos_vendedor_update on public.productos;
create policy productos_vendedor_update on public.productos for update
  using (public.es_dueno_producto(id_producto))
  with check (public.es_dueno_producto(id_producto));

drop policy if exists productos_vendedor_delete on public.productos;
create policy productos_vendedor_delete on public.productos for delete
  using (public.es_dueno_producto(id_producto));

drop policy if exists imagenes_vendedor on public.imagenes_producto;
create policy imagenes_vendedor on public.imagenes_producto for all
  using (public.es_dueno_producto(id_producto))
  with check (public.es_dueno_producto(id_producto));

drop policy if exists imagenes_admin on public.imagenes_producto;
create policy imagenes_admin on public.imagenes_producto for all
  using (public.es_admin()) with check (public.es_admin());

drop policy if exists listas_update on public.lista_deseos;
create policy listas_update on public.lista_deseos for update
  using (public.es_dueno_lista(id_lista))
  with check (public.es_dueno_lista(id_lista));

drop policy if exists listas_delete on public.lista_deseos;
create policy listas_delete on public.lista_deseos for delete
  using (public.es_dueno_lista(id_lista));

drop policy if exists calificaciones_select on public.calificaciones;
create policy calificaciones_select on public.calificaciones for select using (true);

drop policy if exists calificaciones_delete on public.calificaciones;
create policy calificaciones_delete on public.calificaciones for delete
  using (id_usuario = public.id_usuario_actual());

drop policy if exists calificaciones_admin on public.calificaciones;
create policy calificaciones_admin on public.calificaciones for all
  using (public.es_admin()) with check (public.es_admin());

drop policy if exists comentarios_select on public.comentarios;
create policy comentarios_select on public.comentarios for select using (true);

drop policy if exists comentarios_update on public.comentarios;
create policy comentarios_update on public.comentarios for update
  using (id_usuario = public.id_usuario_actual())
  with check (id_usuario = public.id_usuario_actual());

drop policy if exists comentarios_delete on public.comentarios;
create policy comentarios_delete on public.comentarios for delete
  using (id_usuario = public.id_usuario_actual() or public.es_admin());

drop policy if exists reportes_select on public.reportes;
create policy reportes_select on public.reportes for select
  using (id_usuario = public.id_usuario_actual() or public.es_admin());

drop policy if exists reportes_insert on public.reportes;
create policy reportes_insert on public.reportes for insert
  with check (id_usuario = public.id_usuario_actual());

-- Storage: cada vendedor escribe solo dentro de su carpeta <id_usuario>/
drop policy if exists productos_storage_seller on storage.objects;
create policy productos_storage_seller on storage.objects for all
  using (
    bucket_id = 'productos'
    and exists (
      select 1
      from public.usuarios u
      where u.auth0_sub = public.auth0_sub()
        and split_part(name, '/', 1) = u.id_usuario::text
    )
  )
  with check (
    bucket_id = 'productos'
    and exists (
      select 1
      from public.usuarios u
      where u.auth0_sub = public.auth0_sub()
        and split_part(name, '/', 1) = u.id_usuario::text
    )
  );

-- ---------------------------------------------------------------------------
-- 4. Índices de apoyo
-- ---------------------------------------------------------------------------
create index if not exists idx_calificaciones_producto on public.calificaciones(id_producto);
create index if not exists idx_comentarios_producto on public.comentarios(id_producto);
create index if not exists idx_reportes_estado on public.reportes(estado);
create index if not exists idx_lista_items_lista on public.lista_deseo_items(id_lista);
create index if not exists idx_publicaciones_actualizado on public.publicaciones(actualizado_en desc);

-- ---------------------------------------------------------------------------
-- 5. RPC: reemplaza la lista de deseos del usuario autenticado en una sola llamada
-- ---------------------------------------------------------------------------
create or replace function public.reemplazar_lista_deseos(p_items jsonb)
returns uuid language plpgsql security invoker set search_path = public as $$
declare
  v_id uuid;
begin
  if public.id_usuario_actual() is null then
    raise exception 'Debes iniciar sesión para guardar la lista de deseos';
  end if;

  insert into public.lista_deseos (id_usuario)
  values (public.id_usuario_actual())
  on conflict (id_usuario) do update set id_usuario = excluded.id_usuario
  returning id_lista into v_id;

  delete from public.lista_deseo_items where id_lista = v_id;

  insert into public.lista_deseo_items (id_lista, id_publicacion, cantidad)
  select v_id,
         (x ->> 'id_publicacion')::uuid,
         greatest(1, least(99, coalesce((x ->> 'cantidad')::int, 1)))
  from jsonb_array_elements(coalesce(p_items, '[]'::jsonb)) x;

  return v_id;
end;
$$;

grant execute on function public.reemplazar_lista_deseos(jsonb) to authenticated;

-- ---------------------------------------------------------------------------
-- 6. RPC: crear producto + publicación del vendedor en una sola llamada
-- ---------------------------------------------------------------------------
create or replace function public.crear_producto_publicacion(
  p_id_negocio uuid,
  p_id_categoria uuid,
  p_nombre text,
  p_descripcion text,
  p_caracteristicas jsonb,
  p_precio numeric,
  p_stock integer
)
returns table (id_producto uuid, id_publicacion uuid)
language plpgsql security invoker set search_path = public as $$
declare
  v_producto uuid;
  v_publicacion uuid;
begin
  insert into public.productos (id_categoria, nombre, descripcion, caracteristicas)
  values (p_id_categoria, p_nombre, p_descripcion, coalesce(p_caracteristicas, '{}'::jsonb))
  returning productos.id_producto into v_producto;

  insert into public.publicaciones (id_negocio, id_producto, precio, stock)
  values (p_id_negocio, v_producto, p_precio, p_stock)
  returning publicaciones.id_publicacion into v_publicacion;

  return query select v_producto, v_publicacion;
end;
$$;

grant execute on function public.crear_producto_publicacion(uuid, uuid, text, text, jsonb, numeric, integer)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 7. RPC: actualizar producto + publicación del vendedor en una sola llamada
-- ---------------------------------------------------------------------------
-- Se elimina la versión anterior para poder cambiar la firma sin dejar sobrecargas.
drop function if exists public.actualizar_producto_publicacion(
  uuid, uuid, text, text, jsonb, numeric, integer);
drop function if exists public.actualizar_producto_publicacion(
  uuid, uuid, uuid, text, text, jsonb, numeric, integer);

create or replace function public.actualizar_producto_publicacion(
  p_id_producto uuid,
  p_id_publicacion uuid,
  p_id_categoria uuid,
  p_nombre text,
  p_descripcion text,
  p_caracteristicas jsonb,
  p_precio numeric,
  p_stock integer
)
returns void language plpgsql security invoker set search_path = public as $$
begin
  update public.productos
     set id_categoria = p_id_categoria,
         nombre = p_nombre,
         descripcion = p_descripcion,
         caracteristicas = coalesce(p_caracteristicas, '{}'::jsonb)
   where id_producto = p_id_producto;

  update public.publicaciones
     set precio = p_precio,
         stock = p_stock
   where id_publicacion = p_id_publicacion;
end;
$$;

grant execute on function public.actualizar_producto_publicacion(
  uuid, uuid, uuid, text, text, jsonb, numeric, integer) to authenticated;
