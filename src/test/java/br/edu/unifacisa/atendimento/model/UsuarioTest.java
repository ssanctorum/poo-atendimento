package br.edu.unifacisa.atendimento.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** RN01: validação de usuário feita nos setters (encapsulamento). */
class UsuarioTest {

    @Test
    void emailFicaEmMinusculas() {
        assertEquals("ana@clinica.com", new Secretaria("Ana", "  ANA@Clinica.com ", "123456").getEmail());
    }

    @Test
    void senhaCurtaNomeVazioEEmailInvalidoSaoRecusados() {
        assertThrows(IllegalArgumentException.class, () -> new Secretaria("Ana", "ana@clinica.com", "123"));
        assertThrows(IllegalArgumentException.class, () -> new Secretaria(" ", "ana@clinica.com", "123456"));
        assertThrows(IllegalArgumentException.class, () -> new Secretaria("Ana", "ana.clinica.com", "123456"));
    }

    @Test
    void cpfPrecisaTerOnzeDigitos() {
        assertThrows(IllegalArgumentException.class, () -> new Paciente("João", "j@x.com", "123456", "123", null));
    }

    @Test
    void cadaSubclasseDevolveSeuPerfil() {
        assertEquals(Perfil.MEDICO, new Medico("M", "m@x.com", "123456", "1", "c").getPerfil());
        assertEquals(Perfil.SECRETARIA, new Secretaria("S", "s@x.com", "123456").getPerfil());
        assertEquals(Perfil.PACIENTE, new Paciente("P", "p@x.com", "123456", "11111111111", null).getPerfil());
    }
}
