package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

/** Pruebas unitarias del cálculo de métricas administrativas (Módulo 10). */
public class ResumenAdminCalculatorTest {
    /** Calcula los contadores exactos por rol y estado sobre listas mixtas. */
    @Test
    public void calcularAgregaContadoresPorRolYEstado() {
        Usuario u1 = new Usuario("u1", "sub1", "c@u.bo", Rol.COMPRADOR, "Activo");
        Usuario u2 = new Usuario("u2", "sub2", "v@u.bo", Rol.VENDEDOR, "Suspendido");
        Usuario u3 = new Usuario("u3", "sub3", "a@u.bo", Rol.ADMINISTRADOR, "Activo");

        Negocio n1 = new Negocio("n1", "u2", "Puesto 1", "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo A", Negocio.ESTADO_ACTIVO, null);
        Negocio n2 = new Negocio("n2", "u2", "Puesto 2", "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo B", Negocio.ESTADO_EN_REVISION, null);
        Negocio n3 = new Negocio("n3", "u2", "Puesto 3", "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo C", Negocio.ESTADO_SUSPENDIDO, null);

        Producto p = new Producto("p1", "c1", "Herramientas", "Taladro", "", "",
                Producto.ESTADO_ACTIVO, null);
        Publicacion pub1 = new Publicacion("pub1", "n1", "Puesto 1", p,
                new BigDecimal("220.00"), 3, Publicacion.ESTADO_ACTIVA, true, null, null);
        Publicacion pub2 = new Publicacion("pub2", "n2", "Puesto 2", p,
                new BigDecimal("260.00"), 1, Publicacion.ESTADO_SUSPENDIDA, false, null, null);

        Reporte r1 = new Reporte("r1", "u1", "n1", "Puesto 1",
                "c@u.bo", "Precio distinto", Reporte.ESTADO_PENDIENTE, null);
        Reporte r2 = new Reporte("r2", "u1", "n3", "Puesto 3",
                "c@u.bo", "Puesto cerrado", Reporte.ESTADO_REVISADO, null);
        Reporte r3 = new Reporte("r3", "u1", "n2", "Puesto 2",
                "c@u.bo", "Error", Reporte.ESTADO_DESCARTADO, null);

        ResumenAdmin resumen = ResumenAdminCalculator.calcular(
                Arrays.asList(u1, u2, u3),
                Arrays.asList(n1, n2, n3),
                Arrays.asList(
                        new ResultadoBusqueda(pub1, n1, true),
                        new ResultadoBusqueda(pub2, n2, false)),
                Arrays.asList(r1, r2, r3));

        assertEquals(3, resumen.getTotalUsuarios());
        assertEquals(1, resumen.getCompradores());
        assertEquals(1, resumen.getVendedores());
        assertEquals(1, resumen.getAdministradores());
        assertEquals(1, resumen.getUsuariosSuspendidos());

        assertEquals(3, resumen.getTotalNegocios());
        assertEquals(1, resumen.getNegociosActivos());
        assertEquals(1, resumen.getNegociosEnRevision());
        assertEquals(1, resumen.getNegociosSuspendidos());

        assertEquals(2, resumen.getTotalPublicaciones());
        assertEquals(1, resumen.getPublicacionesActivas());
        assertEquals(1, resumen.getPublicacionesVerificadas());
        assertEquals(1, resumen.getPublicacionesSuspendidas());

        assertEquals(3, resumen.getTotalReportes());
        assertEquals(1, resumen.getReportesPendientes());
        assertEquals(1, resumen.getReportesRevisados());
        assertEquals(1, resumen.getReportesDescartados());
    }

    /** Maneja listas nulas o vacías sin fallar y valida los tipos de informe. */
    @Test
    public void listasNulasDevuelvenCerosYValidaTipos() {
        ResumenAdmin vacio = ResumenAdminCalculator.calcular(null, Collections.emptyList(),
                null, Collections.emptyList());

        assertEquals(0, vacio.getTotalUsuarios());
        assertEquals(0, vacio.getTotalNegocios());
        assertEquals(0, vacio.getTotalPublicaciones());
        assertEquals(0, vacio.getTotalReportes());
        assertTrue(ResumenAdmin.tipoValido(ResumenAdmin.TIPO_GENERAL));
        assertTrue(ResumenAdmin.tipoValido(ResumenAdmin.TIPO_REPORTES));
        assertFalse(ResumenAdmin.tipoValido("OTRO"));
    }
}
