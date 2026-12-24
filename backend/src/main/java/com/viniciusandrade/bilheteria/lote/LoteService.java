package com.viniciusandrade.bilheteria.lote;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viniciusandrade.bilheteria.comum.RegraNegocioException;
import com.viniciusandrade.bilheteria.evento.EventoService;
import com.viniciusandrade.bilheteria.lote.LoteDtos.NovoLote;

@Service
public class LoteService {

    private final LoteRepository lotes;
    private final EventoService eventos;

    public LoteService(LoteRepository lotes, EventoService eventos) {
        this.lotes = lotes;
        this.eventos = eventos;
    }

    @Transactional
    public Lote criar(Long eventoId, NovoLote dados) {
        var evento = eventos.buscar(eventoId);
        var codigo = dados.codigo().trim().toUpperCase(Locale.ROOT);

        if (dados.fimVendas().isAfter(evento.getDataHora())) {
            throw new RegraNegocioException("As vendas não podem terminar depois do início do evento");
        }
        if (lotes.existsByCodigo(codigo)) {
            throw new RegraNegocioException("Já existe um lote com o código %s".formatted(codigo));
        }
        return lotes.save(new Lote(evento, codigo, dados.fimVendas(), dados.quantidade()));
    }

    @Transactional(readOnly = true)
    public List<Lote> listarDoEvento(Long eventoId) {
        eventos.buscar(eventoId);   // 404 se o evento não existir, em vez de lista vazia
        return lotes.findByEventoIdOrderByFimVendasAsc(eventoId);
    }
}
