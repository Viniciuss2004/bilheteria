package com.viniciusandrade.bilheteria.seguranca;

import java.time.Instant;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager autenticador;
    private final TokenService tokens;
    private final LimiteTentativasLogin limite;

    public AuthController(AuthenticationManager autenticador, TokenService tokens, LimiteTentativasLogin limite) {
        this.autenticador = autenticador;
        this.tokens = tokens;
        this.limite = limite;
    }

    @PostMapping("/login")
    public RespostaLogin login(@RequestBody @Valid Login dados, HttpServletRequest requisicao) {
        var email = dados.email().trim().toLowerCase(Locale.ROOT);
        var chave = requisicao.getRemoteAddr() + "|" + email;
        limite.verificar(chave);

        try {
            var autenticacao = autenticador.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, dados.senha()));
            limite.registrarSucesso(chave);
            var token = tokens.gerar(autenticacao);
            return new RespostaLogin(token.valor(), "Bearer", token.expiraEm(), token.perfil());
        } catch (AuthenticationException e) {
            limite.registrarFalha(chave);
            // Mesma mensagem para e-mail inexistente e senha errada: não revela quem tem conta
            throw new BadCredentialsException("E-mail ou senha inválidos");
        }
    }

    public record Login(@NotBlank String email, @NotBlank String senha) {
    }

    public record RespostaLogin(String token, String tipo, Instant expiraEm, String perfil) {
    }
}
