package org.godotengine.plugin.admob;

import android.app.Activity;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MediaContent;
import com.google.android.gms.ads.ResponseInfo;
import com.google.android.gms.ads.VideoController;
import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdOptions;
import com.google.android.gms.ads.nativead.NativeAdView;

import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.godotengine.plugin.admob.NativeVideoLifecycle.Reason;
import org.godotengine.plugin.admob.model.AdmobAdInfo;
import org.godotengine.plugin.admob.model.LoadAdRequest;

interface NativeListener {
	void onAdLoaded(AdmobAdInfo adInfo, ResponseInfo responseInfo);

	void onAdFailedToLoad(AdmobAdInfo adInfo, LoadAdError error);

	void onAdImpression(AdmobAdInfo adInfo);

	void onAdClicked(AdmobAdInfo adInfo);

	void onAdOpened(AdmobAdInfo adInfo);

	void onAdClosed(AdmobAdInfo adInfo);

	void onAdSwipeGestureClicked(AdmobAdInfo adInfo);

	void onAdSizeMeasured(AdmobAdInfo adInfo);
}


public class Native {
	private static final String CLASS_NAME = Native.class.getSimpleName();
	private static final String LOG_TAG = "godot::" + AdmobPlugin.CLASS_NAME + "::" + CLASS_NAME;

	private final Activity activity;
	private final FrameLayout layout;
	private final NativeListener nativeListener;

	private final AdmobAdInfo adInfo;
	private final LoadAdRequest loadRequest;
	private final String adId;

	private NativeAd nativeAd;
	private NativeAdView adView;
	private FrameLayout.LayoutParams adParams;

	private FrameLayout container;
	private FrameLayout.LayoutParams layoutParams;

	private int lastX = -1;
	private int lastY = -1;
	private int lastW = -1;
	private int lastH = -1;
	private boolean lastVisible = true;

	private final NativeVideoLifecycle lifecycle = new NativeVideoLifecycle(this::stopVideo, this::resumeVideo);


	Native(AdmobAdInfo adInfo, Activity activity, FrameLayout layout, NativeListener listener) {
		this.adInfo = adInfo;
		this.adId = adInfo.getAdId();
		this.loadRequest = adInfo.getLoadAdRequest();

		this.activity = activity;
		this.layout = layout;
		this.nativeListener = listener;

		this.nativeAd = null;
		this.adView = null;
		this.adParams = null;
	}

	void load() {
		activity.runOnUiThread(() -> {
			// Build NativeAdOptions from whatever the caller included in the request dictionary.
			// createNativeAdOptions() only calls setter methods for keys that were explicitly set,
			// so all unset options remain at their SDK defaults.
			NativeAdOptions nativeAdOptions = loadRequest.createNativeAdOptions();

			if (loadRequest.isNativeValidatorDisabled()) {
				// The GMS Ads SDK does not expose a public API to disable the native ad validator.
				// This flag is recorded here for forward-compatibility; if Google adds a public
				// API it can be wired in by calling the appropriate builder method above.
				Log.d(LOG_TAG, "load(): native_disable_validator is set "
						+ "(no public SDK API available — flag recorded for future use)");
			}

			AdLoader adLoader = new AdLoader.Builder(activity, loadRequest.getAdUnitId())
					.forNativeAd(ad -> {
						nativeAd = ad;
						createView();
						nativeListener.onAdLoaded(adInfo, ad.getResponseInfo());
					})
					.withNativeAdOptions(nativeAdOptions)
					.withAdListener(new AdListener() {
						@Override
						public void onAdFailedToLoad(@NonNull LoadAdError error) {
							nativeListener.onAdFailedToLoad(adInfo, error);
						}

						@Override
						public void onAdImpression() {
							nativeListener.onAdImpression(adInfo);
						}

						@Override
						public void onAdClicked() {
							nativeListener.onAdClicked(adInfo);
						}

						@Override
						public void onAdSwipeGestureClicked() {
							nativeListener.onAdSwipeGestureClicked(adInfo);
						}

						@Override
						public void onAdOpened() {
							nativeListener.onAdOpened(adInfo);
						}

						@Override
						public void onAdClosed() {
							nativeListener.onAdClosed(adInfo);
						}
					})
					.build();

			adLoader.loadAd(loadRequest.createAdRequest());
		});
	}

