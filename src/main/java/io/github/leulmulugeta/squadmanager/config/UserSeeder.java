package io.github.leulmulugeta.squadmanager.config;

import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.UserAccount;
import io.github.leulmulugeta.squadmanager.model.enums.UserRole;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import io.github.leulmulugeta.squadmanager.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;

@Configuration
@Profile("!test")
public class UserSeeder {

    @Bean
    @Order(2)
    CommandLineRunner initUsers(UserAccountRepository userAccountRepository,
                                PlayerRepository playerRepository,
                                PasswordEncoder passwordEncoder) {
        return args -> {
            if (userAccountRepository.count() == 0) {
                List<UserAccount> accounts = new ArrayList<>();

                accounts.add(UserAccount.builder()
                        .email("coach@equipe.fr")
                        .password(passwordEncoder.encode("coach1234"))
                        .role(UserRole.COACH)
                        .build());

                for (Player player : playerRepository.findAllByDeletedFalseOrderByPlayerIdAsc()) {
                    accounts.add(UserAccount.builder()
                            .email("player" + player.getLicenseNumber() + "@squadmanager.local")
                            .password(passwordEncoder.encode("player1234"))
                            .role(UserRole.PLAYER)
                            .player(player)
                            .build());
                }

                userAccountRepository.saveAll(accounts);
            }
        };
    }
}
