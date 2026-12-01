package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.ImagenSubida;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.remote.ProductoDataSource;
import com.umsa.cotizador.app.utils.Validaciones;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas del repositorio de catálogo de productos sin Android ni red. */
public class ProductoRepositoryImplTest {
    private static final String ID_VENDEDOR = "uuid-vendedor";
    private static final String ID_NEGOCIO = "uuid-negocio";
    private static final Categoria CATEGORIA = new Categoria("uuid-cat", "Ferretería", "");
    private static final Producto PRODUCTO_NUEVO = new Producto(
            "", "", "Ferretería", "Taladro", "800W", "Potencia: 800W",
            Producto.ESTADO_ACTIVO, null);
    private static final Publicacion PUBLICACION_NUEVA = new Publicacion(
            "", ID_NEGOCIO, "Puesto 1", PRODUCTO_NUEVO,
            new BigDecimal("299.50"), 5, Publicacion.ESTADO_ACTIVA, false, null,
            Collections.emptyList());

    private ProductoDataSource remoto;
    private SesionStore sesion;
    private ProductoRepositoryImpl repositorio;

    /** Ejecutor sincrónico para pruebas deterministas. */
    private static final class EjecutorDirecto extends AbstractExecutorService {
        @Override
        public void execute(Runnable tarea) {
            tarea.run();
        }

        @Override
        public void shutdown() {
        }

        @Override
        public List<Runnable> shutdownNow() {
            return Collections.emptyList();
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }

    /** Prepara mocks con un vendedor autenticado. */
    @Before
    public void preparar() {
        remoto = mock(ProductoDataSource.class);
        sesion = mock(SesionStore.class);
        when(sesion.haySesion()).thenReturn(true);
        when(sesion.idUsuario()).thenReturn(ID_VENDEDOR);
        when(sesion.credenciales()).thenReturn(
                new CredencialesAuth0("auth0|v", "v@uyustus.bo", "Vendedor", "token"));
        repositorio = new ProductoRepositoryImpl(remoto, sesion,
                new EjecutorDirecto(), Runnable::run);
    }

