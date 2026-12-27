package com.gymapp.shared.time;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * "Hoje" é o dia na academia, e não o do servidor: em UTC o dia vira às 21h daqui.
 * Quem precisa da data injeta o Clock e usa LocalDate.now(clock).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(){
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }
}
