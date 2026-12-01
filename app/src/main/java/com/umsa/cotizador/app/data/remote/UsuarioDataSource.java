package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Usuario;

/** Acceso remoto a public.usuarios para crear o leer el perfil del usuario. */
public interface UsuarioDataSource {
    /** Hace upsert por auth0_sub y devuelve el rol efectivo guardado en la base. */
    void sincronizar(CredencialesAuth0 credenciales, Callback<Usuario> callback);
}
