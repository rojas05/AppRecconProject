package com.rojasdev.apprecconproject.ui.components

import com.rojasdev.apprecconproject.R
import org.junit.Test
import org.junit.Assert.assertEquals

class NoticeKindTest {
    @Test
    fun failuresAreErrorsDeletionsAreInfoRestIsSuccess() {
        assertEquals(NoticeKind.Error, noticeKindFor(R.string.recollection_price_missing))
        assertEquals(NoticeKind.Error, noticeKindFor(R.string.reports_save_error))
        assertEquals(NoticeKind.Info, noticeKindFor(R.string.recollection_deleted))
        assertEquals(NoticeKind.Success, noticeKindFor(R.string.reports_done))
    }
}
