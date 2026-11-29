package com.umsa.cotizador.app.data;

import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.model.Publicacion;

import java.util.List;

/** Frontera entre UI y origen de datos (local hoy, Supabase mañana). */
public interface RepositorioCatalogo {
    void buscar(String texto, double minimo, double maximo, String orden,
                Callback<List<Publicacion>> callback);

    void publicacionesDeProducto(String idProducto, Callback<List<Publicacion>> callback);

    List<ItemDeseo> leerListaDeseos();

    void guardarListaDeseos(List<ItemDeseo> items);
}
