//
// © 2026-present https://github.com/cengiz-pz
//

package org.godotengine.plugin.admob;

import java.util.EnumSet;

/**
 * The video lifecycle of one native ad (#91). Hide reasons and the SDK's playing state go in, and the stop
 * and resume actions come out. It has no SDK or view dependencies, so every transition is unit-testable.
 */
final class NativeVideoLifecycle {
	/** Why an ad is hidden. INITIAL means loaded, but not yet shown by the game. */
	enum Reason {
		INITIAL, API, CONTROL, BACKGROUND
	}

	private final Runnable stop;
	private final Runnable resume;
	private boolean playing;
	private boolean stoppedByPlugin;
	private final EnumSet<Reason> hidden = EnumSet.of(Reason.INITIAL);

	NativeVideoLifecycle(Runnable stop, Runnable resume) {
		this.stop = stop;
		this.resume = resume;
	}

	boolean isVisible() {
		return hidden.isEmpty();
	}

	void onPlaying(boolean nowPlaying) {
		playing = nowPlaying;
		update();
	}

	void setHidden(Reason reason, boolean isHidden) {
		if (isHidden) {
			hidden.add(reason);
		} else {
			hidden.remove(reason);
			if (reason != Reason.BACKGROUND) {
				hidden.remove(Reason.INITIAL);
			}
		}
		update();
	}

	private void update() {
		if (playing && !isVisible()) {
			playing = false;
			stoppedByPlugin = true;
			stop.run();
		} else if (stoppedByPlugin && isVisible()) {
			stoppedByPlugin = false;
			resume.run();
		}
	}
}
