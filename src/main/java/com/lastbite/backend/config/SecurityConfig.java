package com.lastbite.backend.config;

import com.lastbite.backend.security.CustomUserDetailsService;
import com.lastbite.backend.security.JwtAuthenticationFilter;
import com.lastbite.backend.security.JwtTokenProvider;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService customUserDetailsService;


    // ==============================
    // 비밀번호 암호화
    // ==============================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }


    // ==============================
    // Spring Security 설정
    // ==============================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(
                        jwtTokenProvider,
                        customUserDetailsService
                );

        http

                // REST API 기본 설정
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)

                // JWT 기반 세션 관리
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // API 접근 권한 설정
                .authorizeHttpRequests(auth -> auth

                        // ==============================
                        // 회원가입 및 로그인
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/signup",
                                "/api/auth/login"
                        ).permitAll()


                        // ==============================
                        // 판매자 전용 매장 API
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/stores"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/stores/me"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/stores/*"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/stores/*"
                        ).hasRole("SELLER")


                        // ==============================
                        // 판매자 전용 상품 API
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/products"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products/me",
                                "/api/products/me/**"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/products/*"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/products/*"
                        ).hasRole("SELLER")


                        // ==============================
                        // 판매자 전용 상품 이미지 API
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/products/*/images"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/products/*/images/*"
                        ).hasRole("SELLER")


                        // ==============================
                        // 공개 조회 API
                        // ==============================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products",
                                "/api/products/*",
                                "/api/categories",
                                "/api/stores/*",
                                "/api/stores/*/products"
                        ).permitAll()


                        // 나머지 API는 인증 필요
                        .anyRequest().authenticated()
                )

                // 인증 및 인가 오류 처리
                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, e) -> {

                                    response.setStatus(401);

                                    response.setContentType(
                                            "application/json;charset=UTF-8"
                                    );

                                    response.getWriter().write(
                                            "{\"message\":\"인증이 필요합니다.\"}"
                                    );
                                }
                        )

                        .accessDeniedHandler(
                                (request, response, e) -> {

                                    response.setStatus(403);

                                    response.setContentType(
                                            "application/json;charset=UTF-8"
                                    );

                                    response.getWriter().write(
                                            "{\"message\":\"접근 권한이 없습니다.\"}"
                                    );
                                }
                        )
                )

                // JWT 인증 필터 등록
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}