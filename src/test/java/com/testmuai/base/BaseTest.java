package com.testmuai.base;

import com.google.gson.JsonObject;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.testmuai.config.TestConfig;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Creates one isolated Playwright/Browser/Page per test method (thread-safe for parallel runs),
 * either on the TestMu AI (LambdaTest) cloud grid or locally when no credentials are present.
 */
public abstract class BaseTest {

    protected Playwright playwright;
    protected Browser browser;
    protected BrowserContext context;
    protected Page page;

    private String platform;
    private String browserName;
    private boolean cloud;

    @Parameters({"platform", "browser"})
    @BeforeMethod(alwaysRun = true)
    public void setUp(@Optional("") String platformParam, @Optional("") String browserParam, Method method) {
        platform = TestConfig.resolvePlatform(platformParam);
        browserName = TestConfig.resolveBrowser(browserParam);
        cloud = TestConfig.useCloudGrid();

        playwright = Playwright.create();
        BrowserType type = browserType(browserName);

        if (cloud) {
            String testName = method.getDeclaringClass().getSimpleName() + "." + method.getName()
                    + " | " + platform + " | " + browserName;
            String wsUrl = "wss://cdp.lambdatest.com/playwright?capabilities="
                    + URLEncoder.encode(capabilities(testName).toString(), StandardCharsets.UTF_8);
            log("Connecting to TestMu AI grid: " + platform + " / " + browserName);
            browser = type.connect(wsUrl);
        } else {
            // Label with what actually runs: this machine's OS and Playwright's bundled browser.
            platform = System.getProperty("os.name", "local");
            browserName = type.name();
            log("Browser launched on this machine (no grid), headless=" + TestConfig.HEADLESS);
            browser = type.launch(new BrowserType.LaunchOptions().setHeadless(TestConfig.HEADLESS));
        }
        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions().setViewportSize(1920, 1080);
        if (!cloud) {
            // The grid records video itself; for local/HyperExecute-VM runs record it as an artifact.
            contextOptions.setRecordVideoDir(Paths.get(TestConfig.ARTIFACTS_DIR, "videos"))
                    .setRecordVideoSize(1280, 720);
        }
        context = browser.newContext(contextOptions);
        context.setDefaultTimeout(30_000);
        page = context.newPage();
        page.onPageError(err -> log("[page error] " + err));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        boolean passed = result.getStatus() == ITestResult.SUCCESS;
        try {
            if (page != null) {
                saveScreenshot(result, passed);
                if (cloud) {
                    printSessionDetails();
                    String remark = passed ? "Passed" : String.valueOf(result.getThrowable());
                    setCloudStatus(passed ? "passed" : "failed", remark);
                }
            }
        } catch (Exception e) {
            log("Teardown warning: " + e.getMessage());
        } finally {
            if (context != null) {
                context.close(); // flushes the local video file
            }
            if (browser != null) {
                browser.close();
            }
            if (playwright != null) {
                playwright.close();
            }
        }
    }

    private BrowserType browserType(String name) {
        String n = name.toLowerCase();
        if (n.contains("firefox")) {
            return playwright.firefox();
        }
        if (n.contains("webkit")) {
            return playwright.webkit();
        }
        return playwright.chromium();
    }

    private JsonObject capabilities(String testName) {
        JsonObject ltOptions = new JsonObject();
        ltOptions.addProperty("platform", platform);
        ltOptions.addProperty("build", TestConfig.BUILD_NAME);
        ltOptions.addProperty("project", TestConfig.PROJECT_NAME);
        ltOptions.addProperty("name", testName);
        ltOptions.addProperty("user", TestConfig.LT_USERNAME);
        ltOptions.addProperty("accessKey", TestConfig.LT_ACCESS_KEY);
        // Required by the assignment: network logs, video, screenshots and console logs
        ltOptions.addProperty("network", true);
        ltOptions.addProperty("video", true);
        ltOptions.addProperty("visual", true);
        ltOptions.addProperty("console", true);
        ltOptions.addProperty("playwrightClientVersion", TestConfig.PLAYWRIGHT_CLIENT_VERSION);

        JsonObject caps = new JsonObject();
        caps.addProperty("browserName", browserName);
        caps.addProperty("browserVersion", "latest");
        caps.add("LT:Options", ltOptions);
        return caps;
    }

    private void setCloudStatus(String status, String remark) {
        JsonObject args = new JsonObject();
        args.addProperty("status", status);
        args.addProperty("remark", remark.length() > 250 ? remark.substring(0, 250) : remark);
        JsonObject action = new JsonObject();
        action.addProperty("action", "setTestStatus");
        action.add("arguments", args);
        page.evaluate("_ => {}", "lambdatest_action: " + action);
    }

    /** Logs the TestMu AI test/session id so it can be submitted on the exam portal. */
    private void printSessionDetails() {
        try {
            Object raw = page.evaluate("_ => {}", "lambdatest_action: {\"action\": \"getTestDetails\"}");
            // Only log safe fields: the full payload contains URLs with embedded credentials.
            JsonObject data = com.google.gson.JsonParser.parseString(String.valueOf(raw))
                    .getAsJsonObject().getAsJsonObject("data");
            log(String.format("TestMu AI session: test_id=%s | build_id=%s | %s %s | %s",
                    data.get("test_id").getAsString(), data.get("build_id").getAsString(),
                    data.get("platform").getAsString(), data.get("browser").getAsString(),
                    data.has("public_url") ? data.get("public_url").getAsString() : ""));
        } catch (Exception e) {
            log("Could not fetch session details: " + e.getMessage());
        }
    }

    private void saveScreenshot(ITestResult result, boolean passed) {
        try {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            String file = String.format("%s_%s_%s_%s_%s",
                    result.getTestClass().getRealClass().getSimpleName(),
                    result.getMethod().getMethodName(),
                    platform.replaceAll("\\W+", ""), browserName, passed ? "PASS" : "FAIL") + "_" + ts;
            Path dir = Paths.get(TestConfig.ARTIFACTS_DIR, "screenshots");
            Files.createDirectories(dir);
            page.screenshot(new Page.ScreenshotOptions().setPath(dir.resolve(file + ".png")).setFullPage(true));
        } catch (Exception e) {
            log("Screenshot failed: " + e.getMessage());
        }
    }

    /**
     * The playground is a React (Next.js) app: elements are rendered server-side before their event
     * handlers are attached, so early clicks are silently ignored. Wait until React has hydrated the
     * element (it stores its props on the DOM node under a "__reactProps$..." key).
     */
    protected void waitForHydration(com.microsoft.playwright.Locator element) {
        element.waitFor();
        page.waitForFunction(
                "el => Object.keys(el).some(k => k.startsWith('__reactProps') || k.startsWith('__reactFiber'))",
                element.elementHandle());
    }

    protected void log(String message) {
        System.out.printf("[%s][%s/%s] %s%n", Thread.currentThread().getName(), platform, browserName, message);
    }
}
