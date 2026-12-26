package com.viniciusandrade.bilheteria.ingresso;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viniciusandrade.bilheteria.comum.RecursoNaoEncontradoException;
import com.viniciusandrade.bilheteria.comum.RegraNegocioException;
import com.viniciusandrade.bilheteria.lote.LoteRepository;

@Service
public class VendaService {

    private final LoteRepository lotes;
    private final IngressoRepository ingressos;
    private final Clock clock;

    public VendaService(LoteRepository lotes, IngressoRepository ingressos, Clock clock) {
        this.lotes = lotes;
        this.ingressos = ingressos;
        this.clock = clock;
    }

    /**
     * Toda a venda acontece com o lote travado: checar o e-mail, baixar a quantidade e gravar o ingresso.
     * Como duas vendas do mesmo lote não rodam ao mesmo tempo, a checagem do e-mail também fica segura.
     */
    @Transactional
    public Ingresso vender(String codigoLote, String nome, String email) {
        var codigo = codigoLote.trim().toUpperCase(Locale.ROOT);
        var emailNormalizado = email.trim().toLowerCase(Locale.ROOT);

        var lote = lotes.buscarParaVenda(codigo)   // trava o lote até o fim da transação
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lote %s não encontrado".formatted(codigo)));

        if (ingressos.existsByLoteIdAndEmailParticipante(lote.getId(), emailNormalizado)) {
            throw new RegraNegocioException("%s já tem ingresso no lote %s".formatted(emailNormalizado, codigo));
        }

        var agora = LocalDateTime.now(clock);
        lote.reservarUm(agora);   // sem save: o lote é gerenciado pelo JPA e a mudança vai no commit
        return ingressos.save(new Ingresso(lote, nome.trim(), emailNormalizado, agora));
    }
}
