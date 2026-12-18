package com.stamonopoly.backend.launch;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Opens the STAMonopoly game page in the default browser once Spring Boot is ready.
 * <p>
 * The launcher validates that the game URL actually responds before attempting to
 * open it, tries platform-specific browser-launch commands, and falls back to the
 * Java Desktop API. Every failure is logged with its exception detail so the
 * underlying cause is visible instead of being swallowed. In genuinely remote or
 * headless environments it logs the URL and skips the launch.
 * <p>
 * Failures never prevent the backend from starting.
 */
@Component
public class BrowserLauncher implements ApplicationListener<ApplicationReadyEvent> {

    public static final String GAME_URL = "http://localhost:8080/";

    private final BrowserOpener browserOpener;
    private final UrlChecker urlChecker;
    private final boolean autoOpen;
    private final SkipCheck skipCheck;
    private final LaunchConfig config;
    private final AtomicBoolean launched = new AtomicBoolean();

    @Autowired
    public BrowserLauncher(@Value("${stamonopoly.browser.auto-open:true}") boolean autoOpen) {
        this(new OperatingSystemBrowserOpener(LaunchConfig.defaults().processTimeoutMs()), new HttpUrlChecker(),
                autoOpen, BrowserLauncher::defaultSkipReason, LaunchConfig.defaults());
    }

    BrowserLauncher(BrowserOpener browserOpener,
                    UrlChecker urlChecker,
                    boolean autoOpen,
                    SkipCheck skipCheck,
                    LaunchConfig config) {
        this.browserOpener = browserOpener;
        this.urlChecker = urlChecker;
        this.autoOpen = autoOpen;
        this.skipCheck = skipCheck;
        this.config = config;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        launch();
    }

    void launch() {
        if (!launched.compareAndSet(false, true)) {
            return;
        }
        if (!autoOpen) {
            log("Browser auto-open is disabled.");
            return;
        }
        if (skipCheck.check() != null) {
            logSkippedEnvironment(skipCheck.check());
            return;
        }

        logEnvironment();

        if (!waitForServer()) {
            logError("Did not receive a successful response from " + GAME_URL + " within "
                    + (config.urlWaitMs() >= 1000 ? (config.urlWaitMs() / 1000) + "s" : config.urlWaitMs() + "ms")
                    + "; not opening a browser.");
            logError("Start the backend and open " + GAME_URL + " manually.");
            return;
        }

        if (browserOpener.open(GAME_URL)) {
            log("Opened " + GAME_URL + " in the default browser.");
        } else {
            logError("Could not open a browser using any available method.");
            logError("Open " + GAME_URL + " manually.");
        }
    }