    /** El listado consulta las publicaciones del negocio indicado. */
    @Test
    @SuppressWarnings("unchecked")
    public void listarPorNegocioConsultaAlRemoto() {
        doAnswer(inv -> {
            ((Callback<List<Publicacion>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(PUBLICACION_NUEVA));
            return null;
        }).when(remoto).listarPublicacionesDeNegocio(eq(ID_NEGOCIO), any());

        AtomicReference<List<Publicacion>> resultado = new AtomicReference<>();
        repositorio.listarPorNegocio(ID_NEGOCIO, new Callback<List<Publicacion>>() {
            @Override
            public void onExito(List<Publicacion> dato) {
                resultado.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertEquals(1, resultado.get().size());
    }

    /** Crear un producto resuelve categoría, crea publicación y sube las fotos. */
    @Test
    @SuppressWarnings("unchecked")
    public void crearResuelveCategoriaYSubeImagenes() {
        Producto creado = new Producto("uuid-prod", "uuid-cat", "Ferretería", "Taladro",
                "800W", "Potencia: 800W", Producto.ESTADO_ACTIVO, "hoy");
        Publicacion pubCreada = new Publicacion("uuid-pub", ID_NEGOCIO, "Puesto 1", creado,
                new BigDecimal("299.50"), 5, Publicacion.ESTADO_ACTIVA, false, "hoy",
                Collections.emptyList());
        ImagenProducto imgGuardada = new ImagenProducto("uuid-img", "uuid-prod",
                "uuid-vendedor/foto.jpg", 0);

        doAnswer(inv -> {
            ((Callback<Categoria>) inv.getArgument(1)).onExito(CATEGORIA);
            return null;
        }).when(remoto).obtenerOCrearCategoria(eq("Ferretería"), any());
        doAnswer(inv -> {
            ((Callback<Publicacion>) inv.getArgument(2)).onExito(pubCreada);
            return null;
        }).when(remoto).crearPublicacion(eq(ID_NEGOCIO), any(), any());
        doAnswer(inv -> {
            ((Callback<ImagenProducto>) inv.getArgument(5)).onExito(imgGuardada);
            return null;
        }).when(remoto).subirImagen(eq(ID_VENDEDOR), eq("uuid-prod"), any(), eq("image/jpeg"),
                eq(0), any());

        List<ImagenSubida> fotos = Collections.singletonList(
                new ImagenSubida(new byte[]{1, 2, 3}, "image/jpeg"));
        AtomicReference<Publicacion> resultado = new AtomicReference<>();
        repositorio.crear(ID_NEGOCIO, "Ferretería", PUBLICACION_NUEVA, fotos,
                new Callback<Publicacion>() {
                    @Override
                    public void onExito(Publicacion dato) {
                        resultado.set(dato);
                    }

                    @Override
                    public void onError(String mensaje) {
                    }
                });

        assertEquals("uuid-pub", resultado.get().getId());
        assertEquals(1, resultado.get().getImagenes().size());
        verify(remoto).subirImagen(eq(ID_VENDEDOR), eq("uuid-prod"), any(), eq("image/jpeg"),
                eq(0), any());
    }

    /** Un comprador no puede crear productos aunque tenga sesión. */
    @Test
    public void crearConRolCompradorSeRechaza() {
        when(sesion.credenciales()).thenReturn(
                new CredencialesAuth0("auth0|c", "c@uyustus.bo", "Comprador", "token"));
        assertFalse(repositorio.puedeGestionar());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.crear(ID_NEGOCIO, "Ferretería", PUBLICACION_NUEVA, Collections.emptyList(),
                new Callback<Publicacion>() {
                    @Override
                    public void onExito(Publicacion dato) {
                    }

                    @Override
                    public void onError(String mensaje) {
                        error.set(mensaje);
                    }
                });

        assertTrue(error.get().contains("vendedor"));
        verify(remoto, never()).crearPublicacion(any(), any(), any());
    }

    /** Precios o stocks negativos e imágenes mayores a 5 MB se rechazan antes de la red. */
    @Test
    public void crearConDatosInvalidosSeRechazaSinTocarRed() {
        Publicacion precioNegativo = new Publicacion("", ID_NEGOCIO, "Puesto 1", PRODUCTO_NUEVO,
                new BigDecimal("-1.00"), 1, Publicacion.ESTADO_ACTIVA, false, null, null);
        AtomicReference<String> errorPrecio = new AtomicReference<>();
        repositorio.crear(ID_NEGOCIO, "Ferretería", precioNegativo, Collections.emptyList(),
                new Callback<Publicacion>() {
                    @Override
                    public void onExito(Publicacion dato) {
                    }

                    @Override
                    public void onError(String mensaje) {
                        errorPrecio.set(mensaje);
                    }
                });
        assertTrue(errorPrecio.get().contains("precio"));

        byte[] gigante = new byte[Validaciones.MAX_BYTES_IMAGEN + 1];
        AtomicReference<String> errorFoto = new AtomicReference<>();
        repositorio.crear(ID_NEGOCIO, "Ferretería", PUBLICACION_NUEVA,
                Collections.singletonList(new ImagenSubida(gigante, "image/jpeg")),
                new Callback<Publicacion>() {
                    @Override
                    public void onExito(Publicacion dato) {
                    }

                    @Override
                    public void onError(String mensaje) {
                        errorFoto.set(mensaje);
                    }
                });
        assertTrue(errorFoto.get().contains("5 MB"));
        verify(remoto, never()).crearPublicacion(any(), any(), any());
    }

    /** Actualizar con fotos nuevas borra las anteriores y sube las nuevas. */
    @Test
    @SuppressWarnings("unchecked")
    public void actualizarReemplazaFotosCuandoHayNuevas() {
        Producto existenteProd = new Producto("uuid-prod", "uuid-cat", "Ferretería", "Taladro",
                "800W", "Potencia: 800W", Producto.ESTADO_ACTIVO, "hoy");
        Publicacion existente = new Publicacion("uuid-pub", ID_NEGOCIO, "Puesto 1", existenteProd,
                new BigDecimal("310.00"), 3, Publicacion.ESTADO_ACTIVA, false, "hoy",
                Collections.emptyList());

        doAnswer(inv -> {
            ((Callback<Categoria>) inv.getArgument(1)).onExito(CATEGORIA);
            return null;
        }).when(remoto).obtenerOCrearCategoria(eq("Ferretería"), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onExito(null);
            return null;
        }).when(remoto).actualizarPublicacion(any(), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onExito(null);
            return null;
        }).when(remoto).eliminarImagenesProducto(eq("uuid-prod"), any());
        doAnswer(inv -> {
            ((Callback<ImagenProducto>) inv.getArgument(5)).onExito(
                    new ImagenProducto("img2", "uuid-prod", "uuid-vendedor/2.jpg", 0));
            return null;
        }).when(remoto).subirImagen(eq(ID_VENDEDOR), eq("uuid-prod"), any(), any(),
                anyInt(), any());

        AtomicReference<String> estado = new AtomicReference<>();
        repositorio.actualizar("Ferretería", existente,
                Collections.singletonList(new ImagenSubida(new byte[]{4, 5}, "image/jpeg")),
                new Callback<Void>() {
                    @Override
                    public void onExito(Void dato) {
                        estado.set("ok");
                    }

                    @Override
                    public void onError(String mensaje) {
                        estado.set(mensaje);
                    }
                });

        assertEquals("ok", estado.get());
        verify(remoto).eliminarImagenesProducto(eq("uuid-prod"), any());
        verify(remoto).subirImagen(eq(ID_VENDEDOR), eq("uuid-prod"), any(), eq("image/jpeg"),
                eq(0), any());
    }

    /** Eliminar propaga los errores devueltos por RLS o red. */
    @Test
    @SuppressWarnings("unchecked")
    public void eliminarPropagaError() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onError("RLS rechazó la eliminación");
            return null;
        }).when(remoto).eliminarPublicacion(eq("uuid-pub"), any());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.eliminar("uuid-pub", new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertEquals("RLS rechazó la eliminación", error.get());
    }
}
