package br.edu.unifacisa.atendimento.model;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.service.ConsultaService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regras RN03, RN05 e RN06 sem banco: cada teste monta os próprios objetos. */
class ConsultaRegrasTest {

    private Paciente paciente() {
        Paciente p = new Paciente("Paciente", "p@teste.com", "123456", "11111111111", null);
        p.setId(1);
        return p;
    }

    private Medico medico(int id) {
        Medico m = new Medico("Médico " + id, "m" + id + "@teste.com", "123456", "CRM-" + id, "Clínica");
        m.setId(id);
        return m;
    }

    private Consulta consulta() {
        return new Consulta(paciente(), medico(2), LocalDateTime.now().plusDays(1));
    }

    @Test
    void cancelarConsultaAgendadaMudaParaCancelada() {
        Consulta c = consulta();
        c.cancelar();
        assertEquals(StatusConsulta.CANCELADA, c.getStatus());
    }

    @Test
    void consultaCanceladaNaoPodeSerCanceladaNemAtendida() {
        Consulta c = consulta();
        c.cancelar();
        assertThrows(RegraNegocioException.class, c::cancelar);
        assertThrows(RegraNegocioException.class, () -> c.registrarAtendimento(medico(2), "obs"));
        assertEquals(StatusConsulta.CANCELADA, c.getStatus());
    }

    @Test
    void consultaRealizadaNaoPodeSerCanceladaNemAtendidaDeNovo() {
        Consulta c = consulta();
        c.registrarAtendimento(medico(2), "Tudo certo.");
        assertThrows(RegraNegocioException.class, c::cancelar);
        assertThrows(RegraNegocioException.class, () -> c.registrarAtendimento(medico(2), "outra"));
        assertEquals("Tudo certo.", c.getObservacoes());
    }

    @Test
    void medicoDaConsultaRegistraAtendimento() {
        Consulta c = consulta();
        c.registrarAtendimento(medico(2), "  Paciente bem.  ");
        assertEquals(StatusConsulta.REALIZADA, c.getStatus());
        assertEquals("Paciente bem.", c.getObservacoes());
    }

    @Test
    void outroMedicoNaoRegistraAtendimento() {
        Consulta c = consulta();
        assertThrows(RegraNegocioException.class, () -> c.registrarAtendimento(medico(3), "obs"));
        assertEquals(StatusConsulta.AGENDADA, c.getStatus());
    }

    @Test
    void observacoesSaoObrigatorias() {
        Consulta c = consulta();
        assertThrows(RegraNegocioException.class, () -> c.registrarAtendimento(medico(2), null));
        assertThrows(RegraNegocioException.class, () -> c.registrarAtendimento(medico(2), "   "));
        assertEquals(StatusConsulta.AGENDADA, c.getStatus());
    }

    @Test
    void agendamentoNoPassadoELancado() {
        // a checagem de data acontece antes de qualquer acesso ao banco
        ConsultaService service = new ConsultaService(new ConsultaDAO());
        assertThrows(RegraNegocioException.class,
                () -> service.agendar(paciente(), medico(2), LocalDateTime.now().minusMinutes(1)));
    }
}
