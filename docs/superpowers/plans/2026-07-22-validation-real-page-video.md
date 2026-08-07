# Validation Real Page Video Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the synthetic execution-validation animation with the real Playwright browser replay WebM, including video retained through the first failure.

**Architecture:** The generated Python replay script creates a Playwright recording context and saves the finalized WebM to a stable recording artifact path after the context closes. Spring Boot exposes that directory at `/artifacts/videos/**` and includes both path and URL in `RecordingSession`; Vue gives the returned URL directly to the native video element and never creates a Canvas validation video.

**Tech Stack:** Java 8, Spring Boot 2.7, Python Playwright sync API, Vue 3, Vite, Node test runner, JUnit 5.

## Global Constraints

- Record the actual browser page with Playwright WebM; do not synthesize execution-validation video in Canvas.
- Keep the WebM and final screenshot when validation fails.
- Store the stable video artifact at `videos/<recordingId>/validation_<recordingId>_video.webm`.
- Serve video artifacts read-only through `/artifacts/videos/**`.
- Keep manual recording video behavior unchanged.

---

### Task 1: Produce a Stable Playwright WebM Artifact

**Files:**
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncher.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncherTest.java`

**Interfaces:**
- Consumes: `RecordingSession#getId()`, `RecordingSession#getRawRecordingDraft()` and browser type.
- Produces: `ReplayLaunch#getVideoPath()` only when `videos/<id>/validation_<id>_video.webm` exists and is non-empty.

- [ ] **Step 1: Write the failing tests**

```java
assertThat(script).contains("browser.new_context(record_video_dir=");
assertThat(script).contains("record_video_size={\"width\": 1366, \"height\": 768}");
assertThat(script).contains("page.video.save_as(");
assertThat(script).contains("context.close()");
assertThat(script).contains("validation_rec_capture_video.webm");
```

Add a launch test that creates the expected final video file and verifies the returned `ReplayLaunch` path equals `videos/rec_capture/validation_rec_capture_video.webm`.

- [ ] **Step 2: Run the focused tests and verify they fail**

Run:

```powershell
& 'D:\ideaIu\IntelliJ IDEA 2024.1.7\plugins\maven\lib\maven3\bin\mvn.cmd' '-Dtest=ProcessPlaywrightReplayLauncherTest' test
```

Expected: assertions for `record_video_dir`, `page.video.save_as` and the real video artifact fail.

- [ ] **Step 3: Implement the recording context and stable artifact path**

```java
File videoFile = resolveValidationVideoFile(session.getId());
resetArtifact(videoFile);
```

Generate Python with the following lifecycle:

```python
context = browser.new_context(
    record_video_dir=VIDEO_DIRECTORY,
    record_video_size={"width": 1366, "height": 768},
)
page = context.new_page()
try:
    test_example(page)
finally:
    page.screenshot(path=FINAL_SCREENSHOT, full_page=True)
    context.close()
    if page.video is not None:
        page.video.save_as(FINAL_VIDEO)
```

After the child process exits, return `withVideoPath(toProjectArtifactRef(videoFile))` only for a non-empty file. Add `AITESTPILOT_VIDEO_CAPTURED` or `AITESTPILOT_VIDEO_FAILED` to the log.

- [ ] **Step 4: Run the focused tests and verify they pass**

Run the command from Step 2.

Expected: `ProcessPlaywrightReplayLauncherTest` passes.

### Task 2: Expose the Real Video URL in the Recording API

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/ArtifactResourceConfiguration.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingSession.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingService.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingServiceTest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingControllerTest.java`

**Interfaces:**
- Produces: `RecordingSession#validationVideoPath` and `RecordingSession#validationVideoUrl`.
- Serves: `GET /artifacts/videos/<recordingId>/validation_<recordingId>_video.webm`.

- [ ] **Step 1: Write the failing service and controller tests**

```java
assertThat(replayed.getValidationVideoPath())
        .isEqualTo("videos/rec_901/validation_rec_901_video.webm");
assertThat(replayed.getValidationVideoUrl())
        .isEqualTo("/artifacts/videos/rec_901/validation_rec_901_video.webm");
```

```java
.andExpect(jsonPath("$.data.validationVideoUrl")
        .value("/artifacts/videos/rec_901/validation_rec_901_video.webm"));
```

- [ ] **Step 2: Run tests and verify they fail**

Run:

```powershell
& 'D:\ideaIu\IntelliJ IDEA 2024.1.7\plugins\maven\lib\maven3\bin\mvn.cmd' '-Dtest=RecordingServiceTest,RecordingControllerTest' test
```

Expected: missing `validationVideoUrl` property/assertions fail.

- [ ] **Step 3: Add API model and static resource mapping**

Add this property to `RecordingSession`:

