package com.shoucaimiao.app.ui.vault

import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.vault.VaultMemoOrganizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VaultEditorSessionHolderTest {

    @Test
    fun `VaultEditorSessionHolder preserves unsaved draft and pending camera path across Activity recreation and clears on lock`() {
        val holder = VaultEditorSessionHolder()
        val sessionKey = "new:SIM:7"

        val initial = holder.getOrCreate(sessionKey) {
            VaultMemoOrganizer.createFromTemplate(MemoTemplate.SIM, ResolvedLanguage.ZH, linkedSubscriptionId = 7L)
        }
        assertEquals(MemoCategory.SIM, initial.draft.category)

        holder.updateDraft(initial.draft.copy(title = "旋转屏幕不丢稿"))
        holder.setPendingCameraPath("/data/user/0/com.shoucaimiao.app/cache/vault_cam_tmp/cam_123.jpg")
        holder.recordNewlyAddedBlob("blob-new-1")

        // Simulate Activity recreation re-calling getOrCreate with same sessionKey
        val restored = holder.getOrCreate(sessionKey) {
            error("Should reuse existing active editor session across Activity recreation")
        }
        assertEquals("旋转屏幕不丢稿", restored.draft.title)
        assertEquals("/data/user/0/com.shoucaimiao.app/cache/vault_cam_tmp/cam_123.jpg", holder.consumePendingCameraPath())
        assertNull(holder.consumePendingCameraPath())
        assertEquals(listOf("blob-new-1"), restored.newlyAddedBlobIds)

        // Clearing on save/lock resets active session
        holder.clear()
        val fresh = holder.getOrCreate(sessionKey) {
            VaultMemoOrganizer.createFromTemplate(MemoTemplate.BLANK, ResolvedLanguage.EN, null)
        }
        assertNotNull(fresh)
        assertEquals("", fresh.draft.title)
    }
}
