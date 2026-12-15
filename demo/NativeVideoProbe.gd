#
# © 2026-present https://github.com/cengiz-pz
#
extends VBoxContainer
## Measurement probe for native video ads on Android (#91). It loads Google's native video test ad,
## logs every native ad signal with a timestamp, and runs a scripted scenario: VideoController.pause()
## without custom controls, hide_native_ad(), a hidden Control, and a hide followed by a Control toggle.
## The background check measures a settled window while the app is away. It reads the SDK's playback
## position through the plugin's debug bindings, and it never stops or resumes a video itself.

const ANDROID_NATIVE_VIDEO_AD_UNIT_ID := "ca-app-pub-3940256099942544/1044960115"
const SETTLE_SEC := 0.5
const PAUSE_WINDOW_SEC := 3.0
const PLAYING_STEP_SEC := 0.05
const WINDOW_SEC := 5.0
const TARGET_SEC := 0.1
const RESUME_SEC := 1.5

@export_node_path("Admob") var admob_path: NodePath

var _admob: Admob
var _plugin: Object
var _ad_id := ""
var _awaiting_load := false
var _t0_msec := 0
var _impressions := 0
var _background_t0_msec := 0
var _background_measuring := false
var _slot: Control
var _log: RichTextLabel


func _ready() -> void:
	_admob = get_node(admob_path) as Admob
	if Engine.has_singleton("AdmobPlugin"):
		_plugin = Engine.get_singleton("AdmobPlugin")
	_build_ui()
	_admob.native_ad_loaded.connect(_on_native_ad_loaded)
	for __signal_info in _admob.get_signal_list():
		var __name: String = __signal_info["name"]
		if __name.begins_with("native_ad_"):
			_admob.connect(__name, func(a_first = null, _a_second = null): _on_native_signal(__name, a_first))


func _start_background_window() -> void:
	if _plugin == null:
		return
	_background_t0_msec = Time.get_ticks_msec()
	_background_measuring = true
	_plugin.debug_native_video_background_window(_ad_id, int(SETTLE_SEC * 1000.0), int(WINDOW_SEC * 1000.0))


func _notification(a_what: int) -> void:
	if a_what == NOTIFICATION_APPLICATION_PAUSED and not _ad_id.is_empty():
		_start_background_window()
	elif a_what == NOTIFICATION_APPLICATION_RESUMED and _background_measuring:
		_check_background.call_deferred()


func _build_ui() -> void:
	var __buttons := HFlowContainer.new()
	add_child(__buttons)
	_add_button(__buttons, "Load video ad", _request_ad)
	_add_button(__buttons, "Run scenario", _run_scenario)
	_add_button(__buttons, "Remove now", _remove_ad)
	_slot = Control.new()
	_slot.custom_minimum_size = Vector2(0, 330)
	_slot.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	add_child(_slot)
	_log = RichTextLabel.new()
	_log.scroll_following = true
	_log.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_log.custom_minimum_size = Vector2(0, 160)
	add_child(_log)


func _add_button(a_parent: Control, a_text: String, a_action: Callable) -> void:
	var __button := Button.new()
	__button.text = a_text
	__button.pressed.connect(a_action)
	a_parent.add_child(__button)


func _request_ad() -> void:
	if _plugin == null:
		_print("The AdmobPlugin singleton is missing, so run the probe on Android")
		return
	_remove_ad()
	var __request := _admob.create_native_ad_request()
	__request.set_ad_unit_id(ANDROID_NATIVE_VIDEO_AD_UNIT_ID)
	_awaiting_load = true
	_admob.load_native_ad(__request)
	_print("load_native_ad() requested")


func _on_native_ad_loaded(a_ad_info: AdInfo, _a_response_info: ResponseInfo) -> void:
	if not _awaiting_load:
		return
	_awaiting_load = false
	_ad_id = a_ad_info.get_ad_id()
	_t0_msec = Time.get_ticks_msec()
	_impressions = 0
	_admob.show_native_ad(_ad_id)
	_admob.attach_native_ad_to_control(_ad_id, _slot)


func _on_native_signal(a_name: String, a_ad_info: Variant) -> void:
	var __ad_id: String = a_ad_info.get_ad_id() if a_ad_info is AdInfo else ""
	if a_name == "native_ad_impression" and __ad_id == _ad_id:
		_impressions += 1
	_print("+%6d ms  %s  %s" % [Time.get_ticks_msec() - _t0_msec, a_name, __ad_id])


