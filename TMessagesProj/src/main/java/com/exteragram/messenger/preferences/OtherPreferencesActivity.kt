/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences

import android.app.Activity
import android.content.Intent
import android.view.View
import com.exteragram.messenger.backup.PreferencesUtils
import com.exteragram.messenger.export.ui.ExportActivity
import com.exteragram.messenger.plugins.PluginsController
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayList

class OtherPreferencesActivity : BasePreferencesActivity() {

    enum class OtherItem {
        EXPORT_DATA,
        EXPORT_SETTINGS,
        IMPORT_SETTINGS,
        STGRAM_BACKUP;

        val id: Int = ordinal + 1
    }

    private fun isTr(): Boolean {
        return try {
            org.telegram.messenger.LocaleController.getInstance().currentLocale?.language?.startsWith("tr") == true
        } catch (_: Throwable) {
            java.util.Locale.getDefault().language.startsWith("tr")
        }
    }

    override fun getTitle(): String {
        val s = getString(R.string.StgramBackupAndData)
        return if (isTr() && s == "Backup & Data") "Yedek ve Veri" else s
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val tr = isTr()
        val header = if (tr) "Yedek ve Veri" else getString(R.string.StgramBackupAndData)
        val importLabel = if (tr) "Ayarları Geri Yükle" else getString(R.string.StgramImportSettings)
        val moduleLabel = if (tr) "TEStgram Ayarları Yedek / Geri Yükle" else getString(R.string.StgramBackupModule)
        val infoLabel = if (tr) "Yalnızca veri dışa aktarma, yedekleme ve geri yükleme araçları burada bulunur." else getString(R.string.StgramBackupInfo)
        items.add(UItem.asHeader(header))
        items.add(uButton(OtherItem.EXPORT_DATA, getString(R.string.ExportData), R.drawable.msg_archive, linkAlias = "exportData"))
        items.add(uButton(OtherItem.EXPORT_SETTINGS, getString(R.string.ExportSettings), R.drawable.msg_download, linkAlias = "exportSettings"))
        items.add(uButton(OtherItem.IMPORT_SETTINGS, importLabel, R.drawable.msg_retry, linkAlias = "importSettings"))
        items.add(uButton(OtherItem.STGRAM_BACKUP, moduleLabel, R.drawable.msg_settings, showDivider = false, linkAlias = "stgramBackup"))
        items.add(UItem.asShadow(infoLabel))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val id = item.id
        if (id <= 0 || id > OtherItem.entries.size) return
        when (OtherItem.entries[id - 1]) {
            OtherItem.EXPORT_DATA -> ExportActivity.open(this)
            OtherItem.EXPORT_SETTINGS -> PreferencesUtils.getInstance().exportSettings(this)
            OtherItem.IMPORT_SETTINGS -> openImportPicker()
            OtherItem.STGRAM_BACKUP -> {
                val backupFrag = PluginsController.createNativeBackupFragment()
                if (backupFrag != null) {
                    presentFragment(backupFrag)
                }
            }
        }
    }

    private fun openImportPicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, REQ_IMPORT_SETTINGS)
        } catch (t: Throwable) {
            FileLog.e(t)
            BulletinFactory.of(this).createSimpleBulletin(R.raw.error, t.message ?: "Error").show()
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQ_IMPORT_SETTINGS && resultCode == Activity.RESULT_OK && data?.data != null) {
            try {
                val uri = data.data!!
                val temp = File(parentActivity.cacheDir, "stgram_import_backup.extera")
                parentActivity.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output)
                    }
                }
                if (PreferencesUtils.getInstance().isBackup(temp)) {
                    PreferencesUtils.getInstance().importSettings(temp, parentActivity, parentLayout)
                } else {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.error, "Geçersiz yedek dosyası").show()
                }
            } catch (t: Throwable) {
                FileLog.e(t)
                BulletinFactory.of(this).createSimpleBulletin(R.raw.error, t.message ?: "Import error").show()
            }
            return
        }
        super.onActivityResultFragment(requestCode, resultCode, data)
    }

    companion object {
        private const val REQ_IMPORT_SETTINGS = 4471
    }
}
