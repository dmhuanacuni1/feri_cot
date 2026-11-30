package com.umsa.cotizador.app.model;

/** Comentario del comprador autenticado sobre precio, existencia o veracidad. */
public final class Comentario {
    private final String texto;
    private final String tipo;
    private final String fecha;

    public Comentario(String texto, String tipo, String fecha) {
        this.texto = texto;
        this.tipo = tipo;
        this.fecha = fecha;
    }

    public String getTexto() { return texto; }
    public String getTipo() { return tipo; }
    public String getFecha() { return fecha; }
}
