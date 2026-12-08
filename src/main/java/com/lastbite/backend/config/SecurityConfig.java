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
import jakarta.servlet.DispatcherType;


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

                .csrf(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .logout(AbstractHttpConfigurer::disable)

                .requestCache(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // 내부 오류 응답 처리 허용
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // 기존 회원가입 및 로그인 권한 설정

                        // ==============================
                        // 회원가입 및 로그인
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/signup",
                                "/api/auth/login"
                        ).permitAll()


                        // ==============================
                        // 판매자 매장 관리
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/stores"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/stores/me",
                                "/api/stores/addresses"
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
                        // 판매자 상품 관리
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
                        // 판매자 상품 이미지 관리
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/products/*/images"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/products/*/images/*"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products/*/images"
                        ).hasRole("SELLER")


                        // ==============================
                        // 소비자 예약 관리
                        // ==============================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reservations"
                        ).hasRole("CONSUMER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reservations/me",
                                "/api/reservations/me/**"
                        ).hasRole("CONSUMER")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/reservations/*/cancel"
                        ).hasRole("CONSUMER")


                        // ==============================
                        // 판매자 예약 관리
                        // ==============================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reservations/seller",
                                "/api/reservations/seller/**"
                        ).hasRole("SELLER")


                        // ==============================
                        // 소비자 픽업 관리
                        // ==============================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/pickups/me/**"
                        ).hasRole("CONSUMER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/pickups/*/qr"
                        ).hasRole("CONSUMER")


                        // ==============================
                        // 판매자 픽업 관리
                        // ==============================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/pickups/seller",
                                "/api/pickups/seller/**"
                        ).hasRole("SELLER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/pickups/verify",
                                "/api/pickups/*/complete"
                        ).hasRole("SELLER")


                        // ==============================
                        // 공개 조회 API
                            .requestMatchers(
                                    HttpMethod.GET,
                                    "/api/products",
                                    "/api/products/*",
                                    "/api/categories",
                                    "/api/stores/map",
                                    "/api/stores/*",
                                    "/api/stores/*/products"
                            ).permitAll()


                        // ==============================
                        // 그 외 인증 필요
                        // ==============================

                        .anyRequest().authenticated()
                )


                // ==============================
                // 인증 및 권한 오류 처리
                // ==============================

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, authException) -> {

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
                                (request, response, accessDeniedException) -> {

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


                // ==============================
                // JWT 인증 필터
                // ==============================

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}