```java
private String validationVideoUrl;

public String getValidationVideoUrl() { return validationVideoUrl; }
public void setValidationVideoUrl(String validationVideoUrl) { this.validationVideoUrl = validationVideoUrl; }
```

When applying `ReplayLaunch`, set the URL only for a nonblank path:

```java
session.setValidationVideoPath(defaultText(launch.getVideoPath(), ""));
session.setValidationVideoUrl(isBlank(launch.getVideoPath())
        ? "" : "/artifacts/" + launch.getVideoPath());
```

Implement `ArtifactResourceConfiguration implements WebMvcConfigurer` with:

```java
registry.addResourceHandler("/artifacts/videos/**")
        .addResourceLocations(videoRoot.toURI().toString());
```

where `videoRoot` resolves to `<projectRoot>/videos/` from the backend working directory.

- [ ] **Step 4: Run tests and verify they pass**

Run the command from Step 2.

Expected: service and controller tests pass, including the exact URL value.

### Task 3: Play the Backend WebM Instead of a Canvas Animation

**Files:**
- Modify: `frontend/vite.config.js`
- Modify: `frontend/src/App.vue`
- Test: `frontend/tests/recordingDetailContract.test.js`

**Interfaces:**
- Consumes: `recording.validationVideoUrl` returned by `POST /api/recordings/<id>/replay`.
- Produces: `recordingVideoPlayback.videoUrl` set to a real `/artifacts/videos/...webm` URL.

- [ ] **Step 1: Write the failing frontend contract test**

```js
assert.match(source, /validationVideoUrl/);
assert.match(source, /videoUrl:\s*validation\.validationVideoUrl/);
assert.doesNotMatch(source, /createValidationVideoBlobUrl/);
assert.doesNotMatch(source, /drawValidationVideoFrame/);
assert.doesNotMatch(source, /new MediaRecorder/);
```

Also assert that Vite proxies `/artifacts` to the backend.

- [ ] **Step 2: Run the contract test and verify it fails**

Run:

```powershell
node --test --test-reporter spec tests/recordingDetailContract.test.js
```

Expected: the test finds the current Canvas/MediaRecorder validation video implementation.

- [ ] **Step 3: Replace validation video synthesis with real URL playback**

Add Vite proxy configuration:

```js
'/artifacts': {
  target: process.env.VITE_API_TARGET || 'http://127.0.0.1:8080',
  changeOrigin: true
}
```

Store the returned URL with the validation state:

```js
validationVideoUrl: replayed.validationVideoUrl || ''
```

Replace the validation playback path with:

```js
const videoUrl = validation.validationVideoUrl || '';
recordingVideoPlayback.value = {
  ...recordingVideoPlayback.value,
  videoUrl,
  fallback: !videoUrl
};
```

Remove `createValidationVideoBlobUrl` and `drawValidationVideoFrame`. In the validation-video fallback markup, replace the step-strip animation with a concise “真实回放视频未生成” state. Leave the manual recording Canvas video code unchanged.

- [ ] **Step 4: Run contract test and production build**

Run:

```powershell
node --test --test-reporter spec tests/recordingDetailContract.test.js
npm run build
```

Expected: all contract tests pass and Vite completes successfully.

### Task 4: End-to-End Regression and Handoff

**Files:**
- Modify: `backend/src/test/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncherTest.java`
- Modify: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingServiceTest.java`
- Modify: `frontend/tests/recordingDetailContract.test.js`

**Interfaces:**
- Verifies that both completed and failed validation replays retain an actual, browser-playable WebM artifact.

- [ ] **Step 1: Add failure-retention assertions**

```java
assertThat(replayed.getReplayStatus()).isEqualTo("failed");
assertThat(replayed.getValidationVideoPath())
        .isEqualTo("videos/rec_901/validation_rec_901_video.webm");
assertThat(replayed.getValidationVideoUrl())
        .isEqualTo("/artifacts/videos/rec_901/validation_rec_901_video.webm");
```

- [ ] **Step 2: Run all backend and relevant frontend tests**

Run:

```powershell
& 'D:\ideaIu\IntelliJ IDEA 2024.1.7\plugins\maven\lib\maven3\bin\mvn.cmd' test
node --test --test-reporter spec tests/recordingDetailContract.test.js
npm run build
```

Expected: Maven, Node contract tests and Vite build all exit with code `0`.

- [ ] **Step 3: Restart and smoke test local services**

Start the backend and frontend, then verify:

```powershell
Invoke-WebRequest 'http://127.0.0.1:8080/api/recordings' -UseBasicParsing
Invoke-WebRequest 'http://127.0.0.1:5173/' -UseBasicParsing
```

Expected: both endpoints return HTTP `200`; executing validation produces a video URL under `/artifacts/videos/`.
