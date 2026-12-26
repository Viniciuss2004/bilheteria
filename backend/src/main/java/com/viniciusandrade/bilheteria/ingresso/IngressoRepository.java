package com.viniciusandrade.bilheteria.ingresso;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IngressoRepository extends JpaRepository<Ingresso, Long> {

    boolean existsByLoteIdAndEmailParticipante(Long loteId, String email);

    long countByLoteId(Long loteId);
}
