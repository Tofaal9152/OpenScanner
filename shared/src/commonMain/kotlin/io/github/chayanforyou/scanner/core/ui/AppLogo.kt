package io.github.chayanforyou.scanner.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Made by tools/app_icon.py. */
val AppLogo: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
    ImageVector.Builder(defaultWidth = 96.dp, defaultHeight = 96.dp, viewportWidth = 512f, viewportHeight = 512f)
        .addPath(
            addPathNodes("M-128,-128H640V640H-128Z"),
            fill = SolidColor(Color(0xFF0B1728)),
        )
        .addPath(
            addPathNodes("M-128,407H640V640H-128Z"),
            fill = SolidColor(Color(0xFF26C4A3)),
        )
        .addPath(
            addPathNodes("M64,213.5C64,149.2 106.9,102.7 168.9,102.7C230.9,102.7 273.8,149.2 273.8,213.5C273.8,277.8 230.9,324.3 168.9,324.3C106.9,324.3 64,277.8 64,213.5ZM116,213.5C116,251.4 137,278.7 168.9,278.7C200.8,278.7 221.8,251.4 221.8,213.5C221.8,175.6 200.8,148.3 168.9,148.3C137,148.3 116,175.6 116,213.5Z"),
            fill = SolidColor(Color(0xFFFFFFFF)), pathFillType = PathFillType.EvenOdd,
        )
        .addPath(
            addPathNodes("M435.2,114.5V156.5C413.3,147.4 395.1,143.7 377.8,143.7C356.8,143.7 344.9,151 344.9,163.8C344.9,178.4 359.5,185.7 385.1,195.7C425.2,211.2 448,228.5 448,261.4C448,300.6 416.1,324.3 368.6,324.3C341.3,324.3 315.7,319.8 295.7,311.6V268.7C317.6,277.8 341.3,283.3 365,283.3C386.9,283.3 398.7,276 398.7,263.2C398.7,248.6 385.1,241.3 359.5,231.3C317.6,214.9 295.7,198.5 295.7,166.5C295.7,127.3 328.5,102.7 377.8,102.7C399.7,102.7 418.8,106.3 435.2,114.5Z"),
            fill = SolidColor(Color(0xFFFFFFFF)),
        )
        .build()
}
