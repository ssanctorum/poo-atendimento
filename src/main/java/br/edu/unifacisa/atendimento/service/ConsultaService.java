package br.edu.unifacisa.atendimento.service;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;

import java.time.LocalDateTime;

/** Valida as regras de negócio (RN03 a RN06) antes de chamar o DAO. */
public class ConsultaService {
    private final ConsultaDAO dao;

    public ConsultaService(ConsultaDAO dao) {
        this.dao = dao;
    }

    public Consulta agendar(Paciente paciente, Medico medico, LocalDateTime dataHora) {
        Consulta consulta = new Consulta(paciente, medico, dataHora);
        if (!dataHora.isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("O agendamento só é permitido em data e hora futuras.");
        }
        // RN04: o UNIQUE do banco vale para qualquer status, então a checagem também.
        boolean ocupado = dao.listarPorMedico(medico.getId()).stream()
                .anyMatch(c -> c.getDataHora().equals(dataHora));
        if (ocupado) {
            throw new RegraNegocioException("O médico já tem uma consulta neste horário.");
        }
        return dao.inserir(consulta);
    }

    public Consulta cancelar(int consultaId) {
        Consulta consulta = buscar(consultaId);
        consulta.cancelar();
        dao.atualizar(consulta);
        return consulta;
    }

    public Consulta registrarAtendimento(int consultaId, Medico medico, String observacoes) {
        Consulta consulta = buscar(consultaId);
        consulta.registrarAtendimento(medico, observacoes);
        dao.atualizar(consulta);
        return consulta;
    }

    private Consulta buscar(int id) {
        return dao.buscarPorId(id).orElseThrow(() -> new RegraNegocioException("Consulta não encontrada."));
    }
}
