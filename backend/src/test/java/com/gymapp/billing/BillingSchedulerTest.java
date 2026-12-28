package com.gymapp.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.gymapp.shared.time.SchedulingConfig;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.support.SimpleTriggerContext;

/**
 * B19, passo 5: quando o job roda. Todo dia às 3h de São Paulo, e também ao subir a aplicação.
 *
 * Sobe só o agendador, com um BillingJob falso: não precisa de banco.
 */
class BillingSchedulerTest {

    private final BillingJob job = mock(BillingJob.class);

    private final ApplicationContextRunner app = new ApplicationContextRunner()
            .withUserConfiguration(SchedulingConfig.class, BillingScheduler.class)
            .withBean(BillingJob.class, () -> job)
            .withPropertyValues("app.billing.scheduler.enabled=true", "app.billing.scheduler.cron=0 0 3 * * *");

    @Test
    void rodaTodoDiaAsTresDeSaoPaulo() {
        app.run(context -> {
            var tasks = context.getBean(ScheduledAnnotationBeanPostProcessor.class).getScheduledTasks();

            assertThat(tasks).singleElement().satisfies(scheduled -> {
                CronTask task = (CronTask) scheduled.getTask();
                // meio-dia em Londres: a próxima é às 6h UTC do dia seguinte, que são 3h aqui
                Clock noon = Clock.fixed(Instant.parse("2027-01-09T12:00:00Z"), ZoneOffset.UTC);
                assertThat(task.getTrigger().nextExecution(new SimpleTriggerContext(noon)))
                        .isEqualTo("2027-01-10T06:00:00Z");
                task.getRunnable().run();
                verify(job).run();
            });
        });
    }

    @Test
    void rodaTambemQuandoAAplicacaoSobe() {
        app.run(context -> {
            context.publishEvent(new ApplicationReadyEvent(new SpringApplication(), new String[0], context.getSourceApplicationContext(), Duration.ZERO));

            verify(job).run();
        });
    }

    @Test
    void desligadoNaoExiste() {
        app.withPropertyValues("app.billing.scheduler.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(BillingScheduler.class));
    }
}
