package com.testmuai.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitUntilState;
import com.testmuai.base.BaseTest;
import com.testmuai.config.TestConfig;
import org.testng.Assert;
import org.testng.annotations.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Test Scenario 1 - Simple Form Demo. */
public class SimpleFormTest extends BaseTest {

    @Test(description = "Scenario 1: Simple Form Demo - entered message is echoed under 'Your Message:'")
    public void simpleFormDemoShowsEnteredMessage() {
        // 1. Open Selenium Playground
        page.navigate(TestConfig.PLAYGROUND_URL, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

        // 2. Click "Simple Form Demo"
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions()
                .setName("Simple Form Demo").setExact(true)).click();

        // 3. Validate URL contains "simple-form-demo"
        assertThat(page).hasURL(java.util.regex.Pattern.compile("simple-form-demo"));
        Assert.assertTrue(page.url().contains("simple-form-demo"),
                "URL should contain 'simple-form-demo' but was: " + page.url());

        // 4. Variable holding the message (overridable via env var TEST_MESSAGE)
        String message = TestConfig.TEST_MESSAGE;
        log("Using message: " + message);

        // 5. Enter the message (after React has wired up the form)
        Locator input = page.locator("input#user-message");
        Locator getCheckedValue = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Get Checked Value"));
        waitForHydration(getCheckedValue);
        input.fill(message);

        // 6. Click "Get Checked Value"
        getCheckedValue.click();

        // 7. Validate the message under "Your Message:"
        Locator displayed = page.locator("#message");
        assertThat(displayed).hasText(message);
        Assert.assertEquals(displayed.innerText().trim(), message, "Displayed message mismatch");
    }
}
