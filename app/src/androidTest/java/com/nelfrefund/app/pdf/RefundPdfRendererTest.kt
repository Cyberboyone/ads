package com.nelfrefund.app.pdf

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nelfrefund.app.domain.AndroidAssetTextReader
import com.nelfrefund.app.domain.SchoolConfigLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RefundPdfRendererTest {
    @Test
    fun rendererCreatesNonEmptyPdfForTableAndLetterSchools() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loader = SchoolConfigLoader(AndroidAssetTextReader(context))
        listOf("ui.json", "fuk.json").forEach { assetName ->
            val school = loader.load(assetName)
            val content = RefundPdfContentBuilder { "7 December 2026" }.build(
                school,
                mapOf(
                    "full_name" to "Test Student",
                    "registration_number" to "TEST/0001",
                    "matric_number" to "TEST/0001",
                    "refund_amount" to "1,000.00",
                ),
            )

            assertEquals(content.title, school.pdf.title)
            val file = RefundPdfRenderer().render(context, "fake-pdf-render-$assetName", content)
            try {
                assertTrue(file.length() > 100)
                assertTrue(file.readBytes().decodeToString().startsWith("%PDF-"))
                PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                    assertTrue(pdf.pageCount >= 1)
                }
            } finally {
                file.delete()
            }
        }
    }
}
