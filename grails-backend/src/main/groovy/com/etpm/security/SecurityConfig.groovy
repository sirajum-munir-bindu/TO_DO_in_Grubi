package com.etpm.security

import com.etpm.cache.ValkeyCacheService
import com.etpm.config.AppConfig
import com.etpm.errors.ErrorResponseHelper
import com.etpm.repository.UserRepository
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.transform.CompileStatic
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@CompileStatic
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

    private final AppConfig appConfig
    private final JwtService jwtService
    private final ValkeyCacheService valkey
    private final UserRepository userRepository
    private final ObjectMapper objectMapper

    SecurityConfig(
        AppConfig appConfig,
        JwtService jwtService,
        ValkeyCacheService valkey,
        UserRepository userRepository,
        ObjectMapper objectMapper
    ) {
        this.appConfig = appConfig
        this.jwtService = jwtService
        this.valkey = valkey
        this.userRepository = userRepository
        this.objectMapper = objectMapper
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtService, valkey, userRepository, objectMapper)

        http
            .csrf { csrf -> csrf.disable() }
            .cors { cors -> cors.configurationSource(corsConfigurationSource()) }
            .sessionManagement { sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .httpBasic { hb -> hb.disable() }
            .formLogin { fl -> fl.disable() }
            .logout { lo -> lo.disable() }
            .headers { headers ->
                headers.frameOptions { fo -> fo.deny() }
                headers.contentTypeOptions { }
                headers.referrerPolicy { rp ->
                    rp.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)
                }
                headers.xssProtection { xss -> xss.disable() }
            }
            .exceptionHandling { ex ->
                ex.authenticationEntryPoint { HttpServletRequest req, HttpServletResponse res, _ ->
                    writeJsonError(req, res, 401, 'UNAUTHORIZED', 'Authentication required')
                }
                ex.accessDeniedHandler { HttpServletRequest req, HttpServletResponse res, _ ->
                    writeJsonError(req, res, 403, 'FORBIDDEN', 'Access denied')
                }
            }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers(HttpMethod.OPTIONS, '/**').permitAll()
                    .requestMatchers(
                        '/health/live',
                        '/health/ready',
                        '/api/openapi.yaml',
                        '/api/docs',
                        '/api/auth/login',
                        '/api/auth/refresh',
                        '/api/auth/logout',
                        '/error'
                    ).permitAll()
                    .requestMatchers('/api/**').authenticated()
                    .anyRequest().permitAll()
            }
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter)

        return http.build()
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration()
        config.allowedOriginPatterns = appConfig.corsOriginsList
        config.allowedMethods = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS']
        config.allowedHeaders = ['Accept', 'Content-Type', 'Authorization', 'X-Request-Id', 'X-Requested-With']
        config.exposedHeaders = ['X-Request-Id']
        config.allowCredentials = true
        config.maxAge = 3600L

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration('/**', config)
        return source
    }

    private void writeJsonError(HttpServletRequest req, HttpServletResponse res, int status, String code, String msg) {
        String reqId = ErrorResponseHelper.requestId(req)
        res.status = status
        res.contentType = MediaType.APPLICATION_JSON_VALUE
        res.characterEncoding = 'UTF-8'
        res.writer.write(objectMapper.writeValueAsString(ErrorResponseHelper.errorBody(code, msg, reqId)))
    }
}
