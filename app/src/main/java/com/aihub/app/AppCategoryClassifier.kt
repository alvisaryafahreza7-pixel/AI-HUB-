package com.aihub.app

/** Stable, offline app grouping for the home launcher. */
enum class AppCategory(val label: String) {
    COMMUNICATION("Communication"),
    SOCIAL("Social"),
    PRODUCTIVITY("Productivity"),
    MEDIA("Media"),
    GAMES("Games"),
    SHOPPING("Shopping"),
    FINANCE("Finance"),
    EDUCATION("Education"),
    NAVIGATION("Navigation"),
    TOOLS("Tools"),
    OTHER("Other")
}

object AppCategoryClassifier {
    fun classify(androidCategory: Int, label: String, packageName: String): AppCategory {
        // Android's declared category is the strongest signal when available.
        when (androidCategory) {
            0 -> return AppCategory.GAMES
            1, 2, 3 -> return AppCategory.MEDIA
            4 -> return AppCategory.SOCIAL
            5 -> return AppCategory.MEDIA
            6 -> return AppCategory.NAVIGATION
            7 -> return AppCategory.PRODUCTIVITY
            8 -> return AppCategory.TOOLS
        }

        val text = (label + " " + packageName).lowercase()
        return when {
            hasAny(text, "whatsapp", "telegram", "messenger", "signal", "messages", "phone", "dialer", "contacts", "sms") -> AppCategory.COMMUNICATION
            hasAny(text, "instagram", "facebook", "tiktok", "snapchat", "twitter", "threads", "reddit", "pinterest", "discord") -> AppCategory.SOCIAL
            hasAny(text, "youtube", "spotify", "music", "video", "netflix", "vlc", "camera", "gallery", "photos", "podcast") -> AppCategory.MEDIA
            hasAny(text, "game", "games", "playgames", "minecraft", "roblox", "pubg", "freefire", "mobilelegends") -> AppCategory.GAMES
            hasAny(text, "shopee", "tokopedia", "lazada", "marketplace", "amazon", "commerce", "shopping", "blibli") -> AppCategory.SHOPPING
            hasAny(text, "bank", "wallet", "finance", "payment", "pay", "ovo", "dana", "gopay", "linkaja") -> AppCategory.FINANCE
            hasAny(text, "school", "classroom", "learn", "learning", "education", "dictionary", "translate", "duolingo", "study") -> AppCategory.EDUCATION
            hasAny(text, "maps", "navigation", "waze", "交通") -> AppCategory.NAVIGATION
            hasAny(text, "calendar", "notes", "docs", "sheets", "office", "drive", "tasks", "todo", "notion", "mail", "gmail") -> AppCategory.PRODUCTIVITY
            hasAny(text, "settings", "manager", "cleaner", "files", "filemanager", "security", "browser", "chrome", "termux", "shizuku") -> AppCategory.TOOLS
            else -> AppCategory.OTHER
        }
    }

    private fun hasAny(value: String, vararg terms: String): Boolean = terms.any(value::contains)
}
