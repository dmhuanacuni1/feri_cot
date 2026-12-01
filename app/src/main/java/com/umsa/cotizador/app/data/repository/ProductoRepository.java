package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.ImagenSubida;
import com.umsa.cotizador.app.data.model.Publicacion;

import java.util.List;

/** Casos de uso del catálogo de productos y publicaciones del vendedor (R12–R17). */
public interface ProductoRepository {
    /** Obtiene las categorías registradas en el catálogo. */
    void listarCategorias(Callback<List<Categoria>> callback);

    /** Lista las publicaciones de un negocio propio del vendedor. */
    void listarPorNegocio(String idNegocio, Callback<List<Publicacion>> callback);

    /** Crea un producto, su publicación y sube sus fotos a Supabase Storage. */
    void crear(String idNegocio, String nombreCategoria, Publicacion publicacion,
               List<ImagenSubida> imagenes, Callback<Publicacion> callback);

    /** Edita un producto y su publicación; si hay fotos nuevas, reemplaza las anteriores. */
    void actualizar(String nombreCategoria, Publicacion publicacion,
                    List<ImagenSubida> nuevasImagenes, Callback<Void> callback);

    /** Elimina una publicación propia del vendedor. */
    void eliminar(String idPublicacion, Callback<Void> callback);

    /** true cuando el rol de la sesión permite gestionar productos y publicaciones. */
    boolean puedeGestionar();
}
