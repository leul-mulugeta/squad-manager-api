package io.github.leulmulugeta.squadmanager.config;

import io.github.leulmulugeta.squadmanager.model.Player;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerPosition;
import io.github.leulmulugeta.squadmanager.model.enums.PlayerStatus;
import io.github.leulmulugeta.squadmanager.repository.PlayerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Configuration
@Profile("!test")
public class PlayerSeeder {

    @Bean
    @Order(1)
    CommandLineRunner initDatabase(PlayerRepository playerRepository) {
        return args -> {
            if (playerRepository.count() == 0) {
                Player maignan = Player.builder()
                        .licenseNumber(1001)
                        .firstName("Mike")
                        .lastName("Maignan")
                        .birthDate(LocalDate.of(1995, 7, 3))
                        .height(191)
                        .weight(new BigDecimal("89.0"))
                        .position(PlayerPosition.GOALKEEPER)
                        .status(PlayerStatus.ACTIVE)
                        .build();

                Player konate = Player.builder()
                        .licenseNumber(1002)
                        .firstName("Ibrahima")
                        .lastName("Konaté")
                        .birthDate(LocalDate.of(1999, 5, 25))
                        .height(194)
                        .weight(new BigDecimal("95.0"))
                        .position(PlayerPosition.DEFENDER)
                        .status(PlayerStatus.INJURED)
                        .build();

                Player tchouameni = Player.builder()
                        .licenseNumber(1003)
                        .firstName("Aurélien")
                        .lastName("Tchouaméni")
                        .birthDate(LocalDate.of(2000, 1, 27))
                        .height(187)
                        .weight(new BigDecimal("81.0"))
                        .position(PlayerPosition.MIDFIELDER)
                        .status(PlayerStatus.SUSPENDED)
                        .build();

                Player mbappe = Player.builder()
                        .licenseNumber(1004)
                        .firstName("Kylian")
                        .lastName("Mbappé")
                        .birthDate(LocalDate.of(1998, 12, 20))
                        .height(178)
                        .weight(new BigDecimal("75.0"))
                        .position(PlayerPosition.FORWARD)
                        .status(PlayerStatus.ABSENT)
                        .build();

                playerRepository.saveAll(List.of(maignan, konate, tchouameni, mbappe));
            }
        };
    }
}
