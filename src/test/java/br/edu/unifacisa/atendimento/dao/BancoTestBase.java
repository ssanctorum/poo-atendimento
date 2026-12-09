package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Base dos testes que usam o MySQL. Cada teste cria os próprios dados (com e-mail e CPF únicos)
 * e apaga tudo no fim, então não depende da ordem de execução nem do dados.sql.
 */
public abstract class BancoTestBase {
    protected final UsuarioDAO usuarios = new UsuarioDAO();
    protected final ConsultaDAO consultas = new ConsultaDAO();
    private final List<Integer> consultasCriadas = new ArrayList<>();
    private final List<Integer> usuariosCriados = new ArrayList<>();

    @BeforeEach
    void verificarBanco() {
        boolean ok;
        try (Connection con = ConexaoBD.getConnection()) {
            ok = true;
        } catch (SQLException e) {
            ok = false;
        }
        assumeTrue(ok, "MySQL indisponível: configure o db.properties e suba o banco.");
    }

    @AfterEach
    void limparDados() {
        consultasCriadas.forEach(this::apagarConsulta);
        usuariosCriados.forEach(id -> {
            try {
                usuarios.excluir(id);
            } catch (RuntimeException e) {
                // já apagado pelo próprio teste
            }
        });
    }

    private void apagarConsulta(int id) {
        try {
            consultas.excluir(id);
        } catch (RuntimeException e) {
            // já apagada pelo próprio teste
        }
    }

    protected Medico novoMedico() {
        return (Medico) registrar(new Medico("Médico Teste", unico() + "@teste.com", "123456", "CRM-T", "Clínica"));
    }

    protected Paciente novoPaciente() {
        String cpf = String.format("%011d", Math.abs(System.nanoTime()) % 100_000_000_000L);
        return (Paciente) registrar(new Paciente("Paciente Teste", unico() + "@teste.com", "123456", cpf, "83999990000"));
    }

    protected br.edu.unifacisa.atendimento.model.Usuario registrar(br.edu.unifacisa.atendimento.model.Usuario u) {
        usuarios.inserir(u);
        usuariosCriados.add(0, u.getId()); // apagados na ordem inversa da criação
        return u;
    }

    protected void lembrarConsulta(int id) {
        consultasCriadas.add(id);
    }

    protected static String unico() {
        return "teste-" + UUID.randomUUID();
    }
}
