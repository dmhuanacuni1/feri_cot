package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Usuario;

import java.util.List;

/** Casos de uso de administración, supervisión y verificación de veracidad (R34–R36). */
public interface AdminRepository {
    /** Lista todos los usuarios registrados. */
    void listarUsuarios(Callback<List<Usuario>> callback);

    /** Cambia el rol o estado de un usuario respetando la protección de auto-degradación. */
    void actualizarUsuario(String idUsuario, String nuevoRol, String nuevoEstado,
                           Callback<Void> callback);

    /** Lista todos los negocios registrados para aprobación o suspensión. */
    void listarNegocios(Callback<List<Negocio>> callback);

    /** Cambia el estado de un negocio (Activo, En revisión, Suspendido). */
    void cambiarEstadoNegocio(String idNegocio, String nuevoEstado, Callback<Void> callback);

    /** Lista todas las publicaciones para verificar su veracidad o suspenderlas. */
    void listarPublicaciones(Callback<List<ResultadoBusqueda>> callback);

    /** Actualiza el estado de verificación y publicación de una oferta. */
    void actualizarPublicacion(String idPublicacion, boolean verificado, String nuevoEstado,
                               Callback<Void> callback);

    /** Lista los reportes de veracidad enviados por los compradores. */
    void listarReportes(Callback<List<Reporte>> callback);

    /** Cambia el estado de un reporte (Pendiente, Revisado, Descartado). */
    void cambiarEstadoReporte(String idReporte, String nuevoEstado, Callback<Void> callback);

    /** Genera el resumen estadístico y operativo consolidado para reportes PDF (R40–R44). */
    void obtenerResumenAdmin(Callback<ResumenAdmin> callback);

    /** true cuando el usuario en sesión tiene rol Administrador. */
    boolean esAdministrador();
}
