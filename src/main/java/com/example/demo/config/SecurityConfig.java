package com.example.demo.config;

import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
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

    // CORS 허용 주소 (app.cors.allowed-origins, 쉼표로 여러 개 가능)
    @Value("${app.cors.allowed-origins:http://localhost:3000}")
    private List<String> allowedOrigins;

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    // DaoAuthenticationProvider Bean 수정
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userService); // UserDetailsService 설정 (OK)
        authProvider.setPasswordEncoder(passwordEncoder); // 메서드 호출() 대신 멤버 변수 사용
        return authProvider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // CORS 설정 (credentials 허용 필수)
                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(allowedOrigins); // 프론트 주소
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
                    config.setAllowedHeaders(List.of("*"));
                    config.setAllowCredentials(true); // 쿠키 허용
                    return config;
                }))
                // 세션 저장 방식 설정
                .securityContext(context -> context.securityContextRepository(new HttpSessionSecurityContextRepository()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                                // 사례 삭제는 관리자만. 아래 permitAll 보다 먼저 있어야 함 (위에서부터 처음 맞는 규칙 적용)
                                .requestMatchers(HttpMethod.DELETE, "/api/cases/**").hasRole("ADMIN")
                                // 사례 조회(GET)는 누구나
                                .requestMatchers(HttpMethod.GET, "/api/cases/**").permitAll()
                                // 커뮤니티 글·댓글 조회는 누구나, 작성은 로그인 필요 (수정·삭제 권한은 PostService 에서 확인)
                                .requestMatchers(HttpMethod.GET, "/api/posts", "/api/posts/**").permitAll()
                                // 공개 경로 (permitAll)
                                .requestMatchers("/api/auth/**", "/api/search", "/api/search/**" /* "/api/auth/register", "/api/auth/logout"*/).permitAll() // 로그인, 회원가입, 로그아웃 API
                                .requestMatchers(HttpMethod.GET, "/api/tags/unique").permitAll()
                                // /error 를 막아두면 실제 에러 대신 401 만 떠서 원인을 알 수 없음
                                .requestMatchers("/error").permitAll()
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

                // HTTP Basic 인증 비활성화
                .httpBasic(basic -> basic.disable())
                // 인증 실패 시 401 응답 (리다이렉트 방지)
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) ->
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "인증되지 않은 사용자입니다.")
                ))
                .authenticationProvider(authenticationProvider());
        return http.build();
    }
}
