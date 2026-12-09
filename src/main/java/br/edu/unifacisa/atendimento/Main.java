package br.edu.unifacisa.atendimento;

import br.edu.unifacisa.atendimento.db.ConexaoBD;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        // RF03: testa a conexão e mostra sucesso ou erro antes de abrir o menu.
        try (Connection con = ConexaoBD.getConnection()) {
            System.out.println("Conexão realizada com sucesso!");
        } catch (SQLException e) {
            System.out.println("Erro ao conectar no banco: " + e.getMessage());
            return;
        }
        new Menu(new Scanner(System.in)).executar();
    }
}
