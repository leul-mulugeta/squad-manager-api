package io.github.leulmulugeta.squadmanager.security;

import io.github.leulmulugeta.squadmanager.model.UserAccount;
import io.github.leulmulugeta.squadmanager.model.enums.UserRole;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class UserAccountDetails implements UserDetails, CredentialsContainer {

    private final Integer userAccountId;
    private final String email;
    private @Nullable String password;
    private final UserRole role;
    private final @Nullable Integer playerId;
    private final boolean enabled;
    private final Collection<? extends GrantedAuthority> authorities;

    private UserAccountDetails(Integer userAccountId,
                               String email,
                               String password,
                               UserRole role,
                               @Nullable Integer playerId,
                               boolean enabled) {
        this.userAccountId = userAccountId;
        this.email = email;
        this.password = password;
        this.role = role;
        this.playerId = playerId;
        this.enabled = enabled;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    public static UserAccountDetails from(UserAccount userAccount) {
        Integer linkedPlayerId = userAccount.getPlayer() != null
                ? userAccount.getPlayer().getPlayerId()
                : null;
        boolean accountEnabled = userAccount.getPlayer() == null
                || !userAccount.getPlayer().isDeleted();

        return new UserAccountDetails(
                userAccount.getUserAccountId(),
                userAccount.getEmail(),
                userAccount.getPassword(),
                userAccount.getRole(),
                linkedPlayerId,
                accountEnabled
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public @Nullable String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }
}
