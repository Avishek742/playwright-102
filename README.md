# Playwright 102 – TestMu AI Certification (Java)

Playwright (Java) + TestNG + Maven solution for the TestMu AI (formerly LambdaTest) Playwright 102 assignment.
Tests run on the TestMu AI cloud grid, in parallel on two browser/OS combinations, both through **HyperExecute**
(Linux + Chrome, Linux + Firefox) and directly from a local machine (Windows 10 + Chrome, macOS Sonoma + Safari/WebKit).

## Scenarios

| # | Class | What it does |
|---|-------|--------------|
| 1 | `SimpleFormTest` | Opens Simple Form Demo, asserts URL contains `simple-form-demo`, types a message from a variable (`TEST_MESSAGE`), clicks **Get Checked Value**, asserts it shows under **Your Message:** |
| 2 | `SliderTest` | Opens Drag & Drop Sliders, drags the **Default value 15** slider with the mouse to **95** and asserts the range output shows 95 |
| 3 | `InputFormTest` | Opens Input Form Submit, submits empty form and asserts *Please fill in this field.*, fills all fields, selects **United States** by visible text, submits and asserts *Thanks for contacting us, we will get back to you shortly.* |

## Project layout

```
pom.xml                              Maven build (Playwright 1.49.0, TestNG)
testng.xml                           Parallel suite: 3 scenarios x (Windows 10/Chrome, macOS Sonoma/WebKit)
hyperexecute.yaml                    HyperExecute config (matrix, secrets, env, pre/post, cache, artifacts)
.github/workflows/hyperexecute.yml   GitHub Actions trigger for HyperExecute
src/test/java/com/testmuai/
  config/TestConfig.java             All config read from env vars / -D properties
  base/BaseTest.java                 Grid connection, capabilities, test status, screenshots
  tests/*.java                       The three scenarios
```

## Capabilities

Sent to `wss://cdp.lambdatest.com/playwright` via `LT:Options`: `network`, `video`, `visual` (screenshots) and
`console` are all **enabled**, plus `build`, `project`, `name`, `platform`, `playwrightClientVersion`.
After each test the result is reported with `lambdatest_action: setTestStatus`, and the session details
(test ID for the exam portal) are printed with `getTestDetails`.

## Running

### Credentials
```bash
export LT_USERNAME="<username>"        # Windows PowerShell: $env:LT_USERNAME="<username>"
export LT_ACCESS_KEY="<access key>"    #                     $env:LT_ACCESS_KEY="<access key>"
```
Without credentials (or with `RUN_LOCAL=true`) tests run against a local headless Chromium.

### Locally against the TestMu AI grid (both combinations in parallel)
```bash
mvn test -Pparallel
```

### On HyperExecute
1. In HyperExecute create secrets **LT_USERNAME** and **LT_ACCESS_KEY** (used by `${{ .secrets.* }}` in the YAML).
2. Download the CLI ([Windows](https://downloads.lambdatest.com/hyperexecute/windows/hyperexecute.exe) /
   [Linux](https://downloads.lambdatest.com/hyperexecute/linux/hyperexecute) /
   [macOS](https://downloads.lambdatest.com/hyperexecute/darwin/hyperexecute)) into the project root.
3. Run:
   ```bash
   ./hyperexecute --user $LT_USERNAME --key $LT_ACCESS_KEY --config hyperexecute.yaml --download-artifacts
   ```

### Via GitHub Actions
Add repository secrets `LT_USERNAME` and `LT_ACCESS_KEY`, then run the **HyperExecute - Playwright 102**
workflow (Actions tab → Run workflow), or push to `main`.

## HyperExecute features used

| Feature | Where in `hyperexecute.yaml` |
|---------|------------------------------|
| Parallel on 2 browser/OS combos | `matrix.combo: [linux-chrome, linux-firefox]` × 3 classes = 6 tasks, `concurrency: 6` |
| Secret Management | `LT_USERNAME: ${{ .secrets.LT_USERNAME }}`, `LT_ACCESS_KEY: ${{ .secrets.LT_ACCESS_KEY }}` |
| Environment variable injection | `env:` → `TEST_MESSAGE`, `SLIDER_TARGET`, `BUILD_NAME`, `PROJECT_NAME`… and `-DCOMBO=$combo` read by `TestConfig` |
| Pre steps | `pre:` resolves dependencies and compiles |
| Dependency caching | `cacheKey: '{{ checksum "pom.xml" }}'`, `cacheDirectories: [.m2]` |
| Post steps | `post:` lists generated reports / screenshots |
| Artifacts Management | `uploadArtefacts` (TestNG reports, screenshots) + `mergeArtifacts: true` |
| Reports | `report: true`, `partialReports` (TestNG) |
| CI trigger | `.github/workflows/hyperexecute.yml` |

## Browser/OS combinations

`COMBO` (env var or `-DCOMBO=`) selects a grid combination, mapped in `TestConfig`:

| COMBO | Platform | Browser |
|-------|----------|---------|
| `linux-chrome` | Linux | Chrome latest |
| `linux-firefox` | Linux | Firefox (`pw-firefox`) |
| `linux-edge` | Linux | MicrosoftEdge |
| `mac-webkit` | macOS Sonoma | Safari engine (`pw-webkit`) |
| `mac-chrome` | macOS Sonoma | Chrome |
| `win-chrome` | Windows 10 | Chrome |

Note: sessions requested from inside HyperExecute VMs are served on Linux by the grid (Windows platforms
return `500 failed to setup CDP grid`, macOS WebKit is served on Ubuntu), so the HyperExecute matrix uses two
Linux browser combinations. Windows 10 / Chrome and macOS / Safari run from a local machine via `mvn test -Pparallel`.

## Notes
- The playground is a React app; tests wait for hydration (`BaseTest.waitForHydration`) before interacting,
  otherwise early clicks are silently ignored.
- The empty-form validation text is the browser's native bubble and depends on the browser UI language
  (Chrome en-GB: "Please fill **in** this field.", Chromium/Firefox: "Please fill **out** this field.",
  Safari: "Fill out this field"), so these variants are accepted.
