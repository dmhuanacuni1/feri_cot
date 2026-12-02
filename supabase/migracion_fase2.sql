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
