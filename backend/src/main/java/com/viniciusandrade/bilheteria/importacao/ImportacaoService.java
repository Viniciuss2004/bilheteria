package com.viniciusandrade.bilheteria.importacao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viniciusandrade.bilheteria.comum.RecursoNaoEncontradoException;
import com.viniciusandrade.bilheteria.comum.RegraNegocioException;
import com.viniciusandrade.bilheteria.importacao.LeitorCsv.LinhaCsv;

@Service
public class ImportacaoService {

    private static final Logger log = LoggerFactory.getLogger(ImportacaoService.class);

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int TAMANHO_MAXIMO_TEXTO = 150;   // mesmo limite das colunas da tabela ingresso

    private final ImportacaoRepository importacoes;
    private final ImportacaoLinhaRepository linhas;
    private final LinhaService linhaService;
    private final LeitorCsv leitor;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    public ImportacaoService(ImportacaoRepository importacoes, ImportacaoLinhaRepository linhas,
            LinhaService linhaService, LeitorCsv leitor, ApplicationEventPublisher eventos, Clock clock) {
        this.importacoes = importacoes;
        this.linhas = linhas;
        this.linhaService = linhaService;
        this.leitor = leitor;
        this.eventos = eventos;
        this.clock = clock;
    }

    /**
     * Valida o formato já no envio (para responder 422 na hora) e salva como PENDENTE.
     * A mensagem para a fila só sai depois do commit: veja MensageriaImportacao.
     */
    @Transactional
    public Importacao criar(String nomeArquivo, byte[] conteudo) {
        leitor.ler(conteudo);
        var nome = nomeArquivo == null || nomeArquivo.isBlank() ? "importacao.csv" : nomeArquivo;
        var importacao = importacoes.save(new Importacao(nome, conteudo, LocalDateTime.now(clock)));
        eventos.publishEvent(new ImportacaoSolicitada(importacao.getId()));
        return importacao;
    }

    @Transactional
    public Importacao reprocessar(Long id) {
        var importacao = buscar(id);
        importacao.prepararReprocessamento();
        eventos.publishEvent(new ImportacaoSolicitada(id));
        return importacao;
    }

    /**
     * Sem @Transactional de propósito: cada linha tem a própria transação (no LinhaService).
     * Se cair no meio, a nova tentativa pula as linhas já registradas e não vende de novo.
     * Só RegraNegocioException vira erro de linha; uma falha inesperada (banco fora do ar)
     * sobe para o RabbitMQ tentar de novo.
     */
    public void processar(Long id) {
        var importacao = importacoes.findById(id).orElse(null);
        if (importacao == null) {
            log.warn("Importação {} não existe; mensagem descartada", id);
            return;
        }
        if (importacao.getStatus() == StatusImportacao.CONCLUIDA) {
            return;   // mensagem repetida
        }
        mudarStatus(id, StatusImportacao.PROCESSANDO);

        for (var linha : leitor.ler(importacao.getConteudo())) {
            if (linhas.existsByImportacaoIdAndNumero(id, linha.numero())) {
                continue;   // já processada numa tentativa anterior
            }
            try {
                validar(linha);
                var valores = linha.valores();
                linhaService.importar(id, linha.numero(), valores.get(0), valores.get(1), valores.get(2));
            } catch (RegraNegocioException e) {
                linhaService.registrarErro(id, linha.numero(), e.getMessage());
            }
        }
        mudarStatus(id, StatusImportacao.CONCLUIDA);
        log.info("Importação {} concluída", id);
    }

    /** Chamado quando a mensagem esgota as tentativas e cai na fila de erros. */
    public void marcarFalha(Long id) {
        log.error("Importação {} falhou depois de todas as tentativas", id);
        mudarStatus(id, StatusImportacao.FALHOU);
    }

    public void mudarStatus(Long id, StatusImportacao status) {
        importacoes.atualizarStatus(id, status);
    }

    @Transactional(readOnly = true)
    public Importacao buscar(Long id) {
        return importacoes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Importação %d não encontrada".formatted(id)));
    }

    @Transactional(readOnly = true)
    public long contarLinhas(Long id, boolean sucesso) {
        return linhas.countByImportacaoIdAndSucesso(id, sucesso);
    }

    @Transactional(readOnly = true)
    public List<ImportacaoLinha> erros(Long id) {
        return linhas.findByImportacaoIdAndSucessoFalseOrderByNumero(id);
    }

    private static void validar(LinhaCsv linha) {
        var valores = linha.valores();
        if (valores.size() != 3) {
            throw new RegraNegocioException("Esperado 3 colunas, encontrado " + valores.size());
        }
        if (valores.get(0).isBlank()) {
            throw new RegraNegocioException("Lote vazio");
        }
        if (valores.get(1).isBlank()) {
            throw new RegraNegocioException("Nome vazio");
        }
        if (valores.get(1).length() > TAMANHO_MAXIMO_TEXTO) {
            throw new RegraNegocioException("Nome com mais de %d caracteres".formatted(TAMANHO_MAXIMO_TEXTO));
        }
        var email = valores.get(2);
        if (email.length() > TAMANHO_MAXIMO_TEXTO || !EMAIL.matcher(email).matches()) {
            throw new RegraNegocioException("E-mail inválido: " + email);
        }
    }
}
