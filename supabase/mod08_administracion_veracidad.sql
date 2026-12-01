-- Uyustus Cotizador · Módulo 08: Administración y veracidad (R34–R36)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01–mod07 ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Reportes de veracidad y estado normalizado
-- ---------------------------------------------------------------------------
create table if not exists public.reportes (
  id_reporte uuid primary key default gen_random_uuid(),
  id_usuario uuid references public.usuarios(id_usuario) on delete set null,
  id_negocio uuid references public.negocios(id_negocio) on delete cascade,
  motivo text not null,
  estado text not null default 'Pendiente',
  creado_en timestamptz not null default now()
);

alter table public.reportes drop constraint if exists reportes_estado_check;

update public.reportes set estado = 'Pendiente'  where estado = 'PENDIENTE';
update public.reportes set estado = 'Revisado'   where estado = 'REVISADO';
update public.reportes set estado = 'Descartado' where estado = 'DESCARTADO';

alter table public.reportes add constraint reportes_estado_check
  check (estado in ('Pendiente', 'Revisado', 'Descartado',
                    'PENDIENTE', 'REVISADO', 'DESCARTADO'));
alter table public.reportes alter column estado set default 'Pendiente';

create index if not exists reportes_estado_creado_idx
  on public.reportes (estado, creado_en desc);

-- ---------------------------------------------------------------------------
-- 2. RLS para reportes y supervisión total del administrador
-- ---------------------------------------------------------------------------
alter table public.reportes enable row level security;

drop policy if exists reportes_select on public.reportes;
drop policy if exists reportes_insert on public.reportes;
drop policy if exists reportes_admin on public.reportes;

drop policy if exists reportes_select_mod08 on public.reportes;
create policy reportes_select_mod08 on public.reportes
  for select to authenticated
  using (id_usuario = public.id_usuario_actual() or public.es_admin());

drop policy if exists reportes_insert_mod08 on public.reportes;
create policy reportes_insert_mod08 on public.reportes
  for insert to authenticated
  with check (id_usuario = public.id_usuario_actual());

drop policy if exists reportes_admin_mod08 on public.reportes;
create policy reportes_admin_mod08 on public.reportes
  for all to authenticated
  using (public.es_admin())
  with check (public.es_admin());

grant select, insert, update, delete on public.reportes to authenticated;
