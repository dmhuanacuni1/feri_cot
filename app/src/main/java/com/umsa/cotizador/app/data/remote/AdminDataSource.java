package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.Usuario;

import java.util.List;

/** Acceso remoto de administración y verificación de veracidad (R34–R36). */
public interface AdminDataSource {
    /** Lista todos los usuarios registrados. */
    void listarUsuarios(Callback<List<Usuario>> callback);

    /** Actualiza el rol y estado de un usuario. */
    void actualizarUsuario(String idUsuario, String nuevoRol, String nuevoEstado,
                           Callback<Void> callback);

    /** Lista todos los negocios para supervisión. */
    void listarNegocios(Callback<List<Negocio>> callback);

    /** Cambia el estado de un negocio (Activo, En revisión, Suspendido). */
    void actualizarEstadoNegocio(String idNegocio, String nuevoEstado, Callback<Void> callback);

    /** Lista todas las publicaciones del catálogo para verificar veracidad. */
    void listarPublicaciones(Callback<List<ResultadoBusqueda>> callback);

    /** Actualiza el indicador de veracidad y el estado de una publicación. */
    void actualizarPublicacion(String idPublicacion, boolean verificado, String nuevoEstado,
                               Callback<Void> callback);

    /** Lista los reportes de veracidad enviados por los compradores. */
    void listarReportes(Callback<List<Reporte>> callback);

    /** Actualiza el estado de un reporte (Pendiente, Revisado, Descartado). */
    void actualizarEstadoReporte(String idReporte, String nuevoEstado, Callback<Void> callback);
}
