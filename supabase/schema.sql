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
