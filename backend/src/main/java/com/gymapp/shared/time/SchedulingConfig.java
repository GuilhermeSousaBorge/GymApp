package com.gymapp.shared.time;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga o @Scheduled. Sem isto, a anotação é ignorada em silêncio. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
