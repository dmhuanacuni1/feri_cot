package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import java.util.List;

/** Acceso remoto público para búsqueda, filtros y categorías del comprador (R18–R21). */
public interface BusquedaDataSource {
    /** Consulta publicaciones activas de negocios activos según el filtro indicado. */
    void buscar(FiltroBusqueda filtro, Callback<List<ResultadoBusqueda>> callback);

    /** Lista las categorías disponibles para filtrar búsquedas. */
    void listarCategorias(Callback<List<Categoria>> callback);
}
