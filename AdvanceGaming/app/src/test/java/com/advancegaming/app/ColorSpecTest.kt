package com.advancegaming.app

import androidx.compose.ui.graphics.toArgb
import com.advancegaming.app.core.designsystem.AgColors
import com.advancegaming.app.core.designsystem.AgColorsDark
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorSpecTest {
    @Test fun accentMatchesBrandSpec() {
        assertEquals(0xFF6D4AFF.toInt(), AgColors.Accent.toArgb())
    }

    @Test fun darkAccentMatchesBrandSpec() {
        assertEquals(0xFF8B6FFF.toInt(), AgColorsDark.Accent.toArgb())
        assertEquals(0xFF0F0F14.toInt(), AgColorsDark.Background.toArgb())
    }
}
