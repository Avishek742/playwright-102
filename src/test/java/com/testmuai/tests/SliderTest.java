package com.testmuai.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitUntilState;
import com.microsoft.playwright.options.BoundingBox;
import com.testmuai.base.BaseTest;
import com.testmuai.config.TestConfig;
import org.testng.Assert;
import org.testng.annotations.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Test Scenario 2 - Drag & Drop Sliders. */
public class SliderTest extends BaseTest {

    @Test(description = "Scenario 2: drag the 'Default value 15' slider to 95")
    public void dragSliderFrom15To95() {
        int target = TestConfig.SLIDER_TARGET;

        // 1. Open Selenium Playground and click "Drag & Drop Sliders"
        page.navigate(TestConfig.PLAYGROUND_URL, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions()
                .setName("Drag & Drop Sliders").setExact(true)).click();
        assertThat(page).hasURL(java.util.regex.Pattern.compile("drag-drop-range-sliders-demo"));

        // 2. Select the slider "Default value 15"
        Locator block = page.locator("div")
                .filter(new Locator.FilterOptions().setHas(page.locator("h4", new Page.LocatorOptions()
                        .setHasText("Default value 15"))))
                .filter(new Locator.FilterOptions().setHas(page.locator("input[type=range]")))
                .last();
        Locator slider = block.locator("input[type=range]");
        Locator output = block.locator("output");
        assertThat(output).hasText("15");
        waitForHydration(slider);
        slider.scrollIntoViewIfNeeded();

        int min = Integer.parseInt(slider.getAttribute("min"));
        int max = Integer.parseInt(slider.getAttribute("max"));
        int current = Integer.parseInt(slider.inputValue());

        // Drag the thumb with the mouse from its current position to the target position
        BoundingBox box = slider.boundingBox();
        double y = box.y + box.height / 2;
        double startX = xForValue(box, current, min, max);
        double endX = xForValue(box, target, min, max);
        page.mouse().move(startX, y);
        page.mouse().down();
        page.mouse().move(endX, y, new com.microsoft.playwright.Mouse.MoveOptions().setSteps(25));
        page.mouse().up();

        // Fine-tune by single steps if pixel rounding left the thumb off by one or two
        int value = Integer.parseInt(output.innerText().trim());
        for (int i = 0; i < 10 && value != target; i++) {
            slider.press(value < target ? "ArrowRight" : "ArrowLeft");
            value = Integer.parseInt(output.innerText().trim());
        }
        log("Slider value after drag: " + value);

        // Validate the range value shows 95
        assertThat(output).hasText(String.valueOf(target));
        Assert.assertEquals(slider.inputValue(), String.valueOf(target));
    }

    /** Thumb centre for a value on a native range input (thumb inset ~ half thumb width). */
    private static double xForValue(BoundingBox box, int value, int min, int max) {
        double thumbHalf = Math.min(box.height, 16) / 2;
        double usable = box.width - 2 * thumbHalf;
        return box.x + thumbHalf + usable * (value - min) / (double) (max - min);
    }
}
