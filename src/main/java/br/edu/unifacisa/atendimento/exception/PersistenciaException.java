package br.edu.unifacisa.atendimento.exception;

import java.sql.SQLException;

/** Falha de banco (RN08). Embrulha a SQLException; a mensagem não traz SQL. */
public class PersistenciaException extends RuntimeException {

    public PersistenciaException(String mensagem, SQLException causa) {
        super(mensagem, causa);
    }
}
