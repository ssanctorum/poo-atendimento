package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.StatusConsulta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ConsultaDAO implements Dao<Consulta> {

    // RF03/RF07: o JOIN traz paciente e médico para montar os objetos da consulta.
    private static final String SELECT = """
            SELECT c.id, c.data_hora, c.status, c.observacoes,
                   p.id AS p_id, p.nome AS p_nome, p.email AS p_email, p.senha AS p_senha,
                   p.cpf AS p_cpf, p.telefone AS p_telefone, p.criado_em AS p_criado_em,
                   m.id AS m_id, m.nome AS m_nome, m.email AS m_email, m.senha AS m_senha,
                   m.crm AS m_crm, m.especialidade AS m_especialidade, m.criado_em AS m_criado_em
              FROM consultas c
              JOIN usuarios p ON p.id = c.paciente_id
              JOIN usuarios m ON m.id = c.medico_id""";
    private static final int ER_DUP_ENTRY = 1062;
    private static final int ER_NO_REFERENCED_ROW = 1452;

    @Override
    public Consulta inserir(Consulta c) {
        String sql = "INSERT INTO consultas (paciente_id, medico_id, data_hora, status, observacoes) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = ConexaoBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, c);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                chaves.next();
                c.setId(chaves.getInt(1));
            }
            return c;
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao cadastrar a consulta.");
        }
    }

    @Override
    public void atualizar(Consulta c) {
        String sql = "UPDATE consultas SET paciente_id = ?, medico_id = ?, data_hora = ?, status = ?, "
                + "observacoes = ? WHERE id = ?";
        try (Connection con = ConexaoBD.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            preencher(ps, c);
            ps.setInt(6, c.getId());
            if (ps.executeUpdate() == 0) {
                throw new RegraNegocioException("Consulta não encontrada.");
            }
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao atualizar a consulta.");
        }
    }

    @Override
    public void excluir(int id) {
        try (Connection con = ConexaoBD.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM consultas WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new RegraNegocioException("Consulta não encontrada.");
            }
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao excluir a consulta.");
        }
    }

    @Override
    public Optional<Consulta> buscarPorId(int id) {
        return listar("WHERE c.id = ?", id).stream().findFirst();
    }

    @Override
    public List<Consulta> listarTodos() {
        return listar("");
    }

    public List<Consulta> listarPorMedico(int medicoId) {
        return listar("WHERE c.medico_id = ?", medicoId);
    }

    public List<Consulta> listarPorPaciente(int pacienteId) {
        return listar("WHERE c.paciente_id = ?", pacienteId);
    }

    public List<Consulta> listarPorData(LocalDate data) {
        return listar("WHERE c.data_hora >= ? AND c.data_hora < ?",
                Timestamp.valueOf(data.atStartOfDay()), Timestamp.valueOf(data.plusDays(1).atStartOfDay()));
    }

    // "filtro" vem sempre de um texto fixo acima; os valores entram como parâmetros (RNF01).
    private List<Consulta> listar(String filtro, Object... parametros) {
        List<Consulta> lista = new ArrayList<>();
        try (Connection con = ConexaoBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " " + filtro + " ORDER BY c.data_hora")) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao consultar as consultas.");
        }
    }

    private void preencher(PreparedStatement ps, Consulta c) throws SQLException {
        if (c.getPaciente().getId() == 0 || c.getMedico().getId() == 0) {
            throw new RegraNegocioException("Paciente e médico precisam estar cadastrados.");
        }
        ps.setInt(1, c.getPaciente().getId());
        ps.setInt(2, c.getMedico().getId());
        ps.setTimestamp(3, Timestamp.valueOf(c.getDataHora()));
        ps.setString(4, c.getStatus().getValorBanco());
        ps.setString(5, c.getObservacoes());
    }

    private static Consulta mapear(ResultSet rs) throws SQLException {
        Paciente p = new Paciente(rs.getString("p_nome"), rs.getString("p_email"), rs.getString("p_senha"),
                rs.getString("p_cpf"), rs.getString("p_telefone"));
        p.setId(rs.getInt("p_id"));
        p.setCriadoEm(rs.getTimestamp("p_criado_em").toLocalDateTime());

        Medico m = new Medico(rs.getString("m_nome"), rs.getString("m_email"), rs.getString("m_senha"),
                rs.getString("m_crm"), rs.getString("m_especialidade"));
        m.setId(rs.getInt("m_id"));
        m.setCriadoEm(rs.getTimestamp("m_criado_em").toLocalDateTime());

        Consulta c = new Consulta(p, m, rs.getTimestamp("data_hora").toLocalDateTime());
        c.setId(rs.getInt("id"));
        c.setStatus(StatusConsulta.deTexto(rs.getString("status")));
        c.setObservacoes(rs.getString("observacoes"));
        return c;
    }

    // RN04: o UNIQUE(medico_id, data_hora) é a segunda barreira contra horário repetido.
    private RuntimeException traduzir(SQLException e, String mensagem) {
        if (e.getErrorCode() == ER_DUP_ENTRY) {
            return new RegraNegocioException("O médico já tem uma consulta neste horário.");
        }
        if (e.getErrorCode() == ER_NO_REFERENCED_ROW) {
            return new RegraNegocioException("Paciente ou médico não encontrado.");
        }
        return new PersistenciaException(mensagem, e);
    }
}
