package io.github.leulmulugeta.squadmanager.security;

import io.github.leulmulugeta.squadmanager.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserAccountDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email)
                .map(UserAccountDetails::from)
                .orElseThrow(() -> new UsernameNotFoundException("L'utilisateur n'existe pas."));
    }
}
