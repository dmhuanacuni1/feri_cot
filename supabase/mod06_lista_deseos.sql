-- Uyustus Cotizador · Módulo 06: Lista de Deseos (R26–R29)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01–mod05 ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Ajustes de tabla lista_deseos (id_usuario nullable, id_sesion, estado)
-- ---------------------------------------------------------------------------
create table if not exists public.lista_deseos (
  id_lista uuid primary key default gen_random_uuid(),
  id_usuario uuid references public.usuarios(id_usuario) on delete cascade,
  id_sesion text,
  estado text not null default 'Abierta',
  creado_en timestamptz not null default now()
);

alter table public.lista_deseos alter column id_usuario drop not null;
alter table public.lista_deseos add column if not exists id_sesion text;
alter table public.lista_deseos add column if not exists estado text not null default 'Abierta';

alter table public.lista_deseos drop constraint if exists lista_deseos_estado_check;
alter table public.lista_deseos add constraint lista_deseos_estado_check
  check (estado in ('Abierta', 'Cotizada', 'Eliminada'));

-- Reemplaza el unique rígido sobre id_usuario por índices únicos parciales sobre listas abiertas.
alter table public.lista_deseos drop constraint if exists lista_deseos_id_usuario_key;

create unique index if not exists lista_deseos_usuario_abierta_idx
  on public.lista_deseos (id_usuario)
  where id_usuario is not null and estado = 'Abierta';

create unique index if not exists lista_deseos_sesion_abierta_idx
  on public.lista_deseos (id_sesion)
  where id_sesion is not null and id_usuario is null and estado = 'Abierta';

create index if not exists lista_deseos_usuario_idx
  on public.lista_deseos (id_usuario, estado);

-- ---------------------------------------------------------------------------
-- 2. Ajustes de tabla lista_deseo_items (cantidad > 0 y precio_unitario >= 0)
-- ---------------------------------------------------------------------------
create table if not exists public.lista_deseo_items (
  id_item uuid primary key default gen_random_uuid(),
  id_lista uuid not null references public.lista_deseos(id_lista) on delete cascade,
  id_publicacion uuid not null references public.publicaciones(id_publicacion) on delete cascade,
  cantidad integer not null default 1,
  precio_unitario numeric(12,2) not null default 0,
  unique (id_lista, id_publicacion)
);

alter table public.lista_deseo_items
  add column if not exists precio_unitario numeric(12,2) not null default 0;

alter table public.lista_deseo_items drop constraint if exists lista_deseo_items_cantidad_check;
alter table public.lista_deseo_items add constraint lista_deseo_items_cantidad_check
  check (cantidad > 0 and cantidad <= 99);

alter table public.lista_deseo_items drop constraint if exists lista_deseo_items_precio_check;
alter table public.lista_deseo_items add constraint lista_deseo_items_precio_check
  check (precio_unitario >= 0);

create index if not exists lista_deseo_items_lista_idx
  on public.lista_deseo_items (id_lista);

-- ---------------------------------------------------------------------------
-- 3. Propiedad y RPC atómica (soporta asociación de sesión anónima al autenticarse)
-- ---------------------------------------------------------------------------
create or replace function public.id_usuario_actual()
returns uuid language sql stable security definer set search_path = public as $$
  select u.id_usuario
    from public.usuarios u
   where u.auth0_sub = auth.jwt() ->> 'sub'
   limit 1;
$$;

grant execute on function public.id_usuario_actual() to authenticated;

create or replace function public.es_dueno_lista(p_id uuid)
returns boolean language plpgsql security definer stable set search_path = public as $$
begin
  return exists (
    select 1
      from public.lista_deseos l
      join public.usuarios u on u.id_usuario = l.id_usuario
     where l.id_lista = p_id
       and u.auth0_sub = public.auth0_sub()
  );
end;
$$;

grant execute on function public.es_dueno_lista(uuid) to authenticated;

create or replace function public.guardar_lista_deseos_mod06(
  p_items jsonb,
  p_id_sesion text default null,
  p_estado text default 'Abierta'
)
returns uuid
language plpgsql security invoker set search_path = public as $$
declare
  v_usuario uuid := public.id_usuario_actual();
  v_id uuid;
  v_estado text := case
    when p_estado in ('Abierta', 'Cotizada', 'Eliminada') then p_estado
    else 'Abierta'
  end;
