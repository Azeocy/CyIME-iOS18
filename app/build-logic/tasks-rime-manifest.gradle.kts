import java.security.MessageDigest

val manifestOutput = layout.buildDirectory.dir("generated/rime-manifest")
val roots = listOf(
    "rime_ice" to layout.buildDirectory.dir("generated/chinese-assets/rime_ice").get().asFile,
    "rime_chinese" to file("src/main/assets/rime_chinese"),
)
// 18输入法已剔除日语、小语种、笔画、仓颉、注音与辅助码资产，清单必须与 APK 实际打包资产严格一致。
val excludedRimeChineseFiles = setOf(
    "t9_sentence.onnx",
    "stroke_phrase.dict.yaml",
    "stroke.dict.yaml",
    "stroke.schema.yaml",
)
val elder = providers.gradleProperty("elderEdition").orNull == "true"
val prepareRimeManifest by tasks.registering {
    dependsOn("prepareChineseDictionaries")
    inputs.property("elder", elder)
    inputs.files(roots.map { it.second })
    outputs.dir(manifestOutput)
    doLast {
        val entries = sortedMapOf<String, String>()
        for ((assetRoot, root) in roots) root.walkTopDown().filter { it.isFile }.forEach { source ->
            val relative = source.relativeTo(root).invariantSeparatorsPath
            if (assetRoot == "rime_chinese" && (
                relative in excludedRimeChineseFiles ||
                relative.startsWith("wubi86") ||
                relative.startsWith("wubi98") ||
                relative.startsWith("cyime_cangjie.") ||
                relative.startsWith("cyime_quick.") ||
                relative.startsWith("cyime_zhuyin") ||
                relative.startsWith("lua/cyime_zhuyin") ||
                (relative.startsWith("cyime_aux_") && relative.endsWith(".dict.yaml"))
            )) return@forEach
            if (relative.endsWith(".md") || relative.startsWith("LICENSE") || relative.endsWith(".custom.yaml")) return@forEach
            // Optional layouts are installed only when missing; a user's edited schema stays theirs.
            if (assetRoot == "rime_ice" && relative in setOf("pinyin_qwjrtk.schema.yaml", "pinyin_cyletix10.schema.yaml", "pinyin_colemak.schema.yaml", "pinyin_typewise.schema.yaml")) return@forEach
            val target = if (assetRoot == "rime_japanese" && relative.endsWith(".lua")) "lua/$relative" else relative
            val digest = MessageDigest.getInstance("SHA-256")
            source.inputStream().use { input ->
                val buffer = ByteArray(65536)
                while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            entries[target] = "$hash\t${source.length()}\t$assetRoot/$relative\t$target"
        }
        val output = manifestOutput.get().asFile.apply { mkdirs() }
        File(output, "rime-bundled-manifest.tsv").writeText(entries.values.joinToString("\n", postfix = "\n"))
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(prepareRimeManifest) }
