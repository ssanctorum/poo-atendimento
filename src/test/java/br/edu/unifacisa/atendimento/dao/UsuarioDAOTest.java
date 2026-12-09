package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Secretaria;
import br.edu.unifacisa.atendimento.model.Usuario;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testa o UsuarioDAO contra o MySQL (RF05, RN07). */
class UsuarioDAOTest extends BancoTestBase {

    @Test
    void inserirGravaSenhaEmHashBcrypt() {
        Paciente p = novoPaciente();
        assertTrue(p.getId() > 0);

        Usuario salvo = usuarios.buscarPorId(p.getId()).orElseThrow();
        assertNotEquals("123456", salvo.getSenha());
        assertTrue(salvo.getSenha().startsWith("$2a$10$"));
        assertTrue(BCrypt.checkpw("123456", salvo.getSenha()));
    }

    @Test
    void buscarCriaASubclasseCertaConformeOPerfil() {
        Medico m = novoMedico();
        Paciente p = novoPaciente();
        Secretaria s = (Secretaria) registrar(new Secretaria("Secretária Teste", unico() + "@teste.com", "123456"));

        assertTrue(usuarios.buscarPorId(m.getId()).orElseThrow() instanceof Medico);
        assertTrue(usuarios.buscarPorId(p.getId()).orElseThrow() instanceof Paciente);
        assertTrue(usuarios.buscarPorId(s.getId()).orElseThrow() instanceof Secretaria);
        assertTrue(usuarios.buscarPorEmail(m.getEmail().toUpperCase()).isPresent());
    }

    @Test
    void emailRepetidoLancaRegraDeNegocio() {
        Paciente p = novoPaciente();
        Secretaria repetida = new Secretaria("Outra", p.getEmail(), "123456");
        assertThrows(RegraNegocioException.class, () -> usuarios.inserir(repetida));
    }

    @Test
    void atualizarMudaOsDadosEMantemAMesmaSenhaEmHash() {
        Paciente p = novoPaciente();
        String hashAntes = usuarios.buscarPorId(p.getId()).orElseThrow().getSenha();

        p.setNome("Nome Novo");
        usuarios.atualizar(p);

        Usuario depois = usuarios.buscarPorId(p.getId()).orElseThrow();
        assertEquals("Nome Novo", depois.getNome());
        assertEquals(hashAntes, depois.getSenha());
    }

    @Test
    void excluirRemoveOUsuarioEExcluirDeNovoLancaErro() {
        Paciente p = novoPaciente();
        usuarios.excluir(p.getId());

        assertFalse(usuarios.buscarPorId(p.getId()).isPresent());
        assertThrows(RegraNegocioException.class, () -> usuarios.excluir(p.getId()));
    }
}
