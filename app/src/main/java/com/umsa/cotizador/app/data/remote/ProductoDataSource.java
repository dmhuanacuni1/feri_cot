package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Publicacion;

import java.util.List;

/** Acceso remoto a categorías, productos, imágenes y publicaciones del vendedor (R12–R17). */
public interface ProductoDataSource {
    /** Lista las categorías disponibles en el catálogo. */
    void listarCategorias(Callback<List<Categoria>> callback);

    /** Busca una categoría por nombre o la crea si no existe. */
    void obtenerOCrearCategoria(String nombre, Callback<Categoria> callback);

    /** Lista todas las publicaciones pertenecientes a un negocio. */
    void listarPublicacionesDeNegocio(String idNegocio, Callback<List<Publicacion>> callback);

    /** Crea de forma atómica el producto y su publicación para el negocio indicado. */
    void crearPublicacion(String idNegocio, Publicacion publicacion,
                          Callback<Publicacion> callback);

    /** Actualiza los datos del producto y de su publicación. */
    void actualizarPublicacion(Publicacion publicacion, Callback<Void> callback);

    /** Elimina una publicación propia; RLS verifica la propiedad del negocio. */
    void eliminarPublicacion(String idPublicacion, Callback<Void> callback);

    /** Sube una foto al bucket productos y registra su fila en imagenes_producto. */
    void subirImagen(String idUsuario, String idProducto, byte[] bytes, String mime, int orden,
                     Callback<ImagenProducto> callback);

    /** Elimina los registros de imágenes de un producto antes de reemplazarlos. */
    void eliminarImagenesProducto(String idProducto, Callback<Void> callback);
}