begin
  if v_usuario is null then
    raise exception 'Debes iniciar sesión para sincronizar la lista de deseos';
  end if;

  select id_lista
    into v_id
    from public.lista_deseos
   where id_usuario = v_usuario
     and estado = 'Abierta'
   order by creado_en desc
   limit 1;

  if v_id is null and p_id_sesion is not null and trim(p_id_sesion) <> '' then
    select id_lista
      into v_id
      from public.lista_deseos
     where id_sesion = trim(p_id_sesion)
       and id_usuario is null
       and estado = 'Abierta'
     order by creado_en desc
     limit 1;

    if v_id is not null then
      update public.lista_deseos
         set id_usuario = v_usuario
       where id_lista = v_id;
    end if;
  end if;

  if v_id is null then
    insert into public.lista_deseos (id_usuario, id_sesion, estado)
    values (v_usuario, nullif(trim(coalesce(p_id_sesion, '')), ''), 'Abierta')
    returning id_lista into v_id;
  end if;

  delete from public.lista_deseo_items where id_lista = v_id;

  insert into public.lista_deseo_items (id_lista, id_publicacion, cantidad, precio_unitario)
  select v_id,
         pub.id_publicacion,
         greatest(1, least(99, coalesce((x ->> 'cantidad')::int, 1))),
         pub.precio
    from jsonb_array_elements(coalesce(p_items, '[]'::jsonb)) x
    join public.publicaciones pub
      on pub.id_publicacion = (x ->> 'id_publicacion')::uuid;

  if v_estado <> 'Abierta' then
    update public.lista_deseos
       set estado = v_estado
     where id_lista = v_id;
  end if;

  return v_id;
end;
$$;

grant execute on function public.guardar_lista_deseos_mod06(jsonb, text, text)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 4. RLS: el comprador solo ve y gestiona su propia lista; admin gestiona todo
-- ---------------------------------------------------------------------------
alter table public.lista_deseos enable row level security;
alter table public.lista_deseo_items enable row level security;

drop policy if exists listas_select on public.lista_deseos;
drop policy if exists listas_insert on public.lista_deseos;
drop policy if exists listas_update on public.lista_deseos;
drop policy if exists listas_delete on public.lista_deseos;
drop policy if exists items_select on public.lista_deseo_items;
drop policy if exists items_insert on public.lista_deseo_items;
drop policy if exists items_update on public.lista_deseo_items;
drop policy if exists items_delete on public.lista_deseo_items;

drop policy if exists listas_select_mod06 on public.lista_deseos;
create policy listas_select_mod06 on public.lista_deseos
  for select to authenticated
  using (public.es_dueno_lista(id_lista) or public.es_admin());

drop policy if exists listas_insert_mod06 on public.lista_deseos;
create policy listas_insert_mod06 on public.lista_deseos
  for insert to authenticated
  with check (id_usuario = public.id_usuario_actual() or public.es_admin());

drop policy if exists listas_update_mod06 on public.lista_deseos;
create policy listas_update_mod06 on public.lista_deseos
  for update to authenticated
  using (public.es_dueno_lista(id_lista) or public.es_admin())
  with check (public.es_dueno_lista(id_lista) or public.es_admin());

drop policy if exists listas_delete_mod06 on public.lista_deseos;
create policy listas_delete_mod06 on public.lista_deseos
  for delete to authenticated
  using (public.es_dueno_lista(id_lista) or public.es_admin());

drop policy if exists items_select_mod06 on public.lista_deseo_items;
create policy items_select_mod06 on public.lista_deseo_items
  for select to authenticated
  using (public.es_dueno_lista(id_lista) or public.es_admin());

drop policy if exists items_insert_mod06 on public.lista_deseo_items;
create policy items_insert_mod06 on public.lista_deseo_items
  for insert to authenticated
  with check (public.es_dueno_lista(id_lista) or public.es_admin());

drop policy if exists items_update_mod06 on public.lista_deseo_items;
create policy items_update_mod06 on public.lista_deseo_items
  for update to authenticated
  using (public.es_dueno_lista(id_lista) or public.es_admin())
  with check (public.es_dueno_lista(id_lista) or public.es_admin());

drop policy if exists items_delete_mod06 on public.lista_deseo_items;
create policy items_delete_mod06 on public.lista_deseo_items
  for delete to authenticated
  using (public.es_dueno_lista(id_lista) or public.es_admin());

grant select, insert, update, delete on public.lista_deseos, public.lista_deseo_items
  to authenticated;
