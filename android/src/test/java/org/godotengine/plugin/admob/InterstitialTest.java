//
// © 2026-present https://github.com/cengiz-pz
//

package org.godotengine.plugin.admob;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.content.Context;
import android.view.Window;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.ResponseInfo;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import org.godotengine.godot.Godot;
import org.godotengine.plugin.admob.model.AdmobAdInfo;
import org.godotengine.plugin.admob.model.LoadAdRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests the load and dismiss life cycle of {@link Interstitial}.
 *
 * <p>The static {@link InterstitialAd#load} call is intercepted to capture the load callback, and
 * {@link Activity#runOnUiThread} runs its action immediately. {@link FullScreenWindowState} is
 * replaced with a mock to check that the window is restored when the ad is no longer displayed.
 */
@ExtendWith(MockitoExtension.class)
public class InterstitialTest {

	private static final String AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712";

	private Activity activity;
	private Window window;
	private InterstitialListener listener;
	private AdmobAdInfo adInfo;
	private InterstitialAd interstitialAd;

	private MockedStatic<InterstitialAd> interstitialAdStatic;
	private MockedConstruction<FullScreenWindowState> windowStateConstruction;

	@BeforeEach
	void setUp() {
		activity = mock(Activity.class);
		window = mock(Window.class);
		lenient().when(activity.getWindow()).thenReturn(window);
		doAnswer(invocation -> {
			((Runnable) invocation.getArgument(0)).run();
			return null;
		}).when(activity).runOnUiThread(any(Runnable.class));

		LoadAdRequest loadAdRequest = mock(LoadAdRequest.class);
		when(loadAdRequest.getAdUnitId()).thenReturn(AD_UNIT_ID);
		when(loadAdRequest.createAdRequest()).thenReturn(mock(AdRequest.class));

		adInfo = mock(AdmobAdInfo.class);
		when(adInfo.getAdId()).thenReturn(AD_UNIT_ID + "-1");
		when(adInfo.getLoadAdRequest()).thenReturn(loadAdRequest);

		listener = mock(InterstitialListener.class);

		interstitialAd = mock(InterstitialAd.class);
		lenient().when(interstitialAd.getResponseInfo()).thenReturn(mock(ResponseInfo.class));

		interstitialAdStatic = mockStatic(InterstitialAd.class);
		windowStateConstruction = mockConstruction(FullScreenWindowState.class);
	}

	@AfterEach
	void tearDown() {
		windowStateConstruction.close();
		interstitialAdStatic.close();
	}

	// -- helpers ---------------------------------------------------------------

	/** Creates an interstitial, loads it and completes the load with {@link #interstitialAd}. */
	private Interstitial loadInterstitial() {
		Interstitial interstitial = new Interstitial(adInfo, activity, mock(Godot.class), listener);
		interstitial.load();

		ArgumentCaptor<InterstitialAdLoadCallback> loadCallback =
				ArgumentCaptor.forClass(InterstitialAdLoadCallback.class);
		interstitialAdStatic.verify(() -> InterstitialAd.load(any(Context.class), eq(AD_UNIT_ID),
				any(AdRequest.class), loadCallback.capture()));
		loadCallback.getValue().onAdLoaded(interstitialAd);

		return interstitial;
	}

	/** Returns the full-screen content callback that the interstitial set on the loaded ad. */
	private FullScreenContentCallback contentCallback() {
		ArgumentCaptor<FullScreenContentCallback> captor = ArgumentCaptor.forClass(FullScreenContentCallback.class);
		verify(interstitialAd).setFullScreenContentCallback(captor.capture());
		return captor.getValue();
	}

	private FullScreenWindowState windowState() {
		return windowStateConstruction.constructed().get(0);
	}

	// -- load ------------------------------------------------------------------

	@Test
	void load_emitsLoaded() {
		loadInterstitial();

		verify(listener).onInterstitialLoaded(eq(adInfo), any(ResponseInfo.class));
		verify(listener, never()).onInterstitialReloaded(any(), any());
	}

	// -- dismiss ---------------------------------------------------------------

	@Test
	void dismiss_emitsClosed() {
		loadInterstitial();

		contentCallback().onAdDismissedFullScreenContent();

		verify(listener).onInterstitialClosed(adInfo);
	}

	@Test
	void dismiss_doesNotLoadAnotherAd() {
		loadInterstitial();

		contentCallback().onAdDismissedFullScreenContent();

		interstitialAdStatic.verify(() -> InterstitialAd.load(any(Context.class), anyString(),
				any(AdRequest.class), any(InterstitialAdLoadCallback.class)), times(1));
		verify(listener, never()).onInterstitialReloaded(any(), any());
	}

	@Test
	void dismiss_restoresWindow() {
		loadInterstitial();

		contentCallback().onAdDismissedFullScreenContent();

		verify(windowState()).restore(window);
	}

	@Test
	void dismiss_releasesTheAd() {
		Interstitial interstitial = loadInterstitial();
		contentCallback().onAdDismissedFullScreenContent();

		interstitial.show();

		verify(interstitialAd, never()).show(any(Activity.class));
		verify(windowState(), never()).apply(any(Window.class));
	}

	// -- failed to show --------------------------------------------------------

	@Test
	void failedToShow_emitsFailedToShowAndRestoresWindow() {
		loadInterstitial();
		AdError adError = mock(AdError.class);

		contentCallback().onAdFailedToShowFullScreenContent(adError);

		verify(listener).onInterstitialFailedToShow(adInfo, adError);
		verify(windowState()).restore(window);
	}

	// -- show ------------------------------------------------------------------

	@Test
	void show_appliesFullScreenWindowState() {
		Interstitial interstitial = loadInterstitial();

		interstitial.show();

		verify(windowState()).apply(window);
	}
}
