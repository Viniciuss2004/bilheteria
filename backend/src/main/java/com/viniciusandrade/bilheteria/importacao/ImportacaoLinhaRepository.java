package com.viniciusandrade.bilheteria.importacao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportacaoLinhaRepository extends JpaRepository<ImportacaoLinha, Long> {

    boolean existsByImportacaoIdAndNumero(Long importacaoId, int numero);

    long countByImportacaoId(Long importacaoId);

    long countByImportacaoIdAndSucesso(Long importacaoId, boolean sucesso);

    List<ImportacaoLinha> findByImportacaoIdAndSucessoFalseOrderByNumero(Long importacaoId);
}
