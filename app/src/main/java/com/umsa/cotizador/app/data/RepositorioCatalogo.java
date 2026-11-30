package com.umsa.cotizador.app.data;

import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.model.Publicacion;

import java.util.List;

/** Frontera entre UI y origen de datos (local o Supabase). */
public interface RepositorioCatalogo {
    /** Tamaño de página usado por el catálogo remoto. */
    int PAGINA = 20;

    void buscar(String texto, double minimo, double maximo, String orden,
                Callback<List<Publicacion>> callback);

    void publicacionesDeProducto(String idProducto, Callback<List<Publicacion>> callback);

    List<ItemDeseo> leerListaDeseos();

    void guardarListaDeseos(List<ItemDeseo> items);

    /** Paginación: Supabase la implementa; el repositorio local puede ignorarla. */
    default void buscar(String texto, double minimo, double maximo, String orden,
                        int limite, int desplazamiento, Callback<List<Publicacion>> callback) {
        buscar(texto, minimo, maximo, orden, callback);
    }

    /** Carga asíncrona de la lista de deseos; por defecto usa el almacenamiento local. */
    default void cargarListaDeseos(Callback<List<ItemDeseo>> callback) {
        callback.onExito(leerListaDeseos());
    }

    /** Guarda en local y, si hay sesión, sincroniza con Supabase. */
    default void guardarListaDeseos(List<ItemDeseo> items, Callback<Void> callback) {
        guardarListaDeseos(items);
        callback.onExito(null);
    }
}
