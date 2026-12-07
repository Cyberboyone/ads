package com.nelfrefund.app

import android.app.Application
import androidx.room.Room
import com.nelfrefund.app.data.RefundDatabase
import com.nelfrefund.app.data.RefundRequestRepository
import com.nelfrefund.app.domain.AndroidAssetTextReader
import com.nelfrefund.app.domain.SchoolConfigLoader
import com.nelfrefund.app.pdf.RefundPdfContentBuilder
import com.nelfrefund.app.pdf.RefundPdfRenderer

class RefundApplication : Application() {
    val schoolConfigLoader by lazy { SchoolConfigLoader(AndroidAssetTextReader(this)) }
    val database by lazy {
        Room.databaseBuilder(this, RefundDatabase::class.java, "refund_requests.db").build()
    }
    val requestRepository by lazy { RefundRequestRepository(database.refundRequestDao()) }
    val pdfContentBuilder by lazy { RefundPdfContentBuilder() }
    val pdfRenderer by lazy { RefundPdfRenderer() }
}
