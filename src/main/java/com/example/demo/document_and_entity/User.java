package com.example.demo.document_and_entity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails; // ⭐️ 이거!
import java.util.Collection;
import java.util.Collections;

import java.time.LocalDateTime;

@Setter
@Getter
@Document(collection = "users")
public class User implements UserDetails {
    @Id
    private String id;

//    private String username;
    private String name;
    private String password;
    private String email;
    private String specialty;
    private String institution;
    private String role; // admin , user 분리해서 관리하기 위함
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String resetPasswordToken;
    private LocalDateTime resetTokenExpiryTime;

    // (1) 사용자의 권한(Role) 목록 반환
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // "role" 필드 값을 기반으로 "ROLE_" 접두사를 붙여 권한 객체 생성
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + this.role));
    }

    // (2) 사용자 이름(ID) 반환 (로그인 시 사용될 ID)
    @Override
    public String getUsername() {
        // 여기서는 이메일을 ID로 사용합니다.
        return this.email;
    }

    // (3) 비밀번호 반환
    // @Getter가 이미 getPassword()를 만들어주므로 별도 구현 X
    // @Override public String getPassword() { return this.password; }

    // (4) 계정 만료 여부 (특별히 관리 안 하면 true)
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    // (5) 계정 잠김 여부 (특별히 관리 안 하면 true)
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    // (6) 자격 증명(비밀번호) 만료 여부 (특별히 관리 안 하면 true)
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    // (7) 계정 활성화 여부 (특별히 관리 안 하면 true)
    @Override
    public boolean isEnabled() {
        return true;
    }
}
