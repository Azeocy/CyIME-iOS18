package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

/** 鸣谢里的一项：名称、作者（不清楚时留空）、用在哪里、许可证（设计参考没有许可证），点开是项目主页。 */
data class CreditItem(
    val name: String,
    val author: String,
    val use: String,
    val license: String?,
    val url: String,
)

/**
 * 设置 › 关于 › 鸣谢：只列主要的引擎、词库、数据、模型和设计参考，开发基础放最后。
 * 完整清单（每个依赖、语料及其许可证）在 README 的「鸣谢」，两边改一处要同步另一处。
 */
object Credits {
    const val README_URL = "https://github.com/Azeocy/CyIME-iOS18"

    val groups: List<Pair<String, List<CreditItem>>> = listOf(
        "开发基础" to listOf(
            CreditItem("CyIME", "Cyletix", "18输入法 基于它定制开发", "GPL-3.0", "https://github.com/Cyletix/CyIME"),
            CreditItem("Xime", "ximeiorg", "CyIME 上游项目基础", "GPL-3.0", "https://github.com/ximeiorg/Xime"),
        ),
        "视觉与交互组件" to listOf(
            CreditItem("AndroidLiquidGlass", "Kyant0", "实时液态玻璃底栏折射与光学透镜效果", "Apache-2.0",
                "https://github.com/Kyant0/AndroidLiquidGlass"),
        ),
        "输入与语音引擎" to listOf(
            CreditItem("Rime (librime)", "佛振及 Rime 社区", "中文拼音输入引擎", "BSD-3-Clause", "https://github.com/rime/librime"),
            CreditItem("OpenCC", "BYVoid", "简繁转换", "Apache-2.0", "https://github.com/BYVoid/OpenCC"),
            CreditItem("sherpa-onnx", "k2-fsa", "离线本地语音识别", "Apache-2.0", "https://github.com/k2-fsa/sherpa-onnx"),
            CreditItem("ONNX Runtime", "Microsoft", "离线语音与本地模型推理", "MIT",
                "https://github.com/microsoft/onnxruntime"),
        ),
        "词库与语音模型" to listOf(
            CreditItem("雾凇拼音", "iDvel", "中文拼音词库与基础方案", "GPL-3.0", "https://github.com/iDvel/rime-ice"),
            CreditItem("万象语言模型", "amzxyz", "九键语法增强", "CC BY 4.0", "https://github.com/amzxyz/RIME-LMDG"),
            CreditItem("LCCC 中文对话语料", "清华大学 CoAI 小组", "整句模型与联想预测", "MIT",
                "https://github.com/thu-coai/CDial-GPT"),
            CreditItem("ECDICT / CC-CEDICT", "skywind3000；MDBG", "候选中英释义", "MIT / CC BY-SA 4.0",
                "https://github.com/skywind3000/ECDICT"),
            CreditItem("SenseVoice", "阿里巴巴 FunAudioLLM", "离线语音识别模型", "FunASR 模型许可",
                "https://github.com/FunAudioLLM/SenseVoice"),
            CreditItem("Paraformer", "阿里巴巴达摩院 FunASR", "边说边出字的离线语音识别", "Apache-2.0",
                "https://github.com/modelscope/FunASR"),
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditsContent(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("鸣谢") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).settingsVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Credits.groups.forEach { (title, items) ->
                SettingsSection(title = title) {
                    items.forEachIndexed { index, item ->
                        if (index > 0) SettingsRowDivider()
                        val detail = listOfNotNull(item.author, item.use, item.license).filter { it.isNotBlank() }.joinToString(" · ")
                        SettingsListRow(item.name, detail, Modifier.clickable { uriHandler.openUri(item.url) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp).size(18.dp))
                        }
                    }
                }
            }
            Column {
                SettingsSection(title = "完整清单") {
                    SettingsListRow("GitHub 上的 README「鸣谢」", "每个依赖、语料、模型的作者、用途和许可证",
                        Modifier.clickable { uriHandler.openUri(Credits.README_URL) }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp).size(18.dp))
                    }
                }
                SettingsNote("点一项打开它的主页。")
            }
        }
    }
}
