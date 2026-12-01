package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import java.util.List;

/** Casos de uso de búsqueda y filtros de productos para el comprador (R18–R21). */
public interface BusquedaRepository {
    /** Ejecuta la búsqueda con filtros opcionales y marca la opción más barata. */
    void buscar(FiltroBusqueda filtro, Callback<List<ResultadoBusqueda>> callback);

    /** Lista las categorías disponibles para el filtro opcional. */
    void listarCategorias(Callback<List<Categoria>> callback);
}
