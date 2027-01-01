package io.github.chayanforyou.openscanner.domain.usecase

import io.github.chayanforyou.openscanner.domain.model.ExportedFile
import io.github.chayanforyou.openscanner.domain.model.Page
import io.github.chayanforyou.openscanner.domain.model.PageText
import io.github.chayanforyou.openscanner.domain.repository.ImageStore
import io.github.chayanforyou.openscanner.domain.repository.SettingsRepository
import io.github.chayanforyou.openscanner.domain.word.wordPage
import io.github.chayanforyou.openscanner.domain.word.writeWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

enum class TextFormat(val extension: String, val mimeType: String) {
    Txt("txt", "text/plain"),
    Word("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
}

class ExportText(private val images: ImageStore, private val settings: SettingsRepository) {
    suspend operator fun invoke(title: String, pages: List<Pair<Page, PageText>>, format: TextFormat): ExportedFile = withContext(Dispatchers.IO) {
        val content = when (format) {
            TextFormat.Txt -> pages.joinToString("\n\n") { (_, text) -> text.text }.encodeToByteArray()
            TextFormat.Word -> writeWord(pages.map { (page, text) -> wordPage(page, text, settings.settings.value.pageSize) })
        }
        images.clearExports()
        val path = images.exportPath("${safeFileName(title)}.${format.extension}")
        images.write(path, content)
        ExportedFile(path, format.mimeType, images.size(path))
    }
}
