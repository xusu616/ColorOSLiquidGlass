# 桌面长按菜单静止采样限频

## 问题与范围

原先桌面长按菜单的 Choreographer pump 在整个挂载期间逐帧请求绘制，
`onPreDraw()` 又无条件设置 dirty、清除 self-invalidate 抑制，并进入图标/壁纸合成。
菜单即使已经静止，也会重复捕获背景。

此次只调整 `colg_desktop_popup` 的采样调度；共享壁纸文件夹、音量条、通知及 SystemUI
悬浮菜单仍走各自原有路径。目标是减少静止期间的采样开销，不保证改善单次大菜单合成耗时。

## 行为

- `menu_backdrop_fps` 默认 0 Hz，支持 0/1/2/5/10/15/30/60/90/120，导入非法值回到 0。
  已保存的有效档位（如 1 或 30）保持不变；缺少配置或设为 0 Hz 时，菜单静止后不再定时轮询。
- `PopupCaptureCadence` 组合现有 `CaptureCadence`，限制静止期间的捕获尝试。
- 初次捕获、明确刷新请求、几何变化、开启动画以及开启结束的最终一帧及时采样。
  关闭时的缩放、透明度、位置和尺寸变化通过几何检测及时采样。
- 非零档位的周期性 pump 按下一个采样截止时间安排回调；0 Hz 在静止帧完成后返回 `Long.MAX_VALUE`，
  `BackdropCapture.scheduleDesktopPopupPump` 直接跳过注册，避免 `postFrameCallbackDelayed`
  目标时间溢出导致每帧空转。普通 UI 绘制不受该设置限制，其他原因触发的 PreDraw 会在采样入口再次检查截止时间。
- 拖拽松手提权（`prioritizeDesktopPopupOpenSampling`）与子菜单挂载统一走 `requestPopupCapture`，
  合并到下一次 `OnPreDraw` 采样，避免正常绘制前多做一次同步 `forceCapture`。
- `PopupViewWork` 按面板合并主线程 `post` 的安装/重申任务，并在 `finishDesktopPopupGlass`
  关闭时连同子视图一并取消，防止关闭后遗留回调重装玻璃。
- 不补采错过的帧；销毁时清除节奏状态与 Choreographer 回调。重新挂载或显式标脏会请求新帧。

UI 在“菜单采样背景”下提供有档位的桌面菜单静止采样滑条，使用已有 LiquidSlider。
本地/远程配置写入及回读校验均包括新字段。

## 验证

先 assembleRelease，再设置 JAVA_HOME、ANDROID_HOME，运行 `tests/Run-HostTests.ps1`。

- 0 Hz 下验证首帧采样后静止期不再触发定时采样，且几何变化、开启动画、最终落定帧、显式刷新和重置重开均及时生效。
- 模拟一秒 165 Hz PreDraw，九个非零档位分别接受 1/2/5/10/15/30/60/90/120 次静止采样。
- 覆盖首帧、截止时间取整、几何变化、逐帧开启、最终静止帧、显式刷新、长停顿不追帧及 reset。
- 使用真实 GlassConfig 读写内存偏好接口，验证 0 Hz 默认值、十档保存/读取、音量条独立值和非法导入值。
- `MenuSamplingProbe` 验证 0 Hz 静止期不挂起 Choreographer 回调、拖拽松手不提前分配 `backBitmap` 同步采样、显式请求可唤醒遍历、注销可清理泵，以及 `PopupViewWork` 合并重复安装并在关闭时取消子任务。

这些是确定性调度测试，不是设备显示帧率或端到端耗时测量。
2026-10-14 真机基线（改为 1 Hz 前）：静止窗口约每秒 23～26 次采样，
五个菜单实例的前期详细采样中位耗时约 39～55 ms，单次最高约 101 ms。
1 Hz 旨在减少静止期间的重复工作；展开时单次合成的开销仍需分别评估。
这些日志未测量修改为 1 Hz 后的效果。

## 真机诊断

启用 `log.tag.ColgPopupPerf=DEBUG` 后，原有前 12 次详细捕获耗时日志保留，
另输出每秒一次的 `cadence` 汇总：`captureAttempts`、`skipped`、`movingCaptures`。
静止时比较采样次数和 CPU 开销；开启/关闭动画的及时采样可能使窗口总次数高于设置值。
测试完成后恢复原日志属性。
