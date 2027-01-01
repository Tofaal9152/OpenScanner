package io.github.chayanforyou.openscanner.feature.pdftools

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.chayanforyou.openscanner.core.ui.Palette
import io.github.chayanforyou.openscanner.core.ui.RsIcons

enum class PdfTool(val label: String, internal val icon: ImageVector, internal val accent: Color, internal val converts: Boolean = false) {
    ToImages("PDF to Images", RsIcons.ImportImages, Palette.ToolTeal, converts = true),
    ToLongImage("PDF to Long Image", RsIcons.PageList, Palette.ToolBlue, converts = true),
    Sign("Sign", RsIcons.Sign, Palette.ToolTeal),
    Watermark("Add Watermark", RsIcons.Watermark, Palette.ToolBlue),
    Compress("Compress PDF", RsIcons.Compress, Palette.ToolBlue),
    Merge("Merge Files", RsIcons.Collage, Palette.ToolTeal),
    Extract("PDF Extract", RsIcons.Pages, Palette.ToolBlue),
    Reorder("Reorder Pages", RsIcons.Grid, Palette.ToolBlue),
}
