-- Uyustus Cotizador · Módulo 01: Usuarios y roles (R01–R06)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- La app solo usa la publishable key; nunca service_role ni contraseña de DB.
-- El JWT de Auth0 se valida en Supabase (third-party Auth) y el rol se comprueba
-- otra vez en la base con RLS y el trigger de protección de rol.

-- ---------------------------------------------------------------------------
-- 1. Catálogo de roles (RBAC estricto: solo tres roles)
-- ---------------------------------------------------------------------------
create table if not exists public.roles (
  nombre text primary key,
  descripcion text
);

insert into public.roles (nombre, descripcion) values
  ('Comprador', 'Explora el catálogo sin sesión; con sesión guarda historial, califica y comenta'),
  ('Vendedor', 'Registra negocio, ubicación y publica productos'),
  ('Administrador', 'Gestiona usuarios, roles, negocios y publicaciones')
on conflict (nombre) do nothing;

-- ---------------------------------------------------------------------------
-- 2. Usuarios vinculados al sub de Auth0
-- ---------------------------------------------------------------------------
create table if not exists public.usuarios (
  id_usuario uuid primary key default gen_random_uuid(),
  auth0_sub text not null unique,
  correo text,
  id_rol text not null default 'Comprador' references public.roles(nombre),
  creado_en timestamptz not null default now()
);

-- El proyecto ya tenía la tabla sin `estado`; el módulo 01 lo agrega sin borrar datos.
alter table public.usuarios
  add column if not exists estado text not null default 'Activo'
  check (estado in ('Activo', 'Suspendido'));

create index if not exists usuarios_auth0_sub_idx on public.usuarios (auth0_sub);
create index if not exists usuarios_id_rol_idx on public.usuarios (id_rol);

-- ---------------------------------------------------------------------------
-- 3. Funciones de rol efectivo
-- ---------------------------------------------------------------------------
create or replace function public.auth0_sub()
returns text language sql stable as $$
  select auth.jwt() ->> 'sub';
$$;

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

-- Devuelve el rol guardado en la base; si la fila sigue como Comprador pero Auth0
-- trae el claim Vendedor (app_metadata.role), respeta el rol Vendedor del JWT.
create or replace function public.rol_actual()
returns text language sql stable security definer set search_path = public as $$
  select case
    when (select u.id_rol from public.usuarios u where u.auth0_sub = auth.jwt() ->> 'sub' limit 1) = 'Administrador'
      or coalesce(auth.jwt() ->> 'app_role', '') = 'Administrador'
      or coalesce(auth.jwt() -> 'app_metadata' ->> 'role', '') = 'Administrador'
      then 'Administrador'
    when (select u.id_rol from public.usuarios u where u.auth0_sub = auth.jwt() ->> 'sub' limit 1) = 'Vendedor'
      or coalesce(auth.jwt() ->> 'app_role', '') = 'Vendedor'
      or coalesce(auth.jwt() -> 'app_metadata' ->> 'role', '') = 'Vendedor'
      then 'Vendedor'
    else coalesce(
      (select u.id_rol from public.usuarios u where u.auth0_sub = auth.jwt() ->> 'sub' limit 1),
      'Comprador'
    )
  end;
$$;

create or replace function public.id_usuario_actual()
returns uuid language sql stable security definer set search_path = public as $$
  select u.id_usuario
    from public.usuarios u
   where u.auth0_sub = auth.jwt() ->> 'sub'
   limit 1;
$$;

-- ---------------------------------------------------------------------------
-- 4. RBAC en base: nadie puede ascender a Admin ni cambiarse el estado
-- ---------------------------------------------------------------------------
create or replace function public.usuarios_proteger_rol()
returns trigger language plpgsql as $$
begin
  -- El SQL Editor (postgres/service_role) sí puede hacer el bootstrap del primer admin.
  if current_user in ('postgres', 'service_role', 'supabase_admin') then
    return new;
  end if;

  if tg_op = 'INSERT' then
    if not public.es_admin() then
      if new.id_rol is null or new.id_rol not in ('Comprador', 'Vendedor') then
        new.id_rol := 'Comprador';
      end if;
      new.estado := 'Activo';
    end if;
    return new;
  end if;

  if new.id_rol is distinct from old.id_rol and not public.es_admin() then
    if old.estado = 'Activo'
       and old.id_rol in ('Comprador', 'Vendedor')
       and new.id_rol in ('Comprador', 'Vendedor') then
      return new;
    end if;
    raise exception 'Solo un administrador puede asignar rol Administrador';
  end if;

  if new.estado is distinct from old.estado and not public.es_admin() then
    raise exception 'Solo un administrador puede cambiar el estado de un usuario';
  end if;

  return new;
end;
$$;

drop trigger if exists trg_proteger_rol_usuario on public.usuarios;
drop trigger if exists usuarios_proteger_rol on public.usuarios;
create trigger usuarios_proteger_rol
  before insert or update on public.usuarios
  for each row execute function public.usuarios_proteger_rol();

-- ---------------------------------------------------------------------------
-- 5. RLS
-- ---------------------------------------------------------------------------
alter table public.roles enable row level security;
alter table public.usuarios enable row level security;

drop policy if exists roles_select_mod01 on public.roles;
create policy roles_select_mod01 on public.roles
  for select to anon, authenticated using (true);

drop policy if exists usuarios_select_propio on public.usuarios;
create policy usuarios_select_propio on public.usuarios
  for select to authenticated
  using (auth0_sub = public.auth0_sub() or public.es_admin());

drop policy if exists usuarios_insert_propio on public.usuarios;
create policy usuarios_insert_propio on public.usuarios
  for insert to authenticated
  with check (auth0_sub = public.auth0_sub());

drop policy if exists usuarios_update_propio on public.usuarios;
create policy usuarios_update_propio on public.usuarios
  for update to authenticated
  using (auth0_sub = public.auth0_sub())
  with check (auth0_sub = public.auth0_sub());

drop policy if exists usuarios_admin_total on public.usuarios;
create policy usuarios_admin_total on public.usuarios
  for all to authenticated
  using (public.es_admin()) with check (public.es_admin());

-- ---------------------------------------------------------------------------
-- 6. Permisos mínimos
-- ---------------------------------------------------------------------------
grant usage on schema public to anon, authenticated;
grant select on public.roles to anon, authenticated;
grant select, insert, update, delete on public.usuarios to authenticated;
grant execute on function public.auth0_sub() to anon, authenticated;
grant execute on function public.es_admin() to anon, authenticated;
grant execute on function public.rol_actual() to anon, authenticated;
grant execute on function public.id_usuario_actual() to authenticated;

-- Bootstrap del primer administrador (solo desde SQL Editor):
-- update public.usuarios set id_rol = 'Administrador' where correo = 'tu@correo.com';
