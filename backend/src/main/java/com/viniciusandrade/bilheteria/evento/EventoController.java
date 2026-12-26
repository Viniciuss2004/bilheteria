package com.viniciusandrade.bilheteria.evento;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viniciusandrade.bilheteria.evento.EventoDtos.EventoResposta;
import com.viniciusandrade.bilheteria.evento.EventoDtos.NovoEvento;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoService service;

    public EventoController(EventoService service) {
        this.service = service;
    }

    @GetMapping
    public List<EventoResposta> listar() {
        return service.listar().stream().map(EventoResposta::de).toList();
    }

    @GetMapping("/{id}")
    public EventoResposta buscar(@PathVariable Long id) {
        return EventoResposta.de(service.buscar(id));
    }

    @PostMapping
    public ResponseEntity<EventoResposta> criar(@RequestBody @Valid NovoEvento dados) {
        var evento = service.criar(dados);
        return ResponseEntity.created(URI.create("/api/eventos/" + evento.getId()))
                .body(EventoResposta.de(evento));
    }
}
