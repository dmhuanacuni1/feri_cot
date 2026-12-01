package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.data.model.Publicacion;

/** Casos de uso de Lista de Deseos y cotización estimada (R26–R29). */
public interface ListaDeseosRepository {
    /** Código/prefijo de error cuando el comprador anónimo agotó sus 3 cotizaciones. */
    String ERROR_LIMITE_ANONIMO = "LIMITE_ANONIMO:";

    /** Carga la lista local o la sincroniza con Supabase si hay sesión iniciada. */
    void cargar(Callback<ListaDeseos> callback);

    /** Agrega una publicación a la lista de deseos o incrementa su cantidad. */
    void agregar(Publicacion publicacion, Callback<ListaDeseos> callback);

    /** Incrementa o decrementa la cantidad de un ítem; si llega a 0 lo elimina. */
    void cambiarCantidad(String idPublicacion, int delta, Callback<ListaDeseos> callback);

    /** Elimina un ítem específico de la lista de deseos. */
    void eliminar(String idPublicacion, Callback<ListaDeseos> callback);

    /** Vacía por completo la lista de deseos actual. */
    void vaciar(Callback<ListaDeseos> callback);

    /** Registra la cotización (controlando límite de 3 anónimas) y devuelve la lista cotizada. */
    void generarCotizacion(Callback<ListaDeseos> callback);

    /** Devuelve la cantidad de cotizaciones anónimas realizadas localmente. */
    int getCotizacionesAnonimas();

    /** true cuando el usuario tiene sesión iniciada en Auth0. */
    boolean esUsuarioAutenticado();
}
