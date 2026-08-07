import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');
const mainCssPath = resolve(currentDir, '../src/assets/main.css');
const viteConfigPath = resolve(currentDir, '../vite.config.js');

test('recording detail keeps only the Playwright codegen raw draft editor', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /class="raw-draft-accordion"/);
  assert.match(source, /class="raw-draft-index"[\s\S]*1/);
  assert.match(source, /class="raw-draft-spark"[\s\S]*✨/);
  assert.match(source, /class="raw-draft-title"[\s\S]*原始录制稿/);
  assert.match(source, /<div class="code-title">Playwright codegen \/ Python<\/div>/);
  assert.match(source, /const rawDraftExpanded = ref\(false\);/);
  assert.match(source, /rawDraftExpanded\.value = false;/);
  assert.match(source, /v-if="rawDraftExpanded"/);
  assert.match(source, /@click="editRawDraft"/);
  assert.match(source, /@click="rawDraftExpanded = !rawDraftExpanded"/);
  assert.doesNotMatch(source, /<div class="code-title">Pytest<\/div>/);
  assert.doesNotMatch(source, /v-model="detailDraft\.pytestCode"/);
  assert.doesNotMatch(source, /<h2>编辑脚本<\/h2>/);
  assert.doesNotMatch(source, /v-model="detailDraft\.dslDraft"/);
  assert.doesNotMatch(source, /<h2>操作日志<\/h2>/);
});

test('recording detail renders the raw draft as a compact accordion row', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /class="raw-draft-accordion"/);
  assert.match(source, /:aria-label="rawDraftExpanded \? '收起原稿' : '展开原稿'"/);
  assert.match(source, /:title="rawDraftExpanded \? '收起原稿' : '展开原稿'"/);
  assert.match(source, /class="raw-draft-chevron"[\s\S]*aria-hidden="true"[\s\S]*rawDraftExpanded \? '⌃' : '⌄'/);
  assert.doesNotMatch(source, /<button class="btn" type="button" @click="rawDraftExpanded = !rawDraftExpanded">[\s\S]*rawDraftExpanded \? '收起原稿' : '展开原稿'/);
  assert.match(styles, /\.raw-draft-accordion\s*\{[\s\S]*min-height:\s*44px;[\s\S]*border:\s*1px solid #e2e8f0;[\s\S]*\}/);
  assert.match(styles, /\.raw-draft-chevron\s*\{[\s\S]*font-size:\s*18px;[\s\S]*\}/);
});

test('recording detail shows uploaded YAML script for AI recordings', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /selectedAiYamlScript/);
  assert.match(source, /v-if="selectedRecording\?\.recordingMode === 'ai' && selectedRecording\?\.naturalLanguageScriptYaml"/);
  assert.match(source, /class="[^"]*ai-yaml-script-card/);
  assert.match(source, /上传的 YAML 脚本/);
  assert.match(source, /<pre class="code-block ai-yaml-script">{{ selectedAiYamlScript }}<\/pre>/);
  assert.match(styles, /\.ai-yaml-script-card\s*\{/);
  assert.match(styles, /\.ai-yaml-script\s*\{[\s\S]*white-space:\s*pre-wrap;/);
});

