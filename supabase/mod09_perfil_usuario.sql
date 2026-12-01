-- Uyustus Cotizador · Módulo 09: Gestión de perfil de usuario y conversión a vendedor
-- Idempotente: ejecutar en Supabase Dashboard > SQL Editor.
-- Requiere supabase/schema.sql y mod01_usuarios_roles.sql ya aplicados.

-- ---------------------------------------------------------------------------
-- 1. Trigger de protección de rol con transición controlada a Vendedor
-- ---------------------------------------------------------------------------
create or replace function public.usuarios_proteger_rol()
returns trigger language plpgsql as $$
begin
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
    if (
         current_setting('app.permitir_activar_vendedor', true) = 'on'
         or coalesce(auth.jwt() ->> 'app_role', '') = 'Vendedor'
         or coalesce(auth.jwt() -> 'app_metadata' ->> 'role', '') = 'Vendedor'
       )
       and old.id_rol = 'Comprador'
       and new.id_rol = 'Vendedor'
       and old.estado = 'Activo' then
      return new;
    end if;
    raise exception 'Solo un administrador puede cambiar el rol de un usuario';
  end if;

  if new.estado is distinct from old.estado and not public.es_admin() then
    raise exception 'Solo un administrador puede cambiar el estado de un usuario';
  end if;

  return new;
end;
$$;

-- ---------------------------------------------------------------------------
-- 2. RPC segura para que un Comprador activo habilite su perfil de Vendedor
-- ---------------------------------------------------------------------------
create or replace function public.activar_rol_vendedor()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_sub text;
  v_usuario public.usuarios%rowtype;
begin
  v_sub := public.auth0_sub();
  if v_sub is null or v_sub = '' then
    raise exception 'Sesión requerida para activar el rol de vendedor.';
  end if;

  select * into v_usuario
    from public.usuarios
   where auth0_sub = v_sub
   limit 1;

  if not found then
    raise exception 'Sincroniza tu perfil antes de continuar.';
  end if;

  if v_usuario.estado <> 'Activo' then
    raise exception 'Tu cuenta no se encuentra activa.';
  end if;

  if v_usuario.id_rol = 'Administrador' then
    raise exception 'Un administrador conserva sus permisos actuales.';
  end if;

  if v_usuario.id_rol = 'Comprador' then
    perform set_config('app.permitir_activar_vendedor', 'on', true);
    update public.usuarios
       set id_rol = 'Vendedor'
     where id_usuario = v_usuario.id_usuario
    returning * into v_usuario;
  end if;

  return jsonb_build_object(
    'id_usuario', v_usuario.id_usuario,
    'auth0_sub', v_usuario.auth0_sub,
    'correo', v_usuario.correo,
    'id_rol', v_usuario.id_rol,
    'estado', v_usuario.estado
  );
end;
$$;

revoke all on function public.activar_rol_vendedor() from public;
grant execute on function public.activar_rol_vendedor() to authenticated;
