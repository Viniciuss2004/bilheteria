package com.viniciusandrade.bilheteria.importacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;
import com.viniciusandrade.bilheteria.TestcontainersConfiguration;
import com.viniciusandrade.bilheteria.evento.Evento;
import com.viniciusandrade.bilheteria.evento.EventoRepository;
import com.viniciusandrade.bilheteria.ingresso.IngressoRepository;
import com.viniciusandrade.bilheteria.lote.Lote;
import com.viniciusandrade.bilheteria.lote.LoteRepository;

/** Importação de ponta a ponta, com PostgreSQL e RabbitMQ de verdade (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ImportacaoIT {

    private static final RequestPostProcessor ORGANIZADOR =
            jwt().authorities(new SimpleGrantedAuthority("ROLE_ORGANIZADOR"));

    @Autowired
    MockMvc mvc;

    @Autowired
    ImportacaoService service;

    @Autowired
    ImportacaoRepository importacoes;

    @Autowired
    ImportacaoLinhaRepository linhas;

    @Autowired
    RabbitTemplate rabbit;

    @Autowired
    EventoRepository eventos;

    @Autowired
    LoteRepository lotes;

    @Autowired
    IngressoRepository ingressos;

    @Test
    void importaCsvPelaFilaERegistraErroPorLinha() throws Exception {
        var lote = criarLote(10);
        var csv = """
                lote;nome;email
                %1$s;Ana Souza;ana@exemplo.dev
                %1$s;Bruno Lima;bruno@exemplo.dev
                NAO-EXISTE;Carla Dias;carla@exemplo.dev
                %1$s;Davi Rocha;email-sem-arroba
                %1$s;;elisa@exemplo.dev
                %1$s;Ana Souza;ANA@exemplo.dev
                """.formatted(lote.getCodigo());

        var resposta = mvc.perform(multipart("/api/importacoes").file(arquivo(csv)).with(ORGANIZADOR))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/importacoes/")))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(resposta, "$.id")).longValue();

        esperarStatus(id, StatusImportacao.CONCLUIDA);

        mvc.perform(get("/api/importacoes/" + id).with(ORGANIZADOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.sucessos").value(2))
                .andExpect(jsonPath("$.falhas").value(4))
                .andExpect(jsonPath("$.erros[0].linha").value(4))
                .andExpect(jsonPath("$.erros[0].mensagem").value(org.hamcrest.Matchers.containsString("não encontrado")))
                .andExpect(jsonPath("$.erros[1].mensagem").value(org.hamcrest.Matchers.containsString("E-mail inválido")))
                .andExpect(jsonPath("$.erros[2].mensagem").value("Nome vazio"))
                .andExpect(jsonPath("$.erros[3].mensagem").value(org.hamcrest.Matchers.containsString("já tem ingresso")));

        assertThat(disponivel(lote)).isEqualTo(8);
    }

    @Test
    void processarDuasVezesNaoVendeDeNovo() {
        var lote = criarLote(10);
        var importacao = service.criar("vendas.csv", bytes("""
                lote;nome;email
                %1$s;Ana Souza;ana@exemplo.dev
                %1$s;Bruno Lima;bruno@exemplo.dev
                NAO-EXISTE;Carla Dias;carla@exemplo.dev
                """.formatted(lote.getCodigo())));
        esperarStatus(importacao.getId(), StatusImportacao.CONCLUIDA);

        // Simula a mesma mensagem chegando de novo depois de uma queda no meio do processamento
        service.mudarStatus(importacao.getId(), StatusImportacao.PROCESSANDO);
        service.processar(importacao.getId());

        assertThat(linhas.countByImportacaoId(importacao.getId())).isEqualTo(3);
        assertThat(ingressos.countByLoteId(lote.getId())).isEqualTo(2);
        assertThat(disponivel(lote)).isEqualTo(8);
    }

    @Test
    void mensagemNaFilaDeErrosMarcaFalhouEDaParaReprocessar() throws Exception {
        var lote = criarLote(10);
        // Salva direto pelo repositório: assim nenhuma mensagem vai para a fila principal
        var importacao = importacoes.save(new Importacao("vendas.csv",
                bytes("lote;nome;email\n%s;Ana Souza;ana@exemplo.dev\n".formatted(lote.getCodigo())),
                LocalDateTime.now()));
        long id = importacao.getId();

        rabbit.convertAndSend(RabbitConfig.FILA_ERROS, new ImportacaoSolicitada(id));
        esperarStatus(id, StatusImportacao.FALHOU);

        mvc.perform(post("/api/importacoes/" + id + "/reprocessar").with(ORGANIZADOR))
                .andExpect(status().isAccepted());
        esperarStatus(id, StatusImportacao.CONCLUIDA);
        assertThat(disponivel(lote)).isEqualTo(9);

        mvc.perform(post("/api/importacoes/" + id + "/reprocessar").with(ORGANIZADOR))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("CONCLUIDA")));
    }

    @Test
    void recusaArquivoInvalidoNaHora() throws Exception {
        mvc.perform(multipart("/api/importacoes").file(arquivo("codigo;nome\nROCK-1;Ana\n")).with(ORGANIZADOR))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Cabeçalho esperado")));
    }

    @Test
    void recusaArquivoMaiorQue1MB() throws Exception {
        var grande = "lote;nome;email\n" + "X;Nome;nome@exemplo.dev\n".repeat(50_000);

        mvc.perform(multipart("/api/importacoes").file(arquivo(grande)).with(ORGANIZADOR))
                .andExpect(status().is(413));
    }

    @Test
    void bilheteriaNaoImporta() throws Exception {
        mvc.perform(multipart("/api/importacoes").file(arquivo("lote;nome;email\nX;Ana;ana@exemplo.dev\n"))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BILHETERIA"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void importacaoInexistenteDa404() throws Exception {
        mvc.perform(get("/api/importacoes/999999").with(ORGANIZADOR))
                .andExpect(status().isNotFound());
    }

    private void esperarStatus(long id, StatusImportacao esperado) {
        await().atMost(Duration.ofSeconds(20))
                .until(() -> importacoes.findById(id).orElseThrow().getStatus() == esperado);
    }

    private int disponivel(Lote lote) {
        return lotes.findById(lote.getId()).orElseThrow().getQuantidadeDisponivel();
    }

    private Lote criarLote(int quantidade) {
        var daquiAUmMes = LocalDateTime.now().plusDays(30);
        var evento = eventos.save(new Evento("Festival de Teste", "Arena", daquiAUmMes));
        var codigo = "IMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return lotes.save(new Lote(evento, codigo, daquiAUmMes.minusDays(1), quantidade));
    }

    private static MockMultipartFile arquivo(String conteudo) {
        return new MockMultipartFile("arquivo", "vendas.csv", "text/csv", bytes(conteudo));
    }

    private static byte[] bytes(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8);
    }
}
