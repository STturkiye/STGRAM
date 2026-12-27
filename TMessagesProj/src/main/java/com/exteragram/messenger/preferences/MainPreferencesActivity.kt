/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity
import com.exteragram.messenger.preferences.components.HeaderSettingsCell
import com.exteragram.messenger.useSystemIconShape
import com.exteragram.messenger.utils.addIf
import com.exteragram.messenger.utils.system.VibratorUtils
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildVars
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.LaunchActivity
import java.util.ArrayList

class MainPreferencesActivity : BasePreferencesActivity() {

    enum class PreferenceItem {
        HEADER_CELL,
        TESTGRAM_FEATURES_CATEGORY,
        GENERAL_CATEGORY,
        APPEARANCE_CATEGORY,
        CHATS_CATEGORY,
        PLUGINS_CATEGORY,
        OTHER_CATEGORY,
        COMMUNITY,
        CROWDIN,
        SOURCE_CODE;

        val id: Int = ordinal + 1
    }

    private lateinit var headerSettingsCell: HeaderSettingsCell

    override fun getTitle(): String = getString(R.string.Preferences)
    override fun needHideTitle(): Boolean = true

    override fun createView(context: Context): View {
        headerSettingsCell = HeaderSettingsCell(context)
        fragmentView = super.createView(context)
        if (parentLayout?.isRightLayout == true) actionBar.setBackButtonImage(R.drawable.ic_ab_close)
        return fragmentView
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asCustomShadow(headerSettingsCell, 198).setId(PreferenceItem.HEADER_CELL.id))

        items.add(UItem.asHeader(getString(R.string.Categories)))
        items.add(uButton(PreferenceItem.TESTGRAM_FEATURES_CATEGORY, getString(R.string.TEStgramFeatures), R.drawable.extera_outline, linkAlias = "stgramFeatures"))
        items.add(uButton(PreferenceItem.GENERAL_CATEGORY, getString(R.string.General), R.drawable.msg_media, linkAlias = "general"))
        items.add(uButton(PreferenceItem.APPEARANCE_CATEGORY, getString(R.string.Appearance), R.drawable.msg_theme, linkAlias = "appearance"))
        items.add(uButton(PreferenceItem.CHATS_CATEGORY, getString(R.string.SearchAllChatsShort), R.drawable.msg_discussion, linkAlias = "chats"))
        items.addIf(PluginsController.isPluginEngineSupported(), uButton(PreferenceItem.PLUGINS_CATEGORY, getString(R.string.Plugins), R.drawable.msg_plugins, linkAlias = "plugins"))
        val backupTitle = run {
            val s = getString(R.string.StgramBackupAndData)
            val tr = org.telegram.messenger.LocaleController.getInstance().currentLocale?.language?.startsWith("tr") == true
            if (tr && s == "Backup & Data") "Yedek ve Veri" else s
        }
        items.add(uButton(PreferenceItem.OTHER_CATEGORY, backupTitle, R.drawable.msg_archive, linkAlias = "other"))
        items.add(UItem.asShadow())

        items.add(UItem.asHeader(getString(R.string.Links)))
        items.add(uButton(PreferenceItem.COMMUNITY, getString(R.string.StgramCommunity), R.drawable.msg_groups, "@SMETPLHB", linkAlias = "community"))
        items.add(uButton(PreferenceItem.CROWDIN, getString(R.string.Crowdin), R.drawable.msg_translate, "Crowdin", linkAlias = "crowdin"))
        items.add(uButton(PreferenceItem.SOURCE_CODE, getString(R.string.SourceCode), R.drawable.msg_info, "exteraGram (GPL-3.0)", showDivider = false, linkAlias = "sourceCode"))
        items.add(UItem.asShadow(getString(R.string.BasedOnExteraNotice)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > PreferenceItem.entries.size) return
        val clickedItem = PreferenceItem.entries[item.id - 1]
        when (clickedItem) {
            PreferenceItem.HEADER_CELL -> if (!BuildVars.PM_BUILD) (parentActivity as? LaunchActivity)?.checkAppUpdate(true)
            PreferenceItem.TESTGRAM_FEATURES_CATEGORY -> {
                try {
                    val cls = Class.forName("ni.shikatu.re_extera.settings.newui.SettingsFragmentNew")
                    val frag = cls.getDeclaredConstructor().newInstance() as org.telegram.ui.ActionBar.BaseFragment
                    presentFragment(frag)
                } catch (_: Throwable) {}
            }
            PreferenceItem.GENERAL_CATEGORY -> presentFragment(GeneralPreferencesActivity())
            PreferenceItem.APPEARANCE_CATEGORY -> presentFragment(AppearancePreferencesActivity())
            PreferenceItem.CHATS_CATEGORY -> presentFragment(ChatsPreferencesActivity())
            PreferenceItem.PLUGINS_CATEGORY -> presentFragment(PluginsActivity())
            PreferenceItem.OTHER_CATEGORY -> presentFragment(OtherPreferencesActivity())
            PreferenceItem.COMMUNITY -> Browser.openUrl(parentActivity, STGRAM_COMMUNITY_URL)
            PreferenceItem.CROWDIN -> Browser.openUrl(parentActivity, "https://crowdin.com/project/exteralocales")
            PreferenceItem.SOURCE_CODE -> Browser.openUrl(parentActivity, "https://github.com/exteraSquad/exteraGram")
        }
    }

    override fun onLongClick(item: UItem, view: View, position: Int, x: Float, y: Float): Boolean {
        if (item.id <= 0 || item.id > PreferenceItem.entries.size) return false
        val clickedItem = PreferenceItem.entries[item.id - 1]
        if (clickedItem == PreferenceItem.HEADER_CELL) {
            useSystemIconShape = !useSystemIconShape
            view.performHapticFeedback(VibratorUtils.getType(HapticFeedbackConstants.KEYBOARD_TAP), HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
            view.invalidate()
            return true
        }
        return super.onLongClick(item, view, position, x, y)
    }

    override fun getListTopPadding(topInset: Int): Int =
        topInset + ActionBar.getCurrentActionBarHeight() - AndroidUtilities.dp(20f)

    private companion object {
        const val STGRAM_COMMUNITY_URL = "https://t.me/SMETPLHB"
    }
}
