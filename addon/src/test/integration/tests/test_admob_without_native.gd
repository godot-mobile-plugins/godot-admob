#
# Copyright (c) 2026-present Godot Mobile Plugins (https://github.com/godot-mobile-plugins)
#

# Checks how the Admob node behaves when the mobile (Android/iOS) part of the plugin is missing,
# as on a desktop build: it must report the missing singleton and fail safely. The tests run on a
# Godot editor build, like a project run from the editor, so the missing singleton is reported as
# a warning; exported builds report it as an error.
extends IntegrationTest

const SINGLETON_NAME: String = "AdmobPlugin"
const SINGLETON_WARNING: String = "AdmobPlugin singleton not found on this platform!"
const NOT_INITIALIZED_ERROR: String = "AdmobPlugin plugin not initialized"

var _node: Admob


func before_each() -> void:
	_node = Admob.new()


func after_each() -> void:
	if is_instance_valid(_node):
		_node.free()
	_node = null


func test_native_singleton_is_not_available() -> void:
	assert_false(Engine.has_singleton(SINGLETON_NAME), "no native plugin is expected in headless desktop Godot")


func test_ready_warns_about_missing_singleton() -> void:
	tree.root.add_child(_node)
	await wait_frames()
	expect_warning(SINGLETON_WARNING)


func test_initialize_without_singleton_is_safe() -> void:
	tree.root.add_child(_node)
	await wait_frames()
	expect_warning(SINGLETON_WARNING)
	_node.initialize()
	expect_error(NOT_INITIALIZED_ERROR)
	assert_true(
		_node.get_initialization_status() == null, "there is no initialization status without the native plugin"
	)
	expect_error(NOT_INITIALIZED_ERROR)


func test_ad_calls_without_singleton_are_safe() -> void:
	tree.root.add_child(_node)
	await wait_frames()
	expect_warning(SINGLETON_WARNING)
	assert_false(_node.is_banner_ad_loaded(), "no banner ad can be loaded without the native plugin")
	_node.load_banner_ad()
	_node.show_banner_ad()
	_node.hide_banner_ad()
	_node.remove_banner_ad()
	expect_error(NOT_INITIALIZED_ERROR, 5)


func test_application_resumed_retries_singleton_lookup() -> void:
	tree.root.add_child(_node)
	await wait_frames()
	expect_warning(SINGLETON_WARNING)
	_node.notification(Node.NOTIFICATION_APPLICATION_RESUMED)
	expect_warning(SINGLETON_WARNING)


func test_is_real_selects_ad_unit_ids_at_runtime() -> void:
	_node.android_debug_banner_id = "debug-banner"
	_node.android_real_banner_id = "real-banner"
	tree.root.add_child(_node)
	await wait_frames()
	expect_warning(SINGLETON_WARNING)
	assert_eq(_node._banner_id, "debug-banner", "debug ad unit IDs are used by default")
	_node.is_real = true
	assert_eq(_node._banner_id, "real-banner", "setting is_real after _ready() must switch to the real ad unit IDs")
	_node.is_real = false
	assert_eq(_node._banner_id, "debug-banner", "clearing is_real must switch back to the debug ad unit IDs")


func test_initialization_completed_signal_is_declared() -> void:
	assert_true(_node.has_signal("initialization_completed"), "initialization_completed signal must exist")
	var __args: Array = []
	for __signal in _node.get_signal_list():
		if __signal.name == "initialization_completed":
			__args = __signal.args
	assert_eq(__args.size(), 1, "initialization_completed must have one argument")
