package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.ListaDeseosRepository;

/** Fábrica que inyecta ListaDeseosRepository en ListaDeseosViewModel. */
public final class ListaDeseosViewModelFactory implements ViewModelProvider.Factory {
    private final ListaDeseosRepository repositorio;

    /** Crea la fábrica con el repositorio ya construido. */
    public ListaDeseosViewModelFactory(ListaDeseosRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (ListaDeseosViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new ListaDeseosViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
