package com.viniciusandrade.bilheteria;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/** Testa a API de ponta a ponta: JSON de entrada, validação, regras e códigos HTTP. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApiIT {

    /** Datas relativas: uma data fixa um dia vence e quebra o teste. */
    private static final LocalDateTime DATA_EVENTO = LocalDateTime.now().plusDays(10).truncatedTo(ChronoUnit.MINUTES);

    @Autowired
    MockMvc mvc;

    @Test
    void criaEventoELote() throws Exception {
        long eventoId = criarEvento();

        postJson("/api/eventos/" + eventoId + "/lotes", """
                {"codigo": "%s", "fimVendas": "%s", "quantidade": 100}
                """.formatted(codigoNovo().toLowerCase(), DATA_EVENTO.minusDays(1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantidadeDisponivel").value(100))
                .andExpect(jsonPath("$.situacao").value("A_VENDA"));

        mvc.perform(get("/api/eventos/" + eventoId + "/lotes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigo").value(org.hamcrest.Matchers.startsWith("API-")));
    }

    @Test
    void vendeIngresso() throws Exception {
        var codigoLote = criarLote(criarEvento(), 3);

        postJson("/api/ingressos", """
                {"codigoLote": "%s", "nome": "Ana Souza", "email": "Ana@Exemplo.dev"}
                """.formatted(codigoLote))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").isNotEmpty())
                .andExpect(jsonPath("$.email").value("ana@exemplo.dev"));
    }

    @Test
    void dadosInvalidosRespondem400ComOsCampos() throws Exception {
        postJson("/api/eventos", """
                {"nome": "", "local": "Arena", "dataHora": "2020-01-01T20:00:00"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.dataHora").exists());
    }

    @Test
    void eventoInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/eventos/999999/lotes"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Evento 999999 não encontrado"));
    }

    @Test
    void loteInexistenteNaVendaResponde404() throws Exception {
        postJson("/api/ingressos", """
                {"codigoLote": "NAO-EXISTE", "nome": "Ana", "email": "ana@exemplo.dev"}
                """)
                .andExpect(status().isNotFound());
    }

    @Test
    void regrasDeNegocioRespondem422() throws Exception {
        long eventoId = criarEvento();

        // vendas terminando depois do início do evento
        postJson("/api/eventos/" + eventoId + "/lotes", """
                {"codigo": "%s", "fimVendas": "%s", "quantidade": 10}
                """.formatted(codigoNovo(), DATA_EVENTO.plusHours(1)))
                .andExpect(status().isUnprocessableContent());

        // código de lote repetido
        var codigo = criarLote(eventoId, 1);
        postJson("/api/eventos/" + eventoId + "/lotes", """
                {"codigo": "%s", "fimVendas": "%s", "quantidade": 10}
                """.formatted(codigo, DATA_EVENTO.minusDays(1)))
                .andExpect(status().isUnprocessableContent());

        // lote esgotado
        postJson("/api/ingressos", """
                {"codigoLote": "%s", "nome": "Ana", "email": "ana@exemplo.dev"}
                """.formatted(codigo)).andExpect(status().isCreated());
        postJson("/api/ingressos", """
                {"codigoLote": "%s", "nome": "Bruno", "email": "bruno@exemplo.dev"}
                """.formatted(codigo))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Lote %s esgotado".formatted(codigo)));
    }

    private long criarEvento() throws Exception {
        var resposta = postJson("/api/eventos", """
                {"nome": "Rock na Praça", "local": "Praça Central", "dataHora": "%s"}
                """.formatted(DATA_EVENTO))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private String criarLote(long eventoId, int quantidade) throws Exception {
        var codigo = codigoNovo();
        postJson("/api/eventos/" + eventoId + "/lotes", """
                {"codigo": "%s", "fimVendas": "%s", "quantidade": %d}
                """.formatted(codigo, DATA_EVENTO.minusDays(1), quantidade))
                .andExpect(status().isCreated());
        return codigo;
    }

    private static String codigoNovo() {
        return "API-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /** Aqui o foco é a regra de negócio: simula um ORGANIZADOR autenticado. O login de verdade está no SegurancaIT. */
    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ORGANIZADOR")))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
