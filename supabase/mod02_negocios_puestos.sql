-- Uyustus Cotizador · Módulo 02: Negocios y puestos (R07–R11)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y supabase/mod01_usuarios_roles.sql ya aplicados.
-- La app solo usa la publishable key; el JWT de Auth0 se valida en Supabase.

-- ---------------------------------------------------------------------------
-- 1. Tipos y columnas según el enunciado (DECIMAL con 8 decimales)
-- ---------------------------------------------------------------------------
alter table public.negocios
  alter column latitud type numeric(10,8) using latitud::numeric,
  alter column longitud type numeric(11,8) using longitud::numeric;

-- El esquema legado usaba `referencia`; el enunciado pide `direccion`.
-- Se conserva referencia para no romper pantallas antiguas durante la migración.
alter table public.negocios add column if not exists direccion text;
update public.negocios
   set direccion = referencia
 where direccion is null and referencia is not null;

-- Estados del enunciado: Activo / Suspendido / En revisión.
-- Se elimina primero la restricción legada antes de migrar filas existentes.
alter table public.negocios drop constraint if exists negocios_estado_check;

update public.negocios set estado = 'Activo'      where estado = 'APROBADO';
update public.negocios set estado = 'En revisión' where estado = 'PENDIENTE';
update public.negocios set estado = 'Suspendido'  where estado in ('RECHAZADO', 'SUSPENDIDO');

alter table public.negocios add constraint negocios_estado_check
  check (estado in ('Activo', 'Suspendido', 'En revisión',
                    'APROBADO', 'PENDIENTE', 'RECHAZADO', 'SUSPENDIDO'));
alter table public.negocios alter column estado set default 'En revisión';

-- ---------------------------------------------------------------------------
-- 2. Índices para listado por vendedor y consultas por ubicación
-- ---------------------------------------------------------------------------
create index if not exists negocios_id_usuario_idx on public.negocios (id_usuario);
create index if not exists negocios_estado_idx on public.negocios (estado);
create index if not exists negocios_ubicacion_idx on public.negocios (latitud, longitud);

-- ---------------------------------------------------------------------------
-- 3. Propiedad del negocio (security definer evita recursión con RLS)
-- ---------------------------------------------------------------------------
create or replace function public.es_dueno_negocio(p_id uuid)
returns boolean language plpgsql security definer stable set search_path = public as $$
begin
  return exists (
    select 1
      from public.negocios n
      join public.usuarios u on u.id_usuario = n.id_usuario
     where n.id_negocio = p_id
       and u.auth0_sub = public.auth0_sub()
  );
end;
$$;

grant execute on function public.es_dueno_negocio(uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- 4. Un vendedor no puede autoaprobar ni cambiar el dueño de su puesto
-- ---------------------------------------------------------------------------
create or replace function public.negocios_proteger_campos()
returns trigger language plpgsql as $$
begin
  if current_user in ('postgres', 'service_role', 'supabase_admin') then
    return new;
  end if;

  if tg_op = 'INSERT' then
    if new.id_usuario is null then
      new.id_usuario := public.id_usuario_actual();
    end if;
    if not public.es_admin() then
      new.estado := 'En revisión';
    end if;
    return new;
  end if;

  if new.id_usuario is distinct from old.id_usuario and not public.es_admin() then
    raise exception 'Solo un administrador puede cambiar el propietario del negocio';
  end if;

  if new.estado is distinct from old.estado and not public.es_admin() then
    raise exception 'Solo un administrador puede cambiar el estado del negocio';
  end if;

  return new;
end;
$$;

drop trigger if exists trg_proteger_estado_negocio on public.negocios;
drop trigger if exists negocios_proteger_campos on public.negocios;
create trigger negocios_proteger_campos
  before insert or update on public.negocios
  for each row execute function public.negocios_proteger_campos();

-- ---------------------------------------------------------------------------
-- 5. RLS (se reemplazan las políticas legadas permisivas para aplicar RBAC)
-- ---------------------------------------------------------------------------
alter table public.negocios enable row level security;

drop policy if exists negocios_select on public.negocios;
drop policy if exists negocios_insert on public.negocios;
drop policy if exists negocios_update on public.negocios;
drop policy if exists negocios_delete on public.negocios;

drop policy if exists negocios_select_mod02 on public.negocios;
create policy negocios_select_mod02 on public.negocios
  for select to anon, authenticated
  using (
    estado in ('Activo', 'APROBADO')
    or public.es_dueno_negocio(id_negocio)
    or public.es_admin()
  );

drop policy if exists negocios_insert_mod02 on public.negocios;
create policy negocios_insert_mod02 on public.negocios
  for insert to authenticated
  with check (
    (
      public.rol_actual() in ('Vendedor', 'Administrador')
      or coalesce(auth.jwt() ->> 'app_role', '') in ('Vendedor', 'Administrador')
      or coalesce(auth.jwt() -> 'app_metadata' ->> 'role', '') in ('Vendedor', 'Administrador')
      or public.es_admin()
    )
    and exists (
      select 1 from public.usuarios u
       where u.id_usuario = negocios.id_usuario
         and u.auth0_sub = public.auth0_sub()
    )
  );

drop policy if exists negocios_update_mod02 on public.negocios;
create policy negocios_update_mod02 on public.negocios
  for update to authenticated
  using (public.es_dueno_negocio(id_negocio) or public.es_admin())
  with check (public.es_dueno_negocio(id_negocio) or public.es_admin());

drop policy if exists negocios_delete_mod02 on public.negocios;
create policy negocios_delete_mod02 on public.negocios
  for delete to authenticated
  using (public.es_dueno_negocio(id_negocio) or public.es_admin());

-- ---------------------------------------------------------------------------
-- 6. Permisos mínimos
-- ---------------------------------------------------------------------------
grant select on public.negocios to anon, authenticated;
grant insert, update, delete on public.negocios to authenticated;

-- Verificación rápida (SQL Editor):
-- select id_negocio, nombre, direccion, estado, latitud, longitud from public.negocios;
