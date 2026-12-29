package com.viniciusandrade.bilheteria.seguranca;

import java.time.Clock;
import java.time.Instant;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    static final String EMISSOR = "bilheteria";
    static final String CLAIM_PERFIL = "perfil";

    private final JwtEncoder encoder;
    private final JwtProperties propriedades;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, JwtProperties propriedades, Clock clock) {
        this.encoder = encoder;
        this.propriedades = propriedades;
        this.clock = clock;
    }

    public Token gerar(Authentication autenticacao) {
        var agora = Instant.now(clock);
        var expiraEm = agora.plus(propriedades.validade());
        var perfil = autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.replaceFirst("^ROLE_", ""))
                .findFirst()
                .orElseThrow();

        var claims = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .subject(autenticacao.getName())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .claim(CLAIM_PERFIL, perfil)
                .build();
        var cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();

        var valor = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new Token(valor, expiraEm, perfil);
    }

    public record Token(String valor, Instant expiraEm, String perfil) {
    }
}
