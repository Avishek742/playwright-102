package com.testmuai.config;

/**
 * Central configuration. Every value can be injected from the outside through environment
 * variables (HyperExecute "env" block, GitHub Actions, or a local shell) or JVM system properties,
 * so nothing environment-specific is hard-coded in the tests.
 */
public final class TestConfig {

    private TestConfig() {
    }

    public static final String PLAYGROUND_URL =
            get("PLAYGROUND_URL", "https://www.testmuai.com/selenium-playground/");

    /** Scenario 1 message. Injected via env var TEST_MESSAGE. */
    public static final String TEST_MESSAGE = get("TEST_MESSAGE", "Welcome to TestMu AI");

    /** Scenario 2 slider target value. Injected via env var SLIDER_TARGET. */
    public static final int SLIDER_TARGET = Integer.parseInt(get("SLIDER_TARGET", "95"));

    public static final String BUILD_NAME = get("BUILD_NAME", "Playwright 102 - Java");
    public static final String PROJECT_NAME = get("PROJECT_NAME", "Playwright 102 Assignment");

    /** Credentials: supplied by HyperExecute Secrets / GitHub Secrets / local env. Never committed. */
    public static final String LT_USERNAME = get("LT_USERNAME", "");
    public static final String LT_ACCESS_KEY = get("LT_ACCESS_KEY", "");

    /** Kept in sync with the playwright dependency version in pom.xml. */
    public static final String PLAYWRIGHT_CLIENT_VERSION = get("PLAYWRIGHT_CLIENT_VERSION", "1.49.0");

    public static final boolean HEADLESS = Boolean.parseBoolean(get("HEADLESS", "true"));

    /** Force a local browser even if credentials are present. */
    public static final boolean RUN_LOCAL = Boolean.parseBoolean(get("RUN_LOCAL", "false"));

    public static final String ARTIFACTS_DIR = get("ARTIFACTS_DIR", "target/artifacts");

    /**
     * Host OS on which the browser is launched on the machine itself instead of the grid,
     * e.g. "win" on HyperExecute: the HyperExecute Windows VM cannot get a Windows session from
     * the CDP grid (HTTP 500 "failed to setup CDP grid"), but runs Chrome locally fine.
     */
    public static final String LOCAL_BROWSER_ON_OS = get("LOCAL_BROWSER_ON_OS", "").toLowerCase();

    public static boolean useCloudGrid() {
        if (RUN_LOCAL) {
            return false;
        }
        String hostOs = System.getProperty("os.name", "").toLowerCase();
        if (!LOCAL_BROWSER_ON_OS.isBlank() && hostOs.contains(LOCAL_BROWSER_ON_OS)) {
            return false;
        }
        return !LT_USERNAME.isBlank() && !LT_ACCESS_KEY.isBlank();
    }

    /**
     * Platform for the cloud grid. Order: TestNG parameter > LT_PLATFORM env > host OS.
     * On HyperExecute the matrix runs one task per OS (win / linux), so deriving the grid
     * platform from the host OS gives a distinct browser/OS combination per task.
     */
    /**
     * Named grid browser/OS combination, e.g. COMBO=mac-webkit. Lets HyperExecute pick a combination
     * through a matrix value without spaces (PowerShell/shell friendly).
     */
    public static final String COMBO = get("COMBO", "").toLowerCase();

    private static String[] combo() {
        switch (COMBO) {
            case "mac-webkit":    return new String[]{"macOS Sonoma", "pw-webkit"};
            case "mac-chrome":    return new String[]{"macOS Sonoma", "Chrome"};
            case "linux-chrome":  return new String[]{"Linux", "Chrome"};
            case "linux-edge":    return new String[]{"Linux", "MicrosoftEdge"};
            case "linux-firefox": return new String[]{"Linux", "pw-firefox"};
            case "win-chrome":    return new String[]{"Windows 10", "Chrome"};
            default:              return null;
        }
    }

    public static String resolvePlatform(String fromParam) {
        if (fromParam != null && !fromParam.isBlank()) {
            return fromParam;
        }
        if (combo() != null) {
            return combo()[0];
        }
        String env = get("LT_PLATFORM", "");
        if (!env.isBlank()) {
            return env;
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "Windows 10";
        }
        if (os.contains("mac")) {
            return "macOS Sonoma";
        }
        return "Linux";
    }

    public static String resolveBrowser(String fromParam) {
        if (fromParam != null && !fromParam.isBlank()) {
            return fromParam;
        }
        if (combo() != null) {
            return combo()[1];
        }
        return get("LT_BROWSER", "Chrome");
    }

    private static String get(String key, String def) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) {
            v = System.getenv(key);
        }
        return (v == null || v.isBlank()) ? def : v.trim();
    }
}