	private void createView() {
		if (container != null) {
			return;
		}
		LayoutInflater inflater = LayoutInflater.from(activity);
		adView = (NativeAdView) inflater.inflate(R.layout.native_ad, layout, false);
		bindNativeAd(adView, nativeAd);
		registerVideoCallbacks();

		container = new FrameLayout(activity);

		layoutParams = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
			FrameLayout.LayoutParams.WRAP_CONTENT);
		container.setLayoutParams(layoutParams);
		container.addView(adView);
		container.setVisibility(View.GONE);

		layout.addView(container);

		// debug overlay just for testing...
		container.setBackgroundColor(0x33FF0000);
		adView.setBackgroundColor(0x3300FF00);

		adView.post(() -> {
			DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
			float density = metrics.density;
			int widthDp = Math.round(adView.getMeasuredWidth() / density);
			int heightDp = Math.round(adView.getMeasuredHeight() / density);
			adInfo.setMeasuredWidth(widthDp);
			adInfo.setMeasuredHeight(heightDp);
			nativeListener.onAdSizeMeasured(adInfo);
		});
	}

	void show() {
		if (container == null) {
			return;
		}
		if (nativeAd == null) {
			Log.w(LOG_TAG, "show(): native ad not loaded.");
			return;
		}
		activity.runOnUiThread(() -> {
			setHidden(Reason.API, false);
		});
	}

	public void hide() {
		if (container == null) {
			return;
		}
		activity.runOnUiThread(() -> setHidden(Reason.API, true));
	}

	/** Updates the lifecycle model, then shows the container only while the model says the ad is visible. */
	void setHidden(Reason reason, boolean hidden) {
		lifecycle.setHidden(reason, hidden);
		if (container != null) {
			container.setVisibility(lifecycle.isVisible() ? View.VISIBLE : View.GONE);
		}
	}

	public void remove() {
		activity.runOnUiThread(() -> {
			if (container != null) {
				layout.removeView(container);
				container = null;
			}
			adView = null;
			if (nativeAd != null) {
				nativeAd.destroy();
				nativeAd = null;
			}
		});
	}

	/**
	 * Binds all available native ad assets to the view hierarchy and applies per-request
	 * display options such as the image scale type.
	 *
	 * <p>The image scale type is applied to both the icon {@link ImageView} and — where the
	 * SDK exposes a suitable setter — the {@link MediaView}.  If the caller did not set a scale
	 * type the Android view defaults ({@code FIT_CENTER}) are left in place.
	 */
	private void bindNativeAd(NativeAdView adView, NativeAd ad) {
		TextView headline = adView.findViewById(R.id.ad_headline);
		MediaView media = adView.findViewById(R.id.ad_media);
		Button cta = adView.findViewById(R.id.ad_call_to_action);
		ImageView icon = adView.findViewById(R.id.ad_app_icon);

		headline.setText(ad.getHeadline());
		adView.setHeadlineView(headline);

		if (ad.getMediaContent() != null) {
			media.setMediaContent(ad.getMediaContent());
			adView.setMediaView(media);
		}

		if (ad.getCallToAction() != null) {
			cta.setText(ad.getCallToAction());
			adView.setCallToActionView(cta);
		}

		if (ad.getIcon() != null) {
			icon.setImageDrawable(ad.getIcon().getDrawable());
			adView.setIconView(icon);
		}

		// Apply caller-specified image scale type to the icon ImageView.
		// This must be called after the drawable is set so the view measures correctly.
		if (loadRequest.hasNativeImageScaleType()) {
			ImageView.ScaleType scaleType = loadRequest.getNativeImageScaleType();
			icon.setScaleType(scaleType);
			Log.d(LOG_TAG, "bindNativeAd(): applying image scale type " + scaleType.name()
					+ " to icon view");
		}

		adView.setNativeAd(ad);
	}

	public void updateLayout(int xPx, int yPx, int widthPx, int heightPx, boolean visible) {
		if (container == null || layoutParams == null) {
			return;
		}
		container.setPadding(0, 0, 0, 0);
		adView.setPadding(0, 0, 0, 0);

		if (xPx == lastX && yPx == lastY && widthPx == lastW && heightPx == lastH && visible == lastVisible) {
			return;
		}

		lastX = xPx;
		lastY = yPx;
		lastW = widthPx;
		lastH = heightPx;
		lastVisible = visible;

		activity.runOnUiThread(() -> {
			layoutParams.leftMargin = xPx;
			layoutParams.topMargin = yPx;
			layoutParams.width = widthPx > 0 ? widthPx : FrameLayout.LayoutParams.WRAP_CONTENT;
			layoutParams.height = heightPx > 0 ? heightPx : FrameLayout.LayoutParams.WRAP_CONTENT;
			setHidden(Reason.CONTROL, !visible);
			layout.updateViewLayout(container, layoutParams);
		});
	}

	/** Measurement only: the SDK's playback position in milliseconds, read on the UI thread, or -1. */
	int debugPositionMs() {
		FutureTask<Integer> read = new FutureTask<>(() -> {
			MediaContent content = nativeAd == null ? null : nativeAd.getMediaContent();
			return content == null ? -1 : Math.round(content.getCurrentTime() * 1000);
		});
		activity.runOnUiThread(read);
		try {
			return read.get(200, TimeUnit.MILLISECONDS);
		} catch (Exception e) {
			return -1;
		}
	}

	/** Measurement only: calls VideoController.play() or pause() the way a game would. */
	void debugControl(boolean play) {
		activity.runOnUiThread(() -> {
			VideoController controller = videoController();
			if (controller == null) {
				return;
			}
			Log.d(LOG_TAG, String.format("%s: VideoController.%s(), custom controls enabled: %b", adId,
					play ? "play" : "pause", controller.isCustomControlsEnabled()));
			if (play) {
				controller.play();
			} else {
				controller.pause();
			}
		});
	}

	private VideoController videoController() {
		MediaContent content = nativeAd == null ? null : nativeAd.getMediaContent();
		return content == null ? null : content.getVideoController();
	}

	/** Measurement only: logs every raw SDK video callback. Logcat adds the timestamp. */
	private void registerVideoCallbacks() {
		VideoController controller = videoController();
		if (controller == null) {
			return;
		}
		controller.setVideoLifecycleCallbacks(new VideoController.VideoLifecycleCallbacks() {
			@Override
			public void onVideoStart() {
				logVideoCallback("onVideoStart");
				lifecycle.onPlaying(true);
			}

			@Override
			public void onVideoPlay() {
				logVideoCallback("onVideoPlay");
				lifecycle.onPlaying(true);
			}

			@Override
			public void onVideoPause() {
				logVideoCallback("onVideoPause");
				lifecycle.onPlaying(false);
			}

			@Override
			public void onVideoEnd() {
				logVideoCallback("onVideoEnd");
				lifecycle.onPlaying(false);
			}

			@Override
			public void onVideoMute(boolean muted) {
				logVideoCallback("onVideoMute(" + muted + ")");
			}
		});
	}

	private void logVideoCallback(String callback) {
		Log.d(LOG_TAG, String.format("%s: SDK video callback %s on thread %s", adId, callback,
				Thread.currentThread().getName()));
	}

	private void stopVideo() {
		VideoController controller = videoController();
		if (controller.isCustomControlsEnabled()) {
			controller.pause();
		} else {
			container.removeView(adView);
		}
	}

	private void resumeVideo() {
		VideoController controller = videoController();
		if (controller.isCustomControlsEnabled()) {
			controller.play();
		} else {
			container.addView(adView);
		}
	}

	/** Measurement only: the background window's first and last playback positions in milliseconds, or -1. */
	private volatile int backgroundStartMs = -1;
	private volatile int backgroundEndMs = -1;
	private int backgroundWindow;

	/**
	 * Measurement only: reads the playback position settleMs after the app leaves and again windowMs later, on
	 * the UI thread, which keeps running while Godot is paused. A later window cancels an earlier one.
	 */
	void debugStartBackgroundWindow(int settleMs, int windowMs) {
		activity.runOnUiThread(() -> {
			int window = ++backgroundWindow;
			backgroundStartMs = -1;
			backgroundEndMs = -1;
			android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
			handler.postDelayed(() -> {
				if (window == backgroundWindow) {
					backgroundStartMs = positionMsOnUiThread();
				}
			}, settleMs);
			handler.postDelayed(() -> {
				if (window == backgroundWindow) {
					backgroundEndMs = positionMsOnUiThread();
				}
			}, settleMs + windowMs);
		});
	}

	/** Measurement only: the background window's last position if end is true, else its first, or -1. */
	int debugBackgroundPositionMs(boolean end) {
		return end ? backgroundEndMs : backgroundStartMs;
	}

	private int positionMsOnUiThread() {
		MediaContent content = nativeAd == null ? null : nativeAd.getMediaContent();
		return content == null ? -1 : Math.round(content.getCurrentTime() * 1000);
	}

}
