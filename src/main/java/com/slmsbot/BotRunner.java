package com.slmsbot;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;

/**
 * BotRunner – navigates the already-logged-in SLMS session and
 * enrolls each course as fast as Selenium allows.
 *
 * Assumes the user is ALREADY logged in (browser session / cookies).
 * The bot opens Chrome with the user's existing profile so the
 * SLMS session is preserved automatically.
 */
public class BotRunner implements Runnable {

    // ── tuneable constants ───────────────────────────────────────────────────
    /** Max seconds to wait for any element before timing out */
    private static final int WAIT_SEC = 8;

    // ── CSS / XPath selectors – UPDATE these to match your SLMS ─────────────
    /** Search box on the course catalogue page */
    private static final String SEL_SEARCH_BOX    = "input[name='search'], input[placeholder*='ourse'], input[placeholder*='Search'], #course-search";
    /** Search / Submit button */
    private static final String SEL_SEARCH_BTN    = "button[type='submit'], input[type='submit'], .btn-search, #search-btn";
    /** "Add Course" or "Enroll" button inside each search result row */
    private static final String SEL_ADD_BTN        = "//button[contains(translate(text(),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'ADD') or contains(translate(text(),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'ENROLL') or contains(translate(text(),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'REGISTER')]";
    /** Confirmation button inside any modal dialog */
    private static final String SEL_CONFIRM_BTN    = "//button[contains(translate(text(),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'CONFIRM') or contains(translate(text(),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'OK') or contains(translate(text(),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'YES') or @class='confirm-btn']";
    /** URL path for the course registration / catalogue page */
    private static final String COURSE_PAGE_PATH  = "/courseregistration";   // adjust if needed

    private final String           baseUrl;
    private final List<String>     courses;
    private final Consumer<String> logger;
    private final Runnable         onDone;
    private volatile boolean       running = true;

    public BotRunner(String baseUrl, List<String> courses,
                     Consumer<String> logger, Runnable onDone) {
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.courses = courses;
        this.logger  = logger;
        this.onDone  = onDone;
    }

    public void stop() { running = false; }

    @Override
    public void run() {
        WebDriver driver = null;
        try {
            driver = buildDriver();
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(WAIT_SEC));
            log("✔ Chrome launched with existing user profile.");

            // Navigate to course registration page
            String targetUrl = baseUrl + COURSE_PAGE_PATH;
            log("→ Opening: " + targetUrl);
            driver.get(targetUrl);

            int success = 0, failed = 0;

            for (String course : courses) {
                if (!running) break;
                log("──────────────────────────────");
                log("Processing: " + course);
                try {
                    addCourse(driver, wait, course);
                    log("✅ Added: " + course);
                    success++;
                } catch (Exception ex) {
                    log("❌ Failed: " + course + " → " + ex.getMessage());
                    failed++;
                    // Refresh back to catalogue before next attempt
                    try { driver.get(targetUrl); Thread.sleep(400); } catch (Exception ignored) {}
                }
            }

            log("══════════════════════════════");
            log("Done! ✅ " + success + " added  ❌ " + failed + " failed.");

        } catch (Exception e) {
            log("🔥 Bot crashed: " + e.getMessage());
        } finally {
            if (driver != null) {
                try { driver.quit(); } catch (Exception ignored) {}
            }
            onDone.run();
        }
    }

    // ── Core add-course flow ─────────────────────────────────────────────────
    private void addCourse(WebDriver driver, WebDriverWait wait, String courseCode)
            throws InterruptedException {

        // 1. Find search box and type course code
        WebElement searchBox = waitForCss(wait, SEL_SEARCH_BOX);
        searchBox.clear();
        searchBox.sendKeys(courseCode);
        log("  Typed: " + courseCode);

        // 2. Submit search (try button first, then Enter key)
        try {
            List<WebElement> btns = driver.findElements(By.cssSelector(SEL_SEARCH_BTN));
            if (!btns.isEmpty() && btns.get(0).isDisplayed()) {
                btns.get(0).click();
            } else {
                searchBox.sendKeys(Keys.RETURN);
            }
        } catch (Exception e) {
            searchBox.sendKeys(Keys.RETURN);
        }
        log("  Searched.");
        shortPause();

        // 3. Click the Add / Enroll button in results
        WebElement addBtn = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath(SEL_ADD_BTN)));
        scrollIntoView(driver, addBtn);
        addBtn.click();
        log("  Clicked Add.");
        shortPause();

        // 4. Handle confirmation modal if present
        dismissModal(driver, wait);
    }

    private void dismissModal(WebDriver driver, WebDriverWait wait) {
        try {
            // Wait briefly for modal
            new WebDriverWait(driver, Duration.ofSeconds(2))
                    .until(ExpectedConditions.presenceOfElementLocated(By.xpath(SEL_CONFIRM_BTN)));
            WebElement confirm = driver.findElement(By.xpath(SEL_CONFIRM_BTN));
            if (confirm.isDisplayed() && confirm.isEnabled()) {
                confirm.click();
                log("  Confirmed modal.");
            }
        } catch (TimeoutException ignored) {
            // No modal — that's fine
        }
        // Also dismiss browser alert if any
        try {
            Alert alert = driver.switchTo().alert();
            log("  Alert: " + alert.getText());
            alert.accept();
        } catch (NoAlertPresentException ignored) {}
    }

    // ── Driver setup – uses existing Chrome profile ──────────────────────────
    private WebDriver buildDriver() {
        ChromeOptions opts = new ChromeOptions();

        // Use the user's default Chrome profile so they're already logged in
        String userHome   = System.getProperty("user.home");
        String profileDir = userHome + "\\AppData\\Local\\Google\\Chrome\\User Data";
        // On macOS: userHome + "/Library/Application Support/Google/Chrome"
        // On Linux: userHome + "/.config/google-chrome"

        opts.addArguments("--user-data-dir=" + profileDir);
        opts.addArguments("--profile-directory=Default");

        // Speed optimisations
        opts.addArguments("--disable-extensions");
        opts.addArguments("--disable-notifications");
        opts.addArguments("--disable-popup-blocking");
        opts.addArguments("--no-sandbox");
        opts.addArguments("--disable-dev-shm-usage");
        opts.setPageLoadStrategy(PageLoadStrategy.EAGER); // don't wait for all resources

        // If you want headless (no visible window), uncomment:
        // opts.addArguments("--headless=new");

        return new ChromeDriver(opts);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private WebElement waitForCss(WebDriverWait wait, String selector) {
        // Try each comma-separated selector
        String[] selectors = selector.split(",");
        for (String s : selectors) {
            try {
                return wait.until(ExpectedConditions.presenceOfElementLocated(
                        By.cssSelector(s.trim())));
            } catch (TimeoutException ignored) {}
        }
        throw new NoSuchElementException("None of the selectors found: " + selector);
    }

    private void scrollIntoView(WebDriver driver, WebElement el) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", el);
    }

    /** Tiny pause between actions so the page can react (keep small for speed) */
    private void shortPause() throws InterruptedException {
        Thread.sleep(300);
    }

    private void log(String msg) { logger.accept(msg); }
}
