package com.testmuai.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitUntilState;
import com.microsoft.playwright.options.SelectOption;
import com.testmuai.base.BaseTest;
import com.testmuai.config.TestConfig;
import org.testng.Assert;
import org.testng.annotations.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Test Scenario 3 - Input Form Submit. */
public class InputFormTest extends BaseTest {

    private static final String REQUIRED_MSG = "Please fill in this field.";
    private static final java.util.regex.Pattern REQUIRED_MSG_PATTERN =
            // Chrome en-GB: "Please fill in this field." | Chromium/Firefox: "Please fill out this field."
            // Safari/WebKit: "Fill out this field"
            java.util.regex.Pattern.compile("(Please )?[Ff]ill (in|out) this field\\.?");
    private static final String SUCCESS_MSG = "Thanks for contacting us, we will get back to you shortly.";

    @Test(description = "Scenario 3: Input Form validation + successful submit")
    public void inputFormValidationAndSubmit() {
        // 1. Open Selenium Playground and click "Input Form Submit"
        page.navigate(TestConfig.PLAYGROUND_URL, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions()
                .setName("Input Form Submit").setExact(true)).click();
        assertThat(page).hasURL(java.util.regex.Pattern.compile("input-form-demo"));

        Locator form = page.locator("form#seleniumform");
        Locator submit = form.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Submit"));

        waitForHydration(submit);

        // 2. Click Submit without filling anything
        submit.click();

        // 3. Assert "Please fill in this field." - the native HTML5 validation bubble on the first invalid
        //    field. The bubble text comes from the browser's UI language: Chrome en-GB says "fill in",
        //    Chromium en-US says "fill out", so both wordings are accepted.
        Locator name = form.locator("#name");
        String validationMessage = (String) name.evaluate("el => el.validationMessage");
        log("Validation message: " + validationMessage);
        Assert.assertTrue(REQUIRED_MSG_PATTERN.matcher(validationMessage).matches(),
                "Expected '" + REQUIRED_MSG + "' but was '" + validationMessage + "'");
        Assert.assertTrue((Boolean) page.evaluate("() => document.activeElement && document.activeElement.id === 'name'"),
                "Browser should focus the first empty required field (Name)");
        Assert.assertFalse((Boolean) form.evaluate("f => f.checkValidity()"), "Empty form must be invalid");
        assertThat(form.locator("p.success-msg")).isHidden();

        // 4. Fill in Name, Email and other fields
        name.fill("Test User");
        form.locator("#inputEmail4").fill("testuser@example.com");
        form.locator("#inputPassword4").fill("Password@123");
        form.locator("#company").fill("TestMu AI");
        form.locator("#websitename").fill("https://www.testmuai.com");

        // 5. Country: select "United States" by its visible text
        form.locator("select[name=country]").selectOption(new SelectOption().setLabel("United States"));

        // 6. Fill the remaining fields and submit
        form.locator("#inputCity").fill("San Francisco");
        form.locator("#inputAddress1").fill("1 Market Street");
        form.locator("#inputAddress2").fill("Suite 100");
        form.locator("#inputState").fill("California");
        form.locator("#inputZip").fill("94105");
        submit.click();

        // 7. Validate success message
        Locator success = page.locator("p.success-msg");
        assertThat(success).isVisible();
        assertThat(success).hasText(SUCCESS_MSG);
    }
}
