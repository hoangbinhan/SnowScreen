package com.hoangbinhan.snowscreen.service.guard

data class ScreenComponent(val packageName: String, val className: String)

/** Curated Google & Android system screens known to reject touches when an overlay is visible. */
object SensitiveScreenRules {

    val blockedPackages: Set<String> = setOf(
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
    )

    val blockedActivities: Set<ScreenComponent> = setOf(
        ScreenComponent(
            "com.google.android.googlequicksearchbox",
            "com.google.android.apps.search.googleapp.activity.GoogleAppActivity",
        ),
        ScreenComponent(
            "com.google.android.gm",
            "com.google.android.apps.gmail.libraries.mailactivity.MailActivityGmail",
        ),
        ScreenComponent(
            "com.google.android.apps.docs",
            "com.google.android.apps.docs.drive.app.navigation.NavigationActivity",
        ),
        ScreenComponent(
            "com.google.android.apps.docs.editors.docs",
            "com.google.android.apps.docs.editors.homescreen.HomescreenActivity",
        ),
        ScreenComponent(
            "com.google.android.calendar",
            "com.google.android.calendar.allinone.AllInOneCalendarActivity",
        ),
        ScreenComponent(
            "com.google.android.contacts",
            "com.google.android.apps.contacts.activities.PeopleActivity",
        ),
        ScreenComponent(
            "com.google.android.apps.walletnfcrel",
            "com.google.android.apps.wallet.main.WalletActivity",
        ),
    )

    fun isSensitive(component: ScreenComponent?): Boolean {
        if (component == null) return false
        return component.packageName in blockedPackages || component in blockedActivities
    }
}
