package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.remote.ListaDeseosDataSource;
import com.umsa.cotizador.app.utils.CalculadoraListaDeseos;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de Lista de Deseos con inyección por constructor.
 * Soporta comprador anónimo por {@code id_sesion} y asociación automática al autenticarse.
 */
public final class ListaDeseosRepositoryImpl implements ListaDeseosRepository {
    private final ListaDeseosDataSource remoto;
    private final ListaDeseosLocalStore local;
    private final SesionStore sesion;
    private final RecordatorioScheduler recordatorio;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public ListaDeseosRepositoryImpl(ListaDeseosDataSource remoto, ListaDeseosLocalStore local,
                                     SesionStore sesion, RecordatorioScheduler recordatorio,
                                     ExecutorService executor, MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.local = local;
        this.sesion = sesion;
        this.recordatorio = recordatorio;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void cargar(Callback<ListaDeseos> callback) {
        executor.execute(() -> {
            List<ItemListaDeseos> locales = local.leerItems();
            String idSesion = local.obtenerOGenerarIdSesion();
            String idUsuario = sesion.idUsuario();
            if (!sesion.haySesion() || !Validaciones.noVacio(idUsuario)) {
                ListaDeseos listaLocal = construirLista("", null, idSesion,
                        ListaDeseos.ESTADO_ABIERTA, locales);
                dispatcher.ejecutar(() -> callback.onExito(listaLocal));
                return;
            }
            remoto.cargarAbierta(idUsuario, new Callback<ListaDeseos>() {
                @Override
                public void onExito(ListaDeseos remota) {
                    List<ItemListaDeseos> remotos = remota == null
                            ? Collections.emptyList() : remota.getItems();
                    List<ItemListaDeseos> fusion = CalculadoraListaDeseos.fusionar(
                            remotos, locales);
                    local.guardarItems(fusion);
                    if (fusion.size() > remotos.size()) {
                        remoto.guardar(idUsuario, idSesion, ListaDeseos.ESTADO_ABIERTA, fusion,
                                new Callback<ListaDeseos>() {
                                    @Override
                                    public void onExito(ListaDeseos guardada) {
                                        dispatcher.ejecutar(() -> callback.onExito(guardada));
                                    }

                                    @Override
                                    public void onError(String mensaje) {
                                        ListaDeseos respaldo = construirLista("", idUsuario,
                                                idSesion, ListaDeseos.ESTADO_ABIERTA, fusion);
                                        dispatcher.ejecutar(() -> callback.onExito(respaldo));
                                    }
                                });
                        return;
                    }
                    ListaDeseos resultado = construirLista(
                            remota == null ? "" : remota.getId(),
                            idUsuario,
                            idSesion,
                            ListaDeseos.ESTADO_ABIERTA,
                            fusion);
                    dispatcher.ejecutar(() -> callback.onExito(resultado));
                }

                @Override
                public void onError(String mensaje) {
                    dispatcher.ejecutar(() -> callback.onError(mensaje));
                }
            });
        });
    }

    @Override
    public void agregar(Publicacion publicacion, Callback<ListaDeseos> callback) {
        if (publicacion == null || !Validaciones.noVacio(publicacion.getId())) {
            dispatcher.ejecutar(() -> callback.onError(
                    "No se indicó una publicación válida para agregar."));
            return;
        }
        executor.execute(() -> {
            ItemListaDeseos nuevo = new ItemListaDeseos(
                    publicacion.getId(),
                    publicacion.getProducto().getNombre(),
                    publicacion.getNombreNegocio(),
                    publicacion.getPrecio(),
                    1);
            List<ItemListaDeseos> actualizados = CalculadoraListaDeseos.agregar(
                    local.leerItems(), nuevo);
            persistirYEntregar(ListaDeseos.ESTADO_ABIERTA, actualizados, callback);
        });
    }

    @Override
    public void cambiarCantidad(String idPublicacion, int delta, Callback<ListaDeseos> callback) {
        if (!Validaciones.noVacio(idPublicacion)) {
            dispatcher.ejecutar(() -> callback.onError("Ítem no válido."));
            return;
        }
        executor.execute(() -> {
            List<ItemListaDeseos> actualizados = CalculadoraListaDeseos.cambiarCantidad(
                    local.leerItems(), idPublicacion, delta);
            persistirYEntregar(ListaDeseos.ESTADO_ABIERTA, actualizados, callback);
        });
    }

    @Override
    public void eliminar(String idPublicacion, Callback<ListaDeseos> callback) {
        if (!Validaciones.noVacio(idPublicacion)) {
            dispatcher.ejecutar(() -> callback.onError("Ítem no válido."));
            return;
        }
        executor.execute(() -> {
            List<ItemListaDeseos> actualizados = CalculadoraListaDeseos.eliminar(
                    local.leerItems(), idPublicacion);
            persistirYEntregar(ListaDeseos.ESTADO_ABIERTA, actualizados, callback);
        });
    }

    @Override
    public void vaciar(Callback<ListaDeseos> callback) {
        executor.execute(() -> persistirYEntregar(
                ListaDeseos.ESTADO_ABIERTA, Collections.emptyList(), callback));
    }

    @Override
    public void generarCotizacion(Callback<ListaDeseos> callback) {
        executor.execute(() -> {
            List<ItemListaDeseos> items = local.leerItems();
            if (items.isEmpty()) {
                dispatcher.ejecutar(() -> callback.onError(
                        "Agrega al menos un producto para generar la cotización."));
                return;
            }
            String idSesion = local.obtenerOGenerarIdSesion();
            if (!esUsuarioAutenticado()) {
                if (local.getConteoCotizaciones()
                        >= ListaDeseosLocalStore.LIMITE_COTIZACIONES_ANONIMAS) {
                    recordatorio.notificarLimiteAlcanzado();
                    dispatcher.ejecutar(() -> callback.onError(ERROR_LIMITE_ANONIMO
                            + "Alcanzaste el límite de 3 cotizaciones anónimas. "
                            + "Inicia sesión con Auth0 para continuar."));
                    return;
                }
                boolean esPrimera = !local.tienePrimeraCotizacion();
                int conteo = local.registrarCotizacionAnonima();
                if (esPrimera) {
                    recordatorio.programar24Horas();
                }
                if (conteo >= ListaDeseosLocalStore.LIMITE_COTIZACIONES_ANONIMAS) {
                    recordatorio.notificarLimiteAlcanzado();
                }
                ListaDeseos cotizada = construirLista("", null, idSesion,
                        ListaDeseos.ESTADO_COTIZADA, items);
                dispatcher.ejecutar(() -> callback.onExito(cotizada));
                return;
            }

            String idUsuario = sesion.idUsuario();
            if (!Validaciones.noVacio(idUsuario)) {
                ListaDeseos cotizadaLocal = construirLista("", null, idSesion,
                        ListaDeseos.ESTADO_COTIZADA, items);
                dispatcher.ejecutar(() -> callback.onExito(cotizadaLocal));
                return;
            }
            remoto.guardar(idUsuario, idSesion, ListaDeseos.ESTADO_COTIZADA, items,
                    new Callback<ListaDeseos>() {
                        @Override
                        public void onExito(ListaDeseos dato) {
                            dispatcher.ejecutar(() -> callback.onExito(dato));
                        }

                        @Override
                        public void onError(String mensaje) {
                            ListaDeseos respaldo = construirLista("", idUsuario, idSesion,
                                    ListaDeseos.ESTADO_COTIZADA, items);
                            dispatcher.ejecutar(() -> callback.onExito(respaldo));
                        }
                    });
        });
    }

    @Override
    public int getCotizacionesAnonimas() {
        return local.getConteoCotizaciones();
    }

    @Override
    public boolean esUsuarioAutenticado() {
        return sesion.haySesion();
    }

    private void persistirYEntregar(String estado, List<ItemListaDeseos> items,
                                    Callback<ListaDeseos> callback) {
        local.guardarItems(items);
        String idSesion = local.obtenerOGenerarIdSesion();
        String idUsuario = sesion.idUsuario();
        if (!sesion.haySesion() || !Validaciones.noVacio(idUsuario)) {
            ListaDeseos listaLocal = construirLista("", null, idSesion, estado, items);
            dispatcher.ejecutar(() -> callback.onExito(listaLocal));
            return;
        }
        remoto.guardar(idUsuario, idSesion, estado, items, new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                dispatcher.ejecutar(() -> callback.onExito(dato));
            }

            @Override
            public void onError(String mensaje) {
                ListaDeseos respaldo = construirLista("", idUsuario, idSesion, estado, items);
                dispatcher.ejecutar(() -> callback.onExito(respaldo));
            }
        });
    }

    private ListaDeseos construirLista(String idLista, String idUsuario, String idSesion,
                                       String estado, List<ItemListaDeseos> items) {
        return new ListaDeseos(
                idLista,
                idUsuario,
                idSesion,
                estado,
                items,
                CalculadoraListaDeseos.calcularTotal(items));
    }
}
