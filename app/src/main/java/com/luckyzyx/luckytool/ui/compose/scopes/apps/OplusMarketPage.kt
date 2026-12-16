package com.luckyzyx.luckytool.ui.compose.scopes.apps

import com.oneplusguard.app.R
import com.luckyzyx.luckytool.ui.compose.scopes.ScopePageSpec
import com.luckyzyx.luckytool.utils.ModulePrefs

object OplusMarketPage {

    val spec = ScopePageSpec(
        pageKey = "oplus_market",
        prefsName = ModulePrefs,
        packName = "com.heytap.market",
        scopes = arrayOf("com.heytap.market"),
        restartEnabled = true,
    ) {
        val c = requireNotNull(context) { "ScopeScreen Context missing" }
        val isVi = c.resources.configuration.locales[0]?.language == "vi"
        fun t(vi: String, en: String) = if (isVi) vi else en

        category(t("Khởi chạy & Trang chủ", "Startup & Home"))
        switch(
            key = "reborn_market_remove_featured_tab",
            title = t("Ẩn tab \"Nổi bật\" và mở mặc định \"Ứng dụng\"", "Hide \"Featured\" tab and default to \"Apps\""),
            summary = t("Loại bỏ tab Nổi bật, giữ nguyên các tab khác; khởi động lại Cửa hàng để áp dụng", "Removes Featured tab, keeps others intact; restart App Market to apply"),
            notify = true,
        )
        switch(
            key = "remove_market_splash_page_app_recommend",
            title = c.getString(R.string.remove_market_splash_page_app_recommend),
        )
        category(t("Trang tìm kiếm", "Search Page"))
        switch(
            key = "reborn_market_clean_search_landing",
            title = t("Chỉ giữ lại mục \"Tìm kiếm phổ biến\"", "Keep only \"Trending searches\""),
            summary = t("Loại bỏ các thẻ đề xuất & quảng cáo app nóng; không xóa lịch sử tìm kiếm", "Removes hot app promotions and recommendations; keeps search history"),
            default = true,
            notify = true,
        )
        switch(
            key = "reborn_market_blank_search_hint",
            title = t("Giữ thanh tìm kiếm trống", "Keep search box hint blank"),
            summary = t("Ẩn từ khóa gợi ý cuộn trong ô tìm kiếm; khởi động lại Cửa hàng để áp dụng", "Removes scrolling keyword suggestions; restart App Market to apply"),
            default = true,
            notify = true,
        )
        category(t("Cập nhật & Tải xuống", "Updates & Downloads"))
        switch(
            key = "remove_market_update_download_page_app_recommend",
            title = c.getString(R.string.remove_market_update_download_page_app_recommend),
        )
        switch(
            key = "default_expand_update_list",
            title = c.getString(R.string.default_expand_update_list),
        )
        category(t("Trang cá nhân", "Me Page"))
        switch(
            key = "remove_market_mine_page_app_recommend",
            title = c.getString(R.string.remove_market_mine_page_app_recommend),
        )
    }
}
