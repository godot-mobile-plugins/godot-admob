#
# Copyright (c) 2026-present Godot Mobile Plugins (https://github.com/godot-mobile-plugins)
#
# android/config/consumer-rules.pro - R8/ProGuard rules shipped inside the plugin AAR.
#
# Godot 4.8 adds the "gradle_build/minification" export option, which runs R8 on release
# Gradle builds. The engine's own rules already keep every GodotPlugin subclass and every
# member annotated with @UsedByGodot, so the plugin's methods and signals survive shrinking
# without any rules here. These consumer rules cover what the engine does not know about:
# anything this plugin reaches through reflection, JNI, or serialization beyond @UsedByGodot.
#

# Keep the plugin's own public API and its signal registration intact under obfuscation.
-keep class * extends org.godotengine.godot.plugin.GodotPlugin { *; }

# Keep @UsedByGodot members in any class, not only in GodotPlugin subclasses, so helper
# classes exposed to GDScript keep their names and signatures.
-keepattributes *Annotation*
-keepclassmembers class * {
	@org.godotengine.godot.plugin.UsedByGodot *;
}

# Keep native method names in this plugin (JNI looks them up by name).
-keepclasseswithmembernames class * {
	native <methods>;
}

# Mediation network privacy APIs. The plugin reaches these through reflection (Class.forName,
# getMethod, getField) so that an adapter is optional: if it is not in the export, the lookup
# fails and the plugin skips that network. Keep their public members so that a minified
# release export still finds them when the adapter is present. A rule for a class that is
# absent from the build has no effect.

# AppLovin
-keep class com.applovin.sdk.AppLovinPrivacySettings {
	public *;
}

# Chartboost
-keep class com.chartboost.sdk.Chartboost {
	public *;
}
-keep class com.chartboost.sdk.privacy.model.DataUseConsent {
	public *;
}
-keep class com.chartboost.sdk.privacy.model.CCPA {
	public *;
}
-keep class com.chartboost.sdk.privacy.model.CCPA$CCPA_CONSENT {
	public *;
}
-keep class com.chartboost.sdk.privacy.model.GDPR {
	public *;
}
-keep class com.chartboost.sdk.privacy.model.GDPR$GDPR_CONSENT {
	public *;
}

# DT Exchange
-keep class com.fyber.inneractive.sdk.external.InneractiveAdManager {
	public *;
}

# InMobi
-keep class com.inmobi.sdk.InMobiSdk {
	public *;
}
-keep class com.google.ads.mediation.inmobi.InMobiConsent {
	public *;
}

# ironSource
-keep class com.unity3d.mediation.LevelPlay {
	public *;
}

# Liftoff
-keep class com.vungle.ads.VunglePrivacySettings {
	public *;
}

# Mintegral
-keep class com.mbridge.msdk.MBridgeSDK {
	public *;
}
-keep class com.mbridge.msdk.MBridgeConstans {
	public *;
}
-keep class com.mbridge.msdk.out.MBridgeSDKFactory {
	public *;
}

# Moloco
-keep class com.moloco.sdk.publisher.privacy.MolocoPrivacy {
	public *;
}

# myTarget
-keep class com.my.target.common.MyTargetPrivacy {
	public *;
}

# Pangle
-keep class com.google.ads.mediation.pangle.PangleMediationAdapter {
	public *;
}
-keep class com.bytedance.sdk.openadsdk.api.PAGConstant {
	public *;
}
-keep class com.bytedance.sdk.openadsdk.api.PAGConstant$PAGGDPRConsentType {
	public *;
}
-keep class com.bytedance.sdk.openadsdk.api.PAGConstant$PAGPAConsentType {
	public *;
}

# Unity
-keep class com.unity3d.ads.metadata.MetaData {
	public *;
}
