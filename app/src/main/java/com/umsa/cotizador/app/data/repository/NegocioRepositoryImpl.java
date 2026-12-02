package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.remote.NegocioDataSource;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de negocios con inyección por constructor.
 * Valida los datos en segundo plano y entrega los callbacks en el hilo principal.
 */
public final class NegocioRepositoryImpl implements NegocioRepository {
    private static final String SIN_ID = "Primero sincroniza tu cuenta; vuelve a iniciar sesión.";
    private static final String SIN_PERMISO = "Solo un vendedor puede gestionar negocios.";

    private final NegocioDataSource remoto;
    private final SesionStore sesion;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public NegocioRepositoryImpl(NegocioDataSource remoto, SesionStore sesion,
                                 ExecutorService executor, MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.sesion = sesion;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void listarPropios(Callback<List<Negocio>> callback) {
        String idUsuario = sesion.idUsuario();
        if (idUsuario == null || idUsuario.isEmpty()) {
            fallar(callback, SIN_ID);
            return;
        }
        executor.execute(() -> remoto.listar(idUsuario, new Callback<List<Negocio>>() {
            @Override
            public void onExito(List<Negocio> dato) {
                dispatcher.ejecutar(() -> callback.onExito(dato));
            }
            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public void crear(Negocio negocio, Callback<Negocio> callback) {
        String preparacion = preparar(negocio);
        if (preparacion != null) {
            fallar(callback, preparacion);
            return;
        }
        String idUsuario = sesion.idUsuario();
        if (idUsuario == null || idUsuario.isEmpty()) {
            fallar(callback, SIN_ID);
            return;
        }
        executor.execute(() -> remoto.crear(idUsuario, negocio, new Callback<Negocio>() {
            @Override
            public void onExito(Negocio dato) {
                dispatcher.ejecutar(() -> callback.onExito(dato));
            }
            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public void actualizar(Negocio negocio, Callback<Void> callback) {
        String preparacion = preparar(negocio);
        if (preparacion != null) {
            fallar(callback, preparacion);
            return;
        }
        executor.execute(() -> remoto.actualizar(negocio, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                dispatcher.ejecutar(() -> callback.onExito(null));
            }
            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public void eliminar(String idNegocio, Callback<Void> callback) {
        if (!Validaciones.noVacio(idNegocio)) {
            fallar(callback, "No se indicó el negocio a eliminar.");
            return;
        }
        executor.execute(() -> remoto.eliminar(idNegocio, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                dispatcher.ejecutar(() -> callback.onExito(null));
            }
            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public boolean puedeGestionar() {
        if (!sesion.haySesion()) {
            return false;
        }
        CredencialesAuth0 credenciales = sesion.credenciales();
        return credenciales != null && Rol.VENDEDOR.equals(credenciales.getRolClaim());
    }

    /** Devuelve un mensaje de error o null cuando el negocio es válido. */
    private String preparar(Negocio negocio) {
        if (negocio == null) {
            return "No se recibieron datos del negocio.";
        }
        if (!puedeGestionar()) {
            return SIN_PERMISO;
        }
        if (!Validaciones.noVacio(negocio.getNombre())) {
            return "El nombre del negocio es obligatorio.";
        }
        if (!Validaciones.noVacio(negocio.getDireccion())) {
            return "La dirección o referencia del puesto es obligatoria.";
        }
        if (!Validaciones.latitudValida(negocio.getLatitud())
                || !Validaciones.longitudValida(negocio.getLongitud())) {
            return "La ubicación del puesto no es válida.";
        }
        return null;
    }

    /** Publica errores en el hilo principal sin importar el origen del callback. */
    private <T> void fallar(Callback<T> callback, String mensaje) {
        dispatcher.ejecutar(() -> callback.onError(mensaje));
    }
}
