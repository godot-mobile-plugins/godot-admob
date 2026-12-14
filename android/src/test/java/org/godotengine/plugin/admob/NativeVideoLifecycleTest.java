//
// © 2026-present https://github.com/cengiz-pz
//

package org.godotengine.plugin.admob;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.godotengine.plugin.admob.NativeVideoLifecycle.Reason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * One case per transition of {@link NativeVideoLifecycle}. The stop and resume actions are recorded instead
 * of touching views, so each expectation reads as the actions the plugin takes, in order.
 */
public class NativeVideoLifecycleTest {

	private final List<String> actions = new ArrayList<>();
	private NativeVideoLifecycle lifecycle;

	@BeforeEach
	public void setUp() {
		lifecycle = new NativeVideoLifecycle(() -> actions.add("stop"), () -> actions.add("resume"));
	}

	/** The game shows the ad, and its video starts playing. */
	private void showAndPlay() {
		lifecycle.setHidden(Reason.API, false);
		lifecycle.onPlaying(true);
	}

	private void assertActions(String expected) {
		assertEquals(expected, String.join(" ", actions));
	}

	@Test
	public void hide_stopsAPlayingVideo_andShow_resumesIt() {
		showAndPlay();
		lifecycle.setHidden(Reason.API, true);
		lifecycle.setHidden(Reason.API, false);
		assertActions("stop resume");
	}

	@Test
	public void clearingOneReason_neverResumes_whileAnotherRemains() {
		showAndPlay();
		lifecycle.setHidden(Reason.API, true);
		lifecycle.setHidden(Reason.CONTROL, true);
		lifecycle.setHidden(Reason.API, false);
		assertActions("stop");
		lifecycle.setHidden(Reason.CONTROL, false);
		assertActions("stop resume");
	}

	@Test
	public void aVideoThePlayerPaused_isNeverResumed() {
		showAndPlay();
		lifecycle.onPlaying(false);
		lifecycle.setHidden(Reason.API, true);
		lifecycle.setHidden(Reason.API, false);
		assertActions("");
	}

	@Test
	public void aVideoThatEnded_isNeverResumed() {
		showAndPlay();
		lifecycle.onPlaying(false);
		lifecycle.setHidden(Reason.CONTROL, true);
		lifecycle.setHidden(Reason.BACKGROUND, true);
		lifecycle.setHidden(Reason.BACKGROUND, false);
		lifecycle.setHidden(Reason.CONTROL, false);
		assertActions("");
	}

	@Test
	public void theBackground_neverRevealsAnAdTheGameNeverShowed() {
		lifecycle.onPlaying(true);
		lifecycle.setHidden(Reason.BACKGROUND, true);
		lifecycle.setHidden(Reason.BACKGROUND, false);
		assertActions("stop");
	}

	@Test
	public void playbackBeforeTheFirstShow_isStopped_andResumedOnShow() {
		lifecycle.onPlaying(true);
		lifecycle.setHidden(Reason.API, false);
		assertActions("stop resume");
	}

	@Test
	public void background_stopsTheVideo_andForeground_resumesIt() {
		showAndPlay();
		lifecycle.setHidden(Reason.BACKGROUND, true);
		lifecycle.setHidden(Reason.BACKGROUND, false);
		assertActions("stop resume");
	}

	@Test
	public void aGamesHide_survivesTheLayoutSync() {
		showAndPlay();
		lifecycle.setHidden(Reason.API, true);
		lifecycle.setHidden(Reason.CONTROL, false);
		lifecycle.setHidden(Reason.CONTROL, false);
		assertActions("stop");
	}

	@Test
	public void theSdkPauseAfterAStop_isNotMistakenForThePlayersPause() {
		lifecycle = new NativeVideoLifecycle(() -> {
			actions.add("stop");
			lifecycle.onPlaying(false);
		}, () -> actions.add("resume"));
		showAndPlay();
		lifecycle.setHidden(Reason.API, true);
		lifecycle.setHidden(Reason.API, false);
		assertActions("stop resume");
	}
}
