package com.viniciusandrade.bilheteria.lote;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    /**
     * SELECT ... FOR UPDATE: trava a linha do lote até o fim da transação.
     * Uma segunda venda do mesmo lote espera a primeira terminar e já lê a quantidade atualizada.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Lote l where l.codigo = :codigo")
    Optional<Lote> buscarParaVenda(@Param("codigo") String codigo);

    List<Lote> findByEventoIdOrderByFimVendasAsc(Long eventoId);

    boolean existsByCodigo(String codigo);
}
