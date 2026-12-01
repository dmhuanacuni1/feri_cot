package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

/** Pruebas unitarias de límites geográficos y validación de coordenadas del mapa (R30–R33). */
public class MapaBoundsCalculatorTest {
    private static MarcadorPuesto marcador(String id, String lat, String lng) {
        Negocio negocio = new Negocio(id, "usr", "Puesto " + id, "",
                new BigDecimal(lat), new BigDecimal(lng), "Pasillo 1",
                Negocio.ESTADO_ACTIVO, null);
        Producto producto = new Producto("prod-1", "cat-1", "Ferretería", "Taladro", "", "",
                Producto.ESTADO_ACTIVO, null);
        Publicacion pub = new Publicacion("pub-" + id, id, negocio.getNombre(), producto,
                new BigDecimal("299.00"), 2, Publicacion.ESTADO_ACTIVA, false, null, null);
        return new MarcadorPuesto(pub, negocio);
    }

    /** Rechaza coordenadas nulas, fuera de rango o en el origen (0,0). */
    @Test
    public void coordenadaMostrableValidaLimitesYOrigen() {
        assertTrue(MapaBoundsCalculator.coordenadaMostrable(
                new BigDecimal("-16.48970000"), new BigDecimal("-68.11930000")));
        assertFalse(MapaBoundsCalculator.coordenadaMostrable(BigDecimal.ZERO, BigDecimal.ZERO));
        assertFalse(MapaBoundsCalculator.coordenadaMostrable(new BigDecimal("-95"), BigDecimal.ONE));
        assertFalse(MapaBoundsCalculator.coordenadaMostrable(null, new BigDecimal("-68")));
    }

    /** Calcula correctamente el rectángulo envolvente para varios marcadores. */
    @Test
    public void calcularDevuelveLimitesDeTodosLosMarcadores() {
        MarcadorPuesto m1 = marcador("1", "-16.4950", "-68.1250");
        MarcadorPuesto m2 = marcador("2", "-16.4850", "-68.1150");

        MapaBoundsCalculator.Limites limites = MapaBoundsCalculator.calcular(Arrays.asList(m1, m2));

        assertNotNull(limites);
        assertEquals(-16.4850, limites.getNorte(), 0.0001);
        assertEquals(-16.4950, limites.getSur(), 0.0001);
        assertEquals(-68.1150, limites.getEste(), 0.0001);
        assertEquals(-68.1250, limites.getOeste(), 0.0001);
        assertTrue(MapaBoundsCalculator.requiereBoundingBox(Arrays.asList(m1, m2)));
        assertNull(MapaBoundsCalculator.calcular(Collections.emptyList()));
    }
}
