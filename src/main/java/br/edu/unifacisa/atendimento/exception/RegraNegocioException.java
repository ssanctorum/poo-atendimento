package br.edu.unifacisa.atendimento.exception;

/** Violação de regra de negócio (RN08). A mensagem é mostrada ao usuário. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
