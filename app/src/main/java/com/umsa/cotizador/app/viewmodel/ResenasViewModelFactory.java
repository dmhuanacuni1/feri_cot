package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.ResenasRepository;

/** Crea {@link ResenasViewModel} con su repositorio inyectado. */
public final class ResenasViewModelFactory implements ViewModelProvider.Factory {
    private final ResenasRepository repositorio;

    /** Recibe el repositorio requerido para instanciar el ViewModel. */
    public ResenasViewModelFactory(ResenasRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(ResenasViewModel.class)) {
            return (T) new ResenasViewModel(repositorio);
        }
        throw new IllegalArgumentException("ViewModel desconocido: " + modelClass.getName());
    }
}
