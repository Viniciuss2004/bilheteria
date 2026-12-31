package com.viniciusandrade.bilheteria.seguranca;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.crypto.spec.SecretKeySpec;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableConfigurationProperties({ JwtProperties.class, LoginProperties.class })
public class SegurancaConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, JsonMapper json) throws Exception {
        var entradaPadrao = new BearerTokenAuthenticationEntryPoint();

        http
                // Sem sessão e sem cookie: cada requisição traz o token. Por isso o CSRF não se aplica.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Lidas de cima para baixo: a mais específica vem primeiro
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/swagger-ui/**", "/swagger-ui.html",
                                "/v3/api-docs/**", "/actuator/health", "/error").permitAll()
                        // Telas e arquivos do front-end: são públicos, quem protege os dados é a API
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**", "/favicon.svg",
                                "/exemplo-importacao.csv", "/login", "/importacao").permitAll()
                        .requestMatchers("/api/importacoes/**").hasRole("ORGANIZADOR")
                        .requestMatchers(HttpMethod.GET, "/api/eventos/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/ingressos").hasAnyRole("ORGANIZADOR", "BILHETERIA")
                        .requestMatchers("/api/**").hasRole("ORGANIZADOR")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorDePerfil()))
                        // 401 e 403 também em ProblemDetail, como os outros erros da API
                        .authenticationEntryPoint((requisicao, resposta, erro) -> {
                            entradaPadrao.commence(requisicao, resposta, erro);   // cabeçalho WWW-Authenticate
                            escreverProblema(resposta, json, HttpStatus.UNAUTHORIZED, "Não autenticado",
                                    "Envie um token válido no cabeçalho Authorization: Bearer");
                        })
                        .accessDeniedHandler((requisicao, resposta, erro) -> escreverProblema(resposta, json,
                                HttpStatus.FORBIDDEN, "Acesso negado", "Seu perfil não tem permissão para esta ação")));

        return http.build();
    }

    /** Lê a claim "perfil" do token e a transforma na authority ROLE_<perfil>, usada pelo hasRole. */
    private static JwtAuthenticationConverter conversorDePerfil() {
        var perfis = new JwtGrantedAuthoritiesConverter();
        perfis.setAuthoritiesClaimName(TokenService.CLAIM_PERFIL);
        perfis.setAuthorityPrefix("ROLE_");

        var conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(perfis);
        return conversor;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Usado só no login: busca o usuário e compara a senha com o hash BCrypt. */
    @Bean
    AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder senhas) {
        var provedor = new DaoAuthenticationProvider(usuarios);
        provedor.setPasswordEncoder(senhas);
        return new ProviderManager(provedor);
    }

    @Bean
    JwtEncoder jwtEncoder(JwtProperties propriedades) {
        return NimbusJwtEncoder.withSecretKey(chave(propriedades)).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties propriedades) {
        var decoder = NimbusJwtDecoder.withSecretKey(chave(propriedades)).macAlgorithm(MacAlgorithm.HS256).build();
        // Além da assinatura e da validade (padrão), exige que o token tenha sido emitido por esta API
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(TokenService.EMISSOR)));
        return decoder;
    }

    private static SecretKeySpec chave(JwtProperties propriedades) {
        return new SecretKeySpec(propriedades.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private static void escreverProblema(HttpServletResponse resposta, JsonMapper json, HttpStatus status,
            String titulo, String detalhe) throws IOException {
        var problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        resposta.setStatus(status.value());
        resposta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(resposta.getOutputStream(), problema);
    }
}
