package com.umsa.cotizador.app.util;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CaracteristicasTest {
    @Test
    public void convierteLineasAJsonbYVuelveATexto() {
        JSONObject json = Caracteristicas.desdeTexto("Potencia: 800W\nMarca: Bosch\n\n");
        assertEquals("Potencia: 800W · Marca: Bosch", Caracteristicas.aTexto(json));
    }

    @Test
    public void conservaCaracteristicasGuardadasComoClaveValor() throws Exception {
        JSONObject json = new JSONObject("{\"Voltaje\":\"220V\",\"Peso\":\"1.5 kg\"}");
        String texto = Caracteristicas.aTexto(json);
        assertEquals(true, texto.contains("Voltaje: 220V"));
        assertEquals(true, texto.contains("Peso: 1.5 kg"));
    }

    @Test
    public void textoVacioProduceListaVacia() {
        assertEquals("", Caracteristicas.aTexto(Caracteristicas.desdeTexto("   ")));
    }
}
