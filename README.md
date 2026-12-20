<p align="center">
  <img src="app/src/main/res/drawable-nodpi/cyime_launcher_ios18_bare.png" alt="18输入法图标" width="96" />
</p>

<h1 align="center">18输入法</h1>

<p align="center">
  一款在 Android 上还原 <b>iOS 18 原生键盘视觉与输入手感</b> 的开源输入法<br />
  基于 <a href="https://github.com/Cyletix/CyIME">Cyletix/CyIME</a>（GPL-3.0）构建 · 独立包名 <code>io.github.azeocy.ime18</code> · 可与原版并存安装
</p>

---

## 核心亮点

- **原汁原味的 iOS 18 视觉与配色**
  - 默认启用 **iOS 18 原生浅/深色主题**，自动跟随系统深浅模式（浅色 `#D1D3D9` 底 / `#FFFFFF` 键帽 / `#ACB0B9` 功能键 / `#007AFF` 蓝色动作键；深色 `#1C1C1E` 底 / `#555558` 键帽 / `#3A3A3C` 功能键 / `#0A84FF` 蓝色动作键）。
  - 精细还原 `5dp` 小圆角、`1dp` 立体键底投影、平直键盘顶边与 `3dp` 贴边外距，视觉干净利落。
  - **空闲极简顶栏**：不打字时隐藏多余工具栏与角标干扰，打字时自动平滑展示候选词。

- **1:1 复刻 26 键、`123 / #+=` 与九键布局**
  - **26 键原生四键底排**：`123` | `😀` | 居中「空格」 | 文字型动作回车（普通「换行」为功能灰底，「发送 / 搜索 / 前往 / 完成」自动高亮为 iOS 蓝底白字）。
  - **`123` / `#+=` 数字符号双页键盘**：完整还原 iOS 18 简体中文/英文符号排布；复用与 26 键完全一致的横纵键距与图标尺寸，切换不跳变；支持删除键长按连删、左滑连删与「发送」键长按换行。
  - **九键（T9）自然手感**：默认启用两格高合并大回车、居中「重输」文字，并去除普通点按时的过大气泡动效。

- **贴合日常习惯的交互细节**
  - **iOS 18 水滴形连接按压弹窗**：按压字母/符号键时弹出与键帽底色无缝衔接的水滴放大窗，边缘键（Q / P 等）自动贴边不裁切。
  - **底部地球仪与语音栏**：底部 `44dp` 留白栏左侧为地球仪（点按切换中英、长按切换方案/布局）、中间支持滑动移动光标、右侧为语音麦克风（点按语音输入、长按打开完整功能菜单）。
  - **开箱即用默认设置**：默认开启「拼音显示在输入框」与「回车发送」（点按发送、长按换行），移除删除键多余的「清空」角标文字；所有设置均可随时在设置页自由调整。

