package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;

import java.util.List;

/** Acceso remoto a public.lista_deseos y public.lista_deseo_items (R26–R29). */
public interface ListaDeseosDataSource {
    /** Carga la lista abierta del usuario autenticado. */
    void cargarAbierta(String idUsuario, Callback<ListaDeseos> callback);

    /** Guarda la lista del usuario autenticado y asocia la sesión anónima previa. */
    void guardar(String idUsuario, String idSesion, String estado,
                 List<ItemListaDeseos> items, Callback<ListaDeseos> callback);
}
