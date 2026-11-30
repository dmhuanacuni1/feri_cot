package com.umsa.cotizador.app.data;

import com.umsa.cotizador.app.model.Publicacion;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ParserPublicacionTest {
    private static final String FILA = "[{"
            + "\"id_publicacion\":\"pub-1\",\"id_producto\":\"prod-1\","
            + "\"precio\":299.50,\"stock\":3,\"estado\":\"ACTIVO\",\"verificado\":true,"
            + "\"negocios\":{\"id_negocio\":\"neg-1\",\"nombre\":\"Puesto 12\","
            + "\"descripcion\":\"Ferretería\",\"latitud\":-16.4897,\"longitud\":-68.1193,"
            + "\"referencia\":\"Pasillo 3\",\"estado\":\"APROBADO\"},"
            + "\"productos\":{\"id_producto\":\"prod-1\",\"nombre\":\"Taladro 800W\","
            + "\"descripcion\":\"Con maletín\",\"caracteristicas\":{\"items\":[\"800W\"]},"
            + "\"categorias\":{\"nombre\":\"Ferretería\"},"
            + "\"imagenes_producto\":[{\"ruta_storage\":\"user/foto.jpg\",\"orden\":0}],"
            + "\"calificaciones\":[{\"puntaje\":4},{\"puntaje\":5}]}}]";

    @Test
    public void leeProductoNegocioFotosYCalificaciones() throws Exception {
        List<Publicacion> lista = ParserPublicacion.lista(FILA);
        assertEquals(1, lista.size());

        Publicacion p = lista.get(0);
        assertEquals("pub-1", p.getId());
        assertEquals("Taladro 800W", p.getNombreProducto());
        assertEquals("Puesto 12", p.getNombreNegocio());
        assertEquals("Ferretería", p.getCategoria());
        assertEquals("800W", p.getCaracteristicas());
        assertEquals(299.50, p.getPrecio(), 0.001);
        assertEquals(3, p.getStock());
        assertEquals(2, p.getNumCalificaciones());
        assertEquals(4.5, p.getPromedioCalificacion(), 0.001);
        assertTrue(p.isVerificado());
        assertTrue(p.getImagenUrl().endsWith("/storage/v1/object/public/productos/user/foto.jpg"));
    }

    @Test
    public void ignoraFilasSinProductoONegocio() throws Exception {
        assertTrue(ParserPublicacion.lista("[{\"id_publicacion\":\"x\"}]").isEmpty());
        assertTrue(ParserPublicacion.lista("[]").isEmpty());
    }
}
