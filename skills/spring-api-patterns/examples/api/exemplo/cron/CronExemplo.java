package api.exemplo.cron;

import api.exemplo.service.ExemploService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Once a day, deactivates the examples that haven't been updated recently.
 *
 * <p>The job only schedules: all the rules are in the service. {@code @SchedulerLock} ensures that, with
 * several replicas of the API running, only one runs at a time.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "agendamento.habilitado", havingValue = "true")
public class CronExemplo {

    private final ExemploService exemploService;

    @Scheduled(cron = "0 0 2 * * *")
    @SchedulerLock(name = "api-exemplo.CronExemplo_inativarSemAtualizacao", lockAtLeastFor = "1m")
    public void inativarSemAtualizacao() {
        try {
            exemploService.inativarSemAtualizacao();
        } catch (Exception e) {
            log.error("ERRO CRON CronExemplo", e);
        }
    }
}
