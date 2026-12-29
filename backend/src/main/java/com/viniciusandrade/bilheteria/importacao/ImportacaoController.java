package com.viniciusandrade.bilheteria.importacao;

import java.io.IOException;
import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.viniciusandrade.bilheteria.importacao.ImportacaoDtos.ErroLinha;
import com.viniciusandrade.bilheteria.importacao.ImportacaoDtos.ImportacaoResposta;

@RestController
@RequestMapping("/api/importacoes")
public class ImportacaoController {

    /**
     * Mesmo valor do spring.servlet.multipart.max-file-size. Conferido aqui também porque o limite
     * do servidor depende de configuração e não vale nos testes com MockMvc.
     */
    static final long TAMANHO_MAXIMO = 1024 * 1024;

    private final ImportacaoService service;

    public ImportacaoController(ImportacaoService service) {
        this.service = service;
    }

    /** 202 Accepted: o arquivo foi aceito, mas o processamento acontece depois, pela fila. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportacaoResposta> enviar(@RequestParam("arquivo") MultipartFile arquivo)
            throws IOException {
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "O arquivo passa de 1 MB");
        }
        var importacao = service.criar(arquivo.getOriginalFilename(), arquivo.getBytes());
        return aceita(importacao);
    }

    @GetMapping("/{id}")
    public ImportacaoResposta consultar(@PathVariable Long id) {
        return resposta(service.buscar(id));
    }

    @PostMapping("/{id}/reprocessar")
    public ResponseEntity<ImportacaoResposta> reprocessar(@PathVariable Long id) {
        return aceita(service.reprocessar(id));
    }

    private ResponseEntity<ImportacaoResposta> aceita(Importacao importacao) {
        return ResponseEntity.accepted()
                .location(URI.create("/api/importacoes/" + importacao.getId()))
                .body(resposta(importacao));
    }

    private ImportacaoResposta resposta(Importacao importacao) {
        var id = importacao.getId();
        var erros = service.erros(id).stream().map(ErroLinha::de).toList();
        return new ImportacaoResposta(id, importacao.getNomeArquivo(), importacao.getStatus(),
                importacao.getCriadoEm(), service.contarLinhas(id, true), service.contarLinhas(id, false), erros);
    }
}
