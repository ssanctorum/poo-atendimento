package br.edu.unifacisa.atendimento.dao;

import java.util.List;
import java.util.Optional;

public interface Dao<T> {
    T inserir(T obj); // devolve o objeto com o id gerado

    void atualizar(T obj);

    void excluir(int id);

    Optional<T> buscarPorId(int id);

    List<T> listarTodos();
}
