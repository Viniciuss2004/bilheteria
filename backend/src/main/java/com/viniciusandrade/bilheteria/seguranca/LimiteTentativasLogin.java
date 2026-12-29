package com.viniciusandrade.bilheteria.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Bloqueia o login depois de N senhas erradas dentro de uma janela de tempo, contra força bruta.
 * A chave é IP + e-mail: errar a senha de outra pessoa não bloqueia o login dela de outro lugar.
 *
 * Limitação: fica na memória de uma instância. Com várias instâncias, ou depois de reiniciar,
 * a contagem não é compartilhada. A evolução seria guardar no Redis.
 */
@Component
public class LimiteTentativasLogin {

    private static final int LIMPAR_ACIMA_DE = 10_000;

    private final Map<String, Falhas> falhas = new ConcurrentHashMap<>();
    private final LoginProperties propriedades;
    private final Clock clock;

    public LimiteTentativasLogin(LoginProperties propriedades, Clock clock) {
        this.propriedades = propriedades;
        this.clock = clock;
    }

    /** Lança LoginBloqueadoException se a chave já esgotou as tentativas da janela atual. */
    public void verificar(String chave) {
        var registro = falhas.get(chave);
        var agora = Instant.now(clock);
        if (registro != null && !registro.expirou(agora, propriedades.janela())
                && registro.quantidade() >= propriedades.maxTentativas()) {
            var liberaEm = registro.inicio().plus(propriedades.janela());
            throw new LoginBloqueadoException(Duration.between(agora, liberaEm));
        }
    }

    public void registrarFalha(String chave) {
        var agora = Instant.now(clock);
        if (falhas.size() > LIMPAR_ACIMA_DE) {
            falhas.values().removeIf(registro -> registro.expirou(agora, propriedades.janela()));
        }
        // compute é atômico por chave: duas falhas simultâneas não se perdem
        falhas.compute(chave, (k, registro) -> registro == null || registro.expirou(agora, propriedades.janela())
                ? new Falhas(1, agora)
                : new Falhas(registro.quantidade() + 1, registro.inicio()));
    }

    public void registrarSucesso(String chave) {
        falhas.remove(chave);
    }

    private record Falhas(int quantidade, Instant inicio) {

        boolean expirou(Instant agora, Duration janela) {
            return !agora.isBefore(inicio.plus(janela));
        }
    }
}
