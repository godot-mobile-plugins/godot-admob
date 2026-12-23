//
// © 2026-present https://github.com/cengiz-pz
//

package org.godotengine.plugin.admob;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import org.godotengine.godot.Godot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests for {@link FullScreenWindowState}.
 *
 * <p>The {@link Window} and {@link Godot} instances are Mockito mocks, and the static
 * {@link WindowCompat} calls are intercepted, so no real window is changed. The tests check that
 * the window flags changed while an interstitial ad is displayed are put back afterwards, and that
 * Godot is asked to re-apply its own edge-to-edge and immersive mode settings.
 */
@ExtendWith(MockitoExtension.class)
public class FullScreenWindowStateTest {

	private Window window;
	private WindowManager.LayoutParams layoutParams;
	private WindowInsetsControllerCompat controller;
	private Godot godot;
	private MockedStatic<WindowCompat> windowCompat;

	@BeforeEach
	void setUp() {
		window = mock(Window.class);
		layoutParams = new WindowManager.LayoutParams();
		lenient().when(window.getAttributes()).thenReturn(layoutParams);
		lenient().when(window.getDecorView()).thenReturn(mock(View.class));

		controller = mock(WindowInsetsControllerCompat.class);
		windowCompat = mockStatic(WindowCompat.class);
		windowCompat.when(() -> WindowCompat.getInsetsController(any(Window.class), any(View.class)))
				.thenReturn(controller);

		godot = mock(Godot.class);
	}

	@AfterEach
	void tearDown() {
		windowCompat.close();
	}

	// -- apply -----------------------------------------------------------------

	@Test
	void apply_setsLayoutNoLimitsAndHidesSystemBars() {
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);

		assertTrue(state.isApplied());
		verify(window).setFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
				WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
		windowCompat.verify(() -> WindowCompat.setDecorFitsSystemWindows(window, false));
		verify(controller).hide(WindowInsetsCompat.Type.systemBars());
		verify(controller).setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
	}

	// -- restore ---------------------------------------------------------------

	@Test
	void restore_withoutApply_changesNothing() {
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.restore(window);

		assertFalse(state.isApplied());
		verifyNoInteractions(window, godot, controller);
	}

	@Test
	void restore_afterApply_clearsLayoutNoLimitsThatWasNotSetBefore() {
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);
		state.restore(window);

		assertFalse(state.isApplied());
		verify(window).clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
	}

	@Test
	void restore_afterApply_keepsLayoutNoLimitsThatWasAlreadySet() {
		layoutParams.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);
		state.restore(window);

		verify(window, never()).clearFlags(anyInt());
	}

	@Test
	void restore_afterApplyingTwice_restoresTheStateFromBeforeTheFirstApply() {
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);
		// The window now has the flag set by the first apply()
		layoutParams.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
		state.apply(window);
		state.restore(window);

		verify(window).clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
	}

	@Test
	void restore_reappliesGodotEdgeToEdgeAndImmersiveSettings() {
		when(godot.isInEdgeToEdgeMode()).thenReturn(false);
		when(godot.isInImmersiveMode()).thenReturn(false);
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);
		state.restore(window);

		verify(godot).enableEdgeToEdge(false, true);
		verify(godot).enableImmersiveMode(false, true);
	}

	@Test
	void restore_keepsGodotImmersiveModeWhenTheProjectUsesIt() {
		when(godot.isInEdgeToEdgeMode()).thenReturn(true);
		when(godot.isInImmersiveMode()).thenReturn(true);
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);
		state.restore(window);

		verify(godot).enableEdgeToEdge(true, true);
		verify(godot).enableImmersiveMode(true, true);
	}

	@Test
	void restore_withoutGodot_showsSystemBarsAgain() {
		FullScreenWindowState state = new FullScreenWindowState(null);

		state.apply(window);
		state.restore(window);

		windowCompat.verify(() -> WindowCompat.setDecorFitsSystemWindows(window, true));
		verify(controller).show(WindowInsetsCompat.Type.systemBars());
	}

	@Test
	void restore_calledTwice_restoresOnlyOnce() {
		FullScreenWindowState state = new FullScreenWindowState(godot);

		state.apply(window);
		state.restore(window);
		state.restore(window);

		verify(window).clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
		verify(godot).enableEdgeToEdge(anyBoolean(), anyBoolean());
		verify(godot).enableImmersiveMode(anyBoolean(), anyBoolean());
	}
}
