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

    // ✅ [수정] CORS 허용 주소 (쉼표로 여러 개 지정 가능). 미지정 시 http://localhost:3000
    @Value("${app.cors.allowed-origins:http://localhost:3000}")
    private List<String> allowedOrigins;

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
                    // ✅ [수정] 프론트 주소를 설정값(app.cors.allowed-origins)으로 받도록 변경. 기본값은 기존과 동일한 localhost:3000.
                    //    성능 측정용으로 별도 포트(3001)의 프론트를 띄울 때만 실행 인자로 추가 허용.
                    config.setAllowedOrigins(allowedOrigins); // 프론트 주소
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
                    config.setAllowedHeaders(List.of("*"));
                    config.setAllowCredentials(true); // ⭐️ 쿠키 허용
                    return config;
                }))
                // (3-3) ⭐️ 세션 저장 방식 설정 (STATELESS 아님!)
                .securityContext(context -> context.securityContextRepository(new HttpSessionSecurityContextRepository()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                                // ✅ [수정] 사례 삭제는 관리자만 가능
                                //    기존: 아래 "/api/cases/**" permitAll 이 HTTP 메서드 구분 없이 먼저 매칭돼서
                                //    DELETE /api/cases/{id} 를 로그인하지 않은 사람도 호출할 수 있었음 (규칙은 위에서부터 처음 맞는 것이 적용됨)
                                .requestMatchers(HttpMethod.DELETE, "/api/cases/**").hasRole("ADMIN")
                                // ✅ [수정] 사례 상세 조회는 GET 만 공개 (그 외 메서드는 아래 규칙에 따라 인증 필요)
                                .requestMatchers(HttpMethod.GET, "/api/cases/**").permitAll()
                                // ✅ [추가] 커뮤니티 게시판: 글·댓글 읽기(GET)는 공개, 쓰기·수정·삭제는 아래 anyRequest().authenticated() 로 로그인 필요
                                //    (수정·삭제 권한(작성자/관리자) 검사는 PostService 에서 처리)
                                .requestMatchers(HttpMethod.GET, "/api/posts", "/api/posts/**").permitAll()
                                // 공개 경로 (permitAll)
                                .requestMatchers("/api/auth/**", "/api/search", "/api/search/**" /* "/api/auth/register", "/api/auth/logout"*/).permitAll() // 로그인, 회원가입, 로그아웃 API
                                .requestMatchers(HttpMethod.GET, "/api/tags/unique").permitAll()
                                // ✅ [수정] 컨트롤러에서 예외가 나면 Spring Boot가 /error 로 포워드하는데,
                                //    /error 가 인증 필요 경로라서 실제 오류(500/404) 대신 401이 내려가고 원인이 가려졌음.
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