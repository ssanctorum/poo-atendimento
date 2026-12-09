package br.edu.unifacisa.atendimento;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.dao.UsuarioDAO;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Secretaria;
import br.edu.unifacisa.atendimento.model.Usuario;
import br.edu.unifacisa.atendimento.service.ConsultaService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Menu de console (RF08): chama os DAOs e o service e mostra as exceções como mensagens. */
public class Menu {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private final UsuarioDAO usuarios = new UsuarioDAO();
    private final ConsultaDAO consultas = new ConsultaDAO();
    private final ConsultaService service = new ConsultaService(consultas);
    private final Scanner in;

    public Menu(Scanner in) {
        this.in = in;
    }

    public void executar() {
        try {
            while (true) {
                mostrarOpcoes();
                String opcao = ler("Opção");
                if (opcao.equals("0")) {
                    return;
                }
                try {
                    escolher(opcao);
                } catch (RegraNegocioException | PersistenciaException | IllegalArgumentException
                         | DateTimeParseException e) {
                    // IllegalArgumentException: validação dos setters e número digitado errado
                    System.out.println("Erro: " + (e instanceof DateTimeParseException
                            ? "data inválida. Use dd/MM/aaaa (e HH:mm para data e hora)." : e.getMessage()));
                }
            }
        } catch (NoSuchElementException e) {
            // entrada encerrada (Ctrl+D): sai do menu
        }
    }

    private void mostrarOpcoes() {
        System.out.println("""

                === Atendimento Médico ===
                 1 Cadastrar usuário        6 Agendar consulta
                 2 Editar usuário           7 Cancelar consulta
                 3 Excluir usuário          8 Registrar atendimento
                 4 Buscar usuário por id    9 Listar todas as consultas
                 5 Listar usuários         10 Listar consultas por médico
                                           11 Listar consultas por paciente
                                           12 Listar consultas por data
                 0 Sair""");
    }

    private void escolher(String opcao) {
        switch (opcao) {
            case "1" -> cadastrarUsuario();
            case "2" -> editarUsuario();
            case "3" -> {
                usuarios.excluir(lerInt("Id do usuário"));
                System.out.println("Usuário excluído.");
            }
            case "4" -> System.out.println(usuarios.buscarPorId(lerInt("Id do usuário"))
                    .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado.")));
            case "5" -> usuarios.listarTodos().forEach(u -> System.out.println(u.getPerfil() + ": " + u));
            case "6" -> agendar();
            case "7" -> {
                System.out.println("Cancelada: " + service.cancelar(lerInt("Id da consulta")));
            }
            case "8" -> registrarAtendimento();
            case "9" -> listar(consultas.listarTodos());
            case "10" -> listar(consultas.listarPorMedico(lerInt("Id do médico")));
            case "11" -> listar(consultas.listarPorPaciente(lerInt("Id do paciente")));
            case "12" -> listar(consultas.listarPorData(LocalDate.parse(ler("Data (dd/MM/aaaa)"), DATA)));
            default -> System.out.println("Opção inválida.");
        }
    }

    private void cadastrarUsuario() {
        String perfil = ler("Perfil (1 médico, 2 secretária, 3 paciente)");
        String nome = ler("Nome");
        String email = ler("E-mail");
        String senha = ler("Senha (mínimo 6 caracteres)");
        Usuario u = switch (perfil) {
            case "1" -> new Medico(nome, email, senha, ler("CRM"), ler("Especialidade"));
            case "2" -> new Secretaria(nome, email, senha);
            case "3" -> new Paciente(nome, email, senha, ler("CPF (11 dígitos)"), ler("Telefone"));
            default -> throw new IllegalArgumentException("Perfil inválido.");
        };
        System.out.println("Cadastrado: " + usuarios.inserir(u));
    }

    // Enter em branco mantém o valor atual.
    private void editarUsuario() {
        Usuario u = usuarios.buscarPorId(lerInt("Id do usuário"))
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));
        System.out.println("Editando: " + u);
        String nome = ler("Novo nome (Enter mantém)");
        if (!nome.isBlank()) u.setNome(nome);
        String email = ler("Novo e-mail (Enter mantém)");
        if (!email.isBlank()) u.setEmail(email);
        String senha = ler("Nova senha (Enter mantém)");
        if (!senha.isBlank()) u.setSenha(senha);
        if (u instanceof Medico m) {
            String crm = ler("Novo CRM (Enter mantém)");
            if (!crm.isBlank()) m.setCrm(crm);
            String esp = ler("Nova especialidade (Enter mantém)");
            if (!esp.isBlank()) m.setEspecialidade(esp);
        } else if (u instanceof Paciente p) {
            String cpf = ler("Novo CPF (Enter mantém)");
            if (!cpf.isBlank()) p.setCpf(cpf);
            String tel = ler("Novo telefone (Enter mantém)");
            if (!tel.isBlank()) p.setTelefone(tel);
        }
        usuarios.atualizar(u);
        System.out.println("Atualizado: " + u);
    }

    private void agendar() {
        Paciente paciente = buscarComo(Paciente.class, lerInt("Id do paciente"), "paciente");
        Medico medico = buscarComo(Medico.class, lerInt("Id do médico"), "médico");
        LocalDateTime dataHora = LocalDateTime.parse(ler("Data e hora (dd/MM/aaaa HH:mm)"), DATA_HORA);
        System.out.println("Agendada: " + service.agendar(paciente, medico, dataHora));
    }

    private void registrarAtendimento() {
        int consultaId = lerInt("Id da consulta");
        Medico medico = buscarComo(Medico.class, lerInt("Id do médico que atende"), "médico");
        String observacoes = ler("Observações do atendimento");
        System.out.println("Registrado: " + service.registrarAtendimento(consultaId, medico, observacoes));
    }

    private <T extends Usuario> T buscarComo(Class<T> tipo, int id, String rotulo) {
        Usuario u = usuarios.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Usuário " + id + " não encontrado."));
        if (!tipo.isInstance(u)) {
            throw new RegraNegocioException("O usuário " + id + " não é " + "um " + rotulo + ".");
        }
        return tipo.cast(u);
    }

    private void listar(List<Consulta> lista) {
        if (lista.isEmpty()) {
            System.out.println("Nenhuma consulta encontrada.");
        }
        lista.forEach(System.out::println);
    }

    private String ler(String rotulo) {
        System.out.print(rotulo + ": ");
        return in.nextLine().trim();
    }

    private int lerInt(String rotulo) {
        try {
            return Integer.parseInt(ler(rotulo));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Digite um número inteiro.");
        }
    }
}
