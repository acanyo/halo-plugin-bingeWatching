package cc.lik.bingeWatching;

import cc.lik.bingeWatching.entity.HandsomeMovie;
import java.util.Optional;
import org.springframework.stereotype.Component;
import run.halo.app.extension.Scheme;
import run.halo.app.extension.SchemeManager;
import run.halo.app.extension.index.IndexSpecs;
import run.halo.app.plugin.BasePlugin;
import run.halo.app.plugin.PluginContext;

/**
 * <p>Plugin main class to manage the lifecycle of the plugin.</p>
 * <p>This class must be public and have a public constructor.</p>
 * <p>Only one main class extending {@link BasePlugin} is allowed per plugin.</p>
 *
 * @author guqing
 * @since 1.0.0
 */
@Component
public class BingeWatchingPlugin extends BasePlugin {
    private final SchemeManager schemeManager;

    public BingeWatchingPlugin(PluginContext pluginContext, SchemeManager schemeManager) {
        super(pluginContext);
        this.schemeManager = schemeManager;
    }

    @Override
    public void start() {
        schemeManager.register(HandsomeMovie.class, indexSpecs -> {
            indexSpecs.add(IndexSpecs.<HandsomeMovie, String>single("spec.vodName", String.class)
                .indexFunc(movie -> Optional.ofNullable(movie.getSpec())
                    .map(HandsomeMovie.HandsomeMovieSpec::getVodName)
                    .orElse(null)));
            indexSpecs.add(IndexSpecs.<HandsomeMovie, String>single("spec.vodEn", String.class)
                .indexFunc(movie -> Optional.ofNullable(movie.getSpec())
                    .map(HandsomeMovie.HandsomeMovieSpec::getVodEn)
                    .orElse(null)));
            indexSpecs.add(IndexSpecs.<HandsomeMovie, String>single("spec.status", String.class)
                .indexFunc(movie -> Optional.ofNullable(movie.getSpec())
                    .map(HandsomeMovie.HandsomeMovieSpec::getStatus)
                    .orElse(null)));
            indexSpecs.add(IndexSpecs.<HandsomeMovie, String>single("spec.newSeen", String.class)
                .indexFunc(movie -> Optional.ofNullable(movie.getSpec())
                    .map(HandsomeMovie.HandsomeMovieSpec::getNewSeen)
                    .orElse(null)));
            indexSpecs.add(IndexSpecs.<HandsomeMovie, String>single("spec.vodContent", String.class)
                .indexFunc(movie -> Optional.ofNullable(movie.getSpec())
                    .map(HandsomeMovie.HandsomeMovieSpec::getVodContent)
                    .orElse(null)));
        });
    }

    @Override
    public void stop() {
        Scheme scheme = schemeManager.get(HandsomeMovie.class);
        schemeManager.unregister(scheme);
    }
}
