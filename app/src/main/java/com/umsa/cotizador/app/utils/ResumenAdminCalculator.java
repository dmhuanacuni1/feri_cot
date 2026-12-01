package com.umsa.cotizador.app.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;

import java.util.Collections;
import java.util.List;

/**
 * Calcula métricas administrativas puras sobre usuarios, negocios,
 * publicaciones y reportes sin dependencias de Android.
 */
public final class ResumenAdminCalculator {
    private static final String ESTADO_SUSPENDIDO = "Suspendido";

    private ResumenAdminCalculator() {
        // Utilitario.
    }

    /** Calcula los contadores agregados y devuelve un {@link ResumenAdmin} inmutable. */
    @NonNull
    public static ResumenAdmin calcular(@Nullable List<Usuario> usuarios,
                                        @Nullable List<Negocio> negocios,
                                        @Nullable List<ResultadoBusqueda> publicaciones,
                                        @Nullable List<Reporte> reportes) {
        List<Usuario> listaUsuarios = usuarios == null ? Collections.emptyList() : usuarios;
        List<Negocio> listaNegocios = negocios == null ? Collections.emptyList() : negocios;
        List<ResultadoBusqueda> listaPublicaciones = publicaciones == null
                ? Collections.emptyList() : publicaciones;
        List<Reporte> listaReportes = reportes == null ? Collections.emptyList() : reportes;

        int compradores = 0;
        int vendedores = 0;
        int admins = 0;
        int usuariosSusp = 0;
        for (Usuario u : listaUsuarios) {
            if (Rol.COMPRADOR.equals(u.getRol())) {
                compradores++;
            } else if (Rol.VENDEDOR.equals(u.getRol())) {
                vendedores++;
            } else if (Rol.ADMINISTRADOR.equals(u.getRol())) {
                admins++;
            }
            if (ESTADO_SUSPENDIDO.equals(u.getEstado())) {
                usuariosSusp++;
            }
        }

        int negActivos = 0;
        int negRevision = 0;
        int negSusp = 0;
        for (Negocio n : listaNegocios) {
            if (Negocio.ESTADO_ACTIVO.equals(n.getEstado())) {
                negActivos++;
            } else if (Negocio.ESTADO_EN_REVISION.equals(n.getEstado())) {
                negRevision++;
            } else if (Negocio.ESTADO_SUSPENDIDO.equals(n.getEstado())) {
                negSusp++;
            }
        }

        int pubActivas = 0;
        int pubVerificadas = 0;
        int pubSusp = 0;
        for (ResultadoBusqueda r : listaPublicaciones) {
            Publicacion p = r.getPublicacion();
            if (Publicacion.ESTADO_ACTIVA.equals(p.getEstado())) {
                pubActivas++;
            } else if (Publicacion.ESTADO_SUSPENDIDA.equals(p.getEstado())) {
                pubSusp++;
            }
            if (p.isVerificado()) {
                pubVerificadas++;
            }
        }

        int repPendientes = 0;
        int repRevisados = 0;
        int repDescartados = 0;
        for (Reporte r : listaReportes) {
            if (Reporte.ESTADO_PENDIENTE.equals(r.getEstado())) {
                repPendientes++;
            } else if (Reporte.ESTADO_REVISADO.equals(r.getEstado())) {
                repRevisados++;
            } else if (Reporte.ESTADO_DESCARTADO.equals(r.getEstado())) {
                repDescartados++;
            }
        }

        return new ResumenAdmin(
                listaUsuarios.size(), compradores, vendedores, admins, usuariosSusp,
                listaNegocios.size(), negActivos, negRevision, negSusp,
                listaPublicaciones.size(), pubActivas, pubVerificadas, pubSusp,
                listaReportes.size(), repPendientes, repRevisados, repDescartados,
                listaNegocios, listaPublicaciones, listaUsuarios, listaReportes);
    }
}
