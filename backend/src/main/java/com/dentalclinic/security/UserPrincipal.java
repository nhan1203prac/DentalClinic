package com.dentalclinic.security;

import java.util.Collection;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;

// Người dùng đang đăng nhập; controller lấy accountId từ đây để kiểm tra quyền sở hữu dữ liệu
@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
public class UserPrincipal implements UserDetails {

    private final Integer accountId;
    private final String username;
    private final String role;
    private final boolean active;

    public static UserPrincipal of(Account account) {
        return new UserPrincipal(account.getAccountId(), account.getUsername(), account.getRole().name(),
                account.getStatus() == AccountStatus.hoat_dong);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()));
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
