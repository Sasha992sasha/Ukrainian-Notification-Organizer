package dev.ukorganizer.xposed
import dev.ukorganizer.PACKAGE_NAME_AS
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.callbacks.XC_LoadPackage
class Xposed : IXposedHookLoadPackage { override fun handleLoadPackage(p: XC_LoadPackage.LoadPackageParam) { when (p.packageName) { PACKAGE_NAME_AS -> NotificationClassifierHooks.install(p); "android" -> SystemAssociationHooks.install(p) } } }
