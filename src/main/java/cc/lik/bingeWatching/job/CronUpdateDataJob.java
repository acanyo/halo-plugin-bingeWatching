package cc.lik.bingeWatching.job;

import static run.halo.app.extension.index.query.Queries.equal;

import cc.lik.bingeWatching.entity.HandsomeMovie;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import run.halo.app.extension.ListOptions;
import run.halo.app.extension.ReactiveExtensionClient;

@Component
@EnableScheduling
@AllArgsConstructor
@Slf4j
public class CronUpdateDataJob {
    private ReactiveExtensionClient client;

    @Scheduled(cron = "0 0 1 * * ?")
    public void update() {
        int currentDayOfWeek = LocalDateTime.now().getDayOfWeek().getValue();
        log.info("当前是周{}", currentDayOfWeek);

        var listOptions = ListOptions.builder()
            .fieldQuery(equal("spec.status", "观看中"))
            .build();

        client.listAll(HandsomeMovie.class, listOptions, Sort.unsorted())
            .filter(movie -> {
                if (movie.getSpec() == null) {
                    return false;
                }
                String updateCycle = movie.getSpec().getUpdateCycle();
                String seen = movie.getSpec().getSeen();
                if (updateCycle == null || updateCycle.isBlank()
                    || seen == null || seen.isBlank()) {
                    return false;
                }
                return Arrays.stream(updateCycle.split(","))
                    .map(String::trim)
                    .anyMatch(day -> day.equals(String.valueOf(currentDayOfWeek)));
            })
            .flatMap(movie -> {
                try {
                    String currentSeen = Optional.ofNullable(movie.getSpec().getNewSeen())
                        .orElse("0");
                    int newSpec = Integer.parseInt(currentSeen);
                    movie.getSpec().setNewSeen(String.valueOf(newSpec + 1));
                    return client.update(movie);
                } catch (NumberFormatException e) {
                    log.error("更新电影集数失败，当前集数格式错误: {}", movie.getSpec().getSeen(), e);
                    return Mono.empty();
                }
            })
            .timeout(Duration.ofSeconds(30))
            .onErrorResume(e -> {
                log.error("更新电影集数失败", e);
                return Mono.empty();
            })
            .subscribe();
    }
}