    private boolean waitForServer() {
        long deadline = System.currentTimeMillis() + config.urlWaitMs();
        while (true) {
            if (urlChecker.isReachable(GAME_URL)) {
                return true;
            }
            if (System.currentTimeMillis() >= deadline) {
                return false;
            }
            try {
                Thread.sleep(config.urlPollMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
    }

    private void logEnvironment() {
        boolean desktopSupported = false;
        boolean browseSupported = false;
        String desktopError = null;
        try {
            desktopSupported = Desktop.isDesktopSupported();
            if (desktopSupported) {
                Desktop desktop = Desktop.getDesktop();
                browseSupported = desktop.isSupported(Desktop.Action.BROWSE);
            }
        } catch (Throwable t) {
            desktopError = describe(t);
        }
        log("Environment: os=" + System.getProperty("os.name", "unknown")
                + " headless=" + GraphicsEnvironment.isHeadless()
                + " desktopSupported=" + desktopSupported
                + " browseSupported=" + browseSupported
                + " DISPLAY=" + System.getenv("DISPLAY")
                + (desktopError != null ? " desktopError=" + desktopError : ""));
    }

    private void logSkippedEnvironment(String reason) {
        log("Running in a " + reason + " - browser auto-open skipped.");
        log("Game available at: " + GAME_URL);
        log("In VS Code, open the forwarded port 8080 from the PORTS panel.");
    }

    private static String defaultSkipReason() {
        if (System.getenv("SSH_CONNECTION") != null) {
            return "remote SSH session";
        }
        if (System.getenv("CODESPACES") != null || System.getenv("GITHUB_CODESPACES") != null) {
            return "GitHub Codespaces";
        }
        if (GraphicsEnvironment.isHeadless()) {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            boolean unix = os.contains("nix") || os.contains("nux") || os.contains("mac");
            if (unix && System.getenv("DISPLAY") == null && System.getenv("WAYLAND_DISPLAY") == null) {
                return "headless environment";
            }
        }
        return null;
    }

    private static void log(String message) {
        System.out.println("[STAMonopoly] " + message);
    }

    private static void logError(String message) {
        System.err.println("[STAMonopoly] " + message);
    }

    private static String describe(Throwable throwable) {
        String message = throwable.getMessage();
        StringBuilder description = new StringBuilder(throwable.getClass().getName());
        description.append(message != null ? ": " + message : " (null message)");
        StackTraceElement[] frames = throwable.getStackTrace();
        for (int i = 0; i < Math.min(3, frames.length); i++) {
            description.append(" at ").append(frames[i]);
        }
        return description.toString();
    }

    interface BrowserOpener {
        boolean open(String url);
    }

    interface UrlChecker {
        boolean isReachable(String url);
    }

    @FunctionalInterface
    interface SkipCheck {
        String check();
    }

    interface CommandRunner {
        Result run(List<String> command, long timeoutMs) throws IOException, InterruptedException;

        record Result(int exitCode, String output) {
        }
    }

    interface DesktopBrowser {
        boolean browse(String url) throws IOException;
    }

    record LaunchConfig(long urlWaitMs, long urlPollMs, long processTimeoutMs) {
        static LaunchConfig defaults() {
            return new LaunchConfig(10_000L, 500L, 10_000L);
        }
    }

    static final class HttpUrlChecker implements UrlChecker {
        @Override
        public boolean isReachable(String url) {
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(2_000);
                connection.setReadTimeout(2_000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", "STAMonopoly-BrowserLauncher/1.0");
                int status = connection.getResponseCode();
                return status >= 200 && status < 400;
            } catch (Exception e) {
                return false;
            }
        }
    }

    static final class OperatingSystemBrowserOpener implements BrowserOpener {
        private final CommandRunner commands;
        private final DesktopBrowser desktop;
        private final String osName;
        private final long processTimeoutMs;

        OperatingSystemBrowserOpener() {
            this(new ProcessCommandRunner(), new JavaDesktopBrowser(),
                    System.getProperty("os.name", ""), LaunchConfig.defaults().processTimeoutMs());
        }

        OperatingSystemBrowserOpener(long processTimeoutMs) {
            this(new ProcessCommandRunner(), new JavaDesktopBrowser(),
                    System.getProperty("os.name", ""), processTimeoutMs);
        }

        OperatingSystemBrowserOpener(CommandRunner commands, DesktopBrowser desktop, String osName) {
            this(commands, desktop, osName, LaunchConfig.defaults().processTimeoutMs());
        }

        OperatingSystemBrowserOpener(CommandRunner commands, DesktopBrowser desktop, String osName, long processTimeoutMs) {
            this.commands = commands;
            this.desktop = desktop;
            this.osName = osName == null ? "" : osName;
            this.processTimeoutMs = processTimeoutMs;
        }

        @Override
        public boolean open(String url) {
            for (Step step : steps(url)) {
                try {
                    boolean opened;
                    String failure = "";
                    if (step.type() == Step.Type.DESKTOP) {
                        opened = desktop.browse(url);
                    } else {
                        CommandRunner.Result result = commands.run(step.command(), processTimeoutMs);
                        opened = result.exitCode() == 0;
                        if (!opened) {
                            failure = "exited with code " + result.exitCode()
                                    + (result.output().isBlank() ? "" : ": " + result.output().strip());
                        }
                    }
                    if (opened) {
                        log("Opened " + url + " in the default browser (" + step.description() + ").");
                        return true;
                    }
                    logError("Browser launch step failed (" + step.description() + "): " + failure);
                } catch (Exception e) {
                    logError("Browser launch step failed (" + step.description() + "): " + describe(e));
                }
            }
            return false;
        }

        private List<Step> steps(String url) {
            String os = osName.toLowerCase(Locale.ROOT);
            List<Step> steps = new ArrayList<>();
            if (os.contains("win")) {
                steps.add(Step.command("Windows cmd start",
                        List.of("cmd", "/c", "start", "", url)));
                steps.add(Step.command("Windows PowerShell Start-Process",
                        List.of("powershell", "-NoProfile", "-NonInteractive", "-Command",
                                "Start-Process '" + escapeSingleQuotes(url) + "'")));
                steps.add(Step.desktop("Java Desktop API"));
            } else if (os.contains("mac")) {
                steps.add(Step.command("macOS open", List.of("open", url)));
                steps.add(Step.desktop("Java Desktop API"));
            } else {
                steps.add(Step.command("Linux xdg-open", List.of("xdg-open", url)));
                steps.add(Step.command("Linux gio open", List.of("gio", "open", url)));
                steps.add(Step.command("Linux kde-open", List.of("kde-open", url)));
                steps.add(Step.desktop("Java Desktop API"));
            }
            return steps;
        }

        private static String escapeSingleQuotes(String value) {
            return value.replace("'", "''");
        }
    }

    record Step(Type type, String description, List<String> command) {
        enum Type { COMMAND, DESKTOP }

        static Step command(String description, List<String> command) {
            return new Step(Type.COMMAND, description, command);
        }

        static Step desktop(String description) {
            return new Step(Type.DESKTOP, description, List.of());
        }
    }

    static final class ProcessCommandRunner implements CommandRunner {
        @Override
        public Result run(List<String> command, long timeoutMs) throws IOException, InterruptedException {
            Path outputFile = Files.createTempFile("stamonopoly-browser-", ".log");
            try {
                ProcessBuilder builder = new ProcessBuilder(command);
                builder.redirectErrorStream(true);
                builder.redirectOutput(outputFile.toFile());
                Process process = builder.start();
                boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
                if (!finished) {
                    process.destroyForcibly();
                    process.waitFor(5, TimeUnit.SECONDS);
                    return new Result(-1, "timed out after " + timeoutMs + "ms");
                }
                String output = Files.readString(outputFile, StandardCharsets.UTF_8).strip();
                return new Result(process.exitValue(), output);
            } finally {
                Files.deleteIfExists(outputFile);
            }
        }
    }

    static final class JavaDesktopBrowser implements DesktopBrowser {
        @Override
        public boolean browse(String url) throws IOException {
            if (!Desktop.isDesktopSupported()) {
                throw new IOException("Desktop API is not supported (java.awt.headless="
                        + System.getProperty("java.awt.headless")
                        + ", GraphicsEnvironment.isHeadless=" + GraphicsEnvironment.isHeadless() + ")");
            }
            Desktop desktop = Desktop.getDesktop();
            if (!desktop.isSupported(Desktop.Action.BROWSE)) {
                throw new IOException("Desktop.Action.BROWSE is not supported");
            }
            desktop.browse(URI.create(url));
            return true;
        }
    }
}