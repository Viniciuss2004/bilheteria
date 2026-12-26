package com.viniciusandrade.bilheteria.ingresso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.viniciusandrade.bilheteria.TestcontainersConfiguration;
import com.viniciusandrade.bilheteria.comum.RegraNegocioException;
import com.viniciusandrade.bilheteria.evento.Evento;
import com.viniciusandrade.bilheteria.evento.EventoRepository;
import com.viniciusandrade.bilheteria.lote.Lote;
import com.viniciusandrade.bilheteria.lote.LoteRepository;

/** Teste de integração com PostgreSQL de verdade: a trava (FOR UPDATE) só existe no banco real. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VendaIT {

    @Autowired
    VendaService vendas;

    @Autowired
    EventoRepository eventos;

    @Autowired
    LoteRepository lotes;

    @Autowired
    IngressoRepository ingressos;

    @Test
    void naoVendeMaisQueAQuantidade() throws Exception {
        var lote = criarLote(5);
        int compradores = 20;
        var largada = new CountDownLatch(1);

        var resultados = new ArrayList<Future<Ingresso>>();
        try (var executor = Executors.newFixedThreadPool(compradores)) {
            for (int i = 0; i < compradores; i++) {
                var email = "pessoa%d@exemplo.dev".formatted(i);
                Callable<Ingresso> compra = () -> {
                    largada.await();   // todas as threads começam juntas
                    return vendas.vender(lote.getCodigo(), "Pessoa", email);
                };
                resultados.add(executor.submit(compra));
            }
            largada.countDown();
        }

        int vendidos = 0;
        int recusados = 0;
        for (var resultado : resultados) {
            try {
                resultado.get();
                vendidos++;
            } catch (ExecutionException e) {
                assertThat(e.getCause()).isInstanceOf(RegraNegocioException.class).hasMessageContaining("esgotado");
                recusados++;
            }
        }

        assertThat(vendidos).isEqualTo(5);
        assertThat(recusados).isEqualTo(15);
        assertThat(lotes.findById(lote.getId()).orElseThrow().getQuantidadeDisponivel()).isZero();
        assertThat(ingressos.countByLoteId(lote.getId())).isEqualTo(5);
    }

    @Test
    void recusaMesmoEmailNoMesmoLoteIgnorandoMaiusculas() {
        var lote = criarLote(10);
        vendas.vender(lote.getCodigo(), "Ana Souza", "ana@exemplo.dev");

        assertThatThrownBy(() -> vendas.vender(lote.getCodigo(), "Ana Souza", "  ANA@Exemplo.dev "))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já tem ingresso");

        assertThat(lotes.findById(lote.getId()).orElseThrow().getQuantidadeDisponivel()).isEqualTo(9);
    }

    private Lote criarLote(int quantidade) {
        var daquiAUmMes = LocalDateTime.now().plusDays(30);
        var evento = eventos.save(new Evento("Festival de Teste", "Arena", daquiAUmMes));
        var codigo = "IT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return lotes.save(new Lote(evento, codigo, daquiAUmMes.minusDays(1), quantidade));
    }
}
