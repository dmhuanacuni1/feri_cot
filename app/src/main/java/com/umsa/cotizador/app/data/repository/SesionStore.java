package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.model.CredencialesAuth0;

/** Persistencia de la sesión local. Permite sustituir SharedPreferences en pruebas. */
public interface SesionStore {
    /** Guarda sub, correo, rol inicial y token después del login. */
    void guardar(CredencialesAuth0 credenciales);

    /** true cuando existe una sesión iniciada en el dispositivo. */
    boolean haySesion();

    /** Reconstruye las credenciales mínimas para sincronizar al reabrir la app. */
    CredencialesAuth0 credenciales();

    /** UUID de public.usuarios; lo necesitan los módulos de negocios y catálogo. */
    String idUsuario();

    /** Actualiza el UUID y el rol efectivo leídos de Supabase. */
    void actualizarPerfil(String idUsuario, String rol);

    /** Borra la sesión local. */
    void cerrar();
}
