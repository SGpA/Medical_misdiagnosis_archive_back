package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // 🔽 '/api/update_cases'를 이쪽으로 옮겨주세요 🔽
                        .requestMatchers("/api/update", "/api/member/**", "/api/update_cases").hasRole("ADMIN")
                        // .requestMatchers("/api/update_cases").hasRole("USER") // ◀◀◀ 이 줄은 삭제!
                        .requestMatchers("/api/mypage", "/api/saved", "/api/bookmark").authenticated()
                        .anyRequest().permitAll()
                )

                // 🔽 로그인/로그아웃 설정도 추가하는 것이 좋습니다 🔽
                .formLogin(form -> form
                        .loginPage("/users/login_user") // 직접 만드신 로그인 페이지 주소
                        .loginProcessingUrl("/users/login_user") // 로그인 form이 데이터를 보낼 주소
                        .defaultSuccessUrl("/home", true) // 로그인 성공 시 이동할 주소
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/users/logout_user") // 로그아웃 경로
                        .logoutSuccessUrl("/home") // 로그아웃 성공 시 이동할 경로
                )
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                );

        return http.build();
    }
}