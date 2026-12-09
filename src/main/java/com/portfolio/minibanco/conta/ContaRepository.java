package com.portfolio.minibanco.conta;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * O Spring Data cria a implementacao sozinho: findById, save, findAll...
 * Voce so declara a interface.
 */
public interface ContaRepository extends JpaRepository<Conta, String> {
}
