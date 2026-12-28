package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryClassifierTest {
    @Test fun prefersAndroidDeclaredCategory() {
        assertEquals(AppCategory.GAMES, AppCategoryClassifier.classify(0, "Chat App", "com.example.chat"))
        assertEquals(AppCategory.MEDIA, AppCategoryClassifier.classify(2, "Utility", "com.example.utility"))
    }

    @Test fun groupsCommonAppsUsingNamesWhenAndroidCategoryIsUnknown() {
        assertEquals(AppCategory.COMMUNICATION, AppCategoryClassifier.classify(-1, "WhatsApp", "com.whatsapp"))
        assertEquals(AppCategory.SOCIAL, AppCategoryClassifier.classify(-1, "Instagram", "com.instagram.android"))
        assertEquals(AppCategory.PRODUCTIVITY, AppCategoryClassifier.classify(-1, "Calendar", "com.example.calendar"))
        assertEquals(AppCategory.NAVIGATION, AppCategoryClassifier.classify(-1, "Maps", "com.google.android.apps.maps"))
        assertEquals(AppCategory.FINANCE, AppCategoryClassifier.classify(-1, "DANA", "id.dana"))
        assertEquals(AppCategory.OTHER, AppCategoryClassifier.classify(-1, "Unknown", "org.example.unknown"))
    }

    @Test fun classificationIsCaseInsensitive() {
        assertEquals(AppCategory.SHOPPING, AppCategoryClassifier.classify(-1, "SHOPEE", "com.shopee.id"))
    }
}
