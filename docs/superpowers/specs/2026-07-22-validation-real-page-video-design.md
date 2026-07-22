# 执行验证真实页面视频

## 目标

执行验证视频必须展示 Playwright 无头浏览器在原始页面上的真实回放过程，包括页面加载、输入、点击以及最终成功或失败状态。当前前端 Canvas 生成的步骤动画不再作为执行验证视频来源。

## 范围

- 每次执行验证时，Playwright 创建带视频录制配置的浏览器上下文。
- 视频采用 Playwright 产生的 WebM 文件，保存为 `videos/<recordingId>/validation_<recordingId>_video.webm`。
- 无论验证成功、脚本异常、元素超时或登录状态校验失败，均在关闭上下文前完成视频落盘并保留。
- 后端返回可由浏览器直接访问的视频 URL 及既有相对路径。
- 前端执行验证播放器直接使用后端返回的 WebM URL，保留原生播放控件和失败状态展示。
- 删除执行验证流程中的 Canvas/MediaRecorder 合成视频调用；真实视频不可用时显示明确的“视频未生成”状态，不伪造步骤动画。

## 后端设计

`ProcessPlaywrightReplayLauncher` 在生成的 Python 回放脚本中：

1. 创建 `browser.new_context(record_video_dir=..., record_video_size=...)`。
2. 通过该上下文创建页面，再执行原始录制稿。
3. 在 `finally` 中先执行最终截图，再关闭上下文，以触发 Playwright 写出视频文件。
4. 将生成的 WebM 文件移动或复制为录制 ID 对应的稳定文件名。
5. 回放启动器仅在文件存在且非空时返回视频路径；否则返回空路径并在日志中记录视频生成失败。

Spring Boot 暴露视频目录为只读静态资源，视频 URL 使用 `/artifacts/videos/<recordingId>/validation_<recordingId>_video.webm`。录制详情仍保存相对路径，前端使用 URL 播放。

## 前端设计

执行验证接口返回后，前端将 `validationVideoUrl` 写入播放状态，并设置为 `<video>` 的 `src`。播放按钮仅在后端返回可用视频 URL 时启用。失败验证仍可播放视频，展示到失败发生时为止。

录制过程的“完整视频”保持现有行为，本次只替换“执行验证视频”。

## 异常处理

- Playwright 回放失败：保留已写出的真实视频和最终截图，步骤结果照常标记失败。
- 视频文件不存在或为空：不显示 Canvas 动画；播放器区域显示视频未生成提示，控制台日志包含视频错误标记。
- 视频 URL 请求失败：原生播放器显示加载失败，不改写验证结果。

## 验证

- 回放脚本测试验证 `record_video_dir`、上下文关闭和稳定 WebM 路径。
- 回放服务测试验证成功及失败均返回真实视频路径/URL。
- 控制器测试验证详情接口返回视频 URL。
- 前端契约测试验证执行验证播放器使用后端视频 URL，且不调用 Canvas/MediaRecorder 视频合成逻辑。
