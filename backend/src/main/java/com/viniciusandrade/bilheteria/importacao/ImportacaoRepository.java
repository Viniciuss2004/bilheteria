package com.viniciusandrade.bilheteria.importacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface ImportacaoRepository extends JpaRepository<Importacao, Long> {

    /** UPDATE direto, na própria transação: serve para quem roda fora de @Transactional, como o processamento. */
    @Transactional
    @Modifying
    @Query("update Importacao i set i.status = :status where i.id = :id")
    int atualizarStatus(Long id, StatusImportacao status);
}