func _run_scenario() -> void:
	if _ad_id.is_empty():
		_print("Load a video ad first")
		return
	_print("--- SCENARIO START ---")
	if await _time_to_playback(10.0) < 0.0:
		_print("The video did not start within 10 s")
		return
	_plugin.debug_native_video_pause(_ad_id)
	var __pause_delta := await _measure_window(PAUSE_WINDOW_SEC)
	_print(
		(
			"pause() while visible: advanced %.3f s in %.1f s -> took effect: %s"
			% [__pause_delta, PAUSE_WINDOW_SEC, __pause_delta < TARGET_SEC]
		)
	)
	_plugin.debug_native_video_play(_ad_id)
	_admob.hide_native_ad(_ad_id)
	_report_window("hide_native_ad()", await _measure_window(WINDOW_SEC), WINDOW_SEC)
	_admob.show_native_ad(_ad_id)
	await _report_resume("show_native_ad()")
	_slot.visible = false
	_report_window("Control hidden", await _measure_window(WINDOW_SEC), WINDOW_SEC)
	_slot.visible = true
	await _report_resume("Control shown")
	_admob.hide_native_ad(_ad_id)
	_slot.visible = false
	await get_tree().create_timer(SETTLE_SEC).timeout
	_slot.visible = true
	_report_window("Hidden, Control toggled", await _measure_window(WINDOW_SEC), WINDOW_SEC)
	_admob.show_native_ad(_ad_id)
	await _report_resume("Shown again")
	_print("Impressions: %d" % _impressions)
	_print("--- SCENARIO END ---")


func _remove_ad() -> void:
	if _ad_id.is_empty():
		return
	_print("remove_native_ad() at position %.2f s" % _position())
	_admob.remove_native_ad(_ad_id)
	_ad_id = ""
	_background_measuring = false


func _check_background() -> void:
	_background_measuring = false
	var __away_sec := (Time.get_ticks_msec() - _background_t0_msec) / 1000.0
	var __start: int = _plugin.debug_native_video_background_position_ms(_ad_id, false)
	var __end: int = _plugin.debug_native_video_background_position_ms(_ad_id, true)
	_report_background(__start, __end, __away_sec)
	await _report_resume("Back from background")


func _time_to_playback(a_timeout_sec: float) -> float:
	var __start_msec := Time.get_ticks_msec()
	var __lowest := INF
	while Time.get_ticks_msec() - __start_msec < int(a_timeout_sec * 1000.0):
		await get_tree().process_frame
		var __position := _position()
		if __position < 0.0:
			continue
		__lowest = minf(__lowest, __position)
		if __position - __lowest > PLAYING_STEP_SEC:
			return (Time.get_ticks_msec() - __start_msec) / 1000.0
	return -1.0


func _measure_window(a_window_sec: float) -> float:
	await get_tree().create_timer(SETTLE_SEC).timeout
	var __start := _position()
	await get_tree().create_timer(a_window_sec).timeout
	return _position() - __start


func _report_window(a_label: String, a_delta: float, a_window_sec: float) -> void:
	var __verdict := _verdict(a_delta < TARGET_SEC)
	_print(
		"%s: advanced %.3f s in %.1f s (limit < %.1f s) -> %s" % [a_label, a_delta, a_window_sec, TARGET_SEC, __verdict]
	)


func _report_resume(a_label: String) -> void:
	var __before := _position()
	var __seconds := await _time_to_playback(RESUME_SEC * 2.0)
	var __verdict := _verdict(__seconds >= 0.0 and __seconds <= RESUME_SEC)
	var __when := "after %.2f s" % __seconds if __seconds >= 0.0 else "not within %.1f s" % (RESUME_SEC * 2.0)
	_print(
		(
			"%s: plays again %s (limit %.1f s), position %.2f -> %.2f s -> %s"
			% [a_label, __when, RESUME_SEC, __before, _position(), __verdict]
		)
	)


func _verdict(a_pass: bool) -> String:
	return "PASS" if a_pass else "FAIL"


func _position() -> float:
	if _plugin == null or _ad_id.is_empty():
		return -1.0
	var __msec: int = _plugin.debug_native_video_position_ms(_ad_id)
	return __msec / 1000.0 if __msec >= 0 else -1.0


func _print(a_text: String) -> void:
	print("[VideoProbe] ", a_text)
	_log.append_text(a_text + "\n")


func _report_background(a_start_msec: int, a_end_msec: int, a_away_sec: float) -> void:
	if a_start_msec < 0 or a_end_msec < 0:
		var __needed_sec := SETTLE_SEC + WINDOW_SEC
		_print(
			"Background: away %.1f s, the window needs more than %.1f s -> not measured" % [a_away_sec, __needed_sec]
		)
		return
	_report_window("Background", (a_end_msec - a_start_msec) / 1000.0, WINDOW_SEC)
