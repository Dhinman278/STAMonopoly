package com.stamonopoly.backend.launch;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrowserLauncherTest {

    private static final String URL = BrowserLauncher.GAME_URL;

    @Test
    void opensBrowserAfterServerIsReachable() {
        RecordingOpener opener = new RecordingOpener(true);
        FixedUrlChecker checker = new FixedUrlChecker(true);

        new BrowserLauncher(opener, checker, true, () -> null,
                new BrowserLauncher.LaunchConfig(10_000L, 10L, 1000L)).launch();

        assertEquals(List.of(URL), opener.calls);
        assertEquals(1, checker.calls.get());
    }

    @Test
    void doesNotOpenWhenServerNeverResponds() {
        RecordingOpener opener = new RecordingOpener(true);

        new BrowserLauncher(opener, new FixedUrlChecker(false), true, () -> null,
                new BrowserLauncher.LaunchConfig(200L, 20L, 1000L)).launch();

        assertTrue(opener.calls.isEmpty());
    }

    @Test
    void opensBrowserOnlyOnceEvenIfEventFiresRepeatedly() {
        RecordingOpener opener = new RecordingOpener(true);
        BrowserLauncher launcher = new BrowserLauncher(opener, new FixedUrlChecker(true), true, () -> null,
                new BrowserLauncher.LaunchConfig(10_000L, 10L, 1000L));

        launcher.launch();
        launcher.launch();
        launcher.launch();

        assertEquals(List.of(URL), opener.calls);
    }

    @Test
    void doesNotOpenWhenAutoOpenIsDisabled() {
        RecordingOpener opener = new RecordingOpener(true);

        new BrowserLauncher(opener, new FixedUrlChecker(true), false, () -> null,
                new BrowserLauncher.LaunchConfig(10_000L, 10L, 1000L)).launch();

        assertTrue(opener.calls.isEmpty());
    }

    @Test
    void doesNotOpenInRemoteEnvironment() {
        RecordingOpener opener = new RecordingOpener(true);

        new BrowserLauncher(opener, new FixedUrlChecker(true), true, () -> "remote SSH session",
                new BrowserLauncher.LaunchConfig(10_000L, 10L, 1000L)).launch();

        assertTrue(opener.calls.isEmpty());
    }

    @Test
    void fallsBackToDesktopAfterAllCommandsFail() {
        FakeCommandRunner commands = new FakeCommandRunner(1, 1);
        AtomicInteger desktopCalls = new AtomicInteger();
        BrowserLauncher.OperatingSystemBrowserOpener opener =
                new BrowserLauncher.OperatingSystemBrowserOpener(commands, url -> {
                    desktopCalls.incrementAndGet();
                    return true;
                }, "Windows 11");

        assertTrue(opener.open(URL));
        assertEquals(2, commands.commands.size());
        assertEquals(1, desktopCalls.get());
    }

    @Test
    void windowsFallsBackToPowerShellWhenCmdFails() {
        FakeCommandRunner commands = new FakeCommandRunner(1, 0);
        AtomicInteger desktopCalls = new AtomicInteger();
        BrowserLauncher.OperatingSystemBrowserOpener opener =
                new BrowserLauncher.OperatingSystemBrowserOpener(commands, url -> {
                    desktopCalls.incrementAndGet();
                    return true;
                }, "Windows 11");

        assertTrue(opener.open(URL));
        assertEquals(List.of("cmd", "/c", "start", "", URL), commands.commands.get(0));
        assertEquals(List.of("powershell", "-NoProfile", "-NonInteractive", "-Command",
                "Start-Process 'http://localhost:8080/'"), commands.commands.get(1));
        assertEquals(0, desktopCalls.get());
    }

    @Test
    void returnsFalseWhenDesktopAlsoFails() {
        FakeCommandRunner commands = new FakeCommandRunner(1, 1, 1);
        BrowserLauncher.OperatingSystemBrowserOpener opener =
                new BrowserLauncher.OperatingSystemBrowserOpener(commands, url -> {
                    throw new IOException("no browser handler");
                }, "Windows 11");

        assertFalse(opener.open(URL));
        assertEquals(2, commands.commands.size());
    }

    @Test
    void swallowsHeadlessDesktopExceptionWithNullMessage() {
        FakeCommandRunner commands = new FakeCommandRunner(1, 1, 1);
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        PrintStream original = System.err;
        System.setErr(new PrintStream(err, true));
        try {
            BrowserLauncher.OperatingSystemBrowserOpener opener =
                    new BrowserLauncher.OperatingSystemBrowserOpener(commands, url -> {
                        throw new java.awt.HeadlessException();
                    }, "Windows 11");

            assertFalse(opener.open(URL));
            assertTrue(err.toString(StandardCharsets.UTF_8).contains("(null message)"));
        } finally {
            System.setErr(original);
        }
    }

    @Test
    void macosUsesOpenCommand() {
        FakeCommandRunner commands = new FakeCommandRunner(0);
        AtomicInteger desktopCalls = new AtomicInteger();
        BrowserLauncher.OperatingSystemBrowserOpener opener =
                new BrowserLauncher.OperatingSystemBrowserOpener(commands, url -> {
                    desktopCalls.incrementAndGet();
                    return true;
                }, "Mac OS X");

        assertTrue(opener.open(URL));
        assertEquals(List.of("open", URL), commands.commands.get(0));
        assertEquals(0, desktopCalls.get());
    }

    @Test
    void linuxTriesXdgOpenBeforeGio() {
        FakeCommandRunner commands = new FakeCommandRunner(1, 0);
        BrowserLauncher.OperatingSystemBrowserOpener opener =
                new BrowserLauncher.OperatingSystemBrowserOpener(commands, url -> true, "Linux");

        assertTrue(opener.open(URL));
        assertEquals(List.of("xdg-open", URL), commands.commands.get(0));
        assertEquals(List.of("gio", "open", URL), commands.commands.get(1));
    }

    @Test
    void httpCheckerAcceptsSuccessAndRedirectStatuses() throws Exception {
        try (TestHttpServer ok = TestHttpServer.start(200)) {
            assertTrue(new BrowserLauncher.HttpUrlChecker().isReachable("http://localhost:" + ok.port() + "/"));
        }
        try (TestHttpServer redirect = TestHttpServer.start(302)) {
            assertTrue(new BrowserLauncher.HttpUrlChecker().isReachable("http://localhost:" + redirect.port() + "/"));
        }
    }

    @Test
    void httpCheckerRejectsServerErrors() throws Exception {
        try (TestHttpServer error = TestHttpServer.start(500)) {
            assertFalse(new BrowserLauncher.HttpUrlChecker().isReachable("http://localhost:" + error.port() + "/"));
        }
    }

    @Test
    void httpCheckerReturnsFalseWhenConnectionIsRefused() {
        int port = closedPort();
        assertFalse(new BrowserLauncher.HttpUrlChecker().isReachable("http://localhost:" + port + "/"));
    }

    private static int closedPort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static final class RecordingOpener implements BrowserLauncher.BrowserOpener {
        private final List<String> calls = new ArrayList<>();
        private final boolean result;

        private RecordingOpener(boolean result) {
            this.result = result;
        }

        @Override
        public boolean open(String url) {
            calls.add(url);
            return result;
        }
    }

    private static final class FixedUrlChecker implements BrowserLauncher.UrlChecker {
        private final boolean reachable;
        final AtomicInteger calls = new AtomicInteger();

        private FixedUrlChecker(boolean reachable) {
            this.reachable = reachable;
        }

        @Override
        public boolean isReachable(String url) {
            calls.incrementAndGet();
            return reachable;
        }
    }

    private static final class FakeCommandRunner implements BrowserLauncher.CommandRunner {
        private final Deque<Integer> exitCodes;
        final List<List<String>> commands = new ArrayList<>();

        private FakeCommandRunner(int... exitCodes) {
            this.exitCodes = new ArrayDeque<>();
            for (int exitCode : exitCodes) {
                this.exitCodes.add(exitCode);
            }
        }

        @Override
        public Result run(List<String> command, long timeoutMs) {
            commands.add(List.copyOf(command));
            Integer exitCode = exitCodes.isEmpty() ? 0 : exitCodes.removeFirst();
            return new Result(exitCode, "");
        }
    }

    private static final class TestHttpServer implements AutoCloseable {
        private final ServerSocket socket;
        private final Thread thread;

        private TestHttpServer(int statusCode) throws IOException {
            this.socket = new ServerSocket(0);
            this.thread = new Thread(() -> serve(statusCode));
            this.thread.setDaemon(true);
            this.thread.start();
        }

        static TestHttpServer start(int statusCode) throws IOException {
            return new TestHttpServer(statusCode);
        }

        private void serve(int statusCode) {
            try {
                while (true) {
                    try (Socket client = socket.accept()) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(client.getInputStream()));
                        String line;
                        while ((line = reader.readLine()) != null && !line.isEmpty()) {
                            }
                        OutputStream out = client.getOutputStream();
                        out.write(("HTTP/1.1 " + statusCode + " OK\r\n"
                                + "Content-Length: 0\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                        out.flush();
                    }
                }
            } catch (IOException e) {
                // server socket closed
            }
        }

        int port() {
            return socket.getLocalPort();
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}