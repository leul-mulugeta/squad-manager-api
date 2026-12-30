package io.github.leulmulugeta.squadmanager.service;

import io.github.leulmulugeta.squadmanager.dto.JwtResponse;
import io.github.leulmulugeta.squadmanager.dto.LoginRequest;
import io.github.leulmulugeta.squadmanager.security.TokenGenerator;
import io.github.leulmulugeta.squadmanager.security.UserAccountDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenGenerator tokenGenerator;

    public JwtResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        if (!(authentication.getPrincipal() instanceof UserAccountDetails userDetails)) {
            throw new IllegalStateException("Le principal authentifié doit être un UserAccountDetails.");
        }

        String token = tokenGenerator.generateJwtToken(userDetails.getUsername());

        return JwtResponse.builder()
                .token(token)
                .email(userDetails.getUsername())
                .role(userDetails.getRole())
                .playerId(userDetails.getPlayerId())
                .build();
    }
}
