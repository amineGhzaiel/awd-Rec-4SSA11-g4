package org.example.depot_condidature.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSetUnavailableException;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Exige un access token valide de Keycloak (realm jobboard, RS256) sur toutes les routes metier.
 * La signature est verifiee avec les cles publiques de Keycloak (JWKS), mises en cache.
 * Routes publiques : /api/auth, Swagger, Actuator. Aucun controle si le JWT est desactive.
 * Si jwt.identity-header / jwt.identity-param sont definis, l'identifiant du compte
 * (claim "sub") remplace la valeur envoyee par le client : impossible d'agir pour un autre compte.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final List<String> PUBLIC_PATHS =
            List.of("/api/auth", "/actuator", "/swagger-ui", "/v3/api-docs", "/error", "/favicon.ico");

    private final JwtState state;
    private final DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
    private final String identityHeader;
    private final String identityParam;

    public JwtAuthFilter(JwtState state,
                         @Value("${jwt.issuer:http://localhost:8098/realms/jobboard}") String issuer,
                         @Value("${jwt.jwks-url:${jwt.issuer:http://localhost:8098/realms/jobboard}/protocol/openid-connect/certs}") URI jwksUrl,
                         @Value("${jwt.identity-header:}") String identityHeader,
                         @Value("${jwt.identity-param:}") String identityParam) throws IOException {
        this.state = state;
        processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256,
                JWKSourceBuilder.create(jwksUrl.toURL()).retrying(true).build()));
        // "typ" = Bearer : un ID token, signe par la meme cle, n'est pas accepte
        processor.setJWTClaimsSetVerifier(new DefaultJWTClaimsVerifier<>(
                new JWTClaimsSet.Builder().issuer(issuer).claim("typ", "Bearer").build(), Set.of("sub", "exp")));
        this.identityHeader = identityHeader;
        this.identityParam = identityParam;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!state.isEnabled() || "OPTIONS".equals(request.getMethod())
                || PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            chain.doFilter(request, response);
            return;
        }
        String authorization = request.getHeader("Authorization");
        JWTClaimsSet claims = null;
        try {
            if (authorization != null && authorization.startsWith("Bearer ")) {
                claims = processor.process(authorization.substring(7).trim(), null);
            }
        } catch (JWKSetUnavailableException e) {
            refuser(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Service Unavailable", "Keycloak injoignable, impossible de verifier le token");
            return;
        } catch (Exception e) {
            logger.debug("Token refuse : " + e.getMessage());
        }
        if (claims == null) {
            refuser(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized",
                    "Token Keycloak manquant, invalide ou expire (POST /api/auth/login pour en obtenir un)");
            return;
        }
        chain.doFilter(new IdentityRequest(request, claims.getSubject()), response);
    }

    private static void refuser(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":" + status + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }

    /** Remplace l'en-tete / le parametre d'identite par le "sub" du JWT. */
    private class IdentityRequest extends HttpServletRequestWrapper {

        private final String subject;

        IdentityRequest(HttpServletRequest request, String subject) {
            super(request);
            this.subject = subject;
        }

        private boolean isIdentityHeader(String name) {
            return !identityHeader.isEmpty() && identityHeader.equalsIgnoreCase(name);
        }

        private boolean isIdentityParam(String name) {
            return !identityParam.isEmpty() && identityParam.equals(name);
        }

        @Override
        public String getHeader(String name) {
            return isIdentityHeader(name) ? subject : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return isIdentityHeader(name) ? Collections.enumeration(List.of(subject)) : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
            if (!identityHeader.isEmpty()) {
                names.add(identityHeader);
            }
            return Collections.enumeration(names);
        }

        @Override
        public String getParameter(String name) {
            return isIdentityParam(name) ? subject : super.getParameter(name);
        }

        @Override
        public String[] getParameterValues(String name) {
            return isIdentityParam(name) ? new String[]{subject} : super.getParameterValues(name);
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            Map<String, String[]> map = new LinkedHashMap<>(super.getParameterMap());
            if (!identityParam.isEmpty()) {
                map.put(identityParam, new String[]{subject});
            }
            return map;
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.enumeration(getParameterMap().keySet());
        }
    }
}
