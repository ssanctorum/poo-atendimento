package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Perfil;
import br.edu.unifacisa.atendimento.model.Secretaria;
import br.edu.unifacisa.atendimento.model.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioDAO implements Dao<Usuario> {

    private static final String COLUNAS =
            "id, nome, email, senha, perfil, crm, especialidade, cpf, telefone, criado_em";
    private static final int ER_DUP_ENTRY = 1062;
    private static final int ER_ROW_IS_REFERENCED = 1451;

    // RN07: a senha vira hash BCrypt (custo 10) antes de gravar.
    // shortcut: um texto que já parece hash BCrypt não é refeito, para o atualizar() não
    // fazer hash do hash; vale enquanto ninguém usar uma senha nesse formato.
    private static String comHash(String senha) {
        return senha.matches("\\$2[aby]\\$\\d{2}\\$.{53}") ? senha : BCrypt.hashpw(senha, BCrypt.gensalt(10));
    }

    @Override
    public Usuario inserir(Usuario u) {
        String hash = comHash(u.getSenha());
        String sql = "INSERT INTO usuarios (nome, email, senha, perfil, crm, especialidade, cpf, telefone) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ConexaoBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, u, hash);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                chaves.next();
                u.setId(chaves.getInt(1));
            }
            u.setSenha(hash);
            return u;
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao cadastrar o usuário.");
        }
    }

    @Override
    public void atualizar(Usuario u) {
        String hash = comHash(u.getSenha());
        String sql = "UPDATE usuarios SET nome = ?, email = ?, senha = ?, perfil = ?, crm = ?, "
                + "especialidade = ?, cpf = ?, telefone = ? WHERE id = ?";
        try (Connection con = ConexaoBD.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            preencher(ps, u, hash);
            ps.setInt(9, u.getId());
            if (ps.executeUpdate() == 0) {
                throw new RegraNegocioException("Usuário não encontrado.");
            }
            u.setSenha(hash);
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao atualizar o usuário.");
        }
    }

    @Override
    public void excluir(int id) {
        try (Connection con = ConexaoBD.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM usuarios WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new RegraNegocioException("Usuário não encontrado.");
            }
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao excluir o usuário.");
        }
    }

    @Override
    public Optional<Usuario> buscarPorId(int id) {
        return buscarUm("SELECT " + COLUNAS + " FROM usuarios WHERE id = ?", id);
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        return buscarUm("SELECT " + COLUNAS + " FROM usuarios WHERE email = ?",
                email == null ? "" : email.trim().toLowerCase());
    }

    @Override
    public List<Usuario> listarTodos() {
        List<Usuario> lista = new ArrayList<>();
        try (Connection con = ConexaoBD.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT " + COLUNAS + " FROM usuarios ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao listar os usuários.");
        }
    }

    private Optional<Usuario> buscarUm(String sql, Object parametro) {
        try (Connection con = ConexaoBD.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw traduzir(e, "Erro ao buscar o usuário.");
        }
    }

    private void preencher(PreparedStatement ps, Usuario u, String hash) throws SQLException {
        ps.setString(1, u.getNome());
        ps.setString(2, u.getEmail());
        ps.setString(3, hash);
        ps.setString(4, u.getPerfil().getValorBanco());
        // colunas de médico e de paciente ficam NULL nos outros perfis
        ps.setString(5, u instanceof Medico m ? m.getCrm() : null);
        ps.setString(6, u instanceof Medico m ? m.getEspecialidade() : null);
        ps.setString(7, u instanceof Paciente p ? p.getCpf() : null);
        ps.setString(8, u instanceof Paciente p ? p.getTelefone() : null);
    }

    // Mapeamento objeto-relacional: a coluna perfil decide a subclasse.
    static Usuario mapear(ResultSet rs) throws SQLException {
        String nome = rs.getString("nome");
        String email = rs.getString("email");
        String senha = rs.getString("senha");
        Usuario u = switch (Perfil.deTexto(rs.getString("perfil"))) {
            case MEDICO -> new Medico(nome, email, senha, rs.getString("crm"), rs.getString("especialidade"));
            case SECRETARIA -> new Secretaria(nome, email, senha);
            case PACIENTE -> new Paciente(nome, email, senha, rs.getString("cpf"), rs.getString("telefone"));
        };
        u.setId(rs.getInt("id"));
        u.setCriadoEm(rs.getTimestamp("criado_em").toLocalDateTime());
        return u;
    }

    // RN08: violação de regra vira RegraNegocioException; o resto vira PersistenciaException (sem SQL).
    private RuntimeException traduzir(SQLException e, String mensagem) {
        if (e.getErrorCode() == ER_DUP_ENTRY) {
            String m = String.valueOf(e.getMessage());
            return new RegraNegocioException(m.contains("cpf") ? "CPF já cadastrado." : "E-mail já cadastrado.");
        }
        if (e.getErrorCode() == ER_ROW_IS_REFERENCED) {
            return new RegraNegocioException("Este usuário tem consultas e não pode ser excluído.");
        }
        return new PersistenciaException(mensagem, e);
    }
}
