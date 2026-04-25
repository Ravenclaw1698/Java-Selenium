# SLMS Course Auto-Adder Bot

Selenium-powered Java bot that automatically adds courses in your SLMS — with a desktop GUI for course selection.

---

## Prerequisites

| Tool | Version | Download |
|------|---------|----------|
| Java JDK | 17+ | https://adoptium.net |
| Maven | 3.8+ | https://maven.apache.org |
| Google Chrome | Latest | Already installed |

> **Selenium Manager** (bundled with Selenium 4) downloads ChromeDriver automatically — no manual driver setup needed.

---

## Quick Start

### Windows
```
run.bat
```

### macOS / Linux
```bash
chmod +x run.sh
./run.sh
```

The first run downloads dependencies and builds the fat JAR (~30 seconds). Subsequent launches are instant.

---

## How It Works

1. **Log in to SLMS manually** in your regular Chrome browser first.
2. **Launch the bot** — it opens Chrome with your existing profile, so you're already logged in.
3. **Select courses** in the GUI (pick from defaults or type custom codes).
4. Click **Start Adding Courses** — the bot searches and adds each one as fast as possible.

---

## Configuration — Update Selectors for Your SLMS

Open `BotRunner.java` and update these constants to match your SLMS site's HTML:

```java
// URL path for the course registration page
private static final String COURSE_PAGE_PATH = "/courseregistration";

// CSS selector for the search input box
private static final String SEL_SEARCH_BOX = "input[name='search']";

// XPath for the Add/Enroll button in results
private static final String SEL_ADD_BTN = "//button[contains(text(),'Add')]";

// XPath for any confirmation modal button
private static final String SEL_CONFIRM_BTN = "//button[contains(text(),'Confirm')]";
```

### How to find the right selectors
1. Go to your SLMS course registration page in Chrome.
2. Right-click the search box → **Inspect**.
3. Note the `id`, `name`, or `class` attribute.
4. Update `SEL_SEARCH_BOX` accordingly.
5. Repeat for the Add button and any confirmation dialogs.

---

## Chrome Profile Path (if bot doesn't pick up login)

In `BotRunner.java`, the default Chrome profile path is set for **Windows**:
```java
String profileDir = userHome + "\\AppData\\Local\\Google\\Chrome\\User Data";
```

**macOS:**
```java
String profileDir = userHome + "/Library/Application Support/Google/Chrome";
```

**Linux:**
```java
String profileDir = userHome + "/.config/google-chrome";
```

---

## Build Manually
```bash
mvn package
java -jar target/slms-bot-1.0.0.jar
```

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| "Chrome not found" | Install Chrome or set `webdriver.chrome.driver` system property |
| Bot can't find search box | Update `SEL_SEARCH_BOX` selector in `BotRunner.java` |
| Bot isn't logged in | Make sure you're logged into SLMS in your default Chrome profile |
| Already enrolled error | The bot will log it as failed and move to the next course |
| Modal doesn't close | Update `SEL_CONFIRM_BTN` XPath to match your SLMS confirm button text |
