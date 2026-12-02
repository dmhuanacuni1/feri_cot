package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.ProductoRepository;

/** Fábrica que inyecta ProductoRepository en ProductoViewModel. */
public final class ProductoViewModelFactory implements ViewModelProvider.Factory {
    private final ProductoRepository repositorio;

    /** Crea la fábrica con el repositorio ya construido. */
    public ProductoViewModelFactory(ProductoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (ProductoViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new ProductoViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
