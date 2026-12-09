package br.edu.unifacisa.atendimento.model;

import br.edu.unifacisa.atendimento.exception.RegraNegocioException;

import java.time.LocalDateTime;

public class Consulta {
    private int id;
    private Paciente paciente;
    private Medico medico;
    private LocalDateTime dataHora;
    private StatusConsulta status = StatusConsulta.AGENDADA;
    private String observacoes;

    public Consulta(Paciente paciente, Medico medico, LocalDateTime dataHora) {
        setPaciente(paciente);
        setMedico(medico);
        setDataHora(dataHora);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new IllegalArgumentException("Paciente é obrigatório.");
        }
        this.paciente = paciente;
    }

    public Medico getMedico() {
        return medico;
    }

    public void setMedico(Medico medico) {
        if (medico == null) {
            throw new IllegalArgumentException("Médico é obrigatório.");
        }
        this.medico = medico;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        if (dataHora == null) {
            throw new IllegalArgumentException("Data e hora são obrigatórias.");
        }
        this.dataHora = dataHora;
    }

    public StatusConsulta getStatus() {
        return status;
    }

    public void setStatus(StatusConsulta status) {
        this.status = status;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    // RN05: realizada e cancelada são estados finais.
    private void exigirAgendada() {
        if (status != StatusConsulta.AGENDADA) {
            throw new RegraNegocioException("Consulta " + status.getValorBanco() + " não pode mais ser alterada.");
        }
    }

    public void cancelar() {
        exigirAgendada();
        status = StatusConsulta.CANCELADA;
    }

    // RN05 e RN06: só o médico da consulta registra, e as observações são obrigatórias.
    public void registrarAtendimento(Medico quemAtende, String observacoes) {
        exigirAgendada();
        if (quemAtende == null || quemAtende.getId() != medico.getId()) {
            throw new RegraNegocioException("Só o médico da consulta pode registrar o atendimento.");
        }
        if (observacoes == null || observacoes.isBlank()) {
            throw new RegraNegocioException("As observações são obrigatórias para registrar o atendimento.");
        }
        this.observacoes = observacoes.trim();
        status = StatusConsulta.REALIZADA;
    }

    @Override
    public String toString() {
        return "Consulta #" + id + " " + dataHora + " [" + status + "] paciente=" + paciente.getNome()
                + " médico=" + medico.getNome() + (observacoes == null ? "" : " obs=" + observacoes);
    }
}
