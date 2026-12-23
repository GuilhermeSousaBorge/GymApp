package com.gymapp.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Segurança web da API. Fluxo de cada requisição protegida:
 *
 *   1. accessTokenFromCookie()   -> acha o JWT no cookie "access_token"
 *   2. jwtDecoder()              -> confere assinatura e validade (falhou = 401, o controller nem roda)
 *   3. roleToAuthority()         -> claim "role" = "ADMIN" vira a permissão "ROLE_ADMIN"
 *   4. seu controller            -> recebe o Jwt já validado em @AuthenticationPrincipal
 *
 * O PasswordEncoder fica no PasswordConfig, separado: testes de fatia (@DataJpaTest)
 * não sobem a parte web, e importar esta classe neles quebraria.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ACCESS_TOKEN_COOKIE = "access_token";

    // ---------------------------------------------------------------- JWT

    /**
     * Chave do HS256: o MESMO segredo assina (encoder) e confere (decoder).
     * O HS256 exige no mínimo 256 bits, por isso o .env pede 32+ caracteres.
     */
    private SecretKey signingKey(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** Usado pelo TokenService para gerar o access token. */
    @Bean
    public JwtEncoder jwtEncoder(@Value("${app.jwt.secret}") String secret) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey(secret)));
    }

    /**
     * Usado pelo Spring Security em toda requisição para validar o token.
     * Já confere a assinatura e o "exp" (com 60 s de tolerância de relógio).
     * O macAlgorithm precisa ser o mesmo do JwsHeader do TokenService.
     */
    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String secret) {
        return NimbusJwtDecoder.withSecretKey(signingKey(secret))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    // ---------------------------------------------------------------- cadeia de filtros

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ProblemDetailAuthenticationEntryPoint problemDetailAuthenticationEntryPoint,
            ProblemDetailAccessDeniedHandler problemDetailAccessDeniedHandler) throws Exception {
        http
                // CSRF desligado só por enquanto: volta no B9, com o cookie XSRF-TOKEN
                .csrf(CsrfConfigurer::spa)

                // Sem sessão no servidor: cada requisição se autentica sozinha pelo cookie
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // O que é público; todo o resto exige estar logado.
                // (B7 vai liberar /api/auth/login e /api/auth/refresh aqui)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/logout", "/api/auth/refresh", "/api/auth/csrf", "/api/auth/password/set", "/api/auth/password/forgot").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(problemDetailAuthenticationEntryPoint)
                        .accessDeniedHandler(problemDetailAccessDeniedHandler)
                )
                // "Resource server" = esta API valida tokens (não emite login de terceiros)
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(accessTokenFromCookie())
                        .authenticationEntryPoint(problemDetailAuthenticationEntryPoint)
                        .accessDeniedHandler(problemDetailAccessDeniedHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(roleToAuthority())));

        return http.build();
    }

    /**
     * Por padrão o Spring procura "Authorization: Bearer xxx".
     * Aqui trocamos para ler SÓ do cookie (ADR 004). Devolver null = "não há token" = 401.
     */
    private BearerTokenResolver accessTokenFromCookie() {
        return (HttpServletRequest request) -> {
            if(request.getRequestURI().startsWith("/api/auth/")) return null;
            Cookie[] cookies = request.getCookies();
            if (cookies == null) {
                return null;
            }
            return Arrays.stream(cookies)
                    .filter(cookie -> ACCESS_TOKEN_COOKIE.equals(cookie.getName()))
                    .map(Cookie::getValue)
                    .findFirst()
                    .orElse(null);
        };
    }

    /**
     * O Spring decide acesso por "authorities". hasRole("ADMIN") procura "ROLE_ADMIN",
     * então o claim "role" = "ADMIN" do nosso token vira "ROLE_ADMIN".
     */
    private JwtAuthenticationConverter roleToAuthority() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt ->
                List.of(new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString("role"))));
        return converter;
    }
}
