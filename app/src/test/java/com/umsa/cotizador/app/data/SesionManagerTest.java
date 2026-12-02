package com.umsa.cotizador.app.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Evita enviar a Supabase un ID token vencido o emitido en el futuro (PGRST303). */
public class SesionManagerTest {
    private static final long AHORA = 1_800_000_000L;

    private static String jwt(long exp, long iat) {
        String cabecera = base64("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
        String cuerpo = base64("{\"sub\":\"auth0|demo\",\"exp\":" + exp + ",\"iat\":" + iat + "}");
        return cabecera + "." + cuerpo + ".firma";
    }

    private static String base64(String texto) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void aceptaTokenVigente() {
        assertTrue(SesionManager.tokenVigente(jwt(AHORA + 3600, AHORA - 60), AHORA));
    }

    @Test
    public void rechazaTokenExpirado() {
        assertFalse(SesionManager.tokenVigente(jwt(AHORA - 10, AHORA - 3700), AHORA));
    }

    @Test
    public void rechazaTokenEmitidoEnElFuturo() {
        assertFalse(SesionManager.tokenVigente(jwt(AHORA + 3600, AHORA + 600), AHORA));
    }

    @Test
    public void rechazaTokenSinExp() {
        String cabecera = base64("{\"alg\":\"none\"}");
        String cuerpo = base64("{\"sub\":\"auth0|demo\",\"iat\":" + (AHORA - 60) + "}");
        assertFalse(SesionManager.tokenVigente(cabecera + "." + cuerpo + ".x", AHORA));
    }

    @Test
    public void rechazaTokenMalformado() {
        assertFalse(SesionManager.tokenVigente("no-es-un-jwt", AHORA));
        assertFalse(SesionManager.tokenVigente("", AHORA));
        assertFalse(SesionManager.tokenVigente(null, AHORA));
    }
}
