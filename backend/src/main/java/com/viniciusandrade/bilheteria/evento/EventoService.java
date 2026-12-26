package com.viniciusandrade.bilheteria.evento;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viniciusandrade.bilheteria.comum.RecursoNaoEncontradoException;
import com.viniciusandrade.bilheteria.evento.EventoDtos.NovoEvento;

@Service
public class EventoService {

    private final EventoRepository eventos;

    public EventoService(EventoRepository eventos) {
        this.eventos = eventos;
    }

    @Transactional
    public Evento criar(NovoEvento dados) {
        return eventos.save(new Evento(dados.nome().trim(), dados.local().trim(), dados.dataHora()));
    }

    @Transactional(readOnly = true)
    public List<Evento> listar() {
        return eventos.findAllByOrderByDataHoraAsc();
    }

    @Transactional(readOnly = true)
    public Evento buscar(Long id) {
        return eventos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento %d não encontrado".formatted(id)));
    }
}
