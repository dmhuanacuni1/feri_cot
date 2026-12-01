package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.model.ItemListaDeseos;

import java.util.List;

/** Persistencia local de la lista de deseos anónima y contador de cotizaciones. */
public interface ListaDeseosLocalStore {
    /** Límite máximo de cotizaciones anónimas antes de exigir inicio de sesión. */
    int LIMITE_COTIZACIONES_ANONIMAS = 3;

    /** Devuelve el id_sesion persistente para listas anónimas. */
    String obtenerOGenerarIdSesion();

    /** Lee los ítems almacenados localmente. */
    List<ItemListaDeseos> leerItems();

    /** Guarda los ítems en el dispositivo. */
    void guardarItems(List<ItemListaDeseos> items);

    /** Cantidad de cotizaciones anónimas generadas en el dispositivo. */
    int getConteoCotizaciones();

    /** Incrementa el contador de cotizaciones anónimas y devuelve el nuevo total. */
    int registrarCotizacionAnonima();

    /** true si ya existe marca temporal de la primera cotización. */
    boolean tienePrimeraCotizacion();
}
