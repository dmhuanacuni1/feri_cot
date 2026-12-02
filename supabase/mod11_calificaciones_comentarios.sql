-- Uyustus Cotizador · Módulo 11: Calificaciones, comentarios y veracidad comunitaria
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01–mod10 ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Índices y restricciones de calificaciones y comentarios
-- ---------------------------------------------------------------------------
create index if not exists calificaciones_producto_idx
  on public.calificaciones (id_producto);

create index if not exists comentarios_producto_creado_idx
  on public.comentarios (id_producto, creado_en desc);

-- ---------------------------------------------------------------------------
-- 2. RLS para calificaciones (lectura pública, escritura del propio comprador)
-- ---------------------------------------------------------------------------
alter table public.calificaciones enable row level security;

drop policy if exists calificaciones_select on public.calificaciones;
drop policy if exists calificaciones_insert on public.calificaciones;
drop policy if exists calificaciones_update on public.calificaciones;
drop policy if exists calificaciones_delete on public.calificaciones;
drop policy if exists calificaciones_admin on public.calificaciones;

drop policy if exists calificaciones_select_mod11 on public.calificaciones;
create policy calificaciones_select_mod11 on public.calificaciones
  for select
  using (true);

drop policy if exists calificaciones_insert_mod11 on public.calificaciones;
create policy calificaciones_insert_mod11 on public.calificaciones
  for insert to authenticated
  with check (id_usuario = public.id_usuario_actual());

drop policy if exists calificaciones_update_mod11 on public.calificaciones;
create policy calificaciones_update_mod11 on public.calificaciones
  for update to authenticated
  using (id_usuario = public.id_usuario_actual())
  with check (id_usuario = public.id_usuario_actual());

drop policy if exists calificaciones_delete_mod11 on public.calificaciones;
create policy calificaciones_delete_mod11 on public.calificaciones
  for delete to authenticated
  using (id_usuario = public.id_usuario_actual() or public.es_admin());

drop policy if exists calificaciones_admin_mod11 on public.calificaciones;
create policy calificaciones_admin_mod11 on public.calificaciones
  for all to authenticated
  using (public.es_admin())
  with check (public.es_admin());

-- ---------------------------------------------------------------------------
-- 3. RLS para comentarios (lectura pública, gestión propia o administrador)
-- ---------------------------------------------------------------------------
alter table public.comentarios enable row level security;

drop policy if exists comentarios_select on public.comentarios;
drop policy if exists comentarios_insert on public.comentarios;
drop policy if exists comentarios_update on public.comentarios;
drop policy if exists comentarios_delete on public.comentarios;
drop policy if exists comentarios_admin on public.comentarios;

drop policy if exists comentarios_select_mod11 on public.comentarios;
create policy comentarios_select_mod11 on public.comentarios
  for select
  using (true);

drop policy if exists comentarios_insert_mod11 on public.comentarios;
create policy comentarios_insert_mod11 on public.comentarios
  for insert to authenticated
  with check (id_usuario = public.id_usuario_actual());

drop policy if exists comentarios_update_mod11 on public.comentarios;
create policy comentarios_update_mod11 on public.comentarios
  for update to authenticated
  using (id_usuario = public.id_usuario_actual())
  with check (id_usuario = public.id_usuario_actual());

drop policy if exists comentarios_delete_mod11 on public.comentarios;
create policy comentarios_delete_mod11 on public.comentarios
  for delete to authenticated
  using (id_usuario = public.id_usuario_actual() or public.es_admin());

drop policy if exists comentarios_admin_mod11 on public.comentarios;
create policy comentarios_admin_mod11 on public.comentarios
  for all to authenticated
  using (public.es_admin())
  with check (public.es_admin());

grant select on public.calificaciones to anon, authenticated;
grant insert, update, delete on public.calificaciones to authenticated;
grant select on public.comentarios to anon, authenticated;
grant insert, update, delete on public.comentarios to authenticated;
