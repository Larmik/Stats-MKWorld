# This is a configuration file for ProGuard.
# http://proguard.sourceforge.net/index.html#manual/usage.html

-dontusemixedcaseclassnames

# Optimization is turned off by default. Dex does not like code run
# through the ProGuard optimize and preverify steps (and performs some
# of these optimizations on its own).
-dontoptimize
# Note that if you want to enable optimization, you cannot just
# include optimization flags in your own project configuration file;
# instead you will need to point to the
# "proguard-android-optimize.txt" file instead of this one from your
# project.properties file.

-keep public class * extends java.lang.Exception

# For native methods, see http://proguard.sourceforge.net/manual/examples.html#native
-keepclasseswithmembernames class * {
    native <methods>;
}

# keep setters in Views so that animations can still work.
# see http://proguard.sourceforge.net/manual/examples.html#beans
-keepclassmembers public class * extends android.view.View {
   void set*(***);
   *** get*();
}

-keepattributes SourceFile,LineNumberTable,*Annotation*
-keepattributes InnerClasses
# Modèles Firebase RTDB : écrits via `setValue(obj)` (réflexion sur getters/champs)
# ET (dé)sérialisés par les converters Room via KotlinJsonAdapterFactory (Moshi
# réflexif). On garde classe + membres avec `.**` (double étoile) pour rester
# robuste si un sous-package est ajouté — même piège que model.network jadis en `.*`.
-keep class fr.harmoniamk.statsmkworld.model.firebase.** { *; }
-keep class fr.harmoniamk.statsmkworld.model.local.** { *; }

# --- DTO réseau (Moshi) ---
# ATTENTION : `.*` ne couvre PAS les sous-packages ; les DTO MKCentral/Discord
# sont dans model.network.mkcentral / .discord -> il faut `.**`.
# On garde la classe ET ses membres (pas seulement les membres) pour éviter
# tout renommage/strip des champs désérialisés par réflexion.
-keep class fr.harmoniamk.statsmkworld.model.network.** { *; }
# Adapters Moshi générés par codegen (résolus par réflexion via le nom
# <Fqcn>JsonAdapter) : sans cette règle R8 peut les renommer/supprimer,
# ce qui casse la désérialisation UNIQUEMENT en release (crash à la
# recherche de joueurs MKCentral, réponse MKCPlayerResponse).
-keep class fr.harmoniamk.statsmkworld.model.network.**JsonAdapter { *; }
-keep class **JsonAdapter {
    <init>(...);
    <fields>;
}
# Constructeurs et métadonnées Kotlin nécessaires à Moshi (codegen + reflection).
-keep,allowobfuscation @interface com.squareup.moshi.JsonQualifier
-keepclassmembers @com.squareup.moshi.JsonClass class * {
    <init>(...);
    <fields>;
}
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keep class androidx.datastore.*.** {*;}




# Keep Fragment for Android Navigation Component shrinking
# For argType in navigation XML, add a rule for the referenced classes Parcelable / Serializable
# See: https://developer.android.com/guide/navigation/navigation-pass-data#proguard_considerations
-keep class * extends androidx.fragment.app.Fragment{}
-keepnames class * extends android.os.Parcelable
-keepnames class * extends java.io.Serializable

# We want to keep methods in Activity that could be used in the XML attribute onClick
-keepclassmembers class * extends android.app.Activity {
   public void *(android.view.View);
}

# For enumeration classes, see http://proguard.sourceforge.net/manual/examples.html#enumerations
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keep class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator *;
}

-keepclassmembers class **.R$* {
    public static <fields>;
}

# The support library contains references to newer platform versions.
# Don't warn about those in case this app is linking against an older
# platform version.  We know about them, and they are safe.
-dontwarn android.support.**

-dontwarn org.xmlpull.v1.XmlPullParser
-dontwarn org.xmlpull.v1.XmlSerializer
-keep class org.xmlpull.v1.* {*;}

-dontwarn okhttp3.**
-dontwarn okio.**


## Rules for Retrofit2
-dontwarn retrofit2.**
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
# Platform calls Class.forName on types which do not exist on Android to determine platform.
-dontnote retrofit2.Platform
# Retain generic type information for use by reflection by converters and adapters.
-keepattributes Signature
# Retain declared checked exceptions for use by a Proxy instance.
-keepattributes Exceptions




# JSR 305 annotations are for embedding nullability information.
-dontwarn javax.annotation.**

-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}

# Enum field names are used by the integrated EnumJsonAdapter.
# values() is synthesized by the Kotlin compiler and is used by EnumJsonAdapter indirectly
# Annotate enums with @JsonClass(generateAdapter = false) to use them with Moshi.
-keepclassmembers @com.squareup.moshi.JsonClass class * extends java.lang.Enum {
    <fields>;
    **[] values();
}

# Keep helper method to avoid R8 optimisation that would keep all Kotlin Metadata when unwanted
-keepclassmembers class com.squareup.moshi.internal.Util {
    private static java.lang.String getKotlinMetadataClassName();
}

-dontwarn androidx.window.extensions.WindowExtensions
-dontwarn androidx.window.extensions.WindowExtensionsProvider
-dontwarn androidx.window.extensions.layout.DisplayFeature
-dontwarn androidx.window.extensions.layout.FoldingFeature
-dontwarn androidx.window.extensions.layout.WindowLayoutComponent
-dontwarn androidx.window.extensions.layout.WindowLayoutInfo
-dontwarn androidx.window.sidecar.SidecarDeviceState
-dontwarn androidx.window.sidecar.SidecarDisplayFeature
-dontwarn androidx.window.sidecar.SidecarInterface$SidecarCallback
-dontwarn androidx.window.sidecar.SidecarInterface
-dontwarn androidx.window.sidecar.SidecarProvider
-dontwarn androidx.window.sidecar.SidecarWindowLayoutInfo
-dontwarn javax.xml.stream.Location
-dontwarn javax.xml.stream.XMLEventReader
-dontwarn javax.xml.stream.XMLInputFactory
-dontwarn javax.xml.stream.events.Attribute
-dontwarn javax.xml.stream.events.Characters
-dontwarn javax.xml.stream.events.StartElement
-dontwarn javax.xml.stream.events.XMLEvent


-dontwarn javax.naming.*
-dontwarn javax.naming.**
-dontwarn lombok.*
-dontwarn lombok.**

# OkHttp platform used only on JVM and when Conscrypt and other security providers are available.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# R8 full mode strips generic signatures from return types if not kept.
-if interface * { @retrofit2.http.* public *** *(...); }
-keep,allowoptimization,allowshrinking,allowobfuscation class <3>


