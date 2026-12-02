-- Uyustus Cotizador · Módulo 10: Reportes y estadísticas administrativas (R40–R44)
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01–mod08 ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Índices de apoyo para consultas de auditoría y reportes administrativos
-- ---------------------------------------------------------------------------
create index if not exists publicaciones_verificado_estado_idx
  on public.publicaciones (verificado, estado);

create index if not exists negocios_estado_creado_idx
  on public.negocios (estado, creado_en desc);

create index if not exists usuarios_rol_estado_idx
  on public.usuarios (id_rol, estado);

-- ---------------------------------------------------------------------------
-- 2. RPC administrativa de resumen estadístico (solo Administrador)
-- ---------------------------------------------------------------------------
create or replace function public.resumen_administrativo()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  resultado jsonb;
begin
  if not public.es_admin() then
    raise exception 'Acceso reservado al rol Administrador.';
  end if;

  select jsonb_build_object(
    'total_usuarios', (select count(*) from public.usuarios),
    'compradores', (select count(*) from public.usuarios where id_rol = 'Comprador'),
    'vendedores', (select count(*) from public.usuarios where id_rol = 'Vendedor'),
    'administradores', (select count(*) from public.usuarios where id_rol = 'Administrador'),
    'usuarios_suspendidos', (select count(*) from public.usuarios where estado in ('Suspendido', 'SUSPENDIDO')),
    'total_negocios', (select count(*) from public.negocios),
    'negocios_activos', (select count(*) from public.negocios where estado in ('Activo', 'APROBADO')),
    'negocios_en_revision', (select count(*) from public.negocios where estado in ('En revisión', 'PENDIENTE')),
    'negocios_suspendidos', (select count(*) from public.negocios where estado in ('Suspendido', 'SUSPENDIDO', 'RECHAZADO')),
    'total_publicaciones', (select count(*) from public.publicaciones),
    'publicaciones_activas', (select count(*) from public.publicaciones where estado in ('Activa', 'ACTIVA')),
    'publicaciones_verificadas', (select count(*) from public.publicaciones where verificado = true),
    'publicaciones_suspendidas', (select count(*) from public.publicaciones where estado in ('Suspendida', 'SUSPENDIDA')),
    'total_reportes', (select count(*) from public.reportes),
    'reportes_pendientes', (select count(*) from public.reportes where estado in ('Pendiente', 'PENDIENTE')),
    'reportes_revisados', (select count(*) from public.reportes where estado in ('Revisado', 'REVISADO')),
    'reportes_descartados', (select count(*) from public.reportes where estado in ('Descartado', 'DESCARTADO'))
  ) into resultado;

  return resultado;
end;
$$;

revoke all on function public.resumen_administrativo() from public;
grant execute on function public.resumen_administrativo() to authenticated;