- **完整离线内核与全能扩展（继承自上游 CyIME / Rime）**
  - **多方案离线打字**：基于 [Rime](https://rime.im/) 引擎与雾凇拼音词库，支持全拼（26 键 / 九键 / 14 键）、六种内置双拼、五笔、笔画、仓颉、注音，以及英/日/韩/西/德/法/俄等多语言输入。
  - **多模态与效率工具**：支持离线手写（含数学公式 LaTeX 识别）、离线语音转文字、拍照 OCR 识字、剪贴板历史/分组、离线翻译、实时字幕与备份恢复；核心打字完全本地离线运行。

---

## 下载与安装

- **系统要求**：Android 9.0（API 28）及以上，ARM64（`arm64-v8a`）。
- **下载地址**：前往本仓库 [Releases 页面](https://github.com/Azeocy/CyIME-iOS18/releases) 下载最新版 `18IME-<版本>-arm64-v8a.apk`（已完成 v1 + v2 + v3 签名，兼容主流国产系统安装器）。
- **启用步骤**：
  1. 安装完成后打开「18输入法」，按引导在系统设置中启用并切换为当前输入法。
  2. 独立包名 `io.github.azeocy.ime18`，与官方 CyIME 互不冲突，可同时安装。
  3. 后续可在「设置 › 关于 18输入法」直接检查并更新本仓库发布的新版本。

> **问题反馈**：使用过程中遇到任何界面、按键或功能问题，请直接在本仓库 [GitHub Issues](https://github.com/Azeocy/CyIME-iOS18/issues) 提交反馈，请勿将本修改版的问题反馈至上游原项目。

---

<details>
<summary>本地构建说明</summary>

```bash
# 克隆项目（含子模块）
git clone --recursive https://github.com/Azeocy/CyIME-iOS18.git

# 若已克隆但未拉取子模块
git submodule update --init --recursive

# 仅构建 arm64-v8a 调试包（速度更快，且不注入 testOnly）
./gradlew assembleDebug -PtargetAbi=arm64-v8a

# 构建全架构发布包
./gradlew assembleRelease
```

环境要求：Gradle Daemon 需要 JDK 21，编译目标为 JDK 17，NDK `29.0.14206865`，CMake `3.22.1`，Python 3（OpenCC 构建所需）。

技术栈：Kotlin · Jetpack Compose · Material 3 · librime（JNI / C++）· ONNX Runtime · sherpa-onnx · OpenCV

</details>

---

## 鸣谢与上游项目

本项目基于优秀的开源输入法项目二次修改，全部底层引擎、词库、模型与原始版权归原作者及开源社区所有。完整许可证与第三方声明见 `app/src/main/assets/NOTICE.txt`、`app/src/main/assets/licenses/`，也可在应用内「设置 › 关于 18输入法 › 鸣谢 / 开源许可证」查看。

| 项目 | 作者 | 说明 | 许可证 |
| --- | --- | --- | --- |
| [CyIME](https://github.com/Cyletix/CyIME) | Cyletix | 本项目直接基于 CyIME 修改开发 | GPL-3.0 |
| [Xime](https://github.com/ximeiorg/Xime) | Kingz Cheung | CyIME 的上游基础项目 | GPL-3.0 |

核心开源依赖：[librime](https://github.com/rime/librime)、[雾凇拼音](https://github.com/iDvel/rime-ice)、[sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)、[SenseVoice](https://github.com/FunAudioLLM/SenseVoice)、[Paraformer](https://github.com/modelscope/FunASR)、[ochwpro](https://www.modelscope.cn/models/bikeand/ochwpro)、[PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR)、[ONNX Runtime](https://github.com/microsoft/onnxruntime)、[OpenCC](https://github.com/BYVoid/OpenCC)。

<details>
<summary>完整第三方依赖与致谢清单</summary>

### 输入引擎

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [librime](https://github.com/rime/librime)（经 [ximeiorg/librime](https://github.com/ximeiorg/librime)） | 佛振（lotem）及 Rime 社区 | 输入引擎 | BSD-3-Clause |
| [librime-lua](https://github.com/hchunhui/librime-lua) | hchunhui | 方案里的 Lua 脚本 | BSD-3-Clause |
| [librime-octagram](https://github.com/lotem/librime-octagram) | 佛振（lotem） | 九键语法模型 | GPL-3.0 |
| [librime-predict](https://github.com/rime/librime-predict) | Rime | 联想 | BSD-3-Clause |
| [OpenCC](https://github.com/BYVoid/OpenCC) | BYVoid（Carbo Kuo） | 简繁转换 | Apache-2.0 |
| [Boost](https://www.boost.org) | Boost 社区 | librime 依赖 | BSL-1.0 |
| [glog](https://github.com/google/glog) | Google | librime 依赖 | BSD-3-Clause |
| [yaml-cpp](https://github.com/jbeder/yaml-cpp) | Jesse Beder | librime 依赖 | MIT |
| [LevelDB](https://github.com/google/leveldb) | Google | librime 依赖 | BSD-3-Clause |
| [marisa-trie](https://github.com/s-yata/marisa-trie) | Susumu Yata | librime 依赖 | BSD-2-Clause 或 LGPL-2.1 |
| [Snappy](https://github.com/google/snappy) | Google | librime 依赖 | BSD-3-Clause |

### 词库与方案

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [雾凇拼音](https://github.com/iDvel/rime-ice) | iDvel（Dvel） | 全拼、小鹤双拼、九键、14 键词库与方案 | GPL-3.0 |
| [万象语言模型](https://github.com/amzxyz/RIME-LMDG) | amzxyz | 九键语法增强（可下载） | CC BY 4.0 |
| [rime-wubi](https://github.com/kingzcheung/rime-wubi)（fork 自 [rime-wubi86-jidian](https://github.com/KyleBing/rime-wubi86-jidian)） | kingzcheung；KyleBing | 五笔 86 方案、手写五笔反查 | Apache-2.0 |
| [rime-wubi98](https://github.com/cz-archive/rime-wubi98) | cz-archive | 五笔 98（可下载） | GPL-3.0 |
| [遍黑体 Plangothic](https://github.com/Fitzgerald-Porthmouth-Koenigsegg/Plangothic-Project) | Plangothic Project | 扩展区生僻字补字字体 | SIL OFL 1.1 |
| [rime-stroke](https://github.com/rime/rime-stroke) | 四季的風、雪齋、Kunki Chou、宋天 | 笔画方案 | LGPL-3.0 |
| [Cangjie5](https://github.com/Jackchows/Cangjie5) | Jackchows；倉頡之友·馬來西亞 | 仓颉五代码表 | MIT |
| [小麦注音](https://github.com/openvanilla/McBopomofo) | OpenVanilla | 注音词库与词频 | MIT |
| [rime-jaroomaji](https://github.com/lazyfoxchan/rime-jaroomaji) | lazy fox chan | 日语方案与词库 | Apache-2.0 |
| [ECDICT](https://github.com/skywind3000/ECDICT) / [CC-CEDICT](https://www.mdbg.net/chinese/dictionary?page=cc-cedict) | skywind3000 / MDBG | 候选中英释义 | MIT / CC BY-SA 4.0 |

### 语音、手写与推理

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) | k2-fsa | 离线语音识别、断句与声纹运行库 | Apache-2.0 |
| [Silero VAD](https://github.com/snakers4/silero-vad) | Silero | 语音断句 | MIT |
| [SenseVoice](https://github.com/FunAudioLLM/SenseVoice) / [Paraformer](https://github.com/modelscope/FunASR) | 阿里巴巴 FunAudioLLM / FunASR | 离线语音识别模型 | FunASR / Apache-2.0 |
| [ochwpro](https://www.modelscope.cn/models/bikeand/ochwpro) | bikeand | 中文手写识别 | MIT |
| [KaTeX](https://github.com/KaTeX/KaTeX) | KaTeX 作者 | 手写数学公式渲染 | MIT |
| [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) / [RapidOCR](https://github.com/RapidAI/RapidOCR) / [OpenCV](https://github.com/opencv/opencv) | PaddlePaddle / RapidAI / OpenCV | 拍照 OCR 识字 | Apache-2.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime) | Microsoft | 本地模型推理 | MIT |
| [slimt](https://github.com/jerinphilip/slimt) / [Firefox 翻译模型](https://github.com/mozilla/translations) | Jerin Philip / Mozilla | 离线翻译 | GPL-2.0 / MPL-2.0 |

</details>

---

## 许可证

本项目遵循 [GNU General Public License v3.0 (GPL-3.0)](LICENSE) 协议开源，源文件中原有的版权声明均予保留。任何基于本项目的二次修改与分发同样需遵循 GPL-3.0 协议。第三方组件、词库与模型按其各自许可证分发（其中公式手写模型训练数据 MathWriting 为 CC BY-NC-SA 4.0，禁止商业用途）。
