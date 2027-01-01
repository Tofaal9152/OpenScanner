package io.github.chayanforyou.scanner.feature.export

import kotlin.test.Test
import kotlin.test.assertEquals

class ShareOrderTest {
    private val apps = listOf("print", "org.telegram.messenger", "drive", "com.whatsapp", "com.facebook.orca", "com.google.android.gm")

    @Test
    fun usualAppsComeFirst() = assertEquals(
        listOf("com.google.android.gm", "com.whatsapp", "com.facebook.orca", "org.telegram.messenger", "print", "drive"),
        apps.inShareOrder(emptyList()) { it },
    )

    @Test
    fun recentAppsComeBeforeTheUsualOnes() = assertEquals(
        listOf("drive", "com.whatsapp", "com.google.android.gm", "com.facebook.orca"),
        apps.inShareOrder(listOf("drive", "gone", "com.whatsapp")) { it }.take(4),
    )
}
