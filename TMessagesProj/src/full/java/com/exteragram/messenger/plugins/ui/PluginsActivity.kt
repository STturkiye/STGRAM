/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.plugins.ui

import android.content.Context
import android.content.DialogInterface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.exteragram.messenger.editor
import com.exteragram.messenger.pinnedPlugins
import com.exteragram.messenger.plugins.Plugin
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.catalog.ui.PluginRepositoriesActivity
import com.exteragram.messenger.plugins.ui.components.EmptyPluginsView
import com.exteragram.messenger.plugins.ui.components.PluginCell
import com.exteragram.messenger.plugins.ui.components.PluginCellDelegate
import com.exteragram.messenger.plugins.utils.PluginsWatchdog
import com.exteragram.messenger.pluginsEngine
import com.exteragram.messenger.preferences.BasePreferencesActivity
import com.exteragram.messenger.utils.text.LocaleUtils
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MediaDataController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.ColoredImageSpan
import org.telegram.ui.Components.CubicBezierInterpolator
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.ScaleStateListAnimator
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProviderThemed
import org.telegram.ui.ProfileActivity
import org.telegram.ui.Stories.recorder.ButtonWithCounterView
import org.telegram.utils.glass.source.GlassSourceColor
import android.widget.FrameLayout
import me.vkryl.android.animator.BoolAnimator
import me.vkryl.android.animator.FactorAnimator

class PluginsActivity : BasePreferencesActivity(), NotificationCenter.NotificationCenterDelegate {
    private var searching = false
    private var query: String? = null
    private var searchItem: ActionBarMenuItem? = null
    private var infoItem: ActionBarMenuItem? = null
    private var emptyView: EmptyPluginsView? = null
    private var isSwitchingEngineState = false
    private var selectedFilter = FILTER_ALL
    private var catalogButton: ProfileActivity.Button2? = null
    private var catalogButtonScrollShown = true
    private var catalogButtonInset = 0
    private val catalogButtonVisibility = BoolAnimator(
        0,
        FactorAnimator.Target { _, _, _, _ -> updateCatalogButtonPosition() },
        CubicBezierInterpolator.EASE_OUT_QUINT,
        380,
        true,
    )

    override fun createView(context: Context): View {
        val contentView = super.createView(context)

        searchItem = actionBar.menu
            .addItem(0, R.drawable.outline_header_search)
            .setIsSearchField(true)
            .setActionBarMenuItemSearchListener(object :
                ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                override fun onSearchExpand() {
                    searching = true
                    listView.adapter.update(true)
                    listView.scrollToPosition(0)
                    infoItem?.visibility = View.GONE
                    updateCatalogButton(true)
                }

                override fun onSearchCollapse() {
                    searching = false
                    query = null
                    listView.adapter.update(true)
                    listView.scrollToPosition(0)
                    infoItem?.visibility = View.VISIBLE
                    catalogButtonScrollShown = true
                    updateCatalogButton(true)
                }

                override fun onTextChanged(editText: EditText) {
                    query = editText.text.toString()
                    listView.adapter.update(true)
                    listView.scrollToPosition(0)
                }
            })
        searchItem?.setSearchPaddingStart(7)
        searchItem?.setSearchFieldHint(LocaleController.getString(R.string.Search))
        AndroidUtilities.updateViewVisibilityAnimated(
            searchItem,
            pluginsEngine && PluginsController.getInstance().plugins.isNotEmpty(),
            0.5f,
            false,
        )

        infoItem = actionBar.menu.addItem(1, R.drawable.msg_info)
        infoItem?.setOnClickListener { presentFragment(PluginsInfoActivity()) }

        val catalogText = SpannableStringBuilder("C " + LocaleController.getString(R.string.PluginCatalog)).apply {
            setSpan(ColoredImageSpan(R.drawable.settings_business), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val blurSource = GlassSourceColor().apply {
            color = getThemedColor(Theme.key_windowBackgroundWhite)
        }
        catalogButton = ProfileActivity.Button2(context).apply {
            background = BlurredBackgroundDrawableViewFactory(blurSource)
                .create(this, BlurredBackgroundColorProviderThemed(resourceProvider, Theme.key_windowBackgroundWhite))
                .setPadding(dp(8f))
                .setRadius(dp(22f).toFloat())
            ScaleStateListAnimator.apply(this, .02f, 1.2f)
            addView(
                ButtonWithCounterView(context, resourceProvider).apply {
                    setUseWrapContent(true)
                    setPadding(dp(16f), 0, dp(16f), 0)
                    setRoundRadius(19)
                    setText(catalogText, false)
                    stateListAnimator = null
                },
                LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT, Gravity.CENTER),
            )
            setOnClickListener { openCatalog() }
        }
        (contentView as? FrameLayout)?.addView(
            catalogButton,
            LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, CATALOG_BUTTON_HEIGHT.toInt(), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL),
        )
        updateCatalogButton(false)
        updateCatalogButtonPosition()

