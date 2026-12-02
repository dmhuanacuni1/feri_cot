package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;

/** Implementación de SesionStore sobre SharedPreferences (SesionManager). */
public final class PreferencesSesionStore implements SesionStore {
    private final Context contexto;

    /** Crea el almacén usando el contexto de la aplicación. */
    public PreferencesSesionStore(Context context) {
        this.contexto = context.getApplicationContext();
    }

    @Override
    public void guardar(CredencialesAuth0 credenciales) {
        SesionManager.guardarSesionAuth0(contexto, credenciales.getSub(),
                credenciales.getCorreo(), credenciales.getRolClaim(), credenciales.getIdToken());
    }

    @Override
    public boolean haySesion() {
        return SesionManager.estaAutenticado(contexto);
    }

    @Override
    public CredencialesAuth0 credenciales() {
        return new CredencialesAuth0(SesionManager.getSub(contexto),
                SesionManager.getEmail(contexto), SesionManager.getRol(contexto),
                SesionManager.getToken(contexto));
    }

    @Override
    public String idUsuario() {
        return SesionManager.getIdUsuario(contexto);
    }

    @Override
    public void actualizarPerfil(String idUsuario, String rol) {
        SesionManager.actualizarPerfil(contexto, idUsuario, rol);
    }

    @Override
    public void cerrar() {
        SesionManager.cerrarSesion(contexto);
    }
}
