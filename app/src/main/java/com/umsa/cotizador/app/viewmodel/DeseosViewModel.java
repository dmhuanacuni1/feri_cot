package com.umsa.cotizador.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ProveedorRepositorio;
import com.umsa.cotizador.app.data.RepositorioCatalogo;
import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.model.Publicacion;

import java.util.ArrayList;
import java.util.List;

/** Lista de deseos: cantidades, subtotales y total estimado (sin carrito ni checkout). */
public final class DeseosViewModel extends AndroidViewModel {
    private final RepositorioCatalogo repositorio;
    private final MutableLiveData<List<ItemDeseo>> items = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> aviso = new MutableLiveData<>("");
    private final LiveData<Double> total;

    public DeseosViewModel(@NonNull Application application) {
        super(application);
        repositorio = ProveedorRepositorio.catalogo(application);
        items.setValue(repositorio.leerListaDeseos());
        total = Transformations.map(items, lista -> {
            double suma = 0;
            if (lista != null) {
                for (ItemDeseo i : lista) suma += i.getSubtotal();
            }
            return suma;
        });
        // Si hay sesión, se fusiona la lista guardada como invitado con la de Supabase.
        repositorio.cargarListaDeseos(new Callback<List<ItemDeseo>>() {
            @Override
            public void onExito(List<ItemDeseo> dato) {
                if (dato != null) items.setValue(dato);
            }

            @Override
            public void onError(String mensaje) {
                aviso.setValue("Lista local disponible. No se pudo sincronizar: " + mensaje);
            }
        });
    }

    public LiveData<List<ItemDeseo>> getItems() { return items; }
    public LiveData<Double> getTotal() { return total; }
    public LiveData<String> getAviso() { return aviso; }

    public void agregar(Publicacion publicacion) {
        List<ItemDeseo> copia = new ArrayList<>(items.getValue() == null ? new ArrayList<>() : items.getValue());
        for (ItemDeseo item : copia) {
            if (item.getIdPublicacion().equals(publicacion.getId())) {
                item.setCantidad(item.getCantidad() + 1);
                persistir(copia);
                return;
            }
        }
        copia.add(new ItemDeseo(publicacion.getId(), publicacion.getNombreProducto(),
                publicacion.getNombreNegocio(), publicacion.getPrecio(), 1));
        persistir(copia);
    }

    public void cambiarCantidad(String idPublicacion, int delta) {
        List<ItemDeseo> copia = new ArrayList<>(items.getValue() == null ? new ArrayList<>() : items.getValue());
        for (ItemDeseo item : copia) {
            if (item.getIdPublicacion().equals(idPublicacion)) {
                item.setCantidad(item.getCantidad() + delta);
                break;
            }
        }
        persistir(copia);
    }

    public void eliminar(String idPublicacion) {
        List<ItemDeseo> copia = new ArrayList<>();
        if (items.getValue() != null) {
            for (ItemDeseo item : items.getValue()) {
                if (!item.getIdPublicacion().equals(idPublicacion)) copia.add(item);
            }
        }
        persistir(copia);
    }

    public void limpiar() {
        persistir(new ArrayList<>());
    }

    private void persistir(List<ItemDeseo> lista) {
        items.setValue(lista);
        repositorio.guardarListaDeseos(lista, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                aviso.setValue("");
            }

            @Override
            public void onError(String mensaje) {
                aviso.setValue("Guardado en el dispositivo. No se pudo sincronizar: " + mensaje);
            }
        });
    }
}
