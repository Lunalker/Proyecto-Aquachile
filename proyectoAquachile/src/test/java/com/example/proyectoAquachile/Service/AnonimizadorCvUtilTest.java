package com.example.proyectoAquachile.Service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnonimizadorCvUtilTest {

    @Test
    void anonimizarTexto_eliminaDatosSensiblesYConservaEmpresa() {
        String texto = """
                Nombre completo: María José Muñoz
                RUT: 12.345.678-9
                Correo: maria.munoz@correo.cl
                Teléfono: +56 9 8765 4321
                Dirección: Av. Diego Portales 1234
                Edad: 32 años
                Experiencia en AquaChile S.A. como Jefa de Planta.
                """;

        String limpio = AnonimizadorCvUtil.anonimizarTexto(texto, "María José Muñoz");

        assertFalse(limpio.contains("12.345.678-9"));
        assertFalse(limpio.contains("maria.munoz@correo.cl"));
        assertFalse(limpio.contains("8765 4321"));
        assertFalse(limpio.contains("Diego Portales 1234"));
        assertFalse(limpio.contains("Muñoz"));
        assertTrue(limpio.contains("[RUT_OMITIDO]"));
        assertTrue(limpio.contains("[EMAIL_OMITIDO]"));
        assertTrue(limpio.contains("[TELEFONO_OMITIDO]"));
        assertTrue(limpio.contains("[CANDIDATO]"));
        assertTrue(limpio.contains("AquaChile S.A."));
    }

    @Test
    void anonimizarTexto_nuloOVacio_retornaVacio() {
        assertEquals("", AnonimizadorCvUtil.anonimizarTexto(null, "Juan"));
        assertEquals("", AnonimizadorCvUtil.anonimizarTexto("   ", null));
        assertTrue(AnonimizadorCvUtil.anonimizarObservaciones("RUT 9.876.543-2").contains("[RUT_OMITIDO]"));
    }
}