        listView.setOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    AndroidUtilities.hideKeyboard(parentActivity.currentFocus)
                }
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy != 0) {
                    catalogButtonScrollShown = dy < 0
                }
                updateCatalogButton(true)
            }
        })

        fragmentView = contentView
        return contentView
    }

    override fun getTitle(): String = LocaleController.getString(R.string.Plugins)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        if (!searching) {
            items.add(
                UItem.asRippleCheck(
                    0,
                    LocaleController.getString(R.string.EnablePluginsEngine)
                ).setChecked(pluginsEngine)
            )
        }
        if (!pluginsEngine) {
            return
        }

        val plugins = HashMap(PluginsController.getInstance().plugins)

        var space = UItem.asSpace(AndroidUtilities.dp(8f))
        space.transparent = true
        items.add(space)

        if (searching && !TextUtils.isEmpty(query)) {
            plugins.values.removeIf { plugin ->
                !plugin.getName().lowercase().contains(query!!.lowercase())
            }
        }

        if (!searching) {
            items.add(
                UItem.asCustom(ID_FILTER_BAR, createFilterBarView(plugins.values))
                    .setTransparent(true)
            )
            space = UItem.asSpace(AndroidUtilities.dp(6f))
            space.transparent = true
            items.add(space)
        }

        val allValues = ArrayList(plugins.values)
        val filteredList = when (selectedFilter) {
            FILTER_ACTIVE -> allValues.filter { it.isEnabled() }
            FILTER_PASSIVE -> allValues.filter { !it.isEnabled() }
            else -> allValues
        }

        val sortedList = ArrayList(filteredList)
        when (selectedFilter) {
            FILTER_NEW -> sortedList.sortByDescending { pluginTimestamp(it) }
            FILTER_OLD -> sortedList.sortBy { pluginTimestamp(it) }
            else -> sortedList.sortWith(Comparator.comparing(Plugin::getName))
        }

        if (plugins.isEmpty() || sortedList.isEmpty()) {
            if (emptyView == null) {
                emptyView = EmptyPluginsView(context, resourceProvider)
            }
            val localEmptyView = emptyView ?: return

            if (searching || plugins.isNotEmpty()) {
                if (localEmptyView.tag == null || localEmptyView.tag as Int != 1) {
                    MediaDataController.getInstance(UserConfig.selectedAccount)
                        .setPlaceholderImage(
                            localEmptyView.backupImageView,
                            "AnimatedEmojies",
                            "\uD83D\uDD0E",
                            "100_100"
                        )
                    localEmptyView.setTitle(null)
                    localEmptyView.setText(
                        if (plugins.isEmpty()) LocaleController.getString(R.string.PluginsNotFound)
                        else "Bu filtrede eklenti yok."
                    )
                    localEmptyView.setButton(null, null)
                    localEmptyView.tag = 1
                }
            } else {
                if (localEmptyView.tag == null || localEmptyView.tag as Int != 2) {
                    MediaDataController.getInstance(UserConfig.selectedAccount)
                        .setPlaceholderImage(
                            localEmptyView.backupImageView,
                            "AnimatedEmojies",
                            "\uD83D\uDCC2",
                            "100_100"
                        )
                    localEmptyView.setTitle(LocaleController.getString(R.string.PluginsEmptyTitle))
                    localEmptyView.setText(LocaleUtils.formatWithUsernames(LocaleController.getString(R.string.PluginsEmptyInfo)))
                    localEmptyView.setButton(LocaleController.getString(R.string.PluginCatalogOpen), ::openCatalog)
                    localEmptyView.tag = 2
                }
            }

            if (!searching && plugins.isEmpty()) {
                items.add(UItem.asHeader("Aktif Eklentiler (0)"))
                items.add(UItem.asShadow("Etkin eklenti yok."))
                items.add(UItem.asHeader("Pasif Eklentiler (0)"))
                items.add(UItem.asShadow("Downloads/Buddy/ klasöründeki .plugin dosyalarını TEStgram ile açarak yükleyebilirsiniz."))
            } else {
                items.add(
                    UItem.asCustom(ID_EMPTY_COMPACT, localEmptyView)
                        .setTransparent(true)
                )
            }
        } else {
            val pinnedList = ArrayList<Plugin>()
            val activeList = ArrayList<Plugin>()
            val passiveList = ArrayList<Plugin>()

            if (selectedFilter == FILTER_ALL) {
                for (plugin in sortedList) {
                    when {
                        PluginsController.isPluginPinned(plugin.getId()) -> pinnedList.add(plugin)
                        plugin.isEnabled() -> activeList.add(plugin)
                        else -> passiveList.add(plugin)
                    }
                }
                if (pinnedList.isNotEmpty()) {
                    items.add(UItem.asHeader("Sabitlenmiş (${pinnedList.size})"))
                    for (plugin in pinnedList) {
                        items.add(createPluginItem(plugin))
                        items.add(UItem.asSpace(AndroidUtilities.dp(8f)))
                    }
                }
                if (activeList.isNotEmpty()) {
                    items.add(UItem.asHeader("Aktif Eklentiler (${activeList.size})"))
                    for (plugin in activeList) {
                        items.add(createPluginItem(plugin))
                        items.add(UItem.asSpace(AndroidUtilities.dp(8f)))
                    }
                }
                if (passiveList.isNotEmpty()) {
                    items.add(UItem.asHeader("Pasif Eklentiler (${passiveList.size})"))
                    for (plugin in passiveList) {
                        items.add(createPluginItem(plugin))
                        items.add(UItem.asSpace(AndroidUtilities.dp(8f)))
                    }
                }
            } else {
                val sectionLabel = when (selectedFilter) {
                    FILTER_ACTIVE -> "Aktif Eklentiler (${sortedList.size})"
                    FILTER_PASSIVE -> "Pasif Eklentiler (${sortedList.size})"
                    FILTER_NEW -> "En Yeniler (${sortedList.size})"
                    FILTER_OLD -> "En Eskiler (${sortedList.size})"
                    else -> "Eklentiler (${sortedList.size})"
                }
                items.add(UItem.asHeader(sectionLabel))
                for (plugin in sortedList) {
                    items.add(createPluginItem(plugin))
                    items.add(UItem.asSpace(AndroidUtilities.dp(8f)))
                }
            }
        }

        if (!searching) {
            items.add(UItem.asHeader("İleri Seviye"))
            items.add(UItem.asButton(ID_ADV_INFO, R.drawable.msg_settings, "Eklenti Motoru Ayarları"))
            items.add(UItem.asButton(ID_ADV_CATALOG, R.drawable.msg_channel, "Eklenti Kataloğu (@SMETPLHB)"))
            items.add(UItem.asButton(ID_ADV_RESTART, R.drawable.msg_retry, "Eklenti Motorunu Yeniden Başlat"))
            items.add(UItem.asShadow("Eklentiler aktif, pasif, yeni ve eski olarak gruplanır."))
        }

        space = UItem.asSpace(AndroidUtilities.dp(if (searching || plugins.isEmpty()) 4f else CATALOG_BUTTON_HEIGHT - 8f))
        space.transparent = true
        items.add(space)
    }

    private fun pluginTimestamp(plugin: Plugin): Long {
        return try {
            val path = PluginsController.getInstance().getPluginEngine(plugin.getId())?.getPluginPath(plugin.getId())
            if (path != null) java.io.File(path).lastModified() else 0L
        } catch (_: Throwable) {
            0L
        }
    }

    private fun createFilterBarView(plugins: Collection<Plugin>): View {
        val activeCount = plugins.count { it.isEnabled() }
        val passiveCount = plugins.size - activeCount
        val scroll = android.widget.HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(12f), dp(2f), dp(12f), dp(2f))
            clipToPadding = false
        }
        val row = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
        }
        val defs = listOf(
            FILTER_ALL to "Tümü (${plugins.size})",
            FILTER_ACTIVE to "Aktif ($activeCount)",
            FILTER_PASSIVE to "Pasif ($passiveCount)",
            FILTER_NEW to "Yeni",
            FILTER_OLD to "Eski",
        )
        for ((filterId, label) in defs) {
            val isSelected = selectedFilter == filterId
            val chip = TextView(context).apply {
                text = label
                textSize = 13f
                typeface = AndroidUtilities.bold()
                setPadding(dp(14f), dp(7f), dp(14f), dp(7f))
                setTextColor(
                    if (isSelected) Theme.getColor(Theme.key_featuredStickers_buttonText)
                    else Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
                )
                background = Theme.createRoundRectDrawable(
                    dp(16f),
                    if (isSelected) Theme.getColor(Theme.key_featuredStickers_addButton)
                    else Theme.getColor(Theme.key_windowBackgroundWhite)
                )
                setOnClickListener {
                    if (selectedFilter != filterId) {
                        selectedFilter = filterId
                        emptyView?.tag = null
                        listView.adapter.update(true)
                    }
                }
            }
            val lp = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(8f)
            }
            row.addView(chip, lp)
        }
        scroll.addView(row)
        return scroll
    }

    private fun createPluginItem(plugin: Plugin): UItem {
        return PluginCell.Factory.asPlugin(plugin, object : PluginCellDelegate {
            override fun sharePlugin() {
                PluginsController.getInstance().getPluginEngine(plugin.getId())
                    ?.sharePlugin(plugin.getId())
            }

            override fun openInExternalApp() {
                PluginsController.getInstance().getPluginEngine(plugin.getId())
                    ?.openInExternalApp(plugin.getId())
            }

            override fun deletePlugin() {
                if (plugin.isNotResponding()) {
                    PluginsWatchdog.showNotRespondingAlert(plugin)
                    return
                }

                val builder = AlertDialog.Builder(parentActivity, resourceProvider)
                    .setTitle(LocaleController.getString(R.string.PluginDelete))
                    .setMessage(
                        AndroidUtilities.replaceTags(
                            LocaleController.formatString(
                                R.string.PluginDeleteInfo,
                                plugin.getName()
                            )
                        )
                    )
                    .setPositiveButton(LocaleController.getString(R.string.Delete)) { _: DialogInterface?, _: Int ->
                        PluginsController.getInstance().deletePlugin(plugin.getId()) { error ->
                            AndroidUtilities.runOnUIThread {
                                if (fragmentView == null || parentActivity == null) {
                                    return@runOnUIThread
                                }
                                listView.adapter.update(true)
                                if (error != null) {
                                    BulletinFactory.of(this@PluginsActivity)
                                        .createSimpleBulletin(R.raw.error, error).show()
                                }
                            }
                        }
                    }
                    .setNegativeButton(LocaleController.getString(R.string.Cancel), null)

                val dialog = builder.create()
                dialog.show()
                val button = dialog.getButton(DialogInterface.BUTTON_POSITIVE) as? TextView
                button?.setTextColor(Theme.getColor(Theme.key_text_RedBold))
            }

            override fun togglePlugin(view: View) {
                if (plugin.isNotResponding()) {
                    PluginsWatchdog.showNotRespondingAlert(plugin)
                    return
                }

                val cell = view as PluginCell
                val targetValue = !plugin.isEnabled()
                PluginsController.getInstance()
                    .setPluginEnabled(plugin.getId(), targetValue) { error ->
                        AndroidUtilities.runOnUIThread {
                            if (fragmentView == null || parentActivity == null) {
                                return@runOnUIThread
                            }
                            if (error != null) {
                                BulletinFactory.of(this@PluginsActivity)
                                    .createSimpleBulletin(
                                        R.raw.error,
                                        LocaleController.formatString(
                                            if (targetValue) R.string.PluginEnableError else R.string.PluginDisableError,
                                            plugin.getName(),
                                        ),
                                        LocaleUtils.createCopySpan(this@PluginsActivity),
                                    ) {
                                        if (AndroidUtilities.addToClipboard(error)) {
                                            BulletinFactory.of(this@PluginsActivity)
                                                .createCopyBulletin(LocaleController.getString(R.string.TextCopied))
                                                .show()
                                        }
                                    }
                                    .show()
                            } else {
                                cell.setChecked(targetValue, true)
                            }
                        }
                    }
            }

            override fun openPluginSettings() {
                PluginsController.openPluginSettings(plugin.getId())
            }

            override fun pinPlugin(view: View) {
                val isPinned = PluginsController.isPluginPinned(plugin.getId())
                PluginsController.setPluginPinned(plugin.getId(), !isPinned)
                (view as PluginCell).setPinned(!isPinned)
                listView.adapter.update(true)
                listView.smoothScrollToPosition(0)
            }

            override fun canOpenInExternalApp(): Boolean {
                val engine = PluginsController.getInstance().getPluginEngine(plugin.getId())
                return engine != null && engine.canOpenInExternalApp()
            }
        })
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.viewType == UniversalAdapter.VIEW_TYPE_CHECKRIPPLE) {
            togglePluginsEngine(view, item)
            return
        }
        when (item.id) {
            ID_ADV_INFO -> presentFragment(PluginsInfoActivity())
            ID_ADV_CATALOG -> openCatalog()
            ID_ADV_RESTART -> {
                PluginsController.getInstance().restart(false)
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Eklenti motoru yeniden başlatılıyor…").show()
            }
        }
    }

    private fun togglePluginsEngine(view: View, item: UItem) {
        if (isSwitchingEngineState) {
            return
        }
        isSwitchingEngineState = true

        pluginsEngine = !pluginsEngine
        editor.putBoolean("pluginsEngine", pluginsEngine).apply()

        val textCheckCell = view as TextCheckCell
        textCheckCell.isChecked = pluginsEngine.also { item.checked = it }
        textCheckCell.setBackgroundColorAnimated(
            pluginsEngine,
            Theme.getColor(if (pluginsEngine) Theme.key_windowBackgroundChecked else Theme.key_windowBackgroundUnchecked),
        )

        val onDone = Runnable {
            AndroidUtilities.runOnUIThread {
                if (fragmentView == null || parentActivity == null) {
                    return@runOnUIThread
                }
                if (searching) {
                    actionBar.closeSearchField()
                }
                AndroidUtilities.updateViewVisibilityAnimated(
                    searchItem,
                    pluginsEngine && PluginsController.getInstance().plugins.isNotEmpty(),
                    0.5f,
                    true,
                )
                updateCatalogButton(true)
                listView.adapter.update(true)
                isSwitchingEngineState = false
            }
        }

        if (pluginsEngine) {
            PluginsController.getInstance().init(onDone)
        } else {
            PluginsController.getInstance().shutdown(onDone)
        }
    }

    private fun hasCatalogButton(): Boolean =
        pluginsEngine && !searching && PluginsController.getInstance().plugins.isNotEmpty()

    private fun updateCatalogButton(animated: Boolean) {
        catalogButtonVisibility.setValue(
            hasCatalogButton() && (catalogButtonScrollShown || !listView.canScrollVertically(1)),
            animated,
        )
    }

    private fun updateCatalogButtonPosition() {
        val button = catalogButton ?: return
        val factor = catalogButtonVisibility.floatValue
        button.translationY = -catalogButtonInset + dp(CATALOG_BUTTON_HEIGHT) * (1f - factor)
        button.alpha = factor
        button.visibility = if (factor > 0f) View.VISIBLE else View.INVISIBLE
    }

    override fun onInsets(left: Int, top: Int, right: Int, bottom: Int) {
        catalogButtonInset = bottom
        updateCatalogButtonPosition()
        super.onInsets(left, top, right, bottom)
    }

    private fun openCatalog() {
        presentFragment(PluginRepositoriesActivity())
    }

    override fun onFragmentCreate(): Boolean {
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.pluginsUpdated)
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.reloadInterface)
        NotificationCenter.getGlobalInstance()
            .addObserver(this, NotificationCenter.pluginIsNotResponding)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        NotificationCenter.getGlobalInstance()
            .removeObserver(this, NotificationCenter.pluginsUpdated)
        NotificationCenter.getGlobalInstance()
            .removeObserver(this, NotificationCenter.reloadInterface)
        NotificationCenter.getGlobalInstance()
            .removeObserver(this, NotificationCenter.pluginIsNotResponding)
        super.onFragmentDestroy()
    }

    override fun didReceivedNotification(id: Int, account: Int, vararg args: Any?) {
        when (id) {
            NotificationCenter.pluginsUpdated -> {
                AndroidUtilities.updateViewVisibilityAnimated(
                    searchItem,
                    pluginsEngine && PluginsController.getInstance().plugins.isNotEmpty(),
                    0.5f,
                    true,
                )
                updateCatalogButton(true)
                listView.adapter.update(true)
            }

            NotificationCenter.reloadInterface -> listView.invalidateViews()
            NotificationCenter.pluginIsNotResponding -> listView.adapter.update(true)
        }
    }

    override fun onBackPressed(invoked: Boolean): Boolean {
        if (searching) {
            if (invoked) {
                actionBar.closeSearchField()
            }
            return false
        }
        return super.onBackPressed(invoked)
    }

    companion object {
        private const val CATALOG_BUTTON_HEIGHT = 60f
        private const val ID_FILTER_BAR = 90001
        private const val ID_EMPTY_COMPACT = 90005
        private const val ID_ADV_INFO = 90002
        private const val ID_ADV_CATALOG = 90003
        private const val ID_ADV_RESTART = 90004
        private const val FILTER_ALL = 0
        private const val FILTER_ACTIVE = 1
        private const val FILTER_PASSIVE = 2
        private const val FILTER_NEW = 3
        private const val FILTER_OLD = 4
    }
}
