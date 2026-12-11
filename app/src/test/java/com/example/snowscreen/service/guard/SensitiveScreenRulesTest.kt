package com.hoangbinhan.snowscreen.service.guard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveScreenRulesTest {

    @Test
    fun isSensitive_returnsTrueForAllBlockedPackagesRegardlessOfActivity() {
        val packages = listOf(
            "com.android.vending",
            "com.google.android.gms",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
        )
        assertEquals(6, SensitiveScreenRules.blockedPackages.size)
        for (pkg in packages) {
            assertTrue(SensitiveScreenRules.isSensitive(ScreenComponent(pkg, "")))
            assertTrue(SensitiveScreenRules.isSensitive(ScreenComponent(pkg, "AnySubActivity")))
        }
    }

    @Test
    fun isSensitive_returnsTrueForAllBlockedGoogleActivities() {
        val activities = listOf(
            ScreenComponent("com.google.android.googlequicksearchbox", "com.google.android.apps.search.googleapp.activity.GoogleAppActivity"),
            ScreenComponent("com.google.android.gm", "com.google.android.apps.gmail.libraries.mailactivity.MailActivityGmail"),
            ScreenComponent("com.google.android.apps.docs", "com.google.android.apps.docs.drive.app.navigation.NavigationActivity"),
            ScreenComponent("com.google.android.apps.docs.editors.docs", "com.google.android.apps.docs.editors.homescreen.HomescreenActivity"),
            ScreenComponent("com.google.android.calendar", "com.google.android.calendar.allinone.AllInOneCalendarActivity"),
            ScreenComponent("com.google.android.contacts", "com.google.android.apps.contacts.activities.PeopleActivity"),
            ScreenComponent("com.google.android.apps.walletnfcrel", "com.google.android.apps.wallet.main.WalletActivity"),
        )
        assertEquals(7, SensitiveScreenRules.blockedActivities.size)
        for (component in activities) {
            assertTrue(SensitiveScreenRules.isSensitive(component))
        }
    }

    @Test
    fun isSensitive_returnsFalseForSecondaryActivitiesUnrelatedAppsAndNull() {
        assertFalse(SensitiveScreenRules.isSensitive(null))
        assertFalse(SensitiveScreenRules.isSensitive(ScreenComponent("com.hoangbinhan.snowscreen", "MainActivity")))
        assertFalse(SensitiveScreenRules.isSensitive(ScreenComponent("com.android.settings", "Settings")))
        assertFalse(SensitiveScreenRules.isSensitive(ScreenComponent("com.google.android.gm", "SomeOtherGmailActivity")))
        assertFalse(SensitiveScreenRules.isSensitive(ScreenComponent("com.google.android.gm", "")))
    }
}
