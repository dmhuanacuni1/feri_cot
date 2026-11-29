package com.umsa.cotizador.app.model;

/** Ítem de la lista de deseos (reemplaza al carrito: no hay pedidos ni pagos). */
public final class ItemDeseo {
    private final String idPublicacion;
    private final String nombreProducto;
    private final String nombreNegocio;
    private final double precio;
    private int cantidad;

    public ItemDeseo(String idPublicacion, String nombreProducto, String nombreNegocio,
                     double precio, int cantidad) {
        this.idPublicacion = idPublicacion;
        this.nombreProducto = nombreProducto;
        this.nombreNegocio = nombreNegocio;
        this.precio = precio;
        this.cantidad = cantidad;
    }

    public String getIdPublicacion() { return idPublicacion; }
    public String getNombreProducto() { return nombreProducto; }
    public String getNombreNegocio() { return nombreNegocio; }
    public double getPrecio() { return precio; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = Math.max(1, Math.min(cantidad, 99)); }
    public double getSubtotal() { return precio * cantidad; }
}
