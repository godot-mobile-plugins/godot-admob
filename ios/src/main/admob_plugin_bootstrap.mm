//
// © 2024-present https://github.com/cengiz-pz
//

#import <Foundation/Foundation.h>

#import "admob_logger.h"
#import "admob_plugin.h"
#import "admob_plugin_bootstrap.h"

#import "core/config/engine.h"

// Hooking the iOS application delegate (Godot 4.8+):
// Plugins that need UIApplicationDelegate / UIWindowSceneDelegate callbacks register a
// service object with the engine's delegate. On Godot 4.8 the header and class were
// renamed; include "drivers/apple_embedded/godot_app_delegate_apple_embedded.h" and
// call [GDTAppDelegate addService:myService] (4.7 used "godot_app_delegate.h" and
// GDTApplicationDelegate). Register the service from the init function below.

AdmobPlugin *admob_plugin;

void admob_plugin_init() {
	os_log_debug(admob_log, "AdmobPlugin: Initializing plugin at timestamp: %f", [[NSDate date] timeIntervalSince1970]);

	admob_plugin = memnew(AdmobPlugin);
	Engine::get_singleton()->add_singleton(Engine::Singleton("AdmobPlugin", admob_plugin));
	os_log_debug(admob_log, "AdmobPlugin: Singleton registered");
}

void admob_plugin_deinit() {
	os_log_debug(admob_log, "AdmobPlugin: Deinitializing plugin");
	admob_log = NULL; // Prevent accidental reuse

	if (admob_plugin) {
		memdelete(admob_plugin);
		admob_plugin = nullptr;
	}
}
