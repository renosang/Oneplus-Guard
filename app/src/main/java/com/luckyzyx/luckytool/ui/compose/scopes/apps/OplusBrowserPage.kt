package com.luckyzyx.luckytool.ui.compose.scopes.apps

import android.content.Intent
import androidx.compose.ui.res.stringResource
import com.oneplusguard.app.R
import com.luckyzyx.luckytool.hook.scopes.browser.RebornBrowserConfig as C
import com.luckyzyx.luckytool.ui.compose.components.PrefRow
import com.luckyzyx.luckytool.ui.compose.components.PrefRowInset
import com.luckyzyx.luckytool.ui.compose.scopes.ScopePageSpec
import com.luckyzyx.luckytool.utils.ModulePrefs
import com.luckyzyx.luckytool.utils.checkPackName
import com.luckyzyx.luckytool.utils.showToast

object OplusBrowserPage {

    val spec = ScopePageSpec(
        pageKey = "oplus_browser",
        prefsName = ModulePrefs,
        packName = "com.heytap.browser",
        scopes = arrayOf("com.heytap.browser"),
        restartEnabled = true,
    ) {
        val c = requireNotNull(context) { "ScopeScreen Context missing" }
        val isVi = c.resources.configuration.locales[0]?.language == "vi"
        fun t(vi: String, en: String) = if (isVi) vi else en

        category(t("Trang chủ", "Home"))
        if (c.checkPackName("com.heytap.browser")) {
            custom(title = c.getString(R.string.browser_concise_mode)) {
                PrefRowInset {
                    PrefRow(
                        title = stringResource(R.string.browser_concise_mode),
                        onClick = {
                            try {
                                Intent().apply {
                                    setClassName(
                                        "com.heytap.browser",
                                        "com.heytap.browser.settings.component.BrowserPreferenceActivity"
                                    )
                                    putExtra(
                                        "key.fragment.name",
                                        "com.heytap.browser.settings.homepage.HomepagePreferenceFragment"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                                    addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                                    c.startActivity(this)
                                }
                            } catch (_: Exception) {
                                c.showToast("Error: Please check your browser version!")
                            }
                        },
                    )
                }
            }
        }
        list(
            key = C.HOME_MODE,
            title = t("Chế độ hiển thị trang chủ", "Home page display mode"),
            entries = arrayOf(
                t("Trang chủ gốc (không thay thế)", "Original home page"),
                t("URL tùy chỉnh", "Custom URL"),
                t("Trang trắng tinh gọn", "Clean blank page"),
                t("Lối tắt của tôi", "My quick shortcuts"),
            ),
            entryValues = arrayOf(C.ORIGINAL, C.URL, C.BLANK, C.SHORTCUTS),
            default = C.ORIGINAL,
            notify = true,
        )
        editText(
            key = C.HOME_URL,
            title = t("URL trang chủ tùy chỉnh", "Custom home page URL"),
            hint = "https://www.google.com",
            summary = t("Chỉ dùng ở chế độ \"URL tùy chỉnh\" (http/https)", "Used only in \"Custom URL\" mode (http/https)"),
            validate = { value ->
                if (value.isBlank() || C.validHttpUrl(value) != null) null
                else t("Vui lòng nhập đầy đủ địa chỉ http/https", "Please enter a valid http/https URL")
            },
            notify = true,
        )
        editText(
            key = C.HOME_SHORTCUTS,
            title = t("Chỉnh sửa lối tắt trang chủ", "Edit home page shortcuts"),
            summary = t("Mỗi dòng một mục: Tên | https://url", "One per line: Name | https://url"),
            hint = "Google | https://www.google.com",
            dialogMessage = t(
                "Có thể thêm, sửa, xóa hoặc sắp xếp lại thứ tự từng dòng (tối đa 24 mục).",
                "Add, edit, delete, or reorder lines. One shortcut per line, up to 24 entries."
            ),
            maxLines = 12,
            validate = { C.entriesError(it, search = false) },
            notify = true,
        )
        category(t("Điều hướng & Tab", "Navigation & Tabs"))
        switch(
            key = C.HIDE_BOTTOM_TABS,
            title = t("Ẩn tab \"Video\" và \"Tiểu thuyết\" ở thanh dưới", "Remove bottom \"Video\" and \"Novel\" tabs"),
            summary = t("Giữ lại Trang chủ, Tìm kiếm+, Tôi; khởi động lại trình duyệt để áp dụng", "Keep Home, Search+, Me; restart browser to apply"),
            notify = true,
        )
        switch(
            key = "remove_browser_window_limit_number",
            title = c.getString(R.string.remove_browser_window_limit_number),
        )
        category(t("Trang tìm kiếm", "Search Page"))
        switch(
            key = "reborn_browser_search_history_only",
            title = t("Chỉ giữ lại lịch sử tìm kiếm", "Keep search history only"),
            summary = t("Loại bỏ quảng cáo, tin nóng và gợi ý trên trang tìm kiếm trống; khởi động lại trình duyệt", "Remove ads, trending topics, and recommendations; restart browser to apply"),
            default = true,
            notify = true,
        )
        switch(
            key = "remove_browser_search_bar_app_promotion",
            title = c.getString(R.string.remove_browser_search_bar_app_promotion),
        )
        category(t("Công cụ tìm kiếm", "Search Engines"))
        switch(
            key = C.SEARCH_EXTEND,
            title = t("Thêm Bing, Google và công cụ tùy chỉnh vào danh sách gốc", "Add Bing, Google, and custom engines to native list"),
            summary = t("Thử nghiệm; khởi động lại trình duyệt sau khi thay đổi", "Experimental; restart browser after changing"),
            default = false,
            notify = true,
        )
        val customEntries = state.getString(C.SEARCH_CUSTOM_ENGINES, "").orEmpty()
        val customEngines = C.parseCustomSearchEngines(customEntries)
        val savedProvider = state.getString(C.SEARCH_PROVIDER, C.ORIGINAL).orEmpty()
        val savedEngine = C.searchEngineById(savedProvider, "", "", customEntries)
        list(
            key = C.SEARCH_BAR_MODE,
            title = t("Thanh chuyển công cụ tìm kiếm ở đầu kết quả", "Top search engine switcher bar"),
            entries = arrayOf(
                t("Giữ nguyên thanh chuyển gốc", "Keep original switcher bar"),
                t("Ẩn thanh chuyển", "Hide switcher bar"),
                t("Tự chọn công cụ hiển thị", "Custom selected engines"),
            ),
            entryValues = arrayOf(C.ORIGINAL, C.SEARCH_BAR_HIDDEN, C.SEARCH_BAR_CUSTOM),
            default = C.ORIGINAL,
            summary = t("Chế độ tự chọn luôn giữ công cụ mặc định hiện tại; khởi động lại trình duyệt để áp dụng", "Custom mode always keeps current default engine; restart browser to apply"),
            notify = true,
        )
        (listOf(C.SearchEngine(C.BING, "Bing", ""), C.SearchEngine(C.GOOGLE, "Google", "")) + customEngines).forEach { engine ->
            switch(
                key = C.searchBarEngineKey(engine.id),
                title = t("Hiện ${engine.label} trên thanh chuyển", "Show ${engine.label} in switcher bar"),
                summary = t("Chỉ dùng ở chế độ tự chọn", "Custom mode only"),
                default = true,
                notify = true,
            )
        }
        C.nativeSearchBarChoices.forEach { (id, label) ->
            switch(
                key = C.searchBarEngineKey(id),
                title = t("Hiện $label (gốc) trên thanh chuyển", "Show $label (native) in switcher bar"),
                summary = t("Chỉ dùng ở chế độ tự chọn", "Custom mode only"),
                default = false,
                notify = true,
            )
        }
        list(
            key = C.SEARCH_PROVIDER,
            title = t("Đặt công cụ tìm kiếm mặc định (1 lần)", "Apply default search engine (one-time)"),
            entries = (listOf(t("Theo cài đặt trình duyệt", "Follow browser settings"), "Bing", "Google") + customEngines.map { it.label }).toTypedArray(),
            entryValues = (listOf(C.ORIGINAL, C.BING, C.GOOGLE) + customEngines.map {
                if (savedProvider.startsWith("custom_") && savedEngine?.id == it.id) savedProvider else it.id
            }).toTypedArray(),
            default = C.ORIGINAL,
            summary = t("Đồng bộ 1 lần sau khi khởi động lại trình duyệt", "Synced once after restarting browser"),
            onChange = {
                state.set(C.SEARCH_PROVIDER_REVISION, java.util.UUID.randomUUID().toString())
            },
            notify = true,
        )
        editText(
            key = C.SEARCH_CUSTOM_ENGINES,
            title = t("Thêm/sửa/xóa công cụ tìm kiếm tùy chỉnh", "Add, edit, or delete custom search engines"),
            summary = t("Mỗi dòng một mục: Tên | https://search?q=%s", "One per line: Name | https://search?q=%s"),
            hint = "DuckDuckGo | https://duckduckgo.com/?q=%s",
            dialogMessage = t(
                "Mỗi dòng một công cụ tìm kiếm. Mẫu URL bắt buộc phải có %s.",
                "One engine per line. URL template must include %s."
            ),
            maxLines = 14,
            validate = { C.entriesError(it, search = true) },
            onChange = { value ->
                val current = state.getString(C.SEARCH_PROVIDER, C.ORIGINAL).orEmpty()
                if (current.startsWith("custom_") && C.searchEngineById(current, "", "", value) == null) {
                    state.set(C.SEARCH_PROVIDER, C.ORIGINAL)
                    state.set(C.SEARCH_PROVIDER_REVISION, java.util.UUID.randomUUID().toString())
                }
            },
            notify = true,
        )
        category(t("Tải xuống", "Downloads"))
        switch(
            key = "remove_ads_from_download_dialog",
            title = c.getString(R.string.remove_ads_from_download_dialog),
        )
        switch(
            key = "remove_ads_at_download_page_bottom",
            title = c.getString(R.string.remove_ads_at_download_page_bottom),
        )
        category(t("Trang cá nhân", "Me Page"))
        switch(
            key = C.HIDE_MINE_PROMOS,
            title = t("Ẩn mục \"Nhận tiền thưởng\" và \"Tiểu thuyết\"", "Remove \"Cash rewards\" and \"My novels\" sections"),
            summary = t("Giữ nguyên đăng nhập, tài khoản và các công cụ khác", "Keeps login, account, and other tools intact"),
            notify = true,
        )
    }
}
