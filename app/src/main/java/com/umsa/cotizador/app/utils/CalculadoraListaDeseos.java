package com.umsa.cotizador.app.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.model.ItemListaDeseos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reglas puras de cálculo y edición de la Lista de Deseos (R26–R29). */
public final class CalculadoraListaDeseos {
    private CalculadoraListaDeseos() {
        // Utilitario.
    }

    /** Agrega un ítem nuevo o suma su cantidad si la publicación ya existía. */
    @NonNull
    public static List<ItemListaDeseos> agregar(@Nullable List<ItemListaDeseos> actuales,
                                                @NonNull ItemListaDeseos nuevo) {
        List<ItemListaDeseos> resultado = new ArrayList<>();
        boolean encontrado = false;
        if (actuales != null) {
            for (ItemListaDeseos item : actuales) {
                if (item.getIdPublicacion().equals(nuevo.getIdPublicacion())) {
                    resultado.add(item.conCantidad(item.getCantidad() + nuevo.getCantidad()));
                    encontrado = true;
                } else {
                    resultado.add(item);
                }
            }
        }
        if (!encontrado) {
            resultado.add(nuevo);
        }
        return resultado;
    }

    /** Modifica la cantidad según {@code delta}; si queda <= 0, quita el ítem. */
    @NonNull
    public static List<ItemListaDeseos> cambiarCantidad(@Nullable List<ItemListaDeseos> actuales,
                                                        @NonNull String idPublicacion, int delta) {
        List<ItemListaDeseos> resultado = new ArrayList<>();
        if (actuales == null) {
            return resultado;
        }
        for (ItemListaDeseos item : actuales) {
            if (item.getIdPublicacion().equals(idPublicacion)) {
                int nueva = item.getCantidad() + delta;
                if (nueva > 0) {
                    resultado.add(item.conCantidad(nueva));
                }
            } else {
                resultado.add(item);
            }
        }
        return resultado;
    }

    /** Elimina la publicación indicada de la lista. */
    @NonNull
    public static List<ItemListaDeseos> eliminar(@Nullable List<ItemListaDeseos> actuales,
                                                 @NonNull String idPublicacion) {
        List<ItemListaDeseos> resultado = new ArrayList<>();
        if (actuales == null) {
            return resultado;
        }
        for (ItemListaDeseos item : actuales) {
            if (!item.getIdPublicacion().equals(idPublicacion)) {
                resultado.add(item);
            }
        }
        return resultado;
    }

    /** Fusiona ítems remotos con los guardados en sesión anónima sin duplicar publicaciones. */
    @NonNull
    public static List<ItemListaDeseos> fusionar(@Nullable List<ItemListaDeseos> remotos,
                                                 @Nullable List<ItemListaDeseos> locales) {
        Map<String, ItemListaDeseos> mapa = new LinkedHashMap<>();
        if (remotos != null) {
            for (ItemListaDeseos item : remotos) {
                mapa.put(item.getIdPublicacion(), item);
            }
        }
        if (locales != null) {
            for (ItemListaDeseos item : locales) {
                if (!mapa.containsKey(item.getIdPublicacion())) {
                    mapa.put(item.getIdPublicacion(), item);
                }
            }
        }
        return new ArrayList<>(mapa.values());
    }

    /** Calcula el total estimado sumando los subtotales de todos los ítems. */
    @NonNull
    public static BigDecimal calcularTotal(@Nullable List<ItemListaDeseos> items) {
        BigDecimal total = BigDecimal.ZERO;
        if (items == null) {
            return total;
        }
        for (ItemListaDeseos item : items) {
            total = total.add(item.getSubtotal());
        }
        return total;
    }
}
