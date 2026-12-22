# Setup Guide – Playwright 102 (Java) on TestMu AI HyperExecute

A step-by-step guide to get this project onto your own GitHub, wire up your TestMu AI keys,
and run the tests on HyperExecute. Read `README.md` afterwards for how the code itself works.

> Your TestMu AI username and access key are in **`secrets.env`** (next to this file).
> That file is listed in `.gitignore` (`*.env`), so git will never commit it. **Never paste the key
> into any file that gets committed.** It only goes into GitHub Secrets, your terminal, or `secrets.env`.

---

## 0. What's in this folder

| Path | What it is |
|------|-----------|
| `src/test/java/com/testmuai/tests/` | The 3 test scenarios (Simple Form, Slider, Input Form) |
| `src/test/java/com/testmuai/base/BaseTest.java` | Connects to the TestMu AI grid, sets capabilities (video, network, console, screenshots), marks pass/fail |
| `src/test/java/com/testmuai/config/TestConfig.java` | Reads every setting from environment variables (nothing hard-coded) |
| `hyperexecute.yaml` | HyperExecute config: matrix, secrets, env vars, pre/post steps, caching, artifacts |
| `.github/workflows/hyperexecute.yml` | GitHub Actions pipeline that triggers HyperExecute on every push |
| `testng.xml` | Runs the tests in parallel on 2 browser/OS combos directly on the grid |
| `pom.xml` | Maven dependencies (Playwright, TestNG) |
| `secrets.env` | **Your keys. Local only, never committed.** |

---

## 1. Install the tools (one time)

| Tool | Check it's installed | Get it |
|------|---------------------|--------|
| Java 17 or newer | `java -version` | https://adoptium.net |
| Maven | `mvn -v` | https://maven.apache.org/download.cgi (add its `bin` folder to PATH) |
| Git | `git --version` | https://git-scm.com/downloads |

