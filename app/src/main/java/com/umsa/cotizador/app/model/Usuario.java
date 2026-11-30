package com.umsa.cotizador.app.model;

/** Fila de public.usuarios vinculada al sub de Auth0. */
public final class Usuario {
    private final String id;
    private final String sub;
    private final String correo;
    private final String rol;

    public Usuario(String id, String sub, String correo, String rol) {
        this.id = id;
        this.sub = sub;
        this.correo = correo;
        this.rol = rol;
    }

    public String getId() { return id; }
    public String getSub() { return sub; }
    public String getCorreo() { return correo; }
    public String getRol() { return rol; }
}
