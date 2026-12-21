package megalodonte.router.v5;

import javafx.stage.Stage;
import megalodonte.application.Context;
import megalodonte.base.route.RouteResult;
import megalodonte.base.route.RouteTable;
import megalodonte.base.route.RouterBase;
import megalodonte.base.route.ScreenManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Central routing manager responsible ONLY for navigation.
 *
 * <p>Route storage ({@link RouteTable}) and window spawning
 * ({@code megalodonte.base.route.v2.ScreenContextBase}) live in megalodonte-base.</p>
 *
 * <p>Example Usage:</p>
 * <pre>{@code
 * RouteTable table = new RouteTable(new AppRoutes().routes(), AppRoutes.Screens.SPLASH.name());
 * context.useRouter(new Router(table)).start();
 *
 * // Inside a screen:
 * ctx.navigate("about");           // navigate the current window
 * ctx.spawnWindow("user/123");     // spawn a new window
 * }</pre>
 *
 * <p>Navigation model: each window ({@link Stage}) shows exactly one screen and there is no
 * history. Navigating replaces the window's current screen: the old screen's async scope is
 * cancelled and it receives {@code onDestroy()}, then the new screen is created by its
 * route's factory, rendered and receives {@code onMount()} before the result is returned,
 * that is, before the caller puts the view on the stage. Navigating to the path already
 * shown creates a fresh screen instance as well. A path that matches no route throws before
 * the current screen is touched; a factory or render failure is reported and thrown after
 * the old screen was already destroyed.</p>
 *
 * <p>All methods must run on the JavaFX Application Thread. The router is not thread-safe.</p>
 */
public final class Router implements RouterBase {
    private static final Logger log = LoggerFactory.getLogger(Router.class);

    private final RouteTable table;
    private final ScreenManager screens;
    private Context boundContext;

    /**
     * Creates a router backed by the application's route table. Navigation is only possible
     * after {@link #bind(Context)}, which {@code Context.useRouter} does.
     *
     * @param table route definitions and the entrypoint path; must not be null
     * @throws NullPointerException if {@code table} is null
     */
    public Router(RouteTable table) {
        this.table = table;
        this.screens = new ScreenManager(table);
        log.info("Router initialized with {} route(s), entrypoint: '{}'", table.routes().size(), table.entrypoint());
    }

    /**
     * Attaches the router to the application context that owns the main window. A later
     * call replaces the previous context.
     *
     * @param context the running application context
     */
    @Override
    public void bind(Context context) {
        this.boundContext = context;
        log.debug("Router bound to application context");
    }

    /**
     * Mounts the table's entrypoint route on the main window; called once at startup by
     * {@code RouterBuilder.start()}.
     *
     * @return the mounted view and its route props, for the caller to place on the stage
     * @throws IllegalStateException if the router is not bound, or the screen's render fails
     * @throws megalodonte.base.route.RouteNotFoundException if the entrypoint matches no route
     * @throws megalodonte.base.route.RouteResolutionException if the screen factory throws
     */
    @Override
    public RouteResult entrypoint() {
        return mount(mainStage(), table.entrypoint());
    }

    /**
     * Replaces the screen of one window, as described in the class comment. Used by
     * {@code ScreenContext.navigate} with the window of the calling screen.
     *
     * @param path  route identification with parameter values, for example {@code "DETAILS/42"}
     * @param stage the window whose screen is replaced
     * @return the new view and its route props; the caller applies them to {@code stage}
     * @throws megalodonte.base.route.RouteNotFoundException if no route matches
     * @throws megalodonte.base.route.RouteResolutionException if the screen factory throws
     * @throws IllegalStateException if the screen's render fails
     */
    @Override
    public RouteResult navigateOnStage(String path, Stage stage) {
        log.debug("Navigating to '{}' on stage", path);
        return mount(stage, path);
    }

    /**
     * Shows the route on the main window and then closes every spawned window. Order matters:
     * the main window's old screen is destroyed and the new one mounted first; afterwards each
     * spawned window's screen is cancelled and destroyed and its stage closed. When called from
     * a spawned window, that window is among those closed.
     *
     * @param path route identification with parameter values
     * @return the new main-window view and its route props; the caller applies them to {@link #mainStage()}
     * @throws IllegalStateException if the router is not bound, or the screen's render fails
     * @throws megalodonte.base.route.RouteNotFoundException if no route matches
     * @throws megalodonte.base.route.RouteResolutionException if the screen factory throws;
     *         in these failure cases the spawned windows are left open
     */
    @Override
    public RouteResult navigateAndCloseOthers(String path) {
        log.info("Navigating to '{}' and closing all spawned windows", path);
        RouteTable.ResolvedRoute resolved = screens.resolve(path);
        Stage mainStage = mainStage();
        RouteResult result = screens.mount(mainStage, resolved.route(), resolved.params(), this);
        screens.closeAllSpawned();
        return result;
    }

    /**
     * Returns the application's main window.
     *
     * @return the primary JavaFX stage of the bound context
     * @throws IllegalStateException if {@link #bind(Context)} was not called
     */
    @Override
    public Stage mainStage() {
        if (boundContext == null) {
            throw new IllegalStateException("Router must be bound to an application context");
        }
        return boundContext.javafxStage();
    }

    /* ---------------- internals ---------------- */

    /**
     * Resolves {@code path} and replaces the screen on {@code stage}. Resolution happens first,
     * so an unknown path leaves the current screen untouched.
     *
     * @param stage the window to update
     * @param path  route identification with parameter values
     * @return the mounted view and its route props
     * @throws megalodonte.base.route.RouteNotFoundException if no route matches
     * @throws megalodonte.base.route.RouteResolutionException if the screen factory throws
     * @throws IllegalStateException if the screen's render fails
     */
    private RouteResult mount(Stage stage, String path) {
        log.debug("Resolving route '{}'", path);
        RouteTable.ResolvedRoute resolved = screens.resolve(path);
        return screens.mount(stage, resolved.route(), resolved.params(), this);
    }
}
