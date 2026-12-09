package br.edu.unifacisa.atendimento.service;

import br.edu.unifacisa.atendimento.dao.BancoTestBase;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.StatusConsulta;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testa o ConsultaService e o ConsultaDAO contra o MySQL (RF06, RF07, RN04). */
class ConsultaServiceTest extends BancoTestBase {
    private final ConsultaService service = new ConsultaService(consultas);

    private LocalDateTime futuro() {
        return LocalDateTime.now().plusDays(30).truncatedTo(ChronoUnit.MINUTES);
    }

    private Consulta agendar(Paciente p, Medico m, LocalDateTime quando) {
        Consulta c = service.agendar(p, m, quando);
        lembrarConsulta(c.getId());
        return c;
    }

    @Test
    void agendarGravaEListarTrazPacienteEMedicoComJoin() {
        Paciente p = novoPaciente();
        Medico m = novoMedico();
        LocalDateTime quando = futuro();
        Consulta c = agendar(p, m, quando);

        Consulta lida = consultas.listarPorMedico(m.getId()).get(0);
        assertEquals(c.getId(), lida.getId());
        assertEquals(StatusConsulta.AGENDADA, lida.getStatus());
        assertEquals(p.getNome(), lida.getPaciente().getNome());
        assertEquals(m.getCrm(), lida.getMedico().getCrm());
        assertEquals(quando, lida.getDataHora());
        assertEquals(1, consultas.listarPorPaciente(p.getId()).size());
        assertTrue(consultas.listarPorData(quando.toLocalDate()).stream().anyMatch(x -> x.getId() == c.getId()));
    }

    @Test
    void medicoNaoPodeTerDuasConsultasNoMesmoHorario() {
        Medico m = novoMedico();
        LocalDateTime quando = futuro();
        agendar(novoPaciente(), m, quando);

        Paciente outro = novoPaciente();
        assertThrows(RegraNegocioException.class, () -> service.agendar(outro, m, quando));
    }

    @Test
    void cancelarPersisteEConsultaCanceladaNaoMudaMais() {
        Consulta c = agendar(novoPaciente(), novoMedico(), futuro());

        service.cancelar(c.getId());
        assertEquals(StatusConsulta.CANCELADA, consultas.buscarPorId(c.getId()).orElseThrow().getStatus());
        assertThrows(RegraNegocioException.class, () -> service.cancelar(c.getId()));
    }

    @Test
    void somenteOMedicoDaConsultaRegistraOAtendimento() {
        Medico dono = novoMedico();
        Medico outro = novoMedico();
        Consulta c = agendar(novoPaciente(), dono, futuro());

        assertThrows(RegraNegocioException.class, () -> service.registrarAtendimento(c.getId(), outro, "obs"));
        assertThrows(RegraNegocioException.class, () -> service.registrarAtendimento(c.getId(), dono, " "));

        service.registrarAtendimento(c.getId(), dono, "Retorno em 30 dias.");
        Consulta lida = consultas.buscarPorId(c.getId()).orElseThrow();
        assertEquals(StatusConsulta.REALIZADA, lida.getStatus());
        assertEquals("Retorno em 30 dias.", lida.getObservacoes());
        assertThrows(RegraNegocioException.class, () -> service.cancelar(c.getId()));
    }
}