You also need a **GitHub account** and a **TestMu AI account** (https://www.testmuai.com).

---

## 2. Find your TestMu AI username and access key

Your current values are already in `secrets.env`. If you ever regenerate the key, here's where to find it:

1. Log in to TestMu AI.
2. Click your **profile icon (top right) → Account Settings → Password & Security**
   (or open the **Automation** dashboard and click **Access Key** at the top right).
3. Copy the **Username** and the **Access Key** (it starts with `LT_`).

---

## 3. Create a private GitHub repository

1. Go to https://github.com/new
2. Repository name: `playwright-102`
3. Select **Private**.
4. **Do not** tick "Add a README", ".gitignore" or "license", because the project already has them.
5. Click **Create repository**. Keep the page open; you need the URL
   `https://github.com/<your-github-username>/playwright-102.git`.

---

## 4. Add your keys to GitHub Secrets (do this BEFORE the first push)

The GitHub Actions workflow runs on every push and needs these two secrets. If they're missing,
the run fails with `ERR::NO::USER Unable to find LT username`.

1. In your new repo: **Settings → Secrets and variables → Actions**.
2. Stay on the **Secrets** tab. (Not "Variables": the workflow reads `secrets.*`.)
3. Click **New repository secret** twice and add:

   | Name | Secret (copy from `secrets.env`) |
   |------|--------|
   | `LT_USERNAME` | your username |
   | `LT_ACCESS_KEY` | your access key (`LT_...`) |

   Names must match exactly: uppercase, with an underscore. No quotes, no spaces.

---

## 5. Push the code to GitHub

Open a terminal **inside the unzipped `playwright-102` folder** and run (replace `<your-github-username>`):

```bash
git init
git add .
git status            # check: secrets.env must NOT be listed
git commit -m "Playwright 102 assignment: Java Playwright tests on HyperExecute"
git branch -M main
git remote add origin https://github.com/<your-github-username>/playwright-102.git
git push -u origin main
```

If `git status` shows `secrets.env`, stop and check that `.gitignore` is in the folder.

The first push asks you to sign in to GitHub. A browser window opens; approve it.

---

## 6. Watch the GitHub Action run

1. Open your repo → **Actions** tab → **HyperExecute - Playwright 102**.
2. It downloads the HyperExecute CLI and starts a job with 6 parallel tasks:
   3 scenarios × (Linux + Chrome, Linux + Firefox).
3. A green ✅ means all tests passed. The log prints a **Job Link** to the HyperExecute dashboard.
4. If it failed before the secrets were added: open the run → **Re-run all jobs**.

You can also start it by hand: **Actions → HyperExecute - Playwright 102 → Run workflow**.

---

## 7. (Optional) Run it from your own computer

### Set the keys in your terminal (for this terminal window only)

PowerShell (Windows):
```powershell
$env:LT_USERNAME   = "<username from secrets.env>"
$env:LT_ACCESS_KEY = "<access key from secrets.env>"
```
Git Bash / macOS / Linux:
```bash
export LT_USERNAME="<username from secrets.env>"
export LT_ACCESS_KEY="<access key from secrets.env>"
```

### a) Quick local check (free, no cloud minutes)
```bash
mvn test -Pparallel -DRUN_LOCAL=true
```
Uses browsers on your own machine. The first run downloads them (~1–2 minutes).

### b) Directly on the TestMu AI grid (Windows 10 Chrome + macOS Safari, in parallel)
```bash
mvn test -Pparallel
```
Each test prints a line like `TestMu AI session: test_id=DA-WIN-...`. Those are your session IDs.

### c) On HyperExecute from your computer
1. Download the CLI into the project folder:
   [Windows](https://downloads.lambdatest.com/hyperexecute/windows/hyperexecute.exe) ·
   [macOS](https://downloads.lambdatest.com/hyperexecute/darwin/hyperexecute) ·
   [Linux](https://downloads.lambdatest.com/hyperexecute/linux/hyperexecute)
   (it's in `.gitignore`, so it won't be committed).
2. Run it. `secrets.env` already has the right `KEY=value` format for `--job-secret-file`:
   ```powershell
   .\hyperexecute.exe --user $env:LT_USERNAME --key $env:LT_ACCESS_KEY --config hyperexecute.yaml --job-secret-file secrets.env --download-artifacts --download-report
   ```
   (Git Bash/macOS/Linux: `./hyperexecute --user "$LT_USERNAME" --key "$LT_ACCESS_KEY" ...`, same flags.)
3. The CLI prints a **Job Link**. Open it to see each task, logs, video and the merged artifacts zip.

> Instead of `--job-secret-file` you can store the secrets permanently in HyperExecute:
> **HyperExecute dashboard → Secrets → Add Secret** (`LT_USERNAME`, `LT_ACCESS_KEY`).
> `hyperexecute.yaml` reads them with `${{ .secrets.LT_USERNAME }}`.

---

## 8. Where to find session IDs, videos and logs

- **HyperExecute dashboard** → your job → each task shows its logs. **Artifacts** has the merged
  zip (TestNG reports + screenshots from every task).
- **Automation → Web Automation** dashboard → build **"Playwright 102 - HyperExecute"** → each test
  shows its **Test ID** (e.g. `HYPL-...`) plus video, network logs, console logs and screenshots.

---

## 9. How the HyperExecute features map to `hyperexecute.yaml`

| Feature | Where |
|---------|-------|
| Parallel on 2 browser/OS combos | `matrix:` `combo: [linux-chrome, linux-firefox]` × 3 classes, `concurrency: 6` |
| Secret Management | `env: LT_USERNAME: ${{ .secrets.LT_USERNAME }}` |
| Environment variable injection | `env:` `TEST_MESSAGE`, `SLIDER_TARGET`, `BUILD_NAME` → read by `TestConfig.java` |
| Pre steps + dependency caching | `pre:` (resolve + compile), `cacheKey` on `pom.xml`, `cacheDirectories: [.m2]` |
| Post steps | `post:` |
| Artifacts Management | `uploadArtefacts:` + `mergeArtifacts: true` |
| Reports | `report: true` + `partialReports` (TestNG) |
| GitHub Actions trigger | `.github/workflows/hyperexecute.yml` |

**Try it:** change `TEST_MESSAGE` in `hyperexecute.yaml` to your own text, push, and watch Scenario 1
type your message. You've changed the test without touching any Java code.

---

## 10. When you're done: rotate / revoke the key

1. TestMu AI → **Account Settings → Password & Security → Regenerate access key**.
   The old key stops working immediately.
2. Update the new key in:
   - GitHub repo → **Settings → Secrets and variables → Actions → `LT_ACCESS_KEY` → Update**
   - your local `secrets.env`
   - HyperExecute **Secrets**, if you stored it there.

---

## Troubleshooting

| Error | Fix |
|-------|-----|
| `ERR::NO::USER Unable to find LT username` (GitHub Actions) | Secrets missing or saved under **Variables**. Redo step 4, then **Re-run all jobs** |
| `Secret Key LT_ACCESS_KEY not found in vault` | Pass `--job-secret-file secrets.env`, or add the secrets in the HyperExecute dashboard |
| `401 Unauthorized` / `Access denied` | Wrong username/key, or the key was regenerated. Copy them again from your profile |
| `mvn` / `java` not recognised | Install it and add it to PATH, then open a **new** terminal |
| `git push` rejected: "remote contains work" | You ticked "Add a README" when creating the repo. Run `git pull --rebase origin main`, then push again |
| Tests pass locally but fail on the grid | Check the video for that session in the Web Automation dashboard |
