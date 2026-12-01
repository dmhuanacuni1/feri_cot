package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.ImagenSubida;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.remote.ProductoDataSource;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio del catálogo de productos del vendedor con inyección por constructor.
 * Valida reglas de dominio en segundo plano y entrega resultados en el hilo principal.
 */
public final class ProductoRepositoryImpl implements ProductoRepository {
    private static final String SIN_ID = "Primero sincroniza tu cuenta; vuelve a iniciar sesión.";
    private static final String SIN_PERMISO = "Solo un vendedor puede gestionar productos.";

    private final ProductoDataSource remoto;
    private final SesionStore sesion;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public ProductoRepositoryImpl(ProductoDataSource remoto, SesionStore sesion,
                                  ExecutorService executor, MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.sesion = sesion;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void listarCategorias(Callback<List<Categoria>> callback) {
        executor.execute(() -> remoto.listarCategorias(new Callback<List<Categoria>>() {
            @Override
            public void onExito(List<Categoria> dato) {
                dispatcher.ejecutar(() -> callback.onExito(dato));
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public void listarPorNegocio(String idNegocio, Callback<List<Publicacion>> callback) {
        if (!Validaciones.noVacio(idNegocio)) {
            fallar(callback, "Selecciona un negocio para ver sus productos.");
            return;
        }
        executor.execute(() -> remoto.listarPublicacionesDeNegocio(idNegocio,
                new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> dato) {
                        dispatcher.ejecutar(() -> callback.onExito(dato));
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(callback, mensaje);
                    }
                }));
    }

    @Override
    public void crear(String idNegocio, String nombreCategoria, Publicacion publicacion,
                      List<ImagenSubida> imagenes, Callback<Publicacion> callback) {
        List<ImagenSubida> listaImagenes = imagenes == null ? Collections.emptyList() : imagenes;
        String errorValidacion = preparar(idNegocio, publicacion, listaImagenes);
        if (errorValidacion != null) {
            fallar(callback, errorValidacion);
            return;
        }
        String idUsuario = sesion.idUsuario();
        if (!Validaciones.noVacio(idUsuario)) {
            fallar(callback, SIN_ID);
            return;
        }
        executor.execute(() -> remoto.obtenerOCrearCategoria(
                nombreCategoria == null ? "" : nombreCategoria.trim(),
                new Callback<Categoria>() {
                    @Override
                    public void onExito(Categoria categoria) {
                        Publicacion lista = conCategoria(idNegocio, publicacion, categoria);
                        crearConFotos(idNegocio, idUsuario, lista, listaImagenes, callback);
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(callback, mensaje);
                    }
                }));
    }

    @Override
    public void actualizar(String nombreCategoria, Publicacion publicacion,
                           List<ImagenSubida> nuevasImagenes, Callback<Void> callback) {
        List<ImagenSubida> listaImagenes = nuevasImagenes == null
                ? Collections.emptyList() : nuevasImagenes;
        if (publicacion == null || !Validaciones.noVacio(publicacion.getId())
                || !Validaciones.noVacio(publicacion.getProducto().getId())) {
            fallar(callback, "No se identificó la publicación a editar.");
            return;
        }
        String errorValidacion = preparar(publicacion.getIdNegocio(), publicacion, listaImagenes);
        if (errorValidacion != null) {
            fallar(callback, errorValidacion);
            return;
        }
        String idUsuario = sesion.idUsuario();
        if (!listaImagenes.isEmpty() && !Validaciones.noVacio(idUsuario)) {
            fallar(callback, SIN_ID);
            return;
        }
        executor.execute(() -> remoto.obtenerOCrearCategoria(
                nombreCategoria == null ? "" : nombreCategoria.trim(),
                new Callback<Categoria>() {
                    @Override
                    public void onExito(Categoria categoria) {
                        Publicacion actualizada = conCategoria(
                                publicacion.getIdNegocio(), publicacion, categoria);
                        actualizarConFotos(idUsuario, actualizada, listaImagenes, callback);
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(callback, mensaje);
                    }
                }));
    }

    @Override
    public void eliminar(String idPublicacion, Callback<Void> callback) {
        if (!puedeGestionar()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        if (!Validaciones.noVacio(idPublicacion)) {
            fallar(callback, "No se indicó la publicación a eliminar.");
            return;
        }
        executor.execute(() -> remoto.eliminarPublicacion(idPublicacion, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                dispatcher.ejecutar(() -> callback.onExito(null));
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public boolean puedeGestionar() {
        if (!sesion.haySesion()) {
            return false;
        }
        CredencialesAuth0 credenciales = sesion.credenciales();
        return credenciales != null && Rol.VENDEDOR.equals(credenciales.getRolClaim());
    }

    /** Ejecuta la creación del producto/publicación y luego sube sus imágenes si existen. */
    private void crearConFotos(String idNegocio, String idUsuario, Publicacion publicacion,
                               List<ImagenSubida> imagenes, Callback<Publicacion> callback) {
        remoto.crearPublicacion(idNegocio, publicacion, new Callback<Publicacion>() {
            @Override
            public void onExito(Publicacion creada) {
                if (imagenes.isEmpty()) {
                    dispatcher.ejecutar(() -> callback.onExito(creada));
                    return;
                }
                List<ImagenProducto> subidas = new ArrayList<>();
                subirSecuencial(idUsuario, creada.getProducto().getId(), imagenes, 0, subidas,
                        new Callback<List<ImagenProducto>>() {
                            @Override
                            public void onExito(List<ImagenProducto> dato) {
                                Publicacion completa = new Publicacion(
                                        creada.getId(),
                                        creada.getIdNegocio(),
                                        creada.getNombreNegocio(),
                                        creada.getProducto(),
                                        creada.getPrecio(),
                                        creada.getStock(),
                                        creada.getEstado(),
                                        creada.isVerificado(),
                                        creada.getActualizadoEn(),
                                        dato);
                                dispatcher.ejecutar(() -> callback.onExito(completa));
                            }

                            @Override
                            public void onError(String mensaje) {
                                fallar(callback, mensaje);
                            }
                        });
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        });
    }

    /** Actualiza el producto/publicación y reemplaza fotos solo si el usuario eligió nuevas. */
    private void actualizarConFotos(String idUsuario, Publicacion publicacion,
                                    List<ImagenSubida> nuevasImagenes, Callback<Void> callback) {
        remoto.actualizarPublicacion(publicacion, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                if (nuevasImagenes.isEmpty()) {
                    dispatcher.ejecutar(() -> callback.onExito(null));
                    return;
                }
                String idProducto = publicacion.getProducto().getId();
                remoto.eliminarImagenesProducto(idProducto, new Callback<Void>() {
                    @Override
                    public void onExito(Void ignorado) {
                        subirSecuencial(idUsuario, idProducto, nuevasImagenes, 0,
                                new ArrayList<>(), new Callback<List<ImagenProducto>>() {
                                    @Override
                                    public void onExito(List<ImagenProducto> subidas) {
                                        dispatcher.ejecutar(() -> callback.onExito(null));
                                    }

                                    @Override
                                    public void onError(String mensaje) {
                                        fallar(callback, mensaje);
                                    }
                                });
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(callback, mensaje);
                    }
                });
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        });
    }

    /** Sube las fotos en orden para preservar la posición de portada. */
    private void subirSecuencial(String idUsuario, String idProducto, List<ImagenSubida> imagenes,
                                 int indice, List<ImagenProducto> acumuladas,
                                 Callback<List<ImagenProducto>> callback) {
        if (indice >= imagenes.size()) {
            callback.onExito(acumuladas);
            return;
        }
        ImagenSubida foto = imagenes.get(indice);
        remoto.subirImagen(idUsuario, idProducto, foto.getDatos(), foto.getMimeType(), indice,
                new Callback<ImagenProducto>() {
                    @Override
                    public void onExito(ImagenProducto dato) {
                        acumuladas.add(dato);
                        subirSecuencial(idUsuario, idProducto, imagenes, indice + 1,
                                acumuladas, callback);
                    }

                    @Override
                    public void onError(String mensaje) {
                        callback.onError(mensaje);
                    }
                });
    }

    /** Construye una copia de la publicación con la categoría resuelta. */
    private Publicacion conCategoria(String idNegocio, Publicacion origen, Categoria categoria) {
        Producto base = origen.getProducto();
        String idCat = categoria == null || categoria.getId().isEmpty() ? null : categoria.getId();
        String nomCat = categoria == null ? "" : categoria.getNombre();
        Producto actualizado = new Producto(
                base.getId(),
                idCat,
                nomCat,
                base.getNombre(),
                base.getDescripcion(),
                base.getEspecificaciones(),
                base.getEstado(),
                base.getCreadoEn());
        return new Publicacion(
                origen.getId(),
                idNegocio,
                origen.getNombreNegocio(),
                actualizado,
                origen.getPrecio(),
                origen.getStock(),
                origen.getEstado(),
                origen.isVerificado(),
                origen.getActualizadoEn(),
                origen.getImagenes());
    }

    /** Devuelve un mensaje de error o null cuando la publicación es válida. */
    private String preparar(String idNegocio, Publicacion publicacion,
                            List<ImagenSubida> imagenes) {
        if (!puedeGestionar()) {
            return SIN_PERMISO;
        }
        if (!Validaciones.noVacio(idNegocio)) {
            return "No se indicó el negocio de la publicación.";
        }
        if (publicacion == null) {
            return "No se recibieron datos de la publicación.";
        }
        if (!Validaciones.noVacio(publicacion.getProducto().getNombre())) {
            return "El nombre del producto es obligatorio.";
        }
        if (!Validaciones.precioValido(publicacion.getPrecio())) {
            return "El precio debe ser mayor o igual a cero.";
        }
        if (!Validaciones.stockValido(publicacion.getStock())) {
            return "El stock debe ser mayor o igual a cero.";
        }
        if (!Publicacion.estadoValido(publicacion.getEstado())) {
            return "El estado de la publicación no es válido.";
        }
        for (ImagenSubida foto : imagenes) {
            if (foto == null || !Validaciones.imagenValida(foto.getDatos())) {
                return "Cada foto debe tener contenido y pesar como máximo 5 MB.";
            }
        }
        return null;
    }

    /** Publica errores en el hilo principal sin importar el origen del callback. */
    private <T> void fallar(Callback<T> callback, String mensaje) {
        dispatcher.ejecutar(() -> callback.onError(mensaje));
    }
}
