package com.viniciusandrade.bilheteria.lote;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.viniciusandrade.bilheteria.lote.LoteDtos.LoteResposta;
import com.viniciusandrade.bilheteria.lote.LoteDtos.NovoLote;

@RestController
@RequestMapping("/api/eventos/{eventoId}/lotes")
public class LoteController {

    private final LoteService service;
    private final Clock clock;

    public LoteController(LoteService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @GetMapping
    public List<LoteResposta> listar(@PathVariable Long eventoId) {
        var agora = LocalDateTime.now(clock);
        return service.listarDoEvento(eventoId).stream().map(lote -> LoteResposta.de(lote, agora)).toList();
    }

    @PostMapping
    public ResponseEntity<LoteResposta> criar(@PathVariable Long eventoId, @RequestBody @Valid NovoLote dados) {
        var lote = service.criar(eventoId, dados);
        return ResponseEntity.created(URI.create("/api/eventos/%d/lotes".formatted(eventoId)))
                .body(LoteResposta.de(lote, LocalDateTime.now(clock)));
    }
}
