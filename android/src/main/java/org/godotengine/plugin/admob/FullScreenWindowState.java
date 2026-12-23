//
// © 2024-present https://github.com/cengiz-pz
//

package org.godotengine.plugin.admob;

import android.os.Build;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import org.godotengine.godot.Godot;

/**
 * Applies the full-screen window layout used while an interstitial ad is displayed, and restores
 * the Godot activity's window afterwards.
 *
 * <p>{@link #apply(Window)} saves the window state that it changes before changing it.
 * {@link #restore(Window)} puts the saved state back, then asks Godot to re-apply its own
 * edge-to-edge and immersive mode settings, so that the game's window looks the same after the ad
 * as it did before.
 */
class FullScreenWindowState {
	@Nullable
	private final Godot godot;

	private boolean applied = false;
	private boolean hadLayoutNoLimits;
	private int savedCutoutMode;

	FullScreenWindowState(@Nullable Godot godot) {
		this.godot = godot;
	}

	/**
	 * Whether {@link #apply(Window)} has changed the window since the last {@link #restore(Window)}.
	 */
	boolean isApplied() {
		return applied;
	}

	/**
	 * Lays the window out without limits, lets it draw into the display cutout, and hides the
	 * system bars. Must be called from the UI thread.
	 */
	void apply(@NonNull Window window) {
		if (!applied) {
			// Save the original state only once, so that a second apply() before restore() doesn't
			// save the full-screen state as the original
			WindowManager.LayoutParams layoutParams = window.getAttributes();
			hadLayoutNoLimits = layoutParams != null
					&& (layoutParams.flags & WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS) != 0;
			if (layoutParams != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
				savedCutoutMode = layoutParams.layoutInDisplayCutoutMode;
			}
			applied = true;
		}

		// Layout No Limits prevents the system from forcing the window within safe areas (cutouts/bars)
		window.setFlags(
				WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
				WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
		);

		// Handle Display Cutout (API 28+) - explicitly allow drawing into the cutout area.
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			WindowManager.LayoutParams layoutParams = window.getAttributes();
			layoutParams.layoutInDisplayCutoutMode =
					WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
			window.setAttributes(layoutParams);
		}

		// Use WindowCompat for Immersive Mode (API agnostic)
		WindowCompat.setDecorFitsSystemWindows(window, false);
		WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
		if (controller != null) {
			// Hide system bars (status bar and navigation bar)
			controller.hide(WindowInsetsCompat.Type.systemBars());
			// Allow swipe to temporarily show bars
			controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
		}
	}

	/**
	 * Restores the window state saved by {@link #apply(Window)}. Does nothing if the window wasn't
	 * changed. Must be called from the UI thread.
	 */
	void restore(@NonNull Window window) {
		if (!applied) {
			return;
		}
		applied = false;

		if (!hadLayoutNoLimits) {
			window.clearFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
		}

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			WindowManager.LayoutParams layoutParams = window.getAttributes();
			if (layoutParams != null) {
				layoutParams.layoutInDisplayCutoutMode = savedCutoutMode;
				window.setAttributes(layoutParams);
			}
		}

		if (godot != null) {
			// Godot keeps track of the edge-to-edge and immersive mode settings from the project
			// settings (or as changed at runtime). Re-apply them, overriding the changes made in apply().
			godot.enableEdgeToEdge(godot.isInEdgeToEdgeMode(), true);
			godot.enableImmersiveMode(godot.isInImmersiveMode(), true);
		} else {
			WindowCompat.setDecorFitsSystemWindows(window, true);
			WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
			if (controller != null) {
				controller.show(WindowInsetsCompat.Type.systemBars());
			}
		}
	}
}