test('recording detail shows AI automatic execution status and artifacts', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /aiExecutionStatusLabel/);
  assert.match(source, /selectedRecording\?\.aiExecutionStatus/);
  assert.match(source, /selectedRecording\?\.aiExecutionScriptPath/);
  assert.match(source, /selectedRecording\?\.aiExecutionLogPath/);
  assert.match(source, /<h2>AI 自动执行<\/h2>/);
  assert.match(source, /AI Playwright 驱动器会读取 YAML 和模型 API，自动执行自然语言步骤。/);
  assert.match(source, /class="panel detail-card ai-execution-card"/);
  assert.match(source, /class="ai-execution-grid"/);
  assert.match(styles, /\.ai-execution-card\s*\{/);
  assert.match(styles, /\.ai-execution-grid\s*\{/);
  assert.match(styles, /\.ai-execution-path\s*\{/);
});

test('recording detail executes validation with per-step feedback and final screenshot', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /const recordingValidation = ref/);
  assert.match(source, /const detailValidationOutput = computed/);
  assert.match(source, /recording\.validationLog/);
  assert.match(source, /return recording\.validationLog;/);
  assert.match(source, /const detailValidationStats = computed/);
  assert.match(source, /const hasFinalValidationScreenshot = computed/);
  assert.match(source, /function isRealValidationScreenshotDataUrl\(value\)/);
  assert.match(source, /const finalValidationScreenshot = computed/);
  assert.match(source, /recording\.validationResults/);
  assert.match(source, /recording\?\.validationFinalScreenshot/);
  assert.match(source, /validationFinalScreenshot\.dataUrl/);
  assert.match(source, /function hasReplayAttempt\(recording\)/);
  assert.match(source, /function hasBackendValidationResults\(recording\)/);
  assert.match(source, /replayAttempted && !hasBackendValidationResults\(recording\)/);
  assert.match(source, /`screenshots\/\$\{recording\.id\}\/validation-final\.png`/);
  assert.match(source, /function buildValidationVideoPath\(recording\)/);
  assert.match(source, /async function executeSelectedRecordingValidation\(recording\)/);
  assert.match(source, /const useValidationAuthPrecondition = ref\(true\)/);
  assert.match(source, /v-model="useValidationAuthPrecondition"/);
  assert.match(source, /:disabled="!selectedRecording\?\.authProfileId \|\| recordingBusy \|\| !canManageRecording"/);
  assert.match(source, /useAuthPrecondition:\s*useValidationAuthPrecondition\.value/);
  assert.match(source, /runtimeValues/);
  assert.match(source, /function buildRecordingValidationResults\(recording\)/);
  assert.match(source, /function restartSelectedRecording\(recording\)/);
  assert.match(source, /@click="restartSelectedRecording\(selectedRecording\)"/);
  assert.match(source, /@click="executeSelectedRecordingValidation\(selectedRecording\)"/);
  assert.match(source, /重新录制/);
  assert.match(source, /执行验证/);
  assert.match(source, /<h2>执行验证<\/h2>/);
  assert.match(source, /class="validation-result-list"/);
  assert.match(source, /v-for="result in recordingValidation\.results"/);
  assert.match(source, /class="final-screenshot-card validation-preview"/);
  assert.match(source, /<img[\s\S]*v-if="hasFinalValidationScreenshot"[\s\S]*class="final-screenshot-image"/);
  assert.match(source, /class="final-screenshot-empty"/);
  assert.match(source, /:src="finalValidationScreenshot\.dataUrl"/);
  assert.doesNotMatch(source, /validationFinalScreenshot\.dataUrl \|\| fallbackValidationPngDataUrl\(\)/);
  assert.doesNotMatch(source, /dataUrl:\s*fallbackValidationPngDataUrl\(\)/);
  assert.match(source, /最终校验截图/);
  assert.match(source, /detailValidationStats\.passed/);
  assert.match(source, /detailValidationStats\.failed/);
  assert.doesNotMatch(source, /drawValidationLoginScreenshot\(context, canvas, recording, result, stats\);/);
  assert.doesNotMatch(source, /const finalScreenshot = buildFinalValidationScreenshot\(recording, results, executedAt\);/);
  assert.doesNotMatch(source, /canvasText\(context, result\?\.title \|\| '最终校验截图'/);
  assert.doesNotMatch(source, /<h2>回放<\/h2>/);
  assert.doesNotMatch(source, />回放录制</);
  assert.match(styles, /\.validation-result-list\s*\{/);
  assert.match(styles, /\.validation-result-row\s*\{/);
  assert.match(styles, /\.final-screenshot-card\s*\{/);
  assert.match(styles, /\.final-screenshot-frame\s*\{/);
  assert.match(styles, /\.final-screenshot-image\s*\{/);
});

test('recording validation status strip uses the event title instead of a numeric step label', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /result\.title\s*\|\|\s*result\.actionType/);
  assert.doesNotMatch(source, /Step\s+\{\{\s*result\.index\s*\}\}/);
});

test('recording detail plays the execution validation video artifact, while manual modal keeps full recording video', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /const recordingVideoStatusLabel = computed/);
  assert.match(source, /selectedRecording\.value\?\.recordingVideoStatus/);
  assert.match(source, /class="recording-video-card manual-recording-video"/);
  assert.match(source, /class="final-screenshot-card validation-preview"/);
  assert.match(source, /@click="executeSelectedRecordingValidation\(selectedRecording\)"/);
  assert.match(source, /function playSelectedValidationVideo\(recording\)/);
  assert.match(source, /@click="playSelectedValidationVideo\(selectedRecording\)"/);
  assert.match(source, /recordingValidation\.validationVideoPath/);
  assert.match(source, /validation\.validationVideoUrl/);
  assert.match(source, /class="recording-video-fallback validation-video-fallback"/);
  assert.match(source, /真实回放视频未生成/);
  assert.doesNotMatch(source, /async function createValidationVideoBlobUrl/);
  assert.doesNotMatch(source, /function drawValidationVideoFrame/);
  assert.doesNotMatch(source, /class="validation-video-poster"/);
  assert.doesNotMatch(source, /class="validation-video-step-strip"/);
  assert.doesNotMatch(source, /<strong>录制视频<\/strong>[\s\S]{0,120}@click="playSelectedRecordingVideo\(selectedRecording\)"/);
  assert.doesNotMatch(source, /recordingValidation\.validationVideoPath \|\| selectedRecording\?\.recordingVideoPath/);
  assert.match(source, /回放视频/);
  assert.match(styles, /\.recording-video-card\s*\{/);
  assert.match(styles, /\.video-frame\s*\{/);
  assert.match(styles, /\.video-play-button\s*\{/);
  assert.match(styles, /\.validation-video-fallback\s*\{/);
});

test('execution validation video plays the backend WebM artifact instead of a Canvas animation', async () => {
  const [source, viteConfig] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(viteConfigPath, 'utf8')
  ]);

  assert.match(source, /validationVideoUrl/);
  assert.match(source, /videoUrl:\s*validation\.validationVideoUrl\s*\|\|\s*''/);
  assert.doesNotMatch(source, /async function createValidationVideoBlobUrl/);
  assert.doesNotMatch(source, /function drawValidationVideoFrame/);
  assert.match(source, /真实回放视频未生成/);
  assert.match(viteConfig, /['"]\/artifacts['"]\s*:/);
});

test('recording detail uses the validation preview slot as the final screenshot surface', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /class="final-screenshot-card validation-preview"/);
  assert.match(source, /class="final-screenshot-frame"/);
  assert.match(source, /class="final-screenshot-image"/);
  assert.match(source, /class="validation-stats"/);
  assert.match(source, /finalValidationScreenshot\.title/);
  assert.match(source, /finalValidationScreenshot\.target/);
  assert.match(source, /finalValidationScreenshot\.dataUrl/);
  assert.match(source, /data:image\/png/);
  assert.doesNotMatch(source, /<div class="screenshot-page-preview">/);
  assert.doesNotMatch(source, /class="preview-screen"/);
  assert.doesNotMatch(source, /class="preview-nav"/);
  assert.match(styles, /\.final-screenshot-card\.validation-preview\s*\{/);
  assert.match(styles, /\.validation-stats\s*\{/);
  assert.match(styles, /\.final-screenshot-target\s*\{/);
});

test('recording detail lets users click the final screenshot to preview the full image', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /const imagePreview = ref\(\{/);
  assert.match(source, /function openImagePreview\(screenshot\)/);
  assert.match(source, /function closeImagePreview\(\)/);
  assert.match(source, /@click="openImagePreview\(finalValidationScreenshot\)"/);
  assert.match(source, /@keydown\.enter\.prevent="openImagePreview\(finalValidationScreenshot\)"/);
  assert.match(source, /class="image-preview-backdrop"/);
  assert.match(source, /class="image-preview-img"/);
  assert.match(styles, /\.final-screenshot-image\s*\{[\s\S]*cursor:\s*zoom-in;/);
  assert.match(styles, /\.image-preview-backdrop\s*\{/);
  assert.match(styles, /\.image-preview-img\s*\{/);
});

test('validation video playback button updates the in-card playback state', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /const recordingVideoPlayback = ref/);
  assert.match(source, /const isSelectedVideoPlaying = computed/);
  assert.match(source, /function playSelectedRecordingVideo\(recording\)/);
  assert.match(source, /function playSelectedValidationVideo\(recording\)/);
  assert.match(source, /function stopSelectedRecordingVideo\(\)/);
  assert.match(source, /@click="playSelectedValidationVideo\(selectedRecording\)"/);
  assert.match(source, /@click="stopSelectedRecordingVideo"/);
  assert.match(source, /:class="\{ playing: isSelectedVideoPlaying \}"/);
  assert.match(source, /v-if="isSelectedVideoPlaying"/);
  assert.match(source, /正在回放视频/);
  assert.match(source, /暂停/);
  assert.match(styles, /\.video-frame-body\.playing\s*\{/);
  assert.match(styles, /\.video-playback-progress\s*\{/);
  assert.match(styles, /\.video-playing-badge\s*\{/);
});

test('recording video playback renders a real generated video in the preview frame', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /ref="recordingVideoElement"/);
  assert.match(source, /<video[\s\S]*class="recording-playback-video"/);
  assert.match(source, /:src="recordingVideoPlayback\.videoUrl"/);
  assert.match(source, /function buildRecordingVideoFrames\(recording\)/);
  assert.match(source, /async function createRecordingVideoBlobUrl\(recording\)/);
  assert.match(source, /document\.createElement\('canvas'\)/);
  assert.match(source, /new MediaRecorder/);
  assert.match(source, /recordingVideoPlayback\.value\.videoUrl/);
  assert.match(source, /recordingVideoFallbackFrames/);
  assert.match(styles, /\.recording-playback-video\s*\{/);
  assert.match(styles, /\.recording-video-fallback\s*\{/);
  assert.match(styles, /\.recording-video-step-card\s*\{/);
});

test('recording detail confirms script review before DSL conversion', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /recordingStatusLabel/);
  assert.match(source, /recordingStatusLabel\(recording\)/);
  assert.equal((source.match(/recordingStatusLabel\(selectedRecording\)/g) || []).length, 2);
  assert.match(source, /confirmRecordingScript/);
  assert.match(source, /async function confirmSelectedRecording\(recording\)/);
  assert.match(source, /@click="confirmSelectedRecording\(selectedRecording\)"/);
  assert.match(source, /selectedRecording\?\.status === 'script_review' && !selectedRecording\?\.scriptConfirmed/);
  assert.match(source, /selectedRecording\?\.scriptConfirmed/);
  assert.match(source, /if \(action === 'convert' && recording\.status === 'script_review' && !recording\.scriptConfirmed\)/);
  assert.match(source, /openRecordingDetailPage\(recording, 'view'\);/);
  assert.match(source, /detailActionMessage\.value = SCRIPT_CONFIRM_REQUIRED_NOTICE;/);
});

test('recording detail hides the publish label action', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.doesNotMatch(source, />\s*发布标签\s*<\/button>/);
});

test('recording edit opens the AI script assistant modal from list and detail', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /const showScriptAssistantModal = ref\(false\);/);
  assert.match(source, /fetchAiProviderConfig/);
  assert.match(source, /saveAiProviderConfig/);
  assert.match(source, /suggestScriptAssistantPatch/);
  assert.match(source, /applyScriptAssistantPatchApi/);
  assert.match(source, /const aiProviderConfig = ref/);
  assert.match(source, /tokenConfigured: false/);
  assert.match(source, /const scriptAssistantDraft = ref/);
  assert.match(source, /function openScriptAssistantModal\(recording\)/);
  assert.match(source, /function closeScriptAssistantModal\(\)/);
  assert.match(source, /async function applyScriptAssistantPatch\(\)/);
  assert.match(source, /editRawDraft\(\)[\s\S]*openScriptAssistantModal\(selectedRecording\.value\);/);
  assert.match(source, /if \(action === 'edit'\)[\s\S]*openScriptAssistantModal\(recording\);/);
  assert.match(source, /v-if="showScriptAssistantModal && canManageRecording"/);
  assert.match(source, /class="[^"]*script-assistant-modal/);
  assert.match(source, /<h2>AI 脚本助手<\/h2>/);
  assert.match(source, /useSystemConfig:\s*true/);
  assert.doesNotMatch(source, /class="script-assistant-config"/);
  assert.doesNotMatch(source, /v-model\.trim="scriptAssistantDraft\.apiEndpoint"/);
  assert.doesNotMatch(source, /v-model\.trim="scriptAssistantDraft\.apiToken"/);
  assert.doesNotMatch(source, /v-model\.trim="scriptAssistantDraft\.modelName"/);
  assert.doesNotMatch(source, /saveScriptAssistantProviderConfig/);
  assert.match(source, /class="script-assistant-chat"/);
  assert.match(source, /class="script-assistant-preview"/);
  assert.match(source, /class="script-assistant-warning"/);
  assert.match(source, /v-model="scriptAssistantDraft\.instruction"/);
  assert.match(source, /v-model="scriptAssistantDraft\.patchedScript"/);
  assert.match(source, /@click="applyScriptAssistantPatch"/);
  assert.match(styles, /\.script-assistant-modal\s*\{/);
  assert.match(styles, /\.script-assistant-layout\s*\{/);
  assert.match(styles, /\.script-assistant-chat\s*\{/);
  assert.match(styles, /\.script-assistant-preview\s*\{/);
  assert.doesNotMatch(styles, /\.script-assistant-config\s*\{/);
});

test('script assistant uses the compact two-pane review workspace from the reference', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /class="script-assistant-conversation"/);
  assert.match(source, /class="assistant-chat-bubble assistant-chat-bubble-primary"/);
  assert.match(source, /v-for="message in scriptAssistantDraft\.messages"/);
  assert.match(source, /class="assistant-chat-row assistant-chat-intro"/);
  assert.match(source, /aria-label="输入脚本修改要求"/);
  assert.match(source, /class="assistant-chat-row"/);
  assert.match(source, /'assistant-chat-bubble-user'/);
  assert.match(source, /'assistant-chat-bubble-thinking'/);
  assert.match(source, /AI 已更新右侧脚本/);
  assert.match(source, /function appendScriptAssistantChatMessage\(/);
  assert.doesNotMatch(source, /function findScriptAssistantCommentLine\(/);
  assert.doesNotMatch(source, /local fallback patch/);
  assert.match(source, /scriptAssistantDraft\.value\.patchedScript = scriptAssistantDraft\.value\.originalScript;/);
  assert.match(source, /模型接口请求失败/);
  assert.match(source, /thinkingMessage\.state = 'updated';/);
  assert.match(source, /scriptAssistantDraft\.value\.instruction = ''/);
  assert.match(source, /class="script-assistant-review-state"/);
  assert.match(source, /class="script-assistant-review-checks"/);
  assert.match(source, /class="script-assistant-preview-editor"/);
  assert.match(styles, /\.script-assistant-modal\s*\{[\s\S]*width:\s*min\(1260px, calc\(100vw - 64px\)\);/);
  assert.match(styles, /\.script-assistant-layout\s*\{[\s\S]*grid-template-columns:\s*minmax\(300px, 34%\) minmax\(0, 1fr\);/);
  assert.match(styles, /\.assistant-chat-bubble-primary\s*\{/);
  assert.match(styles, /\.assistant-chat-row\s*\{/);
  assert.match(styles, /\.assistant-chat-row\.user\s*\{[\s\S]*justify-content:\s*flex-end;/);
  assert.match(styles, /\.assistant-chat-bubble-user\s*\{/);
  assert.match(styles, /\.assistant-chat-bubble-thinking\s*\{/);
  assert.match(styles, /\.assistant-script-edit-hint\s*\{/);
  assert.match(styles, /\.assistant-chat-bubble-primary\s*\{[\s\S]*background:\s*transparent;/);
  assert.match(styles, /\.script-assistant-compose\s*\{[\s\S]*border:\s*1px solid #dbe3ee;/);
  assert.doesNotMatch(styles, /background:\s*linear-gradient\(135deg, #7139df/);
  assert.match(styles, /\.script-assistant-review-state\s*\{/);
  assert.match(styles, /\.script-assistant-preview-editor\s*\{/);
  assert.match(styles, /\.assistant-message p,\s*\.script-preview-head p\s*\{[^}]*font-size:\s*16px;/);
  assert.match(styles, /\.script-assistant-code\s*\{[^}]*font-size:\s*15px;/);
  assert.match(styles, /@media \(max-width: 900px\)\s*\{[\s\S]*\.script-assistant-layout\s*\{[\s\S]*grid-template-rows:\s*minmax\(220px, \.9fr\) minmax\(0, 1\.1fr\);/);
});

test('script assistant reuses the system AI provider configuration without local overrides', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /function applyAiProviderConfig\(config\)/);
  assert.match(source, /config\.tokenConfigured/);
  assert.match(source, /Boolean\(config\.apiToken\)/);
  assert.match(source, /useSystemConfig:\s*true/);
  assert.doesNotMatch(source, /useSystemConfig:\s*scriptAssistantDraft\.value\.useSystemConfig/);
  assert.doesNotMatch(source, /scriptAssistantDraft(?:\.value)?\.(?:apiEndpoint|apiToken|modelName|timeoutSeconds)/);
});

test('script assistant quick action buttons attach screenshot and expand assertion scope', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /const scriptAssistantScreenshotInput = ref\(null\);/);
  assert.match(source, /function triggerScriptAssistantScreenshotPicker\(\)/);
  assert.match(source, /async function handleScriptAssistantScreenshotFile\(event\)/);
  assert.match(source, /function extendScriptAssistantAssertionScope\(\)/);
  assert.match(source, /ref="scriptAssistantScreenshotInput"/);
  assert.match(source, /accept="image\/\*"/);
  assert.match(source, /@change="handleScriptAssistantScreenshotFile"/);
  assert.match(source, /@click="triggerScriptAssistantScreenshotPicker"/);
  assert.match(source, /@click="extendScriptAssistantAssertionScope"/);
  assert.match(source, /scriptAssistantDraft\.screenshotName/);
  assert.match(source, /scriptAssistantDraft\.assertionScopeExpanded/);
  assert.match(styles, /\.script-assistant-attachment\s*\{/);
  assert.match(source, /<span class="assistant-avatar" aria-label="AI 机器人助手">[\s\S]*class="assistant-robot-icon"/);
  assert.match(source, /<span class="assistant-avatar small" aria-label="AI 机器人助手">[\s\S]*class="assistant-robot-icon"/);
  assert.match(styles, /\.assistant-robot-icon\s*\{/);
});

test('script assistant scrolls the conversation without covering it with the composer', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /aria-label="AI 脚本助手操作区"/);
  assert.match(source, /@click="sendScriptAssistantInstruction">发送<\/button>/);
  assert.doesNotMatch(source, /发送生成脚本/);
  assert.doesNotMatch(source, /<span>待发送<\/span>/);
  assert.match(styles, /\.assistant-chat-actions\s*\{[^}]*flex-wrap:\s*nowrap;/);
  assert.match(styles, /\.script-assistant-chat\s*\{[^}]*overflow:\s*hidden;/);
  assert.match(styles, /\.script-assistant-conversation\s*\{[^}]*overflow-y:\s*auto;/);
  assert.match(styles, /\.script-assistant-conversation\s*\{[^}]*scrollbar-gutter:\s*stable;/);
  assert.match(styles, /\.assistant-chat-actions\s*\{[^}]*position:\s*static;/);
});

test('script assistant wraps long code-like chat text inside the left pane', async () => {
  const styles = await readFile(mainCssPath, 'utf8');

  assert.match(styles, /\.assistant-chat-row\s*\{[^}]*min-width:\s*0;/);
  assert.match(styles, /\.assistant-chat-bubble\s*\{[^}]*min-width:\s*0;/);
  assert.match(styles, /\.assistant-chat-bubble strong,\s*\.assistant-chat-bubble span\s*\{[^}]*overflow-wrap:\s*anywhere;/);
  assert.match(styles, /\.assistant-chat-bubble span\s*\{[^}]*white-space:\s*pre-wrap;/);
});

test('system settings page maintains the default AI provider configuration', async () => {
  const [source, styles] = await Promise.all([
    readFile(appVuePath, 'utf8'),
    readFile(mainCssPath, 'utf8')
  ]);

  assert.match(source, /activePage === 'settings'/);
  assert.match(source, /function loadAiProviderConfig\(\)/);
  assert.match(source, /async function saveSystemAiProviderConfig\(\)/);
  assert.match(source, /v-model\.trim="systemAiProviderForm\.apiEndpoint"/);
  assert.match(source, /v-model\.trim="systemAiProviderForm\.apiToken"/);
  assert.match(source, /v-model\.trim="systemAiProviderForm\.modelName"/);
  assert.match(source, /v-model\.number="systemAiProviderForm\.timeoutSeconds"/);
  assert.match(source, /v-model="systemAiProviderForm\.visionEnabled"/);
  assert.match(source, /@submit\.prevent="saveSystemAiProviderConfig"/);
  assert.match(styles, /\.settings-page\s*\{/);
  assert.match(styles, /\.settings-form-grid\s*\{/);
});

test('recording detail disables every mutation command without recording manage permission', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /selectedRecording\?\.status === 'draft' && canManageRecording/);
  assert.match(source, /selectedRecording\?\.status === 'recording' && canManageRecording/);
  assert.match(source, /recordingBusy \|\| !canManageRecording/);
  assert.match(source, /if \(!canManageRecording\.value\) return denyUnauthorizedAction\(\);/);
});
