package com.viniciusandrade.bilheteria.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

/** Sem Spring: o relógio é controlado pelo teste, então dá para "avançar o tempo". */
class LimiteTentativasLoginTest {

    private static final String CHAVE = "10.0.0.1|ana@exemplo.dev";

    private final RelogioAjustavel relogio = new RelogioAjustavel(Instant.parse("2027-01-10T12:00:00Z"));
    private final LimiteTentativasLogin limite =
            new LimiteTentativasLogin(new LoginProperties(3, Duration.ofMinutes(15)), relogio);

    @Test
    void permiteAteOLimiteDeFalhas() {
        limite.registrarFalha(CHAVE);
        limite.registrarFalha(CHAVE);

        assertThatCode(() -> limite.verificar(CHAVE)).doesNotThrowAnyException();
    }

    @Test
    void bloqueiaAoAtingirOLimite() {
        falhar(3);

        assertThatThrownBy(() -> limite.verificar(CHAVE))
                .isInstanceOfSatisfying(LoginBloqueadoException.class,
                        e -> assertThat(e.segundosDeEspera()).isEqualTo(15 * 60));
    }

    @Test
    void liberaQuandoAJanelaPassa() {
        falhar(3);
        relogio.avancar(Duration.ofMinutes(15));

        assertThatCode(() -> limite.verificar(CHAVE)).doesNotThrowAnyException();
    }

    @Test
    void sucessoZeraAContagem() {
        falhar(2);
        limite.registrarSucesso(CHAVE);
        falhar(2);

        assertThatCode(() -> limite.verificar(CHAVE)).doesNotThrowAnyException();
    }

    @Test
    void chavesDiferentesNaoSeAfetam() {
        falhar(3);

        assertThatCode(() -> limite.verificar("10.0.0.2|ana@exemplo.dev")).doesNotThrowAnyException();
    }

    private void falhar(int vezes) {
        for (int i = 0; i < vezes; i++) {
            limite.registrarFalha(CHAVE);
        }
    }

    /** Clock cujo "agora" o teste pode mudar. */
    private static final class RelogioAjustavel extends Clock {

        private Instant agora;

        RelogioAjustavel(Instant agora) {
            this.agora = agora;
        }

        void avancar(Duration tempo) {
            agora = agora.plus(tempo);
        }

        @Override
        public Instant instant() {
            return agora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
