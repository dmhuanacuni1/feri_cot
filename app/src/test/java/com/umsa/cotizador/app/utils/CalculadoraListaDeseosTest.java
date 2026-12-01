package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.umsa.cotizador.app.data.model.ItemListaDeseos;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Pruebas unitarias de cálculos, subtotales y edición de Lista de Deseos (R26–R29). */
public class CalculadoraListaDeseosTest {
    /** Agregar una publicación repetida acumula la cantidad sin duplicar filas. */
    @Test
    public void agregarDuplicadoSumaCantidad() {
        ItemListaDeseos item = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("150.00"), 1);

        List<ItemListaDeseos> lista = CalculadoraListaDeseos.agregar(
                Collections.singletonList(item), item);

        assertEquals(1, lista.size());
        assertEquals(2, lista.get(0).getCantidad());
        assertEquals(new BigDecimal("300.00"), CalculadoraListaDeseos.calcularTotal(lista));
    }

    /** Decrementar la cantidad por debajo de 1 elimina el ítem. */
    @Test
    public void cambiarCantidadACeroEliminaItem() {
        ItemListaDeseos item = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("150.00"), 1);

        List<ItemListaDeseos> lista = CalculadoraListaDeseos.cambiarCantidad(
                Collections.singletonList(item), "pub-1", -1);

        assertTrue(lista.isEmpty());
        assertEquals(BigDecimal.ZERO, CalculadoraListaDeseos.calcularTotal(lista));
    }

    /** Fusionar remotos y locales conserva elementos de sesión anónima sin duplicar. */
    @Test
    public void fusionarCombinaSinDuplicar() {
        ItemListaDeseos remoto = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("150.00"), 2);
        ItemListaDeseos localDup = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("150.00"), 1);
        ItemListaDeseos localNuevo = new ItemListaDeseos(
                "pub-2", "Amoladora", "Puesto 2", new BigDecimal("220.00"), 1);

        List<ItemListaDeseos> fusion = CalculadoraListaDeseos.fusionar(
                Collections.singletonList(remoto),
                java.util.Arrays.asList(localDup, localNuevo));

        assertEquals(2, fusion.size());
        assertEquals(new BigDecimal("520.00"), CalculadoraListaDeseos.calcularTotal(fusion));
    }
}
