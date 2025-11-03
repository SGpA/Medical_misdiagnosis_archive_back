package com.example.demo.config;

import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    // ✅ DaoAuthenticationProvider Bean 수정
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userService); // UserDetailsService 설정 (OK)
        authProvider.setPasswordEncoder(passwordEncoder); // ⭐️ 메서드 호출() 대신 멤버 변수 사용
        return authProvider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // (3-1) CORS 설정 (credentials 허용 필수)
                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(List.of("http://localhost:3000")); // 프론트 주소
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
                    config.setAllowedHeaders(List.of("*"));
                    config.setAllowCredentials(true); // ⭐️ 쿠키 허용
                    return config;
                }))
                // (3-3) ⭐️ 세션 저장 방식 설정 (STATELESS 아님!)
                .securityContext(context -> context.securityContextRepository(new HttpSessionSecurityContextRepository()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                                // 공개 경로 (permitAll)
                                .requestMatchers("/api/auth/**", "/api/cases/**", "/api/search", "/api/search/**" /* "/api/auth/register", "/api/auth/logout"*/).permitAll() // 로그인, 회원가입, 로그아웃 API
                                .requestMatchers(HttpMethod.GET, "/api/tags/unique").permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/chat").permitAll()
                                // .requestMatchers("/api/auth/forgot-password", "/api/auth/reset-password").permitAll() // 비밀번호 찾기
                                // .requestMatchers(HttpMethod.GET).permitAll() // 사례 조회

                                // ADMIN 권한
                                .requestMatchers("/api/admin/**" /*"/api/member/**", "/api/update_cases"*/).hasRole("ADMIN")
//                        .requestMatchers(HttpMethod.PATCH, "/api/admin/users/**").hasRole("ADMIN")
                                .requestMatchers(HttpMethod.POST, "/api/admin/cases/import").hasRole("ADMIN")

                                // 로그인 사용자만 (authenticated)
                                .requestMatchers("/api/users/**"/* "/api/mypage", "/api/saved", "/api/bookmark" */).authenticated()
//                        .requestMatchers("/api/users/bookmarks/**").authenticated()
//                        .requestMatchers("/api/users/profile").authenticated()
                                // 나머지 모든 요청은 인증 필요
                                .anyRequest().authenticated()
                )

                // (3-6) HTTP Basic 인증 비활성화
                .httpBasic(basic -> basic.disable())
                // (3-7) ⭐️ 인증 실패 시 401 응답 (리다이렉트 방지)
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) ->
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "인증되지 않은 사용자입니다.")
                ))
                .authenticationProvider(authenticationProvider());
        return http.build();
    }
}