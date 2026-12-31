package com.viniciusandrade.bilheteria.seguranca;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.viniciusandrade.bilheteria.TestcontainersConfiguration;

/** Login de verdade (usuários de db/demo) e as regras de acesso de cada perfil. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SegurancaIT {

    private static final String SENHA_DEMO = "Demo@1234";
    private static final String ORGANIZADOR = "organizador@exemplo.dev";
    private static final String BILHETERIA = "bilheteria@exemplo.dev";

    private static final String NOVO_EVENTO = """
            {"nome": "Show", "local": "Arena", "dataHora": "%s"}
            """.formatted(LocalDateTime.now().plusDays(10).truncatedTo(ChronoUnit.MINUTES));

    @Autowired
    MockMvc mvc;

    @Test
    void visitanteVeEventosSemLogin() throws Exception {
        mvc.perform(get("/api/eventos")).andExpect(status().isOk());
    }

    @Test
    void telasDoFrontAbremSemLoginEEntregamOIndex() throws Exception {
        // F5 em /importacao: a API devolve o index.html e o React Router desenha a tela
        mvc.perform(get("/importacao"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void caminhoDesconhecidoContinuaBloqueado() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void semTokenResponde401() throws Exception {
        criarEvento(null)
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }

    @Test
    void tokenInvalidoResponde401() throws Exception {
        criarEvento("token.falso.qualquer").andExpect(status().isUnauthorized());
    }

    @Test
    void organizadorCriaEvento() throws Exception {
        criarEvento(token(ORGANIZADOR)).andExpect(status().isCreated());
    }

    @Test
    void bilheteriaCriandoEventoResponde403() throws Exception {
        criarEvento(token(BILHETERIA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    void bilheteriaPodeVender() throws Exception {
        // 404 do lote inexistente prova que passou pela segurança e chegou na regra de negócio
        mvc.perform(post("/api/ingressos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(BILHETERIA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigoLote": "NAO-EXISTE", "nome": "Ana", "email": "ana@exemplo.dev"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginDevolveTokenComPerfil() throws Exception {
        login(ORGANIZADOR, SENHA_DEMO, "10.0.0.1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.perfil").value("ORGANIZADOR"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void senhaErradaResponde401() throws Exception {
        login(ORGANIZADOR, "senha-errada", "10.0.0.2")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void emailInexistenteTemAMesmaRespostaDeSenhaErrada() throws Exception {
        login("ninguem@exemplo.dev", SENHA_DEMO, "10.0.0.3")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void bloqueiaDepoisDeCincoSenhasErradas() throws Exception {
        var ip = "10.0.0.4";
        for (int i = 0; i < 5; i++) {
            login(BILHETERIA, "senha-errada", ip).andExpect(status().isUnauthorized());
        }

        // Bloqueado mesmo com a senha certa, até a janela passar
        login(BILHETERIA, SENHA_DEMO, ip)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));

        // De outro IP, o dono da conta continua entrando
        login(BILHETERIA, SENHA_DEMO, "10.0.0.5").andExpect(status().isOk());
    }

    private String token(String email) throws Exception {
        var resposta = login(email, SENHA_DEMO, "10.0.1.1")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    private ResultActions login(String email, String senha, String ip) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .with(requisicao -> {
                    requisicao.setRemoteAddr(ip);
                    return requisicao;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "senha": "%s"}
                        """.formatted(email, senha)));
    }

    private ResultActions criarEvento(String token) throws Exception {
        var requisicao = post("/api/eventos").contentType(MediaType.APPLICATION_JSON).content(NOVO_EVENTO);
        if (token != null) {
            requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mvc.perform(requisicao);
    }
}
