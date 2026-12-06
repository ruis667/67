package org.example.exercise;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("练习3：CustomUserDetailsService")
class Ex3_UserDetailsServiceTest extends TestSupport {

    @Autowired
    private UserDetailsService userDetailsService;

    @Test
    @DisplayName("能根据用户名加载用户，密码是数据库中的密文")
    void loadExistingUser() throws Exception {
        String username = randomUsername();
        register(username, "123456");

        UserDetails details = userDetailsService.loadUserByUsername(username);
        assertNotNull(details, "loadUserByUsername 不能返回 null");
        assertEquals(username, details.getUsername());
        assertTrue(details.getPassword().startsWith("$2"), "UserDetails 里的密码应该是数据库中的 BCrypt 密文");
    }

    @Test
    @DisplayName("用户拥有 ROLE_USER 和 book:delete 两个权限")
    void authorities() throws Exception {
        String username = randomUsername();
        register(username, "123456");

        Set<String> auths = userDetailsService.loadUserByUsername(username).getAuthorities()
                .stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        assertEquals(Set.of("ROLE_USER", "book:delete"), auths);
    }

    @Test
    @DisplayName("用户不存在时抛出 UsernameNotFoundException（不能返回 null）")
    void userNotFound() {
        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("no_such_user_xyz"));
    }
}
