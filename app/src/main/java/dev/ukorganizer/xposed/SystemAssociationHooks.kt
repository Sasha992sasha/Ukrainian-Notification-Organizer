package dev.ukorganizer.xposed
import dev.ukorganizer.BuildConfig
import dev.ukorganizer.PACKAGE_NAME_AS
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
object SystemAssociationHooks { fun install(p: XC_LoadPackage.LoadPackageParam) { val c=XposedHelpers.findClassIfExists("com.android.server.am.ActivityManagerService",p.classLoader) ?: return; XposedBridge.hookAllMethods(c,"validateAssociationAllowedLocked",object:XC_MethodHook(){ override fun beforeHookedMethod(x:MethodHookParam){ val a=x.args ?: return; if(a.size>=3 && a[0]==PACKAGE_NAME_AS && a[2]==BuildConfig.APPLICATION_ID) x.result=true } }); XposedBridge.log("UkOrganizer: association hook installed") } }
