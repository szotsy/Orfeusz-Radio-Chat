/*
Rattlegram

Copyright 2022 Ahmet Inan <inan@aicodix.de>
*/

package com.aicodix.rattlegram;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.TextViewCompat;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.media.audiofx.NoiseSuppressor;
import android.media.audiofx.AutomaticGainControl;
import android.os.Build;
import android.os.Bundle;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.provider.OpenableColumns;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.text.util.Linkify;
import android.text.method.LinkMovementMethod;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.graphics.Color;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ImageView;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.CheckBox;
import android.widget.SeekBar;

import com.aicodix.rattlegram.databinding.ActivityMainBinding;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;
import java.util.Locale;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.Collections;
import java.util.UUID;
import android.view.MotionEvent;




public class MainActivity extends AppCompatActivity {
	private static final String OUTGOING_MARKER = "[[OR_OUT]]";
	private static final String DELIVERED_MARKER = "[[OR_DELIVERED]]";
	private static final String DATE_MARKER = "[[OR_DATE]]";
	private static final String LOCATION_MARKER = "[[OR_LOC:";
	private static final String QUALITY_MARKER = "[[OR_Q:";
	private static final String LOCATION_PAYLOAD_PREFIX = "ORLOC1|";
	private static final int LOCATION_PERMISSION_REQUEST = 42;
	private LocationManager locationManager;
	private LocationListener pendingLocationListener;
	private Runnable locationTimeout;
	private static final String SENDER_COLOR_PREFIX = "senderColor_";
	private static final int[] SENDER_PALETTE = {0xFFFFD600,0xFFFF8A00,0xFFFF3D3D,0xFF76FF03,0xFF00E5FF,0xFFFF00FF,0xFFFF6EC7,0xFF7C4DFF,0xFF00BFA5,0xFFC6FF00,0xFFFFAB00,0xFF40C4FF};
	private final Map<String,Integer> senderColors = new HashMap<>();
	private final Random colorRandom = new Random();
	private final Random pingRandom = new Random();
	private final Set<String> seenNetworkPings = new LinkedHashSet<>();
	private final Set<String> seenNetworkPongResponses = new LinkedHashSet<>();
	private final Map<String,Long> activeNetworkPings = new HashMap<>();
	private final Set<String> partners = new LinkedHashSet<>();
	private String activePrivatePartner;
	private String lastPrivatePartner;
	private final List<String> privateChatMessages = new ArrayList<>();
	private final List<String> privateDisplayMessages = new ArrayList<>();
	private final Map<String,String> privateDrafts = new HashMap<>();
	private MessageAdapter privateMessageAdapter;
	private LinearLayout privateHeader;
	private TextView privateHeaderTitle;
	private EditText privateChannelInput;
	private TextView privateBackHint;
	private ObjectAnimator privateBackHintAnimator;
	private static final int ARCHIVE_TREE_REQUEST = 731;
	private static final String ARCHIVE_NAME = "orfeusz_conversations.orc";
	private static final String ARCHIVE_URI_KEY = "or_archive_tree_uri";
	private boolean archiveRestoreAttempted;
	private int lastChatFirstVisible = -1;
	private int lastChatFirstTop = Integer.MIN_VALUE;
	private int upwardScrollGestures;
	private int gestureStartFirst = -1;
	private int gestureStartTop = Integer.MIN_VALUE;

	private ActivityMainBinding binding;
	private static final long RESEND_HINT_DELAY_MS = 30000L;
	private static final long DECODE_FAILED_HINT_DURATION_MS = 30L * 60L * 1000L;
	private ArrayAdapter<String> messages;
	private final Handler resendHintHandler = new Handler(Looper.getMainLooper());
	private final Runnable resendHintRunnable = () -> {
		if (messages != null) messages.notifyDataSetChanged();
		if (privateMessageAdapter != null) privateMessageAdapter.notifyDataSetChanged();
	};
	private void scheduleResendHint() {
		resendHintHandler.removeCallbacks(resendHintRunnable);
		voiceWarningHandler.removeCallbacks(hideVoiceWarning);
		resendHintHandler.postDelayed(resendHintRunnable, RESEND_HINT_DELAY_MS);
	}

	// Used to load the 'rattlegram' library on application startup.
	static {
		System.loadLibrary("rattlegram");
	}


	private class MessageAdapter extends ArrayAdapter<String> {
		private final List<String> alternateItems;
		MessageAdapter(Context context) { super(context, 0); alternateItems = null; }
		MessageAdapter(Context context, List<String> items) { super(context, 0); alternateItems = items; }
		@Override public int getCount() { return alternateItems == null ? super.getCount() : alternateItems.size(); }
		@Nullable @Override public String getItem(int position) { return alternateItems == null ? super.getItem(position) : alternateItems.get(position); }

		@NonNull
		@Override
		public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
			View row = convertView;
			if (row == null)
				row = getLayoutInflater().inflate(R.layout.message_bubble, parent, false);
				
			String item = getItem(position);
			if (item == null) item = "";
			String messageQuality = null;
			int qualityStart = item.indexOf(QUALITY_MARKER);
			if (qualityStart >= 0) {
				int qualityEnd = item.indexOf("]]", qualityStart);
				if (qualityEnd > qualityStart) {
					messageQuality = item.substring(qualityStart + QUALITY_MARKER.length(), qualityEnd);
					item = item.substring(0, qualityStart) + item.substring(qualityEnd + 2);
				}
			}
			TextView resendHint = row.findViewById(R.id.message_resend_hint);
			boolean isLatestRealMessage = true;
			int latestIndex = getCount() - 1;
			while (latestIndex >= 0) {
				String candidate = getItem(latestIndex);
				if (candidate == null || !candidate.startsWith(DATE_MARKER)) break;
				latestIndex--;
			}
			isLatestRealMessage = position == latestIndex;
			boolean decodingFailedItem = false;
			if (!item.startsWith(DATE_MARKER) && !item.startsWith(OUTGOING_MARKER)) {
				String[] failedLines = item.split("\\n", 2);
				String[] failedHeader = failedLines[0].split(" - ", 3);
				decodingFailedItem = failedHeader.length > 2
						&& failedHeader[2].equals(getString(R.string.decoding_failed));
			}
			boolean showResendHint = false;
			if (decodingFailedItem && isLatestRealMessage) {
				String[] failedLines = item.split("\\n", 2);
				String[] failedHeader = failedLines[0].split(" - ", 3);
				try {
					long failedAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(failedHeader[0]).getTime();
					showResendHint = System.currentTimeMillis() - failedAt < DECODE_FAILED_HINT_DURATION_MS;
				} catch (Exception ignored) { showResendHint = false; }
			}
			if (isLatestRealMessage && item.startsWith(OUTGOING_MARKER)) {
				String rawHint = item.substring(OUTGOING_MARKER.length());
				if (rawHint.startsWith(DELIVERED_MARKER)) rawHint = rawHint.substring(DELIVERED_MARKER.length());
				if (!rawHint.startsWith(LOCATION_MARKER)) {
					long sentAt = 0L;
					if (alternateItems == null) {
						sentAt = getPreferences(Context.MODE_PRIVATE).getLong("or_last_group_outgoing_at", 0L);
					} else if (!privateChatMessages.isEmpty()) {
						String[] privateParts = privateChatMessages.get(privateChatMessages.size() - 1).split("\\|", 6);
						if (privateParts.length > 5) try { sentAt = Long.parseLong(privateParts[5]); } catch (NumberFormatException ignored) { }
					}
					showResendHint = sentAt > 0L && System.currentTimeMillis() - sentAt >= RESEND_HINT_DELAY_MS;
				}
			}
			if (resendHint != null) {
				resendHint.setVisibility(showResendHint ? View.VISIBLE : View.GONE);
				if (showResendHint) {
					resendHint.setText(decodingFailedItem ? R.string.decode_failed_hint : R.string.resend_hint);
					Object tag = resendHint.getTag();
					if (!(tag instanceof ObjectAnimator)) {
						ObjectAnimator pulse = ObjectAnimator.ofFloat(resendHint, View.ALPHA, 0.45f, 1f);
						pulse.setDuration(850L); pulse.setRepeatMode(ValueAnimator.REVERSE); pulse.setRepeatCount(ValueAnimator.INFINITE);
						resendHint.setTag(pulse); pulse.start();
					} else if (!((ObjectAnimator) tag).isRunning()) ((ObjectAnimator) tag).start();
				} else {
					Object tag = resendHint.getTag();
					if (tag instanceof ObjectAnimator) ((ObjectAnimator) tag).cancel();
					resendHint.setAlpha(1f);
				}
			}
			if (item.startsWith(DATE_MARKER)) {
				TextView dateMeta = row.findViewById(R.id.message_meta);
				TextView dateText = row.findViewById(R.id.message_text);
				View dateBubble = row.findViewById(R.id.message_bubble);
				LinearLayout dateContainer = row.findViewById(R.id.message_row);
				TextView dateDelivery = row.findViewById(R.id.message_delivery);
				if (dateMeta != null) dateMeta.setVisibility(View.GONE);
				if (dateDelivery != null) dateDelivery.setVisibility(View.GONE);
				if (dateBubble != null) dateBubble.setBackgroundColor(Color.TRANSPARENT);
				dateContainer.setGravity(Gravity.CENTER);
				dateText.setText("━━━━━━━━━━━━━━━━━━━━\n" + item.substring(DATE_MARKER.length()));
				dateText.setTextColor(getColor(R.color.or_green));
				dateText.setTextSize(13); dateText.setTypeface(null, android.graphics.Typeface.BOLD);
				dateText.setGravity(Gravity.CENTER);
				return row;
			}
			boolean delivered = item.startsWith(OUTGOING_MARKER + DELIVERED_MARKER);
			if (delivered) item = item.substring((OUTGOING_MARKER + DELIVERED_MARKER).length());
			boolean outgoing = item.startsWith(OUTGOING_MARKER);
			if (outgoing) item = item.substring(OUTGOING_MARKER.length());
			boolean locationMessage = item.startsWith(LOCATION_MARKER);
			String gpsCoordinates = "";
			if (locationMessage) {
				int markerEnd = item.indexOf("]]");
				if (markerEnd >= 0) {
					gpsCoordinates = item.substring(LOCATION_MARKER.length(), markerEnd);
					item = item.substring(markerEnd + 2);
				}
			}
			String[] lines = item.split("\\n", 2);
			String[] fields = lines[0].split(" - ", 3);
			String timestamp = fields.length > 0 ? fields[0] : "";
			String sender = fields.length > 1 ? fields[1] : "";
			String info = fields.length > 2 ? fields[2] : "";
			if (info.endsWith(":")) info = info.substring(0, info.length() - 1);
			outgoing = outgoing || info.equals(getString(R.string.transmitted)) || info.equals(getString(R.string.sent_ping)) || info.equals(getString(R.string.availability_message, sender));
			String body = lines.length > 1 ? lines[1] : info;
			if (locationMessage) body = getString(outgoing ? R.string.location_sent : R.string.location_shared);
			if (info.equals(getString(R.string.sent_ping)) || info.equals(getString(R.string.preamble_ping)))
				body = getString(R.string.ping);
			boolean decodingFailed = info.equals(getString(R.string.decoding_failed));
			boolean gpsRequestNotice = info.contains(getString(R.string.gps_request_notice_match));

			TextView meta = row.findViewById(R.id.message_meta);
			LinearLayout gpsCard = row.findViewById(R.id.gps_card);
			TextView gpsSenderView = row.findViewById(R.id.gps_sender);
			TextView gpsCoordinatesView = row.findViewById(R.id.gps_coordinates);
			TextView gpsOpenMap = row.findViewById(R.id.gps_open_map);
			if (gpsCard != null) {
				gpsCard.setVisibility(locationMessage ? View.VISIBLE : View.GONE);
				if (locationMessage) {
					final String coordinatesForMap = gpsCoordinates;
					gpsSenderView.setText(sender);
					gpsCoordinatesView.setText(coordinatesForMap.replace(",", "\n"));
					gpsCard.setContentDescription("Helyzetjelentés GPS. Küldő: " + sender + ". Koordináták: " + coordinatesForMap + ". Érintsd meg a térkép megnyitásához.");
					gpsCard.setOnClickListener(v -> {
						try {
							Uri mapUri = Uri.parse("geo:" + coordinatesForMap + "?q=" + Uri.encode(coordinatesForMap));
							Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);
							startActivity(Intent.createChooser(mapIntent, "Helyzet megnyitása térképen"));
						} catch (android.content.ActivityNotFoundException e) {
							android.widget.Toast.makeText(MainActivity.this, "Nem található térképalkalmazás.", android.widget.Toast.LENGTH_LONG).show();
						}
					});
				} else {
					gpsCard.setOnClickListener(null);
				}
			}
			TextView delivery = row.findViewById(R.id.message_delivery);
			if (delivery != null) {
				delivery.setVisibility(delivered ? View.VISIBLE : View.GONE);
				delivery.setText("✓");
				delivery.setTextColor(Color.rgb(0, 220, 70));
			}
			TextView text = row.findViewById(R.id.message_text);
			View bubble = row.findViewById(R.id.message_bubble);
			LinearLayout container = row.findViewById(R.id.message_row);
			// Give message bubbles enough horizontal room for natural 5-7 word lines.
			// Keep a small adaptive minimum so short messages do not stretch across the screen.
			float density = getResources().getDisplayMetrics().density;
			int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
			// TextView width values are pixels. This keeps lines near 5-7 words
			// on phones and caps the bubble width on larger tablets.
			int maxBubbleWidth = Math.min((int) (420f * density), (int) (screenWidthPx * 0.70f));
			meta.setMaxWidth(maxBubbleWidth);
			text.setMaxWidth(maxBubbleWidth);
			String clock = timestamp.length() >= 16 ? timestamp.substring(11, 16) : "";
			if (gpsSenderView != null && locationMessage) gpsSenderView.setText(sender + (clock.isEmpty() ? "" : "  •  " + clock));
			String metaText = locationMessage ? (sender + "  •  " + clock) :
				(outgoing ? clock : (clock.isEmpty() ? sender : clock + "  •  " + sender));
			if (messageQuality != null && (messageQuality.equals("G") || messageQuality.equals("Y") || messageQuality.equals("R"))) {
				android.text.SpannableString headerText = new android.text.SpannableString(metaText + "  ●");
				int dotColor = messageQuality.equals("G") ? Color.rgb(76, 220, 95)
						: (messageQuality.equals("Y") ? Color.rgb(255, 193, 7) : Color.rgb(244, 67, 54));
				headerText.setSpan(new android.text.style.ForegroundColorSpan(dotColor),
						metaText.length() + 2, headerText.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
				meta.setText(headerText);
			} else meta.setText(metaText);
			meta.setVisibility(locationMessage || metaText.isEmpty() ? View.GONE : View.VISIBLE);
			text.setText(body);
			// Automatically detect web addresses in every message, including private chats.
			// LinkMovementMethod opens tapped URLs through Android's default browser handler.
			Linkify.addLinks(text, Linkify.WEB_URLS);
			text.setMovementMethod(LinkMovementMethod.getInstance());
			text.setVisibility(locationMessage ? View.GONE : View.VISIBLE);
			container.setGravity(outgoing ? Gravity.END : Gravity.START);
			if (locationMessage) {
				// GPS uses its own glow card; keep the outer message container transparent.
				// Do not cast this ColorDrawable to GradientDrawable below.
				bubble.setBackgroundColor(Color.TRANSPARENT);
				bubble.setPadding(0, 0, 0, 0);
				if (gpsCard != null) {
					LinearLayout.LayoutParams gpsParams = (LinearLayout.LayoutParams) gpsCard.getLayoutParams();
					gpsParams.width = maxBubbleWidth;
					gpsCard.setLayoutParams(gpsParams);
				}
			} else {
				bubble.setBackgroundResource(gpsRequestNotice ? R.drawable.bg_message_gps_request
						: (decodingFailed ? R.drawable.bg_message_decode_failed
						: (outgoing ? R.drawable.bg_message_outgoing : R.drawable.bg_message_incoming)));
				if (outgoing && alternateItems != null && activePrivatePartner != null && bubble.getBackground() instanceof GradientDrawable) {
					((GradientDrawable) bubble.getBackground().mutate()).setColor(getPrivateChatOutgoingColor(activePrivatePartner));
				}
				int horizontalPadding = (int) (14f * density);
				int topPadding = (int) (10f * density);
				int bottomPadding = (int) (11f * density);
				bubble.setPadding(horizontalPadding, topPadding, horizontalPadding, bottomPadding);
				if (!sender.isEmpty()) {
					int senderColor = getSenderColor(sender);
					if (bubble.getBackground() instanceof GradientDrawable) {
						GradientDrawable coloredBubble = (GradientDrawable) bubble.getBackground().mutate();
						if (!outgoing) {
							coloredBubble.setStroke(Math.max(2, (int)(2 * density)), senderColor);
						}
					}
				}
			}
			meta.setTextColor(locationMessage ? getColor(R.color.or_green) :
				(outgoing ? getColor(R.color.or_outgoing_meta) : getColor(R.color.message_incoming_meta)));
			int textBackground = decodingFailed ? Color.rgb(198, 40, 40)
					: (outgoing && alternateItems != null && activePrivatePartner != null
						? getPrivateChatOutgoingColor(activePrivatePartner)
						: (outgoing ? Color.rgb(105, 240, 46) : Color.rgb(48, 56, 61)));
			int readableTextColor = (decodingFailed || gpsRequestNotice) ? Color.WHITE : contrastingTextColor(textBackground);
			text.setTextColor(readableTextColor);
			text.setLinkTextColor(readableTextColor);
			return row;
		}
	}


	private final int permissionID = 1;
	private final int audioFormat = AudioFormat.ENCODING_PCM_16BIT;
	private final int sampleSize = 2;

	private ReceiveLevelView receiveLevelView;
	private long lastReceiveMeterUpdateMs;
	private View voiceWarningView;
	private int speechLikeFrames;
	private volatile boolean orVoicePilotDetected;
	private int orVoicePilotConsecutiveFrames;
	private int speechWindowFrames;
	private int speechWindowHead;
	private final boolean[] speechWindow = new boolean[10];
	private long lastSpeechDetectionMs;
	private final Handler voiceWarningHandler = new Handler(Looper.getMainLooper());
	private final Runnable hideVoiceWarning = () -> { if (voiceWarningView != null) voiceWarningView.setVisibility(View.GONE); };


	private class ReceiveLevelView extends View {
		private final android.graphics.Paint meterPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
		private final android.graphics.RectF meterBounds = new android.graphics.RectF();
		private final String meterTitle;
		private float displayedLevel;
		private android.graphics.LinearGradient meterGradient;
		private int meterGradientWidth;
		ReceiveLevelView(Context context, String title) { super(context); meterTitle = title; }
		void setLevel(float level) {
			displayedLevel = Math.max(Math.max(0f, Math.min(1f, level)), displayedLevel * 0.78f);
			invalidate();
		}
		@Override protected void onDraw(android.graphics.Canvas canvas) {
			super.onDraw(canvas);
			float w = getWidth(), h = getHeight();
			if (w <= 0f || h <= 0f) return;
			float density = getResources().getDisplayMetrics().density;
			meterPaint.setShader(null);
			meterPaint.setColor(0xffb0bec5);
			meterPaint.setTextSize(9f * density);
			meterPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
			canvas.drawText(meterTitle, 1f, 9f * density, meterPaint);
			float barTop = 13f * density, barBottom = Math.min(h, 22f * density);
			float radius = Math.max(1f, (barBottom - barTop) / 2f);
			meterBounds.set(0f, barTop, w, barBottom);
			meterPaint.setColor(0xff263238);
			canvas.drawRoundRect(meterBounds, radius, radius, meterPaint);
			float fill = w * displayedLevel;
			if (fill <= 0f) return;
			if (meterGradient == null || meterGradientWidth != (int) w) {
				meterGradient = new android.graphics.LinearGradient(0f, 0f, w, 0f,
						new int[]{0xff69f02e, 0xff69f02e, 0xffffa000, 0xfff44336},
						new float[]{0f, 0.68f, 0.88f, 1f}, android.graphics.Shader.TileMode.CLAMP);
				meterGradientWidth = (int) w;
			}
			meterPaint.setShader(meterGradient);
			meterBounds.set(0f, barTop, fill, barBottom);
			canvas.drawRoundRect(meterBounds, radius, radius, meterPaint);
			meterPaint.setShader(null);
		}
	}
	private AudioRecord audioRecord;
	private HandlerThread audioCallbackThread;
	private Handler audioCallbackHandler;
	private AudioTrack audioTrack;
	private AudioTrack notificationTrack;
	private AudioTrack receivedSpeechTrack;
	private short[] receivedSpeechMonoBuffer;
	private final Handler receivedSpeechVolumeHandler = new Handler(Looper.getMainLooper());
	private int previousMediaVolume = -1;
	private boolean mediaVolumeBoostActive;
	private volatile boolean digitalReceiveActive;
	// Hold a short receive pre-roll so a modem sync/preamble can be classified before audio playback.
	private final ArrayDeque<short[]> pendingVoiceFrames = new ArrayDeque<>();
	private static final int VOICE_PREROLL_FRAMES = 6;
	private volatile long digitalMuteUntilMs;
	// Analogue receive squelch: open above this PCM RMS level, close with hysteresis.
	private static final double VOICE_SQUELCH_OPEN_RMS = 700.0;
	private static final double VOICE_SQUELCH_CLOSE_RMS = 480.0;
	private static final long VOICE_SQUELCH_HANGOVER_MS = 220L;
	private boolean voiceSquelchOpen;
	private long voiceSquelchLastAboveThresholdMs;
	private volatile boolean pttActive;
	private int configuredPttKeyCode;
	private boolean capturingPttKey;
	private boolean physicalPttKeyDown;
	private volatile AudioRecord pttRecord;
	private volatile AudioTrack pttTrack;
	private Thread pttThread;
	private NoiseSuppressor pttNoiseSuppressor;
	private AutomaticGainControl pttAutomaticGainControl;
	private float pttMicGain = 2.0f;
	private boolean pttWakeToneEnabled = false;
	private static final int ROUTE_AUTO = 0;
	private static final int ROUTE_JACK = 1;
	private static final int ROUTE_INTERNAL = 2;
	private int audioRouteMode = ROUTE_AUTO;
	private boolean messageSoundEnabled = true;
	private boolean gpsSharingEnabled = true;
	private int noiseSymbols;
	private int recordRate;
	private int outputRate;
	private int recordChannel;
	private int outputChannel;
	private int initializedOutputChannel = -1;
	private int audioSource;
	private int carrierFrequency;
	private int recordCount;
	private short[] recordBuffer;
	private short[] outputBuffer;
	private Handler handler;
	private final ExecutorService archiveExecutor = Executors.newSingleThreadExecutor();
	private final Handler archiveDebounceHandler = new Handler(Looper.getMainLooper());
	private final Runnable archiveSaveRunnable = () -> archiveExecutor.execute(this::saveConversationArchive);
			private byte[] payload;
	private float[] stagedCFO;
	private int[] stagedMode;
	private byte[] stagedCall;
	private String callSign;
	private String draftText;
	private boolean vibrationEnabled = true;
	private int vibrationDuration = 180;
	private int vibrationPause = 120;
	private int vibrationRepeats = 2;

	private native boolean createEncoder(int sampleRate);

	private native void configureEncoder(byte[] payload, byte[] callSign, int carrierFrequency, int noiseSymbols, boolean fancyHeader);


	private native boolean produceEncoder(short[] audioBuffer, int channelSelect);

	private native void destroyEncoder();

	private final AudioTrack.OnPlaybackPositionUpdateListener outputListener = new AudioTrack.OnPlaybackPositionUpdateListener() {
		@Override
		public void onMarkerReached(AudioTrack ignore) {

		}

		@Override
		public void onPeriodicNotification(AudioTrack audioTrack) {
			if (produceEncoder(outputBuffer, outputChannel)) {
				audioTrack.write(outputBuffer, 0, outputBuffer.length);
			} else {
				audioTrack.stop();
				handler.postDelayed(() -> startListening(), 1000);
			}
		}
	};

	private void initAudioTrack() {
		if (audioTrack != null) {
			boolean rateChanged = audioTrack.getSampleRate() != outputRate;
			boolean channelChanged = audioTrack.getChannelCount() != (outputChannel == 0 ? 1 : 2);
			if (!rateChanged && !channelChanged && initializedOutputChannel == outputChannel)
				return;
			audioTrack.stop();
			audioTrack.release();
		}
		int channelConfig = AudioFormat.CHANNEL_OUT_MONO;
		int channelCount = 1;
		if (outputChannel != 0) {
			channelCount = 2;
			channelConfig = AudioFormat.CHANNEL_OUT_STEREO;
		}
		int symbolLength = (1280 * outputRate) / 8000;
		int guardLength = symbolLength / 8;
		int extendedLength = symbolLength + guardLength;
		int bufferSize = 5 * extendedLength * sampleSize * channelCount;
		audioTrack = new AudioTrack(AudioManager.STREAM_MUSIC, outputRate, channelConfig, audioFormat, bufferSize, AudioTrack.MODE_STREAM);
		applyOutputRoute(audioTrack);
		initializedOutputChannel = outputChannel;
		outputBuffer = new short[extendedLength * channelCount];
		audioTrack.setPlaybackPositionUpdateListener(outputListener);
		audioTrack.setPositionNotificationPeriod(extendedLength);
		if (!createEncoder(outputRate))
			setStatus(getString(R.string.heap_error));
	}

	private native boolean feedDecoder(short[] audioBuffer, int sampleCount, int channelSelect);

	private native int processDecoder();


	private native void stagedDecoder(float[] carrierFrequencyOffset, int[] operationMode, byte[] callSign);

	private native int fetchDecoder(byte[] payload);

	private native float fetchDecoderQuality();

	private native boolean createDecoder(int sampleRate);

	private native void ultrasonicDecoder(boolean enabled);

	private native void destroyDecoder();

	private final AudioRecord.OnRecordPositionUpdateListener recordListener = new AudioRecord.OnRecordPositionUpdateListener() {
		@Override
		public void onMarkerReached(AudioRecord ignore) { }

		@Override
		public void onPeriodicNotification(AudioRecord source) {
			if (source != audioRecord || recordBuffer == null) return;
			int samplesRead = 0;
			while (samplesRead < recordBuffer.length) {
				int count = source.read(recordBuffer, samplesRead, recordBuffer.length - samplesRead, AudioRecord.READ_BLOCKING);
				if (count <= 0) {
					android.util.Log.w("OrfeuszAudio", "AudioRecord read stopped: " + count + ", collected " + samplesRead + "/" + recordBuffer.length);
					return;
				}
				samplesRead += count;
			}
			// During PTT, ignore the radio input completely. The phone microphone
			// is transmitting to the jack output; feeding that same interval into
			// the modem/voice receiver can decode local TX leakage and cause feedback.
			if (pttActive) {
				voiceSquelchOpen = false;
				stopReceivedSpeechPlayback();
				return;
			}
			long receiveNow = android.os.SystemClock.elapsedRealtime();
			if (!feedDecoder(recordBuffer, recordCount, recordChannel)) {
				updateReceiveLevel(recordBuffer);
				// Delay analogue playback by 300 ms. The modem synchronizer needs
				// its initial OFDM symbol to identify a digital burst; immediate
				// playback leaks that preamble before STATUS_SYNC can mute it.
				pendingVoiceFrames.addLast(Arrays.copyOf(recordBuffer, recordBuffer.length));
				while (pendingVoiceFrames.size() > VOICE_PREROLL_FRAMES) {
					short[] candidate = pendingVoiceFrames.removeFirst();
					long now = android.os.SystemClock.elapsedRealtime();
					if (!digitalReceiveActive && now >= digitalMuteUntilMs
							&& !pttActive && passesVoiceSquelch(candidate)) {
						playReceivedSpeech(candidate);
					} else {
						voiceSquelchOpen = false;
						stopReceivedSpeechPlayback();
					}
				}
				return;
			}
			int status = processDecoder();
			final int STATUS_OKAY = 0;
			final int STATUS_FAIL = 1;
			final int STATUS_SYNC = 2;
			final int STATUS_DONE = 3;
			final int STATUS_HEAP = 4;
			final int STATUS_NOPE = 5;
			final int STATUS_PING = 6;
			// SYNC is the modem's positive indication that a digital transmission
			// has been detected. Keep muting through intermediate OKAY frames until
			// the decoder reports a terminal state, so modem audio never reaches the speaker.
			boolean modemActivity = status == STATUS_SYNC || status == STATUS_FAIL
					|| status == STATUS_DONE || status == STATUS_NOPE || status == STATUS_PING;
			if (modemActivity) {
				pendingVoiceFrames.clear();
				digitalMuteUntilMs = android.os.SystemClock.elapsedRealtime() + 1200L;
			}
			boolean digitalFrame = digitalReceiveActive || modemActivity
					|| android.os.SystemClock.elapsedRealtime() < digitalMuteUntilMs;
			if (status == STATUS_SYNC) digitalReceiveActive = true;
			// Hold every receive frame, including frames that triggered decoder
			// processing. Never play the current frame before its modem status is known.
			if (!digitalFrame && !pttActive) {
				pendingVoiceFrames.addLast(Arrays.copyOf(recordBuffer, recordBuffer.length));
				while (pendingVoiceFrames.size() > VOICE_PREROLL_FRAMES) {
					short[] candidate = pendingVoiceFrames.removeFirst();
					long now = android.os.SystemClock.elapsedRealtime();
					if (!digitalReceiveActive && now >= digitalMuteUntilMs && passesVoiceSquelch(candidate))
						playReceivedSpeech(candidate);
					else {
						voiceSquelchOpen = false;
						stopReceivedSpeechPlayback();
					}
				}
			} else {
				pendingVoiceFrames.clear();
				voiceSquelchOpen = false;
				stopReceivedSpeechPlayback();
			}
			updateReceiveLevel(recordBuffer);
			switch (status) {
				case STATUS_OKAY:
					break;
				case STATUS_FAIL:
					handler.post(() -> setStatus(getString(R.string.preamble_fail), true));
					break;
				case STATUS_NOPE:
					stagedDecoder(stagedCFO, stagedMode, stagedCall);
					final String unsupportedSender = new String(stagedCall).trim();
					final String unsupportedInfo = getString(R.string.preamble_nope, stagedMode[0]);
					handler.post(() -> addLine(unsupportedSender, unsupportedInfo));
					break;
				case STATUS_PING:
					stagedDecoder(stagedCFO, stagedMode, stagedCall);
					final String pingSender = new String(stagedCall).trim();
					handler.post(() -> addLine(pingSender, getString(R.string.preamble_ping)));
					break;
				case STATUS_HEAP:
					handler.post(() -> setStatus(getString(R.string.heap_error)));
					try { source.stop(); } catch (IllegalStateException ignored) { }
					break;
				case STATUS_SYNC:
					stagedDecoder(stagedCFO, stagedMode, stagedCall);
					break;
				case STATUS_DONE:
					int result = fetchDecoder(payload);
					if (result < 0) {
						final String failedSender = new String(stagedCall).trim();
						handler.post(() -> addLine(failedSender, getString(R.string.decoding_failed), "R"));
					} else {
						final String receivedSender = new String(stagedCall).trim();
						final String receivedText = new String(payload, StandardCharsets.UTF_8).trim();
						final String receivedQuality = qualityColor(fetchDecoderQuality());
						handler.post(() -> {
							if (!callSign.isEmpty() && receivedSender.equalsIgnoreCase(callSign)) {
								addLine(receivedSender, getString(R.string.message_forwarded));
							} else if (receivedText.startsWith("ORHELLO1|")) {
								if (receivedText.substring(9).trim().equalsIgnoreCase(receivedSender)) { addPartner(receivedSender); addLine(receivedSender, getString(R.string.availability_message, receivedSender)); }
							} else if (receivedText.startsWith("ORPING1|")) {
								handleNetworkPing(receivedSender, receivedText);
							} else if (receivedText.startsWith("ORPONG1|")) {
								handleNetworkPong(receivedSender, receivedText);
							} else if (receivedText.startsWith("ORCTRL1|RESEND|G|")) {
								String[] request = receivedText.split("\\|", 5);
								if (request.length == 5) resendLastGroupMessage(receivedSender, request[3], request[4]);
							} else if (receivedText.equals("ORCTRL1|RESEND|G")) {
								resendLastGroupMessage(receivedSender, callSign, "0");
							} else if (receivedText.startsWith("ORCTRL1|GPS|G|")) {
								handleGroupGpsRequest(receivedSender, receivedText);
							} else if (receivedText.startsWith("ORMSG1|D|")) {
								handlePrivateMessage(receivedSender, receivedText, receivedQuality);
							} else if (receivedText.startsWith("ORMSG1|A|")) {
								handlePrivateAck(receivedSender, receivedText);
							} else if (receivedText.startsWith(LOCATION_PAYLOAD_PREFIX)) {
								displayReceivedLocation(receivedSender, receivedText);
							} else {
								addPartner(receivedSender);
								addMessage(receivedSender, getString(R.string.received), receivedText, receivedQuality);
							}
						});
					}
					break;
			}
			if (status == STATUS_DONE || status == STATUS_FAIL || status == STATUS_NOPE
					|| status == STATUS_PING || status == STATUS_HEAP) {
				digitalReceiveActive = false;
				voiceSquelchOpen = false;
				pendingVoiceFrames.clear();
				stopReceivedSpeechPlayback();
			}
		}
	};

	// OR-only analogue voice marker: two simultaneous low-level pilot tones.
	// Only the OR PTT path adds these tones; ordinary radio speech does not.
	private boolean hasOrVoicePilot(short[] samples) {
		if (samples == null || samples.length < 128 || recordRate <= 0) return false;
		int channels = recordChannel == 0 ? 1 : 2;
		int count = Math.min(samples.length / channels, 2048);
		if (count < 128) return false;
		double rmsSum = 0.0;
		double[] mono = new double[count];
		for (int i = 0; i < count; i++) {
			double value = channels == 2
					? (((int)samples[i * 2] + (int)samples[i * 2 + 1]) * 0.5)
					: samples[i];
			mono[i] = value;
			rmsSum += value * value;
		}
		double rms = Math.sqrt(rmsSum / count);
		if (rms < 80.0) return false;
		// Only the brief PTT wake burst is tone-detected. Speech itself is
		// classified separately, so no continuous audible pilot is needed.
		double wake = goertzelAmplitude(mono, count, 2500.0, recordRate);
		return wake > Math.max(140.0, rms * 0.12);
	}

	private double goertzelAmplitude(double[] samples, int count, double frequency, int sampleRate) {
		double coefficient = 2.0 * Math.cos(2.0 * Math.PI * frequency / sampleRate);
		double q0, q1 = 0.0, q2 = 0.0;
		for (int i = 0; i < count; i++) {
			double window = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / Math.max(1, count - 1));
			q0 = coefficient * q1 - q2 + samples[i] * window;
			q2 = q1;
			q1 = q0;
		}
		double power = q1 * q1 + q2 * q2 - coefficient * q1 * q2;
		return 2.0 * Math.sqrt(Math.max(0.0, power)) / count;
	}

	private boolean looksLikeSpeech(short[] samples) {
		if (samples == null || samples.length < 128 || recordRate <= 0) return false;

		// AudioRecord may deliver interleaved stereo. Analyze a mono signal so
		// alternating left/right samples do not corrupt the zero-crossing rate.
		int channels = recordChannel == 0 ? 1 : 2;
		int monoCount = samples.length / channels;
		if (monoCount < 128) return false;
		int analyzedSamples = Math.min(monoCount, 2048);
		int n = 1;
		while (n < analyzedSamples) n <<= 1;
		double[] re = new double[n];
		double[] im = new double[n];
		long sumSquares = 0L;
		int crossings = 0;
		short previous = 0;
		for (int i = 0; i < analyzedSamples; i++) {
			int sample;
			if (channels == 2) sample = ((int) samples[i * 2] + (int) samples[i * 2 + 1]) / 2;
			else sample = samples[i];
			sumSquares += (long) sample * sample;
			if (i > 0 && ((sample >= 0) != (previous >= 0))) crossings++;
			previous = (short) sample;
			double window = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / Math.max(1, analyzedSamples - 1));
			re[i] = sample * window;
		}
		double rms = Math.sqrt((double) sumSquares / analyzedSamples);
		if (rms < 100.0 || rms > 30000.0) return false;

		for (int i = 1, j = 0; i < n; i++) {
			int bit = n >> 1;
			for (; (j & bit) != 0; bit >>= 1) j ^= bit;
			j ^= bit;
			if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; }
		}
		for (int len = 2; len <= n; len <<= 1) {
			double angle = -2.0 * Math.PI / len;
			double wr0 = Math.cos(angle), wi0 = Math.sin(angle);
			for (int base = 0; base < n; base += len) {
				double wr = 1.0, wi = 0.0;
				for (int k = 0; k < len / 2; k++) {
					int even = base + k, odd = even + len / 2;
					double tr = wr * re[odd] - wi * im[odd];
					double ti = wr * im[odd] + wi * re[odd];
					re[odd] = re[even] - tr; im[odd] = im[even] - ti;
					re[even] += tr; im[even] += ti;
					double nextWr = wr * wr0 - wi * wi0;
					wi = wr * wi0 + wi * wr0; wr = nextWr;
				}
			}
		}
		int low = Math.max(1, (int) (180.0 * n / recordRate));
		int high = Math.min(n / 2, (int) (3800.0 * n / recordRate));
		double logPower = 0.0, totalPower = 0.0;
		int bins = 0;
		for (int k = low; k <= high; k++) {
			double power = re[k] * re[k] + im[k] * im[k] + 1.0;
			logPower += Math.log(power);
			totalPower += power;
			bins++;
		}
		if (bins == 0 || totalPower <= 0.0) return false;
		double flatness = Math.exp(logPower / bins) / (totalPower / bins);
		double zeroCrossingRate = (double) crossings / analyzedSamples;
		// Deliberately tolerant VAD for narrow-band radio speech. This only
		// classifies the sound; it does not recognize or transcribe words.
		return flatness < 0.72 && zeroCrossingRate > 0.002 && zeroCrossingRate < 0.42;
	}

	private void updateSpeechWarning(short[] samples) {
		boolean candidate = looksLikeSpeech(samples);
		speechWindow[speechWindowHead] = candidate;
		speechWindowHead = (speechWindowHead + 1) % speechWindow.length;
		speechWindowFrames = Math.min(speechWindowFrames + 1, speechWindow.length);
		speechLikeFrames = 0;
		for (int i = 0; i < speechWindowFrames; i++) if (speechWindow[i]) speechLikeFrames++;
		long now = android.os.SystemClock.uptimeMillis();
		if (speechWindowFrames >= 4 && speechLikeFrames >= 2) {
			lastSpeechDetectionMs = now;
			voiceWarningHandler.removeCallbacks(hideVoiceWarning);
			if (voiceWarningView != null && voiceWarningView.getVisibility() != View.VISIBLE)
				handler.post(() -> { if (voiceWarningView != null) voiceWarningView.setVisibility(View.VISIBLE); });
		} else if (voiceWarningView != null && voiceWarningView.getVisibility() == View.VISIBLE
				&& now - lastSpeechDetectionMs > 1200L) {
			voiceWarningHandler.removeCallbacks(hideVoiceWarning);
			voiceWarningHandler.postDelayed(hideVoiceWarning, 1200L);
		}
	}

	private boolean passesVoiceSquelch(short[] samples) {
		// Keep the proven level-based analogue squelch. Spectral speech classification
		// was too aggressive for narrow-band radio audio and suppressed real speech.
		if (samples == null || samples.length == 0) return false;
		int channels = recordChannel == 0 ? 1 : 2;
		int count = samples.length / channels;
		if (count <= 0) return false;
		long sumSquares = 0L;
		for (int i = 0; i < count; i++) {
			int sample = channels == 1 ? samples[i]
					: (((int) samples[i * 2] + (int) samples[i * 2 + 1]) / 2);
			sumSquares += (long) sample * sample;
		}
		double rms = Math.sqrt((double) sumSquares / count);
		long now = android.os.SystemClock.elapsedRealtime();
		if (rms >= VOICE_SQUELCH_OPEN_RMS) {
			voiceSquelchOpen = true;
			voiceSquelchLastAboveThresholdMs = now;
		} else if (voiceSquelchOpen && rms < VOICE_SQUELCH_CLOSE_RMS
				&& now - voiceSquelchLastAboveThresholdMs > VOICE_SQUELCH_HANGOVER_MS) {
			voiceSquelchOpen = false;
		}
		return voiceSquelchOpen;
	}

	private void playReceivedSpeech(short[] samples) {
		if (pttActive || samples == null || samples.length == 0 || recordRate <= 0) return;
		boostMediaVolumeForReceivedSpeech();
		try {
			if (receivedSpeechTrack == null || receivedSpeechTrack.getState() != AudioTrack.STATE_INITIALIZED
					|| receivedSpeechTrack.getSampleRate() != recordRate) {
				releaseReceivedSpeechTrack();
					int minimum = AudioTrack.getMinBufferSize(recordRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
					if (minimum <= 0) return;
					receivedSpeechTrack = new AudioTrack(AudioManager.STREAM_MUSIC, recordRate,
						AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
						Math.max(minimum * 2, recordRate / 5 * 2), AudioTrack.MODE_STREAM);
					if (receivedSpeechTrack.getState() != AudioTrack.STATE_INITIALIZED) {
						releaseReceivedSpeechTrack();
						return;
					}
					android.media.AudioDeviceInfo speaker = findAudioDevice(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, false);
					if (speaker != null && !receivedSpeechTrack.setPreferredDevice(speaker))
						android.util.Log.w("OrfeuszVoiceRx", "Built-in speaker route preference rejected");
				}
			if (pttActive) return;
			int channels = recordChannel == 0 ? 1 : 2;
			int count = samples.length / channels;
			if (channels == 1) {
				if (receivedSpeechTrack.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) receivedSpeechTrack.play();
				receivedSpeechTrack.write(samples, 0, count, AudioTrack.WRITE_BLOCKING);
			} else {
				if (receivedSpeechMonoBuffer == null || receivedSpeechMonoBuffer.length < count)
					receivedSpeechMonoBuffer = new short[count];
				for (int i = 0; i < count; i++)
					receivedSpeechMonoBuffer[i] = (short)(((int)samples[i * 2] + (int)samples[i * 2 + 1]) / 2);
				if (receivedSpeechTrack.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) receivedSpeechTrack.play();
				receivedSpeechTrack.write(receivedSpeechMonoBuffer, 0, count, AudioTrack.WRITE_BLOCKING);
			}
		} catch (Exception e) {
			android.util.Log.w("OrfeuszVoiceRx", "Could not play received radio speech", e);
			releaseReceivedSpeechTrack();
		}
	}

	private void stopReceivedSpeechPlayback() {
		if (receivedSpeechTrack != null && receivedSpeechTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
			try { receivedSpeechTrack.pause(); receivedSpeechTrack.flush(); }
			catch (IllegalStateException ignored) { }
		}
		scheduleMediaVolumeRestore();
	}

	private void boostMediaVolumeForReceivedSpeech() {
		receivedSpeechVolumeHandler.removeCallbacksAndMessages(null);
		try {
			AudioManager manager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
			if (manager == null) return;
			if (!mediaVolumeBoostActive) {
				previousMediaVolume = manager.getStreamVolume(AudioManager.STREAM_MUSIC);
				mediaVolumeBoostActive = true;
			}
			int maximum = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
			if (manager.getStreamVolume(AudioManager.STREAM_MUSIC) < maximum)
				manager.setStreamVolume(AudioManager.STREAM_MUSIC, maximum, 0);
		} catch (Exception e) {
			android.util.Log.w("OrfeuszVoiceRx", "Could not boost media volume", e);
		}
	}

	private void scheduleMediaVolumeRestore() {
		if (!mediaVolumeBoostActive) return;
		receivedSpeechVolumeHandler.removeCallbacksAndMessages(null);
		receivedSpeechVolumeHandler.postDelayed(this::restoreMediaVolumeAfterReceivedSpeech, 700L);
	}

	private void restoreMediaVolumeAfterReceivedSpeech() {
		if (!mediaVolumeBoostActive) return;
		try {
			AudioManager manager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
			if (manager != null && previousMediaVolume >= 0)
				manager.setStreamVolume(AudioManager.STREAM_MUSIC, previousMediaVolume, 0);
		} catch (Exception e) {
			android.util.Log.w("OrfeuszVoiceRx", "Could not restore media volume", e);
		} finally {
			previousMediaVolume = -1;
			mediaVolumeBoostActive = false;
		}
	}

	private void releaseReceivedSpeechTrack() {
		AudioTrack track = receivedSpeechTrack;
		receivedSpeechTrack = null;
		if (track == null) return;
		try { if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.stop(); }
		catch (IllegalStateException ignored) { }
		track.release();
		receivedSpeechMonoBuffer = null;
	}

	private void updateReceiveLevel(short[] samples) {
		if (samples == null || samples.length == 0) return;
		int peak = 0;
		for (short sample : samples) {
			int amplitude = Math.abs((int) sample);
			if (amplitude > peak) peak = amplitude;
		}
		float level = peak / 32768f;
		long now = android.os.SystemClock.uptimeMillis();
		if (now - lastReceiveMeterUpdateMs < 80L) return;
		lastReceiveMeterUpdateMs = now;
		Handler uiHandler = handler;
		if (uiHandler != null) uiHandler.post(() -> {
			if (receiveLevelView != null) receiveLevelView.setLevel(level);
		});
	}

	private String qualityColor(float precisionRatio) {
		if (Float.isNaN(precisionRatio) || Float.isInfinite(precisionRatio) || precisionRatio <= 0f) return "R";
		double snrDb = 10.0 * Math.log10(precisionRatio);
		return snrDb >= 12.0 ? "G" : (snrDb >= 6.0 ? "Y" : "R");
	}

	private void setStatus(String str, boolean tmp) { }

	private void setStatus(String str) {
		setStatus(str, false);
	}

	private void fromStatus() {
		String syncInfo = "SYNC " + new String(stagedCall).trim() + " · " + stagedMode[0] + " · " + stagedCFO[0] + " Hz";
		handler.post(() -> setStatus(syncInfo, true));
	}

	private byte[] callTerm() {
		return Arrays.copyOf(callSign.getBytes(StandardCharsets.US_ASCII), callSign.length() + 1);
	}

	private String currentTime() {
		return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
	}

	private void notifyForMessage() {
		vibrateForMessage();
		playMessageNotificationTone();
	}

	private android.media.AudioDeviceInfo findAudioDevice(int type, boolean input) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return null;
		AudioManager manager = (AudioManager) getSystemService(AUDIO_SERVICE);
		if (manager == null) return null;
		int flags = input ? AudioManager.GET_DEVICES_INPUTS : AudioManager.GET_DEVICES_OUTPUTS;
		for (android.media.AudioDeviceInfo device : manager.getDevices(flags))
			if (device.getType() == type) return device;
		return null;
	}

	private boolean applyInputRoute(AudioRecord recorder) {
		// Continuous modem reception must use the headset microphone only.
		// The phone's built-in microphone is reserved for the dedicated PTT recorder.
		if (recorder == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false;
		android.media.AudioDeviceInfo headsetMic =
				findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, true);
		if (headsetMic == null) {
			android.util.Log.w("OrfeuszAudio", "Headset microphone not connected; refusing built-in mic fallback");
			return false;
		}
		boolean accepted = recorder.setPreferredDevice(headsetMic);
		if (!accepted)
			android.util.Log.w("OrfeuszAudio", "Headset microphone route preference rejected");
		return accepted;
	}

	private void silencePhoneSpeakerForPtt() {
		voiceSquelchOpen = false;
		stopReceivedSpeechPlayback();
		restoreMediaVolumeAfterReceivedSpeech();
		AudioTrack alert = notificationTrack;
		notificationTrack = null;
		if (alert != null) {
			try { alert.setPlaybackPositionUpdateListener(null); } catch (Exception ignored) { }
			try { if (alert.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) alert.stop(); } catch (Exception ignored) { }
			try { alert.release(); } catch (Exception ignored) { }
		}
	}

	private void applyPttRadioOutputRoute(AudioTrack track) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || track == null)
			throw new IllegalStateException("External radio audio output unavailable");
		android.media.AudioDeviceInfo device = findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, false);
		if (device == null)
			device = findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, false);
		if (device == null)
			throw new IllegalStateException("Connect the radio audio cable before transmitting");
		if (!track.setPreferredDevice(device))
			throw new IllegalStateException("Could not route PTT audio to the radio cable");
	}

	private void applyOutputRoute(AudioTrack track) {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || track == null) return;
		int type = audioRouteMode == ROUTE_JACK ? android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET
				: audioRouteMode == ROUTE_INTERNAL ? android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER : -1;
		if (type < 0) return;
		android.media.AudioDeviceInfo device = findAudioDevice(type, false);
		if (device == null && audioRouteMode == ROUTE_JACK)
			device = findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, false);
		if (device != null && !track.setPreferredDevice(device))
			android.util.Log.w("OrfeuszAudio", "Output route preference rejected: " + type);
	}

	private void playMessageNotificationTone() {
		if (!messageSoundEnabled || pttActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
		AudioTrack toneTrack = null;
		try {
			// Message alerts are hard-routed to the built-in loudspeaker, regardless of
			// the radio input/output route selected by the user. Never fall back to jack.
			android.media.AudioDeviceInfo speaker = findAudioDevice(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, false);
			releaseReceivedSpeechTrack();
		if (notificationTrack != null) {
				try { notificationTrack.stop(); } catch (IllegalStateException ignored) { }
				notificationTrack.release();
				notificationTrack = null;
			}
			byte[] wav;
			try (InputStream input = getResources().openRawResource(R.raw.orfeusz_triple_chirp);
					ByteArrayOutputStream output = new ByteArrayOutputStream()) {
				byte[] buffer = new byte[4096];
				int count;
				while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
				wav = output.toByteArray();
			}
			if (wav.length < 44 || !new String(wav, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
					|| !new String(wav, 8, 4, StandardCharsets.US_ASCII).equals("WAVE")) return;
			int sampleRate = 0, channels = 0, bitsPerSample = 0, audioFormat = 0, dataOffset = -1, dataSize = 0;
			int offset = 12;
			while (offset + 8 <= wav.length) {
				String chunk = new String(wav, offset, 4, StandardCharsets.US_ASCII);
				long chunkSizeLong = ((long)wav[offset + 4] & 255) | (((long)wav[offset + 5] & 255) << 8)
						| (((long)wav[offset + 6] & 255) << 16) | (((long)wav[offset + 7] & 255) << 24);
				if (chunkSizeLong > Integer.MAX_VALUE) return;
				int chunkSize = (int)chunkSizeLong;
				int chunkData = offset + 8;
				if (chunkData + (long)chunkSize > wav.length) return;
				if ("fmt ".equals(chunk) && chunkSize >= 16) {
					audioFormat = ((wav[chunkData] & 255) | ((wav[chunkData + 1] & 255) << 8));
					channels = (wav[chunkData + 2] & 255) | ((wav[chunkData + 3] & 255) << 8);
					sampleRate = (wav[chunkData + 4] & 255) | ((wav[chunkData + 5] & 255) << 8)
						| ((wav[chunkData + 6] & 255) << 16) | ((wav[chunkData + 7] & 255) << 24);
					bitsPerSample = (wav[chunkData + 14] & 255) | ((wav[chunkData + 15] & 255) << 8);
				} else if ("data".equals(chunk)) {
					dataOffset = chunkData;
					dataSize = chunkSize;
				}
				offset = chunkData + chunkSize + (chunkSize & 1);
			}
			if (audioFormat != 1 || bitsPerSample != 16 || (channels != 1 && channels != 2)
					|| sampleRate < 8000 || sampleRate > 192000 || dataOffset < 0 || dataSize < 2) {
				android.util.Log.w("OrfeuszAudio", "Unsupported Orfeusz notification WAV format");
				return;
			}
			int frameCount = dataSize / (2 * channels);
			short[] pcm = new short[frameCount];
			for (int i = 0; i < frameCount; i++) {
				int p = dataOffset + i * channels * 2;
				int left = (short)((wav[p] & 255) | (wav[p + 1] << 8));
				if (channels == 1) pcm[i] = (short)left;
				else {
					int right = (short)((wav[p + 2] & 255) | (wav[p + 3] << 8));
					pcm[i] = (short)((left + right) / 2);
				}
			}
			android.media.AudioAttributes attributes = new android.media.AudioAttributes.Builder()
					.setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
					.setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
			AudioFormat format = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
					.setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build();
			toneTrack = new AudioTrack.Builder().setAudioAttributes(attributes).setAudioFormat(format)
					.setBufferSizeInBytes(pcm.length * 2).setTransferMode(AudioTrack.MODE_STATIC).build();
			// Speaker preference is best-effort: some Android devices reject an
			// explicit route even though their default notification route is usable.
			if (speaker != null && !toneTrack.setPreferredDevice(speaker))
				android.util.Log.w("OrfeuszAudio", "Speaker preference rejected; using system notification route");
			if (toneTrack.write(pcm, 0, pcm.length) != pcm.length) { toneTrack.release(); return; }
			notificationTrack = toneTrack;
			AudioTrack completedTrack = toneTrack;
			toneTrack.setNotificationMarkerPosition(pcm.length);
			toneTrack.setPlaybackPositionUpdateListener(new AudioTrack.OnPlaybackPositionUpdateListener() {
				@Override public void onMarkerReached(AudioTrack completed) {
					if (notificationTrack == completed) notificationTrack = null;
					completed.release();
				}
				@Override public void onPeriodicNotification(AudioTrack ignored) { }
			});
			toneTrack.play();
		} catch (Exception e) {
			if (toneTrack != null && toneTrack != notificationTrack) toneTrack.release();
			android.util.Log.w("OrfeuszAudio", "Message notification tone failed", e);
		}
	}

	private void vibrateForMessage() {
		if (!vibrationEnabled) return;
		try {
			Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
			if (vibrator == null || !vibrator.hasVibrator()) return;
			int repeats = Math.max(1, Math.min(5, vibrationRepeats));
			int duration = Math.max(100, Math.min(1000, vibrationDuration));
			int pause = Math.max(100, Math.min(1000, vibrationPause));
			long[] pattern = new long[repeats * 2 + 1];
			for (int i = 0; i < repeats; i++) {
				pattern[i * 2 + 1] = duration;
				if (i < repeats - 1) pattern[i * 2 + 2] = pause;
			}
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
				vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
			else
				vibrator.vibrate(pattern, -1);
		} catch (SecurityException | IllegalArgumentException ignored) {
			// A vibration failure must never terminate radio reception or the UI.
		}
	}

	private void showVibrationSettings() {
		LinearLayout panel = new LinearLayout(this);
		panel.setOrientation(LinearLayout.VERTICAL);
		panel.setPadding(24, 8, 24, 8);
		CheckBox soundEnabled = new CheckBox(this);
		soundEnabled.setText(R.string.message_sound_enabled);
		soundEnabled.setTextColor(getColor(R.color.white));
		soundEnabled.setChecked(messageSoundEnabled);
		panel.addView(soundEnabled);
		CheckBox enabled = new CheckBox(this);
		enabled.setText(R.string.vibration_enabled);
		enabled.setTextColor(getColor(R.color.white));
		enabled.setChecked(vibrationEnabled);
		panel.addView(enabled);
		TextView durationLabel = new TextView(this);
		durationLabel.setText(getString(R.string.vibration_length, vibrationDuration));
		durationLabel.setTextColor(getColor(R.color.white));
		panel.addView(durationLabel);
		SeekBar duration = new SeekBar(this);
		duration.setMax(900); duration.setProgress(vibrationDuration - 100);
		panel.addView(duration);
		TextView pauseLabel = new TextView(this);
		pauseLabel.setText(getString(R.string.vibration_pause, vibrationPause));
		pauseLabel.setTextColor(getColor(R.color.white));
		panel.addView(pauseLabel);
		SeekBar pause = new SeekBar(this);
		pause.setMax(900); pause.setProgress(vibrationPause - 100);
		panel.addView(pause);
		TextView repeatLabel = new TextView(this);
		repeatLabel.setText(getString(R.string.vibration_repeats, vibrationRepeats));
		repeatLabel.setTextColor(getColor(R.color.white));
		panel.addView(repeatLabel);
		SeekBar repeats = new SeekBar(this);
		repeats.setMax(4); repeats.setProgress(vibrationRepeats - 1);
		panel.addView(repeats);
		duration.setOnSeekBarChangeListener(simpleSeekBar(value -> durationLabel.setText(getString(R.string.vibration_length, value + 100))));
		pause.setOnSeekBarChangeListener(simpleSeekBar(value -> pauseLabel.setText(getString(R.string.vibration_pause, value + 100))));
		repeats.setOnSeekBarChangeListener(simpleSeekBar(value -> repeatLabel.setText(getString(R.string.vibration_repeats, value + 1))));
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle(R.string.message_alert_settings).setView(panel)
			.setPositiveButton(R.string.okay, (dialog, which) -> {
				messageSoundEnabled = soundEnabled.isChecked();
				vibrationEnabled = enabled.isChecked();
				vibrationDuration = duration.getProgress() + 100;
				vibrationPause = pause.getProgress() + 100;
				vibrationRepeats = repeats.getProgress() + 1;
				storeSettings();
				vibrateForMessage();
			}).setNegativeButton(R.string.cancel, null).show();
	}

	private interface ProgressListener { void onProgress(int value); }

	private SeekBar.OnSeekBarChangeListener simpleSeekBar(ProgressListener listener) {
		return new SeekBar.OnSeekBarChangeListener() {
			@Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { listener.onProgress(progress); }
			@Override public void onStartTrackingTouch(SeekBar seekBar) { }
			@Override public void onStopTrackingTouch(SeekBar seekBar) { }
		};
	}

	private boolean isOutgoingInfo(String info) {
		return getString(R.string.transmitted).equals(info) || getString(R.string.sent_ping).equals(info) || (callSign != null && getString(R.string.availability_message, callSign.trim()).equals(info));
	}

	private void addLine(String call, String info) {
		addLine(call, info, null);
	}

	private void addLine(String call, String info, String quality) {
		addString(getString(R.string.title_line, currentTime(), call, info), isOutgoingInfo(info), quality);
		if (info.equals(getString(R.string.decoding_failed))) {
			resendHintHandler.removeCallbacks(resendHintRunnable);
			resendHintHandler.postDelayed(resendHintRunnable, DECODE_FAILED_HINT_DURATION_MS);
		}
		if (!isOutgoingInfo(info) && (info.equals(getString(R.string.preamble_ping))
				|| info.equals(getString(R.string.received)))) notifyForMessage();
	}

	private void addMessage(String call, String info, String mesg) {
		addMessage(call, info, mesg, null);
	}

	private void addMessage(String call, String info, String mesg, String quality) {
		addString(getString(R.string.title_message, currentTime(), call, info, mesg), isOutgoingInfo(info), quality);
		if (!isOutgoingInfo(info)) notifyForMessage();
	}

	private void addString(String str) {
		addString(str, false);
	}

	private String currentDateLabel() { return new SimpleDateFormat("yyyy. MMMM d. EEEE", new Locale("hu", "HU")).format(new Date()); }
	private void addString(String str, boolean outgoing) {
		addString(str, outgoing, null);
	}

	private void addString(String str, boolean outgoing, String quality) {
		String today = currentDateLabel();
		String lastDate = "";
		for (int i = messages.getCount() - 1; i >= 0; i--) {
			String previous = messages.getItem(i);
			if (previous != null && previous.startsWith(DATE_MARKER)) { lastDate = previous.substring(DATE_MARKER.length()); break; }
		}
		if (!today.equals(lastDate)) messages.add(DATE_MARKER + today);
		int count = 100;
		while (messages.getCount() > count - 2) messages.remove(messages.getItem(0));
		messages.add((outgoing ? OUTGOING_MARKER : "") + qualityPrefix(quality) + str);
		if (outgoing && !str.startsWith(LOCATION_MARKER)) {
			getPreferences(Context.MODE_PRIVATE).edit().putLong("or_last_group_outgoing_at", System.currentTimeMillis()).apply();
			scheduleResendHint();
		}
		storeSettings();
		scheduleConversationArchiveSave();
		// Always bring the newest message into view, including messages received while
		// the list was previously scrolled up or the activity was in the background.
		if (binding != null && binding.messages != null) {
			binding.messages.post(() -> {
				int lastPosition = messages.getCount() - 1;
				if (lastPosition >= 0) binding.messages.setSelection(lastPosition);
			});
		}
	}

	private String qualityPrefix(String quality) {
		return quality == null ? "" : QUALITY_MARKER + quality + "]]";
	}

	@Override
	public boolean dispatchKeyEvent(KeyEvent event) {
		int keyCode = event.getKeyCode();
		if (capturingPttKey) return super.dispatchKeyEvent(event);
		if (configuredPttKeyCode != KeyEvent.KEYCODE_UNKNOWN && keyCode == configuredPttKeyCode) {
			if (event.getAction() == KeyEvent.ACTION_DOWN) {
				if (event.getRepeatCount() == 0 && !physicalPttKeyDown) {
					physicalPttKeyDown = true;
					startPttTransmission();
				}
				return true;
			}
			if (event.getAction() == KeyEvent.ACTION_UP) {
				physicalPttKeyDown = false;
				stopPttTransmission();
				return true;
			}
		}
		return super.dispatchKeyEvent(event);
	}

	private void startPttTransmission() {
		if (pttActive) return;
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
			android.widget.Toast.makeText(this, R.string.audio_permission_denied, android.widget.Toast.LENGTH_SHORT).show();
			return;
		}
		if (audioTrack != null && audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
			android.widget.Toast.makeText(this, R.string.ptt_wait_digital, android.widget.Toast.LENGTH_SHORT).show();
			return;
		}
		// Keep the jack receiver running while the dedicated phone microphone
		// is opened for PTT. The two capture paths remain independent.
		final int rate = outputRate > 0 ? outputRate : 8000;
		final int minInput = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
		final int minOutput = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
		if (minInput <= 0 || minOutput <= 0) {
			android.widget.Toast.makeText(this, R.string.audio_setup_failed, android.widget.Toast.LENGTH_SHORT).show();
			return;
		}
		// Use mutually exclusive capture states: stop the jack receiver before
		// opening the phone microphone. Two simultaneous AudioRecord instances
		// can be mixed or arbitrated by Android and cause feedback/failed PTT.
		pttActive = true;
		stopListening();
		silencePhoneSpeakerForPtt();
		AudioRecord recorder = null;
		AudioTrack track = null;
		try {
			recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
					AudioFormat.ENCODING_PCM_16BIT, Math.max(minInput * 3, rate / 3 * 2));
			if (recorder.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException("Microphone unavailable");
			// Enable the device's native noise suppression and automatic level control when supported.
			if (NoiseSuppressor.isAvailable()) {
				try {
					pttNoiseSuppressor = NoiseSuppressor.create(recorder.getAudioSessionId());
					if (pttNoiseSuppressor != null) pttNoiseSuppressor.setEnabled(true);
				} catch (RuntimeException effectError) {
					android.util.Log.w("OrfeuszPTT", "Hardware noise suppression unavailable", effectError);
					pttNoiseSuppressor = null;
				}
			}
			// Use Orfeusz software gain and limiter for predictable microphone level.
			// Device AGC is intentionally not enabled because it varies by manufacturer.
			android.media.AudioDeviceInfo builtInMic = findAudioDevice(android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC, true);
			if (builtInMic == null || !recorder.setPreferredDevice(builtInMic))
				throw new IllegalStateException("Built-in microphone route unavailable");
			android.media.AudioAttributes attributes = new android.media.AudioAttributes.Builder()
					.setUsage(android.media.AudioAttributes.USAGE_MEDIA)
					.setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build();
			AudioFormat format = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
					.setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build();
			track = new AudioTrack.Builder().setAudioAttributes(attributes).setAudioFormat(format)
					// A slightly larger queue favours clean speech over minimum latency.
					.setBufferSizeInBytes(Math.max(minOutput * 3, rate / 3 * 2))
					.setTransferMode(AudioTrack.MODE_STREAM).build();
			if (track.getState() != AudioTrack.STATE_INITIALIZED) throw new IllegalStateException("Radio output unavailable");
			// PTT audio must never be routed through the phone loudspeaker.
			applyPttRadioOutputRoute(track);
			pttRecord = recorder;
			pttTrack = track;
			if (!pttActive) throw new IllegalStateException("PTT released during startup");
			recorder.startRecording();
			track.play();
			binding.pttButton.setIconResource(R.drawable.or_ptt_mic_active);
			binding.pttButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffc62828));
			setStatus(getString(R.string.ptt_transmitting));
			final AudioRecord input = recorder;
			final AudioTrack output = track;
			pttThread = new Thread(() -> {
				short[] frame = new short[Math.max(320, rate / 25)];
				
				try {
					while (pttActive && pttRecord == input && pttTrack == output) {
						int count = input.read(frame, 0, frame.length, AudioRecord.READ_BLOCKING);
						if (count < 0) break;
						if (count > 0) {
							// Apply consistent software microphone gain with a soft limiter.
							for (int i = 0; i < count; i++) {
								double amplified = frame[i] * (double) pttMicGain;
								double magnitude = Math.abs(amplified);
								if (magnitude > 28000.0) magnitude = 28000.0 + (magnitude - 28000.0) * 0.18;
								int limited = (int)Math.min(32767.0, magnitude);
								frame[i] = (short)(amplified < 0 ? -limited : limited);
							}

							int written = 0;
							while (pttActive && written < count) {
								int n = output.write(frame, written, count - written, AudioTrack.WRITE_BLOCKING);
								if (n <= 0) break;
								written += n;
							}
						}
					}
				} catch (IllegalStateException e) {
					android.util.Log.w("OrfeuszPTT", "PTT audio stream stopped", e);
				} finally {
					if (pttRecord == input) pttRecord = null;
					if (pttTrack == output) pttTrack = null;
					try { if (input.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) input.stop(); } catch (IllegalStateException ignored) { }
					input.release();
					try { if (output.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) output.stop(); } catch (IllegalStateException ignored) { }
					output.release();
					releasePttEffects();
					runOnUiThread(() -> {
						pttActive = false;
						if (binding != null) {
							binding.pttButton.setIconResource(R.drawable.or_ptt_mic);
		updatePttButtonVisibility();
							binding.pttButton.setContentDescription(getString(R.string.ptt_hold_to_talk));
							binding.pttButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.or_surface_high)));
							startListening();
						}
					});
				}
			}, "OrfeuszPushToTalk");
			pttThread.start();
		} catch (Exception e) {
			pttActive = false;
			pttRecord = null;
			pttTrack = null;
			if (recorder != null) { try { recorder.release(); } catch (Exception ignored) { } }
			if (track != null) { try { track.release(); } catch (Exception ignored) { } }
			binding.pttButton.setIconResource(R.drawable.or_ptt_mic);
			binding.pttButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.or_surface_high)));
			releasePttEffects();
			startListening();
			android.util.Log.e("OrfeuszPTT", "Could not start push-to-talk", e);
			android.widget.Toast.makeText(this, R.string.ptt_start_failed, android.widget.Toast.LENGTH_LONG).show();
		}
	}

	private void releasePttEffects() {
		if (pttNoiseSuppressor != null) {
			try { pttNoiseSuppressor.setEnabled(false); pttNoiseSuppressor.release(); } catch (Exception ignored) { }
			pttNoiseSuppressor = null;
		}
		if (pttAutomaticGainControl != null) {
			try { pttAutomaticGainControl.setEnabled(false); pttAutomaticGainControl.release(); } catch (Exception ignored) { }
			pttAutomaticGainControl = null;
		}
	}

	private void stopPttTransmission() {
		if (!pttActive) return;
		pttActive = false;
		AudioRecord input = pttRecord;
		if (input != null) {
			try { if (input.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) input.stop(); }
			catch (IllegalStateException ignored) { }
		}
		if (binding != null) {
			binding.pttButton.setIconResource(R.drawable.or_ptt_mic);
			binding.pttButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.or_surface_high)));
		}
	}

	private void startListening() {
		if (audioRecord != null) {
			try {
				if (audioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
					audioRecord.startRecording();
					if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING)
						audioRecord.read(recordBuffer, 0, recordBuffer.length);
				}
				if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING)
					setStatus(getString(R.string.listening));
				else
					setStatus(getString(R.string.audio_recording_error));
			} catch (IllegalStateException e) {
				setStatus(getString(R.string.audio_recording_error));
			}
		}
	}

	private void stopListening() {
		if (audioRecord != null) {
			try {
				if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING)
					audioRecord.stop();
			} catch (IllegalStateException ignored) { }
		}
	}

	private void releaseAudioRecord() {
		AudioRecord recorder = audioRecord;
		audioRecord = null;
		if (recorder == null) return;
		try {
			recorder.setRecordPositionUpdateListener(null);
			if (recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING)
				recorder.stop();
		} catch (IllegalStateException ignored) {
		} finally {
			recorder.release();
		}
		if (audioCallbackThread != null) {
			audioCallbackThread.quitSafely();
			audioCallbackThread = null;
			audioCallbackHandler = null;
		}
	}

	void detachAudioForReplacement() {
		releaseAudioRecord();
		releaseReceivedSpeechTrack();
	}

	private void initAudioRecord(boolean restart) {
		if (audioRecord != null) {
			boolean rateChanged = audioRecord.getSampleRate() != recordRate;
			boolean channelChanged = audioRecord.getChannelCount() != (recordChannel == 0 ? 1 : 2);
			boolean sourceChanged = audioRecord.getAudioSource() != audioSource;
			if (!rateChanged && !channelChanged && !sourceChanged)
				return;
			releaseAudioRecord();
		}
		int channelConfig = AudioFormat.CHANNEL_IN_MONO;
		int channelCount = 1;
		if (recordChannel != 0) {
			channelCount = 2;
			channelConfig = AudioFormat.CHANNEL_IN_STEREO;
		}
		int frameSize = sampleSize * channelCount;
		int bufferSize = 2 * Integer.highestOneBit(3 * recordRate) * frameSize;
		try {
			AudioRecord testAudioRecord = new AudioRecord(audioSource, recordRate, channelConfig, audioFormat, bufferSize);
			if (testAudioRecord.getState() == AudioRecord.STATE_INITIALIZED) {
				if (createDecoder(recordRate)) {
					ultrasonicDecoder(Math.abs(carrierFrequency) > 3000);
					audioRecord = testAudioRecord;
					recordCount = recordRate / 50;
						recordBuffer = new short[recordCount * channelCount];
					if (audioCallbackThread == null || !audioCallbackThread.isAlive()) {
						audioCallbackThread = new HandlerThread("OrfeuszAudioCapture");
						audioCallbackThread.start();
						audioCallbackHandler = new Handler(audioCallbackThread.getLooper());
					}
					if (!applyInputRoute(audioRecord)) {
						audioRecord.release();
						audioRecord = null;
						destroyDecoder();
						setStatus(getString(R.string.audio_route_jack_missing));
						return;
					}
					audioRecord.setRecordPositionUpdateListener(recordListener, audioCallbackHandler);
					audioRecord.setPositionNotificationPeriod(recordCount);
					if (restart)
						startListening();
				} else {
					testAudioRecord.release();
					setStatus(getString(R.string.heap_error));
				}
			} else {
				testAudioRecord.release();
				setStatus(getString(R.string.audio_init_failed));
			}
		} catch (IllegalArgumentException e) {
			setStatus(getString(R.string.audio_setup_failed));
		} catch (SecurityException e) {
			setStatus(getString(R.string.audio_permission_denied));
		}
	}

	private void startBackgroundReception() {
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
			return;
		BackgroundReceptionService.retainActivity(this);
		Intent serviceIntent = new Intent(this, BackgroundReceptionService.class);
		try {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
				ContextCompat.startForegroundService(this, serviceIntent);
			else
				startService(serviceIntent);
		} catch (RuntimeException e) {
			setStatus(getString(R.string.background_reception_unavailable));
		}
	}

	void onBackgroundReceptionStopped() {
		stopListening();
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == LOCATION_PERMISSION_REQUEST) {
			boolean granted = false;
			for (int result : grantResults) if (result == PackageManager.PERMISSION_GRANTED) granted = true;
			if (granted) requestLocationForSharing();
			else android.widget.Toast.makeText(this, R.string.location_permission, android.widget.Toast.LENGTH_LONG).show();
			return;
		}
		if (requestCode != permissionID)
			return;
		boolean audioGranted = false;
		boolean locationGranted = false;
		for (int i = 0; i < permissions.length; ++i) {
			if (grantResults[i] != PackageManager.PERMISSION_GRANTED) continue;
			if (permissions[i].equals(Manifest.permission.RECORD_AUDIO)) audioGranted = true;
			if (permissions[i].equals(Manifest.permission.ACCESS_FINE_LOCATION)
					|| permissions[i].equals(Manifest.permission.ACCESS_COARSE_LOCATION)) locationGranted = true;
		}
		if (audioGranted) {
			initAudioRecord(false);
			startBackgroundReception();
		}
		if (locationGranted && locationManager == null) {
			// Permission is ready; location is requested when the map or sharing feature needs it.
		}
	}

	@Override
	protected void onSaveInstanceState(@NonNull Bundle state) {
		state.putInt("nightMode", AppCompatDelegate.getDefaultNightMode());
		state.putInt("outputRate", outputRate);
		state.putInt("outputChannel", outputChannel);
		state.putInt("recordChannel", recordChannel);
		state.putInt("audioSource", audioSource);
		state.putInt("carrierFrequency", carrierFrequency);
		state.putInt("noiseSymbols", noiseSymbols);
		state.putString("callSign", callSign);
		state.putString("draftText", draftText);
		for (int i = 0; i < messages.getCount(); ++i)
			state.putString("m" + i, messages.getItem(i));
		super.onSaveInstanceState(state);
	}


	private void showArchiveSettings() {
		SharedPreferences prefs = getPreferences(Context.MODE_PRIVATE);
		String treeValue = prefs.getString(ARCHIVE_URI_KEY, null);
		String folderLabel = "Nincs kiválasztva";
		if (treeValue != null) {
			try {
				String treeId = DocumentsContract.getTreeDocumentId(Uri.parse(treeValue));
				int separator = treeId.indexOf(':');
				folderLabel = separator >= 0 ? treeId.substring(separator + 1) : treeId;
				if (folderLabel.isEmpty()) folderLabel = "A kiválasztott mappa";
			} catch (Exception ignored) { folderLabel = "A kiválasztott mappa"; }
		}
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle("Beszélgetések biztonsági mentése")
			.setMessage("Mentési mappa: " + folderLabel + "\n\nAz elküldött és beérkezett beszélgetések automatikusan, titkosítva mentődnek ebbe a mappába. Másik készüléken a visszaállításhoz ugyanazt a hívójelet kell megadni.")
			.setPositiveButton(treeValue == null ? "Mappa kiválasztása" : "Mappa módosítása", (d, w) -> {
				Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
				startActivityForResult(intent, ARCHIVE_TREE_REQUEST);
			})
			.setNeutralButton("Mentés most", (d, w) -> {
				if (prefs.getString(ARCHIVE_URI_KEY, null) == null) {
					requestArchiveFolder();
				} else if (callSign == null || callSign.trim().isEmpty()) {
					showStartupCallSignDialog();
				} else {
					saveConversationArchive();
					new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setMessage("A biztonsági mentés elindult.").setPositiveButton("Rendben", null).show();
				}
			})
			.setNegativeButton("Bezárás", null)
			.show();
	}

	private void requestArchiveFolder() {
		if (getPreferences(Context.MODE_PRIVATE).getString(ARCHIVE_URI_KEY, null) != null) {
			tryRestoreArchive();
			return;
		}
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle("Üzenetek mentése")
			.setMessage("Válaszd ki azt a mappát, ahová a beszélgetések mentését kéred. Az elküldött és beérkezett üzenetek ide automatikusan mentődnek. A gépelés alatt álló szöveg nem kerül az archívumba.")
			.setPositiveButton("Mappa kiválasztása", (d,w) -> {
				Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
				startActivityForResult(intent, ARCHIVE_TREE_REQUEST);
			})
			.setNegativeButton("Később", null).show();
	}
	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode != ARCHIVE_TREE_REQUEST || resultCode != RESULT_OK || data == null || data.getData() == null) return;
		Uri tree = data.getData();
		try {
			// The user may choose any document-tree folder supported by Android.
			getContentResolver().takePersistableUriPermission(tree, data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
			getPreferences(Context.MODE_PRIVATE).edit().putString(ARCHIVE_URI_KEY, tree.toString()).apply();
			archiveRestoreAttempted = false;
			tryRestoreArchive();
			scheduleConversationArchiveSave();
		} catch (Exception e) {
			new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setMessage("A mappahozzáférés nem sikerült.").setPositiveButton("Rendben", null).show();
		}
	}
	private SecretKeySpec archiveKey(String ownerCallSign, byte[] salt) throws Exception {
		PBEKeySpec spec = new PBEKeySpec(ownerCallSign.trim().toUpperCase(Locale.ROOT).toCharArray(), salt, 120000, 256);
		byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
		spec.clearPassword();
		return new SecretKeySpec(key, "AES");
	}
	private byte[] archiveCallSignHash(String ownerCallSign) throws Exception {
		return MessageDigest.getInstance("SHA-256").digest(ownerCallSign.trim().toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
	}
	private Uri findArchiveFile(Uri tree) throws Exception {
		String treeId = DocumentsContract.getTreeDocumentId(tree);
		Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId);
		try (Cursor cursor = getContentResolver().query(children, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
			if (cursor != null) while (cursor.moveToNext()) {
				String name = cursor.getString(1);
				if (ARCHIVE_NAME.equals(name)) return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
			}
		}
		return null;
	}
	private void saveConversationArchive() {
		String owner = callSign == null ? "" : callSign.trim();
		String treeValue = getPreferences(Context.MODE_PRIVATE).getString(ARCHIVE_URI_KEY, null);
		if (owner.isEmpty() || treeValue == null) return;
		try {
			Uri tree = Uri.parse(treeValue);
			SharedPreferences prefs = getPreferences(Context.MODE_PRIVATE);
			ByteArrayOutputStream plainBytes = new ByteArrayOutputStream();
			try (DataOutputStream out = new DataOutputStream(plainBytes)) {
				Map<String,?> all = prefs.getAll();
				out.writeInt(all.size());
				for (Map.Entry<String,?> entry : all.entrySet()) {
					Object value = entry.getValue(); out.writeUTF(entry.getKey());
					if (value instanceof String) { out.writeByte(1); out.writeUTF((String)value); }
					else if (value instanceof Integer) { out.writeByte(2); out.writeInt((Integer)value); }
					else if (value instanceof Boolean) { out.writeByte(3); out.writeBoolean((Boolean)value); }
					else if (value instanceof Long) { out.writeByte(4); out.writeLong((Long)value); }
					else if (value instanceof Float) { out.writeByte(5); out.writeFloat((Float)value); }
					else if (value instanceof Set) { out.writeByte(6); Set<?> set=(Set<?>)value; out.writeInt(set.size()); for(Object item:set) out.writeUTF(String.valueOf(item)); }
					else { out.writeByte(0); }
				}
			}
			byte[] salt = new byte[16], nonce = new byte[12];
			java.security.SecureRandom random = new java.security.SecureRandom(); random.nextBytes(salt); random.nextBytes(nonce);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, archiveKey(owner, salt), new GCMParameterSpec(128, nonce));
			cipher.updateAAD(archiveCallSignHash(owner));
			byte[] encrypted = cipher.doFinal(plainBytes.toByteArray());
			ByteArrayOutputStream fileBytes = new ByteArrayOutputStream();
			try (DataOutputStream out = new DataOutputStream(fileBytes)) {
				out.write(new byte[]{'O','R','C','H'}); out.writeInt(1); out.write(archiveCallSignHash(owner)); out.write(salt); out.write(nonce); out.writeInt(encrypted.length); out.write(encrypted);
			}
			ContentResolver resolver = getContentResolver();
			Uri existing = findArchiveFile(tree);
			if (existing != null) DocumentsContract.deleteDocument(resolver, existing);
			Uri created = DocumentsContract.createDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)), "application/octet-stream", ARCHIVE_NAME);
			if (created == null) throw new IllegalStateException("Archive create failed");
			try (OutputStream out = resolver.openOutputStream(created, "w")) { if (out == null) throw new IllegalStateException("Archive stream failed"); out.write(fileBytes.toByteArray()); out.flush(); }
		} catch (Exception e) { android.util.Log.e("OrfeuszArchive", "Archive save failed", e); }
	}
	private void tryRestoreArchive() {
		if (archiveRestoreAttempted) return;
		String owner = callSign == null ? "" : callSign.trim();
		String treeValue = getPreferences(Context.MODE_PRIVATE).getString(ARCHIVE_URI_KEY, null);
		if (owner.isEmpty() || treeValue == null) return;
		archiveRestoreAttempted = true;
		try {
			Uri tree = Uri.parse(treeValue), file = findArchiveFile(tree);
			if (file == null) { saveConversationArchive(); return; }
			byte[] bytes;
			try (InputStream in = getContentResolver().openInputStream(file); ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
				if (in == null) return; byte[] chunk = new byte[8192]; int n; while ((n=in.read(chunk))>0) buffer.write(chunk,0,n); bytes=buffer.toByteArray();
			}
			try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
				byte[] magic=new byte[4]; in.readFully(magic);
				if (magic[0]!='O'||magic[1]!='R'||magic[2]!='C'||magic[3]!='H'||in.readInt()!=1) return;
				byte[] hash=new byte[32]; in.readFully(hash);
				if (!MessageDigest.isEqual(hash, archiveCallSignHash(owner))) {
					new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setTitle("Másik hívójel").setMessage("A mentés másik hívójelhez tartozik, ezért nem állítható vissza.").setPositiveButton("Rendben", null).show(); return;
				}
				byte[] salt=new byte[16], nonce=new byte[12]; in.readFully(salt); in.readFully(nonce);
				int length=in.readInt(); if(length<0||length>bytes.length) return; byte[] encrypted=new byte[length]; in.readFully(encrypted);
				Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
				cipher.init(Cipher.DECRYPT_MODE, archiveKey(owner,salt), new GCMParameterSpec(128,nonce)); cipher.updateAAD(hash);
				byte[] plain=cipher.doFinal(encrypted);
				SharedPreferences.Editor edit=getPreferences(Context.MODE_PRIVATE).edit();
				try(DataInputStream data=new DataInputStream(new ByteArrayInputStream(plain))) {
					int count=data.readInt(); if(count<0||count>10000) return;
					for(int i=0;i<count;i++) {
						String key=data.readUTF(); int type=data.readByte();
						switch(type) {
							case 1: edit.putString(key,data.readUTF()); break;
							case 2: edit.putInt(key,data.readInt()); break;
							case 3: edit.putBoolean(key,data.readBoolean()); break;
							case 4: edit.putLong(key,data.readLong()); break;
							case 5: edit.putFloat(key,data.readFloat()); break;
							case 6: int size=data.readInt(); if(size<0||size>10000)return; Set<String> set=new LinkedHashSet<>(); for(int j=0;j<size;j++)set.add(data.readUTF()); edit.putStringSet(key,set); break;
							default: break;
						}
					}
				}
				edit.putString(ARCHIVE_URI_KEY, tree.toString()).apply();
				SharedPreferences restored = getPreferences(Context.MODE_PRIVATE);
				messages.clear();
				for (int i = 0; i < 100; i++) { String item = restored.getString("m" + i, null); if (item != null) messages.add(item); }
				Set<String> restoredPartners = restored.getStringSet("or_partners", new LinkedHashSet<>());
				partners.clear(); if (restoredPartners != null) partners.addAll(restoredPartners);
				if (binding != null && binding.messages != null) { binding.messages.setAdapter(messages); scrollChatToLatest(); }
				if (!restored.getBoolean("archiveRestoreNoticeShown", false)) {
					restored.edit().putBoolean("archiveRestoreNoticeShown", true).apply();
					scheduleConversationArchiveSave();
					new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setTitle("Üzenetek visszaállítva").setMessage("A mentett beszélgetések sikeresen visszaálltak.").setPositiveButton("Rendben", null).show();
				}
			}
		} catch (Exception e) { android.util.Log.e("OrfeuszArchive", "Archive restore failed", e); }
	}

	private void storeSettings() {
		SharedPreferences pref = getPreferences(Context.MODE_PRIVATE);
		SharedPreferences.Editor edit = pref.edit();
		edit.putInt("nightMode", AppCompatDelegate.getDefaultNightMode());
		edit.putInt("outputRate", outputRate);
		edit.putInt("outputChannel", outputChannel);
		edit.putInt("recordChannel", recordChannel);
		edit.putInt("audioSource", audioSource);
		edit.putInt("carrierFrequency", carrierFrequency);
		edit.putInt("noiseSymbols", noiseSymbols);
		edit.putString("callSign", callSign);
		edit.putBoolean("vibrationEnabled", vibrationEnabled);
		edit.putBoolean("messageSoundEnabled", messageSoundEnabled);
		edit.putInt("audioRouteMode", audioRouteMode);
		edit.putFloat("pttMicGain", pttMicGain);
		edit.putBoolean("pttWakeToneEnabled", pttWakeToneEnabled);
		edit.putInt("vibrationDuration", vibrationDuration);
		edit.putInt("vibrationPause", vibrationPause);
		edit.putInt("vibrationRepeats", vibrationRepeats);
		edit.putString("draftText", draftText);
		for (int i = 0; i < messages.getCount(); ++i)
			edit.putString("m" + i, messages.getItem(i));
		edit.apply();
	}

	private void scheduleConversationArchiveSave() {
		archiveDebounceHandler.removeCallbacks(archiveSaveRunnable);
		archiveDebounceHandler.postDelayed(archiveSaveRunnable, 1200L);
	}

	@Override
	protected void onCreate(Bundle state) {
		super.onCreate(state);
		// Allow the radio interface to remain usable over the secure keyguard.
		// Do not dismiss the user's PIN/pattern/password lock.
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
			setShowWhenLocked(true);
			setTurnScreenOn(true);
		} else {
			getWindow().addFlags(
					android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
							| android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
		}
		configuredPttKeyCode = getPreferences(Context.MODE_PRIVATE).getInt("or_physical_ptt_key", KeyEvent.KEYCODE_UNKNOWN);
		messages = new MessageAdapter(this);
		audioSource = MediaRecorder.AudioSource.DEFAULT;
		final int defaultSampleRate = 8000;
		final int defaultCarrierFrequency = 1500;
		final int defaultNoiseSymbols = 6;
		final String defaultCallSign = "";
		final String defaultDraftText = "";
		if (state == null) {
			SharedPreferences pref = getPreferences(Context.MODE_PRIVATE);
			AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
			outputRate = defaultSampleRate;
			recordRate = outputRate;
			outputChannel = pref.getInt("outputChannel", 0);
			recordChannel = pref.getInt("recordChannel", 0);
			audioSource = pref.getInt("audioSource", MediaRecorder.AudioSource.DEFAULT);
			carrierFrequency = pref.getInt("carrierFrequency", defaultCarrierFrequency);
			noiseSymbols = pref.getInt("noiseSymbols", defaultNoiseSymbols);
			callSign = pref.getString("callSign", defaultCallSign);
			if ("ANONYMOUS".equalsIgnoreCase(callSign)) callSign = "";
			vibrationEnabled = pref.getBoolean("vibrationEnabled", true);
			messageSoundEnabled = pref.getBoolean("messageSoundEnabled", true);
			audioRouteMode = pref.getInt("audioRouteMode", ROUTE_AUTO);
			pttMicGain = Math.max(1.0f, Math.min(5.0f, pref.getFloat("pttMicGain", 2.0f)));
			// The radio VOX needs the short wake burst before microphone speech.
			// Respect the user's setting; keep it enabled on fresh installations.
			pttWakeToneEnabled = true; // Mandatory VOX opening burst, always routed to the radio jack.
			vibrationDuration = pref.getInt("vibrationDuration", 180);
			vibrationPause = pref.getInt("vibrationPause", 120);
			vibrationRepeats = pref.getInt("vibrationRepeats", 2);
			for (Map.Entry<String,?> entry : pref.getAll().entrySet())
				if (entry.getKey().startsWith(SENDER_COLOR_PREFIX) && entry.getValue() instanceof Integer)
					senderColors.put(entry.getKey().substring(SENDER_COLOR_PREFIX.length()), (Integer) entry.getValue());
			partners.addAll(pref.getStringSet("or_partners", Collections.emptySet()));
			draftText = pref.getString("draftText", defaultDraftText);
			for (int i = 0; i < 100; ++i) {
				String mesg = pref.getString("m" + i, null);
				if (mesg != null)
					messages.add(mesg);
			}
		} else {
			AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
			outputRate = defaultSampleRate;
			recordRate = outputRate;
			outputChannel = state.getInt("outputChannel", 0);
			recordChannel = state.getInt("recordChannel", 0);
			audioSource = state.getInt("audioSource", MediaRecorder.AudioSource.DEFAULT);
			carrierFrequency = state.getInt("carrierFrequency", defaultCarrierFrequency);
			noiseSymbols = state.getInt("noiseSymbols", defaultNoiseSymbols);
			callSign = state.getString("callSign", defaultCallSign);
			audioRouteMode = getPreferences(Context.MODE_PRIVATE).getInt("audioRouteMode", ROUTE_AUTO);
			messageSoundEnabled = getPreferences(Context.MODE_PRIVATE).getBoolean("messageSoundEnabled", true);
			if ("ANONYMOUS".equalsIgnoreCase(callSign)) callSign = "";
			SharedPreferences savedPrefs = getPreferences(Context.MODE_PRIVATE);
			for (Map.Entry<String,?> entry : savedPrefs.getAll().entrySet())
				if (entry.getKey().startsWith(SENDER_COLOR_PREFIX) && entry.getValue() instanceof Integer)
					senderColors.put(entry.getKey().substring(SENDER_COLOR_PREFIX.length()), (Integer) entry.getValue());
			partners.addAll(savedPrefs.getStringSet("or_partners", Collections.emptySet()));
			draftText = state.getString("draftText", defaultDraftText);
			for (int i = 0; i < 100; ++i) {
				String mesg = state.getString("m" + i, null);
				if (mesg != null)
					messages.add(mesg);
			}
		}
		EdgeToEdge.enable(this);
		binding = ActivityMainBinding.inflate(getLayoutInflater());
		voiceWarningView = binding.voiceWarning;
		handler = new Handler(getMainLooper());
		setContentView(binding.getRoot());
		installChatScrollChrome();
		setChatChromeVisible(true);
		AppUpdater.cleanupAfterSuccessfulInstall(this);
		receiveLevelView = new ReceiveLevelView(this, getString(R.string.audio_level_meter));
		LinearLayout meterRow = new LinearLayout(this);
		meterRow.setOrientation(LinearLayout.HORIZONTAL);
		meterRow.setGravity(Gravity.CENTER_VERTICAL);
		LinearLayout.LayoutParams meterParams = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				(int)(26 * getResources().getDisplayMetrics().density));
		meterParams.topMargin = (int)(3 * getResources().getDisplayMetrics().density);
		meterParams.bottomMargin = (int)(8 * getResources().getDisplayMetrics().density);
		meterRow.addView(receiveLevelView, meterParams);
		((LinearLayout) binding.getRoot()).addView(meterRow, 0,
				new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		if (getSupportActionBar() != null) {
			ActionBar bar = getSupportActionBar();
			LinearLayout header = new LinearLayout(this);
			header.setGravity(Gravity.CENTER_VERTICAL);
			header.setOrientation(LinearLayout.HORIZONTAL);
			ImageView logo = new ImageView(this);
			int iconSize = (int) (42 * getResources().getDisplayMetrics().density);
			logo.setImageResource(R.drawable.orfeusz_exact);
			logo.setContentDescription(getString(R.string.app_name));
			header.addView(logo, new LinearLayout.LayoutParams(iconSize, iconSize));
			TextView title = new TextView(this);
			title.setText(R.string.app_name);
			title.setTextColor(getColor(R.color.white));
			title.setSingleLine(true);
			title.setEllipsize(android.text.TextUtils.TruncateAt.END);
			title.setPadding((int)(10 * getResources().getDisplayMetrics().density), 0, 0, 0);
			TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 12, 21, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
			LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
			titleParams.gravity = Gravity.CENTER_VERTICAL;
			header.addView(title, titleParams);
			bar.setDisplayShowTitleEnabled(false);
			bar.setDisplayShowHomeEnabled(false);
			bar.setDisplayShowCustomEnabled(true);
			bar.setCustomView(header, new ActionBar.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_VERTICAL));
		}
		binding.callsignLayout.setHint(getString(R.string.group_channel));
		binding.callsignInput.setHint(getString(R.string.group_channel));
		binding.callsignInput.setInputType(InputType.TYPE_CLASS_NUMBER);
		binding.callsignInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
		binding.callsignInput.setText(getPreferences(Context.MODE_PRIVATE).getString("groupChannel", ""));
		binding.callsignLayout.setError(null);
		binding.pingButton.setOnClickListener(v -> transmitAvailability());
		binding.partnersButton.setOnClickListener(v -> showPartnerList());
		binding.sendLocationButton.setOnClickListener(v -> requestLocationForSharing());
		binding.pttButton.setOnTouchListener((view, event) -> {
			switch (event.getActionMasked()) {
				case MotionEvent.ACTION_DOWN:
					view.getParent().requestDisallowInterceptTouchEvent(true);
					view.setPressed(true);
					startPttTransmission();
					return true;
				case MotionEvent.ACTION_UP:
				case MotionEvent.ACTION_CANCEL:
				case MotionEvent.ACTION_OUTSIDE:
				case MotionEvent.ACTION_POINTER_UP:
					view.setPressed(false);
					stopPttTransmission();
					view.getParent().requestDisallowInterceptTouchEvent(false);
					view.performClick();
					return true;
			}
			return true;
		});
		binding.pttButton.setIconResource(R.drawable.or_ptt_mic);
		binding.pttButton.setOnClickListener(v -> { /* Press-and-hold is handled by the touch listener. */ });
		binding.deleteMessagesButton.setOnClickListener(v -> deleteMessages());
		TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(binding.callsignInput, 9, 17, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
		binding.callsignInput.setSelection(binding.callsignInput.getText().length());
		binding.callsignInput.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence value, int start, int count, int after) { }
			@Override public void onTextChanged(CharSequence value, int start, int before, int count) {
				if (activePrivatePartner == null) {
					String channel = value.toString().replaceAll("[^0-9]", "");
					if (!channel.equals(value.toString())) { binding.callsignInput.setText(channel); binding.callsignInput.setSelection(channel.length()); return; }
					storeChannelSetting("groupChannel", channel);
					return;
				}
				String normalized = value.toString().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9/]", "");
				if (!normalized.equals(value.toString())) { binding.callsignInput.setText(normalized); binding.callsignInput.setSelection(normalized.length()); return; }
				callSign = normalized; binding.callsignLayout.setError(null); storeSettings();
			}
			@Override public void afterTextChanged(Editable value) { }
		});
		handleInsets();
		stagedCFO = new float[1];
		stagedMode = new int[1];
		stagedCall = new byte[10];
		payload = new byte[170];
		binding.messages.setAdapter(messages);
		resetChatScrollChrome();
		android.view.GestureDetector chatSwipe = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
			@Override public boolean onFling(android.view.MotionEvent e1, android.view.MotionEvent e2, float vx, float vy) {
				float dx = e2.getX() - e1.getX();
				if (Math.abs(dx) < 100 || Math.abs(e2.getY() - e1.getY()) > Math.abs(dx)) return false;
				if (dx < 0) {
					if (activePrivatePartner == null) {
						String next = lastPrivatePartner;
						if (next == null && !partners.isEmpty()) next = new ArrayList<>(partners).get(0);
						if (next != null) openPrivateChat(next);
					} else openNextPrivateChat();
					return true;
				}
				if (activePrivatePartner != null) { closePrivateChat(); return true; }
				return false;
			}
		});
		binding.messages.setOnTouchListener((v, event) -> {
			if (activePrivatePartner != null && event.getAction() == MotionEvent.ACTION_DOWN) showPrivateBackHint();
			trackChatChromeTouch(event);
			chatSwipe.onTouchEvent(event);
			return false;
		});
		binding.messages.setOnItemClickListener((parent, view, position, id) -> {
			if (position < 0 || position >= messages.getCount()) return;
			String stored = messages.getItem(position);
			if (stored == null) return;
			String raw = stored.startsWith(OUTGOING_MARKER) ? stored.substring(OUTGOING_MARKER.length()) : stored;
			if (!raw.startsWith(LOCATION_MARKER)) return;
			int markerEnd = raw.indexOf("]]");
			if (markerEnd < 0) return;
			String[] coordinates = raw.substring(LOCATION_MARKER.length(), markerEnd).split(",", 2);
			if (coordinates.length != 2) return;
			try {
				Intent intent = new Intent(this, MapActivity.class);
				intent.putExtra("location_latitude", Double.parseDouble(coordinates[0]));
				intent.putExtra("location_longitude", Double.parseDouble(coordinates[1]));
				String[] messageFields = raw.substring(markerEnd + 2).split("\\n", 2)[0].split(" - ", 3);
				if (messageFields.length > 1) intent.putExtra("location_callsign", messageFields[1].trim());
				startActivity(intent);
			} catch (NumberFormatException ignored) { }
		});
		binding.messages.setOnItemLongClickListener((parent, view, position, id) -> {
			boolean privateMode = activePrivatePartner != null;
			int itemCount = privateMode ? privateDisplayMessages.size() : messages.getCount();
			if (position < 0 || position >= itemCount) return true;

			// Only the newest actual message in the currently open conversation may be resent.
			int latestMessage = itemCount - 1;
			while (latestMessage >= 0) {
				String candidate = privateMode ? privateDisplayMessages.get(latestMessage) : messages.getItem(latestMessage);
				if (candidate == null || !candidate.startsWith(DATE_MARKER)) break;
				latestMessage--;
			}
			String stored = privateMode ? privateDisplayMessages.get(position) : messages.getItem(position);
			// A failed decode can request the sender to repeat their last transmission.
			if (stored != null && !stored.startsWith(OUTGOING_MARKER) && !stored.startsWith(DATE_MARKER)) {
				String[] failedLines = stored.split("\\n", 2);
				String[] failedHeader = failedLines[0].split(" - ", 3);
				if (failedHeader.length > 2 && failedHeader[2].equals(getString(R.string.decoding_failed))) {
					if (ensureCallSign()) {
						if (privateMode && activePrivatePartner != null) {
							String resendId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
							String wire = "ORMSG1|D|" + activePrivatePartner + "|" + resendId + "|ORCTRL1|RESEND|P";
							transmitRawPayload(wire);
						} else {
							try {
								long failedAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(failedHeader[0]).getTime();
								long age = Math.max(0L, System.currentTimeMillis() - failedAt);
								String target = failedHeader[1].trim();
								transmitRawPayload("ORCTRL1|RESEND|G|" + target + "|" + age);
							} catch (java.text.ParseException ignored) { }
						}
						android.widget.Toast.makeText(this, R.string.resend_request_sent, android.widget.Toast.LENGTH_SHORT).show();
					}
					return true;
				}
			}
			if (position != latestMessage) return true;
			// Only our own latest message can be resent.
			if (stored == null || !stored.startsWith(OUTGOING_MARKER)) return true;
			String raw = stored.substring(OUTGOING_MARKER.length());
			if (raw.startsWith(DELIVERED_MARKER)) raw = raw.substring(DELIVERED_MARKER.length());
			// GPS reports have their own location-sharing workflow.
			if (raw.startsWith(LOCATION_MARKER)) return true;

			String[] parts = raw.split("\\n", 2);
			String[] headerParts = parts[0].split(" - ", 3);
			String info = headerParts.length > 2 ? headerParts[2].replaceFirst(":$", "") : "";
			String resendText = info.equals(getString(R.string.sent_ping)) ? "" : (parts.length > 1 ? parts[1] : "");
			if (privateMode) sendPrivateMessage(activePrivatePartner, resendText);
			else transmitMessage(resendText);
			return true;
		});
		binding.messageInput.setText(draftText);
		binding.messageInput.setFilters(new android.text.InputFilter[]{(source, start, finish, dest, dstart, dend) -> {
			String current = dest.toString();
			String candidate = current.substring(0, dstart) + source.subSequence(start, finish) + current.substring(dend);
			int bytes = candidate.getBytes(StandardCharsets.UTF_8).length;
			int overhead = activePrivatePartner == null ? 0 : ("ORMSG1|D|" + activePrivatePartner + "|12345678|").getBytes(StandardCharsets.UTF_8).length;
			return bytes + overhead > 170 ? "" : null;
		}});
		binding.messageInput.addTextChangedListener(new TextWatcher() {
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
				if (activePrivatePartner == null) draftText = s.toString();
				else privateDrafts.put(activePrivatePartner, s.toString());
				updateMessageCapacity(binding.messageCapacity, s.toString());
				storeSettings();
			}
			@Override public void afterTextChanged(Editable s) { }
		});
		binding.messageInput.setOnEditorActionListener((view, actionId, event) -> {
			boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN;
			if (actionId == EditorInfo.IME_ACTION_SEND || enter) { sendCurrentMessage(); return true; }
			return false;
		});
		updateMessageCapacity(binding.messageCapacity, draftText);
		initAudioTrack();

		List<String> permissions = new ArrayList<>();
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
			permissions.add(Manifest.permission.RECORD_AUDIO);
			setStatus(getString(R.string.audio_permission_denied));
		} else {
			initAudioRecord(false);
			startBackgroundReception();
		}
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
				&& ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
			permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
			permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
		}
		if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
			permissions.add(Manifest.permission.POST_NOTIFICATIONS);
		if (!permissions.isEmpty())
			ActivityCompat.requestPermissions(this, permissions.toArray(new String[0]), permissionID);

		String message = extractIntent(getIntent());
		if (message != null)
			binding.messageInput.setText(message);
		if (callSign == null || callSign.trim().isEmpty())
			showStartupCallSignDialog();
		else requestArchiveFolder();
	}

	@Override public void onBackPressed() {
		if (activePrivatePartner != null) closePrivateChat();
		// The Android Back action always returns to the shared chat; it never exits here.
	}

	private void handleInsets() {
		ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
			Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
			v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
			return insets;
		});
	}

	@Override
	protected void onNewIntent(Intent intent) {
		super.onNewIntent(intent);
		String message = extractIntent(intent);
		if (message != null)
			binding.messageInput.setText(message);
	}

	private String extractIntent(Intent intent) {
		String action = intent.getAction();
		if (action == null)
			return null;
		if (!action.equals(Intent.ACTION_SEND))
			return null;
		String type = intent.getType();
		if (type == null)
			return null;
		if (!type.equals("text/plain"))
			return null;
		return intent.getStringExtra(Intent.EXTRA_TEXT);
	}

	private int detectBestSampleRate() {
		int[] candidates = {48000, 44100, 32000, 16000, 8000};
		for (int rate : candidates) {
			int inputBuffer = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, audioFormat);
			int outputBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, audioFormat);
			if (inputBuffer <= 0 || outputBuffer <= 0) continue;
			AudioRecord testRecord = null;
			AudioTrack testTrack = null;
			try {
				testRecord = new AudioRecord(MediaRecorder.AudioSource.DEFAULT, rate,
						AudioFormat.CHANNEL_IN_MONO, audioFormat, Math.max(inputBuffer * 2, rate / 4));
				testTrack = new AudioTrack(AudioManager.STREAM_MUSIC, rate,
						AudioFormat.CHANNEL_OUT_MONO, audioFormat, Math.max(outputBuffer * 2, rate / 4),
						AudioTrack.MODE_STREAM);
				if (testRecord.getState() == AudioRecord.STATE_INITIALIZED && testTrack.getState() == AudioTrack.STATE_INITIALIZED)
					return rate;
			} catch (IllegalArgumentException | SecurityException ignored) {
			} finally {
				if (testRecord != null) testRecord.release();
				if (testTrack != null) testTrack.release();
			}
		}
		return 8000;
	}

	private void addPartner(String sender) {
		String key = sender == null ? "" : sender.trim().toUpperCase(Locale.ROOT);
		if (key.isEmpty() || key.equalsIgnoreCase(callSign)) return;
		if (partners.add(key)) {
			getSenderColor(key);
			getPreferences(Context.MODE_PRIVATE).edit().putStringSet("or_partners", new LinkedHashSet<>(partners)).apply();
			scheduleConversationArchiveSave();
		}
	}
	private String privateStoreKey(String partner) { return "or_dm_" + partner.toUpperCase(Locale.ROOT); }
	private List<String> loadPrivateMessages(String partner) {
		String raw = getPreferences(Context.MODE_PRIVATE).getString(privateStoreKey(partner), "");
		List<String> items = new ArrayList<>();
		if (!raw.isEmpty()) for (String line : raw.split("\\\\n|\\n")) if (!line.isEmpty()) items.add(line);
		return items;
	}
	private void savePrivateMessages(String partner, List<String> items) {
		getPreferences(Context.MODE_PRIVATE).edit().putString(privateStoreKey(partner), android.text.TextUtils.join("\n", items)).apply();
		scheduleConversationArchiveSave();
	}
	private String encodePrivateItem(String direction, String id, String body, String state) {
		return encodePrivateItem(direction, id, body, state, null);
	}
	private String encodePrivateItem(String direction, String id, String body, String state, String quality) {
		String encoded = android.util.Base64.encodeToString(body.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
		String item = direction + "|" + id + "|" + encoded + "|" + state + "|" + new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(new Date());
		return quality == null ? item : item + "|" + quality;
	}
	private String decodePrivateBody(String item) {
		try { String[] parts = item.split("\\|", 4); return new String(android.util.Base64.decode(parts[2], android.util.Base64.NO_WRAP), StandardCharsets.UTF_8); }
		catch (Exception ignored) { return ""; }
	}
	private void transmitRawPayload(String text) {
		if (audioTrack == null || text.getBytes(StandardCharsets.UTF_8).length > 170) return;
		stopListening();
		byte[] data = Arrays.copyOf(text.getBytes(StandardCharsets.UTF_8), payload.length);
		configureEncoder(data, callTerm(), carrierFrequency, noiseSymbols, false);
		for (int i = 0; i < 5; ++i) { produceEncoder(outputBuffer, outputChannel); audioTrack.write(outputBuffer, 0, outputBuffer.length); }
		audioTrack.play();
		setStatus(getString(R.string.transmitting));
	}
	private void transmitAvailability() {
		if (!ensureCallSign()) return;
		String id = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
		activeNetworkPings.put(id, System.currentTimeMillis());
		while (activeNetworkPings.size() > 8) activeNetworkPings.remove(activeNetworkPings.keySet().iterator().next());
		seenNetworkPings.add(id);
		addLine(callSign.trim(), getString(R.string.sent_ping));
		// A single broadcast ping replaces the old HELLO + delayed PING pair.
		transmitRawPayload("ORPING1|" + id + "|" + callSign.trim());
		handler.postDelayed(() -> activeNetworkPings.remove(id), 30000L);
	}

	private void handleNetworkPing(String sender, String wire) {
		String[] parts = wire.split("\\|", 3);
		if (parts.length != 3 || !parts[1].matches("[A-Fa-f0-9]{8}")
				|| !parts[2].trim().equalsIgnoreCase(sender) || sender.equalsIgnoreCase(callSign)) return;
		String id = parts[1].toUpperCase(Locale.ROOT);
		if (!seenNetworkPings.add(id)) return;
		while (seenNetworkPings.size() > 128) seenNetworkPings.remove(seenNetworkPings.iterator().next());
		addPartner(sender);
		handler.postDelayed(() -> sendNetworkPong(id, 0), 2000L + pingRandom.nextInt(13001));
	}

	private void sendNetworkPong(String id, int attempt) {
		if (attempt >= 12 || callSign == null || callSign.trim().isEmpty()) return;
		boolean busy = pttActive || (audioTrack != null && audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING);
		if (busy) {
			handler.postDelayed(() -> sendNetworkPong(id, attempt + 1), 1200L + pingRandom.nextInt(1800));
			return;
		}
		transmitRawPayload("ORPONG1|" + id + "|" + callSign.trim());
	}

	private void handleNetworkPong(String sender, String wire) {
		String[] parts = wire.split("\\|", 3);
		if (parts.length != 3 || !parts[1].matches("[A-Fa-f0-9]{8}")
				|| !parts[2].trim().equalsIgnoreCase(sender)) return;
		String id = parts[1].toUpperCase(Locale.ROOT);
		Long startedAt = activeNetworkPings.get(id);
		if (startedAt == null || System.currentTimeMillis() - startedAt > 30000L) return;
		String responderKey = id + "|" + sender.toUpperCase(Locale.ROOT);
		if (!seenNetworkPongResponses.add(responderKey)) return;
		while (seenNetworkPongResponses.size() > 128)
			seenNetworkPongResponses.remove(seenNetworkPongResponses.iterator().next());
		addPartner(sender);
		addLine(sender, getString(R.string.availability_message, sender));
	}
	private void resendLastGroupMessage(String requester, String targetCall, String ageValue) {
		if (callSign == null || !callSign.trim().equalsIgnoreCase(targetCall == null ? "" : targetCall.trim())) return;
		long age;
		try { age = Long.parseLong(ageValue); } catch (NumberFormatException ignored) { return; }
		if (age < 0L || age > 7L * 24L * 60L * 60L * 1000L) return;
		long now = System.currentTimeMillis();
		long cutoff = now - age;
		String key = "or_last_auto_resend_group_" + requester.toUpperCase(Locale.ROOT);
		long previous = getPreferences(Context.MODE_PRIVATE).getLong(key, 0L);
		if (now - previous < 10000L) return;
		SimpleDateFormat messageTime = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
		for (int i = messages.getCount() - 1; i >= 0; i--) {
			String stored = messages.getItem(i);
			if (stored == null || stored.startsWith(DATE_MARKER) || !stored.startsWith(OUTGOING_MARKER)) continue;
			String raw = stored.substring(OUTGOING_MARKER.length());
			if (raw.startsWith(DELIVERED_MARKER)) raw = raw.substring(DELIVERED_MARKER.length());
			if (raw.startsWith(LOCATION_MARKER)) continue;
			String[] parts = raw.split("\\n", 2);
			String[] header = parts[0].split(" - ", 3);
			if (header.length < 3) continue;
			long sentAt;
			try { sentAt = messageTime.parse(header[0]).getTime(); } catch (java.text.ParseException ignored) { continue; }
			if (sentAt > cutoff) continue;
			String info = header[2].replaceFirst(":$", "");
			if (!info.equals(getString(R.string.transmitted))) continue;
			String body = parts.length > 1 ? parts[1] : "";
			if (body.startsWith("ORCTRL1|")) continue;
			getPreferences(Context.MODE_PRIVATE).edit().putLong(key, now).apply();
			transmitMessage(body);
			addLine(requester, getString(R.string.decode_retry_completed, requester));
			return;
		}
	}
	private void resendLastPrivateMessage(String requester) {
		long now = System.currentTimeMillis();
		String key = "or_last_auto_resend_private_" + requester.toUpperCase(Locale.ROOT);
		long previous = getPreferences(Context.MODE_PRIVATE).getLong(key, 0L);
		if (now - previous < 10000L) return;
		List<String> saved = loadPrivateMessages(requester);
		for (int i = saved.size() - 1; i >= 0; i--) {
			String[] fields = saved.get(i).split("\\|", 4);
			if (fields.length < 3 || !fields[0].equals("O")) continue;
			String body = decodePrivateBody(saved.get(i));
			if (body.isEmpty() || body.startsWith("ORCTRL1|")) continue;
			getPreferences(Context.MODE_PRIVATE).edit().putLong(key, now).apply();
			sendPrivateMessage(requester, body);
			addLine(requester, getString(R.string.decode_retry_completed, requester));
			return;
		}
	}
	private void handlePrivateMessage(String sender, String wire, String receivedQuality) {
		String[] parts = wire.split("\\|", 5);
		if (parts.length != 5 || !parts[2].equalsIgnoreCase(callSign) || parts[3].isEmpty()) return;
		if ("ORCTRL1|RESEND|P".equals(parts[4])) {
			handler.postDelayed(() -> {
				transmitRawPayload("ORMSG1|A|" + parts[3]);
				handler.postDelayed(() -> resendLastPrivateMessage(sender), 2500L);
			}, 1800L);
			return;
		}
		if ("ORCTRL1|GPS|P".equals(parts[4])) {
			handler.postDelayed(() -> {
				transmitRawPayload("ORMSG1|A|" + parts[3]);
				boolean sharingAllowed = getPreferences(Context.MODE_PRIVATE).getBoolean("or_gps_sharing_enabled", true);
				if (!sharingAllowed) return;
				addLine(sender, getString(R.string.gps_request_notice, sender));
				try {
					if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
							&& ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
					LocationManager lm = (LocationManager)getSystemService(Context.LOCATION_SERVICE);
					Location best = null;
					if (lm != null) for (String provider : lm.getProviders(true)) {
						Location candidate = lm.getLastKnownLocation(provider);
						if (candidate != null && (best == null || candidate.getTime() > best.getTime())) best = candidate;
					}
					if (best != null) sendPrivateMessage(sender, String.format(Locale.US, "ORGPS1|%.6f|%.6f", best.getLatitude(), best.getLongitude()));
				} catch (SecurityException ignored) { }
			}, 1800L);
			return;
		}
		if (parts[4].startsWith("ORGPS1|")) {
			String[] gps = parts[4].split("\\|");
			if (gps.length == 3) try {
				double lat = Double.parseDouble(gps[1]), lon = Double.parseDouble(gps[2]);
				if (lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
					String coordinates = String.format(Locale.US, "%.6f,%.6f", lat, lon);
					long receivedAt = System.currentTimeMillis();
					int color = getSenderColor(sender);
					getSharedPreferences("operator_locations", Context.MODE_PRIVATE).edit()
						.putString("operatorLocation_" + sender.toUpperCase(Locale.ROOT), coordinates)
						.putLong("operatorLocationTime_" + sender.toUpperCase(Locale.ROOT), receivedAt)
						.putInt(SENDER_COLOR_PREFIX + sender.toUpperCase(Locale.ROOT), color).apply();
					List<String> saved = loadPrivateMessages(sender);
					saved.add(encodePrivateItem("I", parts[3], "GPS: " + coordinates, "received"));
					savePrivateMessages(sender, saved);
					if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
				}
			} catch (NumberFormatException ignored) { }
			handler.postDelayed(() -> transmitRawPayload("ORMSG1|A|" + parts[3]), 1800L);
			return;
		}
		addPartner(sender);
		List<String> saved = loadPrivateMessages(sender);
		boolean duplicate = false;
		for (String item : saved) {
			String[] existing = item.split("\\|", 4);
			if (existing.length > 1 && existing[1].equals(parts[3])) { duplicate = true; break; }
		}
		if (!duplicate) {
			saved.add(encodePrivateItem("I", parts[3], parts[4], "received", receivedQuality));
			savePrivateMessages(sender, saved);
		}
		if (activePrivatePartner == null || !sender.equalsIgnoreCase(activePrivatePartner)) openPrivateChat(sender);
		else refreshPrivateChat();
		handler.postDelayed(() -> transmitRawPayload("ORMSG1|A|" + parts[3]), 1800L);
		notifyForMessage();
	}
	private void handlePrivateAck(String sender, String wire) {
		String[] parts = wire.split("\\|", 3);
		if (parts.length != 3) return;
		List<String> saved = loadPrivateMessages(sender);
		for (int i = 0; i < saved.size(); i++) {
			String[] item = saved.get(i).split("\\|", 6);
			if (item.length >= 4 && item[0].equals("O") && item[1].equals(parts[2]))
				saved.set(i, item[0] + "|" + item[1] + "|" + item[2] + "|delivered"
						+ (item.length >= 5 ? "|" + item[4] : "")
						+ (item.length >= 6 ? "|" + item[5] : ""));
		}
		savePrivateMessages(sender, saved);
		if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
	}
	private void sendPrivateMessage(String partner, String body) {
		if (!ensureCallSign()) return;
		String id = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String wire = "ORMSG1|D|" + partner + "|" + id + "|" + body;
		if (wire.getBytes(StandardCharsets.UTF_8).length > 170) {
			android.widget.Toast.makeText(this, R.string.private_too_long, android.widget.Toast.LENGTH_LONG).show();
			return;
		}
		List<String> saved = loadPrivateMessages(partner);
		saved.add(encodePrivateItem("O", id, body, "sent") + "|" + System.currentTimeMillis());
		scheduleResendHint();
		savePrivateMessages(partner, saved);
		refreshPrivateChat();
		transmitRawPayload(wire);
	}
	private void showPartnerList() {
		List<String> names = new ArrayList<>(partners);
		Collections.sort(names);
		if (names.isEmpty()) {
			new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setTitle(R.string.partners_title)
				.setMessage(R.string.partners_empty).setPositiveButton(R.string.close, null).show();
			return;
		}
		LinearLayout list = new LinearLayout(this);
		list.setOrientation(LinearLayout.VERTICAL);
		int pad = (int)(8 * getResources().getDisplayMetrics().density);
		for (String name : names) {
			LinearLayout item = new LinearLayout(this);
			item.setGravity(Gravity.CENTER_VERTICAL);
			item.setPadding(pad, pad / 2, pad, pad / 2);
			TextView label = new TextView(this);
			label.setText(name);
			label.setTextColor(contrastingTextColor(getSenderColor(name)));
			label.setTypeface(null, android.graphics.Typeface.BOLD);
			label.setTextSize(16);
			label.setGravity(Gravity.CENTER_VERTICAL);
			GradientDrawable bg = new GradientDrawable();
			bg.setColor(getSenderColor(name));
			bg.setCornerRadius(16 * getResources().getDisplayMetrics().density);
			label.setBackground(bg);
			label.setPadding(pad * 2, pad * 2, pad, pad * 2);
			LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0, (int)(54 * getResources().getDisplayMetrics().density), 1f);
			item.addView(label, nameParams);
			ImageView gps = new ImageView(this);
			gps.setImageResource(android.R.drawable.ic_menu_mylocation);
			gps.setColorFilter(getColor(R.color.or_green));
			gps.setContentDescription("GPS-helyzet lekérése: " + name);
			gps.setPadding(pad * 2, pad, pad * 2, pad);
			gps.setOnClickListener(v -> requestPartnerLocation(name));
			item.addView(gps, new LinearLayout.LayoutParams((int)(56 * getResources().getDisplayMetrics().density), (int)(54 * getResources().getDisplayMetrics().density)));
			label.setOnClickListener(v -> {
				openPrivateChat(name);
			});
			list.addView(item);
		}
		android.widget.ScrollView scroll = new android.widget.ScrollView(this);
		scroll.addView(list);
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setTitle(R.string.partners_title)
			.setView(scroll).setNegativeButton(R.string.close, null).show();
	}
	private void requestPartnerLocation(String partner) {
		if (partner == null || partner.trim().isEmpty() || !ensureCallSign()) return;
		String target = partner.trim().toUpperCase(Locale.ROOT);
		android.widget.Toast.makeText(this, "GPS-helyzet lekérése: " + target, android.widget.Toast.LENGTH_SHORT).show();
		getPreferences(Context.MODE_PRIVATE).edit()
				.putString("or_pending_gps_request_target", target).apply();
		transmitRawPayload("ORCTRL1|GPS|G|" + target);
	}

	private void handleGroupGpsRequest(String requester, String wire) {
		String[] parts = wire.split("\\|", 4);
		if (parts.length != 4 || !parts[0].equals("ORCTRL1") || !parts[1].equals("GPS")
				|| !parts[2].equals("G") || !parts[3].trim().equalsIgnoreCase(callSign.trim())
				|| requester.equalsIgnoreCase(callSign)) return;
		boolean sharingAllowed = getPreferences(Context.MODE_PRIVATE).getBoolean("or_gps_sharing_enabled", true);
		if (!sharingAllowed) return;
		addLine(requester, getString(R.string.gps_request_notice, requester));
		handler.postDelayed(this::requestLocationForSharing, 1800L);
	}
	private void openPrivateChat(String partner) {
		if (partner == null || partner.trim().isEmpty()) return;
		if (activePrivatePartner == null) draftText = binding.messageInput.getText().toString();
		activePrivatePartner = partner.trim().toUpperCase(Locale.ROOT);
		lastPrivatePartner = activePrivatePartner;
		if (privateHeader == null) {
			privateHeader = new LinearLayout(this);
			privateHeader.setGravity(Gravity.CENTER_VERTICAL);
			privateHeader.setOrientation(LinearLayout.HORIZONTAL);
			privateHeader.setPadding(6, 0, 6, 0);
			privateHeaderTitle = new TextView(this);
			privateHeaderTitle.setTextColor(getColor(R.color.white)); privateHeaderTitle.setTextSize(15);
			privateHeaderTitle.setTypeface(null, android.graphics.Typeface.BOLD);
			privateHeader.addView(privateHeaderTitle, new LinearLayout.LayoutParams(0, -2, 1f));
			TextView channelLabel = new TextView(this);
			channelLabel.setText("CH"); channelLabel.setTextColor(getColor(R.color.or_text_secondary));
			channelLabel.setTextSize(14); channelLabel.setTypeface(null, android.graphics.Typeface.BOLD);
			channelLabel.setPadding(6, 0, 5, 0);
			privateHeader.addView(channelLabel, new LinearLayout.LayoutParams(-2, 48));
			privateChannelInput = new EditText(this);
			privateChannelInput.setSingleLine(true);
			privateChannelInput.setInputType(InputType.TYPE_CLASS_NUMBER);
			privateChannelInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
			privateChannelInput.setTextColor(getColor(R.color.white));
			privateChannelInput.setTextSize(16);
			privateChannelInput.setGravity(Gravity.CENTER);
			privateChannelInput.setHint("—");
			privateChannelInput.setHintTextColor(getColor(R.color.or_text_secondary));
			privateChannelInput.setPadding(4, 0, 4, 0);
			GradientDrawable channelBackground = new GradientDrawable();
			channelBackground.setColor(getColor(R.color.or_surface));
			channelBackground.setCornerRadius(8 * getResources().getDisplayMetrics().density);
			channelBackground.setStroke(Math.max(1, (int)getResources().getDisplayMetrics().density), getColor(R.color.or_green));
			privateChannelInput.setBackground(channelBackground);
			LinearLayout.LayoutParams channelParams = new LinearLayout.LayoutParams((int)(58 * getResources().getDisplayMetrics().density), (int)(40 * getResources().getDisplayMetrics().density));
			privateHeader.addView(privateChannelInput, channelParams);
			privateChannelInput.setText(getPreferences(Context.MODE_PRIVATE).getString("privateChannel_" + activePrivatePartner, ""));
			privateChannelInput.addTextChangedListener(new TextWatcher() {
				@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
				@Override public void onTextChanged(CharSequence s, int start, int before, int count) {
					storeChannelSetting("privateChannel_" + activePrivatePartner, s.toString());
				}
				@Override public void afterTextChanged(Editable s) { }
			});
		}
		View[] privateHeaderActions = {binding.pingButton, binding.partnersButton,
				binding.sendLocationButton, binding.deleteMessagesButton};
		ViewGroup controlsRow = (ViewGroup) binding.callsignLayout.getParent();
		for (int i = 0; i < privateHeaderActions.length; i++) {
			View action = privateHeaderActions[i];
			if (action.getParent() instanceof ViewGroup) ((ViewGroup) action.getParent()).removeView(action);
			LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
					(int)(38 * getResources().getDisplayMetrics().density),
					(int)(40 * getResources().getDisplayMetrics().density));
			actionParams.leftMargin = (int)(2 * getResources().getDisplayMetrics().density);
			privateHeader.addView(action, Math.min(1 + i, privateHeader.getChildCount()), actionParams);
		}
		List<String> orderedPartners = new ArrayList<>(partners);
		Collections.sort(orderedPartners);
		int partnerPosition = orderedPartners.indexOf(activePrivatePartner) + 1;
		String partnerCounter = orderedPartners.size() > 1 ? "  (" + partnerPosition + "/" + orderedPartners.size() + ")" : "";
		privateHeaderTitle.setText("Közvetlen " + activePrivatePartner + partnerCounter);
		String savedPrivateChannel = getPreferences(Context.MODE_PRIVATE).getString("privateChannel_" + activePrivatePartner, "");
		privateChannelInput.setText(savedPrivateChannel);
		if (savedPrivateChannel.trim().isEmpty()) showPrivateChannelDialog(activePrivatePartner);
		else showPrivateReturnChannelDialog(activePrivatePartner, savedPrivateChannel);
		binding.callsignLayout.setVisibility(View.GONE);
		LinearLayout root = (LinearLayout) binding.getRoot();
		if (privateHeader.getParent() == null) root.addView(privateHeader, 1);
		privateMessageAdapter = new MessageAdapter(this, privateDisplayMessages);
		binding.messages.setAdapter(privateMessageAdapter);
		resetChatScrollChrome();
		binding.messageInput.setText(privateDrafts.getOrDefault(activePrivatePartner, ""));
		refreshPrivateChat();

	}
	private void showPrivateChannelDialog(String partner) {
		LinearLayout content = new LinearLayout(this);
		content.setOrientation(LinearLayout.VERTICAL);
		content.setPadding(24, 8, 24, 4);
		TextView warning = new TextView(this);
		warning.setText("A „privát” beszélgetéshez át kell állítanod a rádiódat egy másik csatornára.\n\nElőtte a csoportos beszélgetésben egyeztessétek, melyik csatornát vagy frekvenciát használjátok!");
		warning.setTextColor(getColor(R.color.white)); warning.setTextSize(16);
		content.addView(warning);
		TextView target = new TextView(this);
		target.setText("Kiválasztott partner: " + partner);
		target.setTextColor(getColor(R.color.or_green)); target.setTextSize(15);
		target.setTypeface(null, android.graphics.Typeface.BOLD); target.setPadding(0, 12, 0, 2);
		content.addView(target);
		TextView arrow = new TextView(this);
		arrow.setText("↓  Ide írd a „privát” beszélgetés csatornaszámát (CH)");
		arrow.setTextColor(getColor(R.color.or_green)); arrow.setTextSize(14);
		arrow.setTypeface(null, android.graphics.Typeface.BOLD); arrow.setPadding(0, 10, 0, 8);
		content.addView(arrow);
		EditText channel = new EditText(this);
		channel.setSingleLine(true); channel.setInputType(InputType.TYPE_CLASS_NUMBER);
		channel.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
		channel.setTextColor(getColor(R.color.white)); channel.setHintTextColor(getColor(R.color.or_text_secondary));
		channel.setHint("CH – legfeljebb 3 számjegy"); channel.setTextSize(18); channel.setGravity(Gravity.CENTER);
		channel.setBackground(privateChannelInput.getBackground().getConstantState().newDrawable().mutate());
		channel.setText(getPreferences(Context.MODE_PRIVATE).getString("privateChannel_" + partner, ""));
		content.addView(channel, new LinearLayout.LayoutParams(-1, (int)(52 * getResources().getDisplayMetrics().density)));
		AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle("Csatornaváltás szükséges")
			.setView(content)
			.setPositiveButton("Rendben", (d, which) -> {
				String value = channel.getText().toString().replaceAll("[^0-9]", "");
				storeChannelSetting("privateChannel_" + partner, value);
				if (partner.equals(activePrivatePartner) && privateChannelInput != null) privateChannelInput.setText(value);
			})
			.setNegativeButton("Később", null).create();
		dialog.setOnShowListener(d -> channel.requestFocus());
		dialog.show();
	}
	private void showPrivateReturnChannelDialog(String partner, String channel) {
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle("Váltás a „privát” csatornára")
			.setMessage("Állítsd át a rádiódat a kiválasztott partnerrel folytatott beszélgetés csatornájára.\n\nPartner: " + partner + "\n„Privát” csatorna: CH " + channel)
			.setPositiveButton("Rendben", null).show();
	}
	private void showPrivateBackHint() {
		if (activePrivatePartner == null) return;
		if (privateBackHint == null) {
			privateBackHint = new TextView(this);
			privateBackHint.setTextColor(Color.BLACK); privateBackHint.setTextSize(14); privateBackHint.setLineSpacing(0, 1.0f);
			privateBackHint.setTypeface(null, android.graphics.Typeface.BOLD);
			privateBackHint.setGravity(Gravity.CENTER); privateBackHint.setPadding(16, 10, 16, 10);
			GradientDrawable bg = new GradientDrawable(); bg.setColor(getColor(R.color.or_green));
			bg.setCornerRadius(24 * getResources().getDisplayMetrics().density); privateBackHint.setBackground(bg);
			privateBackHint.setElevation(12 * getResources().getDisplayMetrics().density);
			privateBackHint.setOnClickListener(v -> closePrivateChat());
		}
		privateBackHint.setText(partners.size() > 1
				? "←  Balra csúsztatva: következő partner\n➜  Jobbra csúsztatva: csoportos beszélgetés"
				: "➜  Jobbra csúsztatva: csoportos beszélgetés");
		if (privateBackHint.getParent() == null && binding.messages.getParent() instanceof android.widget.FrameLayout) {
			android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
			lp.topMargin = (int)(12 * getResources().getDisplayMetrics().density);
			((android.widget.FrameLayout) binding.messages.getParent()).addView(privateBackHint, lp);
		}
		privateBackHint.setVisibility(View.VISIBLE);
		if (privateBackHintAnimator == null) {
			privateBackHintAnimator = ObjectAnimator.ofFloat(privateBackHint, View.TRANSLATION_X, -14f, 14f);
			privateBackHintAnimator.setDuration(700);
			privateBackHintAnimator.setRepeatMode(ValueAnimator.REVERSE);
			privateBackHintAnimator.setRepeatCount(ValueAnimator.INFINITE);
		}
		if (!privateBackHintAnimator.isRunning()) privateBackHintAnimator.start();
	}
	private void closePrivateChat() {
		if (activePrivatePartner != null) privateDrafts.put(activePrivatePartner, binding.messageInput.getText().toString());
		activePrivatePartner = null;
		if (privateBackHintAnimator != null) privateBackHintAnimator.cancel();
		if (privateBackHint != null) { privateBackHint.setVisibility(View.GONE); privateBackHint.setTranslationX(0f); }
		if (privateHeader != null && privateHeader.getParent() instanceof ViewGroup)
			((ViewGroup) privateHeader.getParent()).removeView(privateHeader);
		View[] groupHeaderActions = {binding.pingButton, binding.partnersButton,
				binding.sendLocationButton, binding.deleteMessagesButton};
		ViewGroup controlsRow = (ViewGroup) binding.callsignLayout.getParent();
		for (View action : groupHeaderActions) {
			if (action.getParent() instanceof ViewGroup) ((ViewGroup) action.getParent()).removeView(action);
			LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
					(int)(44 * getResources().getDisplayMetrics().density),
					(int)(44 * getResources().getDisplayMetrics().density));
			if (action != binding.pingButton)
				actionParams.leftMargin = (int)(2 * getResources().getDisplayMetrics().density);
			controlsRow.addView(action, actionParams);
		}
		binding.callsignLayout.setVisibility(View.VISIBLE);
		binding.callsignLayout.setHint(getString(R.string.group_channel));
		binding.callsignInput.setHint(getString(R.string.group_channel));
		binding.callsignInput.setInputType(InputType.TYPE_CLASS_NUMBER);
		binding.callsignInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
		binding.callsignInput.setText(getPreferences(Context.MODE_PRIVATE).getString("groupChannel", ""));
		binding.messages.setAdapter(messages);
		binding.messageInput.setText(draftText);
		// Adapter replacement resets ListView selection to the first row.
		// Re-apply the chat's newest-message position after the group adapter is attached.
		resetChatScrollChrome();
		binding.messages.post(this::scrollChatToLatest);

		showGroupChannelDialog();
	}
	private void showGroupChannelDialog() {
		String groupChannel = getPreferences(Context.MODE_PRIVATE).getString("groupChannel", "").trim();
		String message = "Most állítsd vissza a rádiódat a csoportos beszélgetés csatornájára.";
		if (!groupChannel.isEmpty()) message += "\n\nCsoportos csatorna: CH " + groupChannel;
		message += "\n\nA csoportos kommunikáció folytatásához válts vissza erre a csatornára.";
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle("Vissza a csoportos csatornára")
			.setMessage(message)
			.setPositiveButton("Rendben", null)
			.show();
	}
	private void refreshPrivateChat() {
		if (activePrivatePartner == null) return;
		privateChatMessages.clear(); privateChatMessages.addAll(loadPrivateMessages(activePrivatePartner));
		privateDisplayMessages.clear();
		String previousDate = "";
		for (String item : privateChatMessages) {
			String[] parts = item.split("\\|", 6);
			if (parts.length < 3) continue;
			String itemDate = parts.length >= 5 ? parts[4] : todayDatePrefix();
			if (!itemDate.equals(previousDate)) {
				privateDisplayMessages.add(DATE_MARKER + itemDate);
				previousDate = itemDate;
			}
			String sender = parts[0].equals("O") ? (callSign == null ? "" : callSign.trim()) : activePrivatePartner;
			String entry = getString(R.string.title_message, "", sender,
					parts[0].equals("O") ? getString(R.string.transmitted) : getString(R.string.received), decodePrivateBody(item));
			String quality = parts.length >= 6 ? parts[5] : null;
			privateDisplayMessages.add((parts[0].equals("O") ? OUTGOING_MARKER + (parts.length >= 4 && parts[3].equals("delivered") ? DELIVERED_MARKER : "") : "")
					+ qualityPrefix(quality) + entry);
		}
		if (privateMessageAdapter != null) privateMessageAdapter.notifyDataSetChanged();
		scrollChatToLatest();
	}

	private static final String PRIVATE_CHAT_COLOR_PREFIX = "privateChatColor_";
	private static final int[] PRIVATE_CHAT_OUTGOING_PALETTE = {0xFFFF00FF,0xFF40C4FF,0xFFFF8A65,0xFFB39DDB,0xFFFFD180,0xFFF48FB1,0xFF80DEEA,0xFFFFAB91,0xFFCE93D8,0xFFFFCC80};

	private int getPrivateChatOutgoingColor(String partner) {
		String key = partner.trim().toUpperCase(Locale.ROOT);
		SharedPreferences preferences = getPreferences(Context.MODE_PRIVATE);
		String preferenceKey = PRIVATE_CHAT_COLOR_PREFIX + key;
		if (preferences.contains(preferenceKey)) return preferences.getInt(preferenceKey, PRIVATE_CHAT_OUTGOING_PALETTE[0]);
		Set<Integer> usedColors = new LinkedHashSet<>();
		for (String knownPartner : partners) {
			String knownKey = PRIVATE_CHAT_COLOR_PREFIX + knownPartner.trim().toUpperCase(Locale.ROOT);
			if (preferences.contains(knownKey)) usedColors.add(preferences.getInt(knownKey, Color.TRANSPARENT));
		}
		List<Integer> available = new ArrayList<>();
		for (int color : PRIVATE_CHAT_OUTGOING_PALETTE) if (!usedColors.contains(color)) available.add(color);
		int chosen;
		if (!available.isEmpty()) chosen = available.get(colorRandom.nextInt(available.size()));
		else {
			while (true) {
				float hue = colorRandom.nextFloat() * 360f;
				if (hue >= 75f && hue <= 165f) continue;
				chosen = Color.HSVToColor(new float[]{hue, 0.48f + colorRandom.nextFloat() * 0.35f, 0.88f + colorRandom.nextFloat() * 0.12f});
				if (!usedColors.contains(chosen)) break;
			}
		}
		preferences.edit().putInt(preferenceKey, chosen).apply();
		return chosen;
	}

	private int contrastingTextColor(int backgroundColor) {
		int red = Color.red(backgroundColor), green = Color.green(backgroundColor), blue = Color.blue(backgroundColor);
		double luminance = (0.2126 * red + 0.7152 * green + 0.0722 * blue) / 255.0;
		return luminance >= 0.58 ? Color.BLACK : Color.WHITE;
	}

	private void openNextPrivateChat() {
		if (partners.isEmpty()) return;
		List<String> ordered = new ArrayList<>(partners);
		Collections.sort(ordered);
		int current = ordered.indexOf(activePrivatePartner);
		String next = ordered.get((current + 1 + ordered.size()) % ordered.size());
		if (next.equals(activePrivatePartner) && ordered.size() == 1) return;
		openPrivateChat(next);
	}

	private int getSenderColor(String sender) {
		sender = sender.trim().toUpperCase(Locale.ROOT);
		Integer existing = senderColors.get(sender);
		if (existing != null) return existing;
		SharedPreferences savedPreferences = getPreferences(Context.MODE_PRIVATE);
		if (savedPreferences.contains(SENDER_COLOR_PREFIX + sender)) {
			int savedColor = savedPreferences.getInt(SENDER_COLOR_PREFIX + sender, SENDER_PALETTE[0]);
			senderColors.put(sender, savedColor);
			return savedColor;
		}
		List<Integer> available = new ArrayList<>();
		for (int color : SENDER_PALETTE) if (!senderColors.containsValue(color)) available.add(color);
		int chosen;
		if (!available.isEmpty()) chosen = available.get(colorRandom.nextInt(available.size()));
		else {
			boolean unique;
			do { float hue = colorRandom.nextFloat() * 360f; chosen = Color.HSVToColor(new float[]{hue, 0.92f, 1f}); unique = !senderColors.containsValue(chosen); } while (!unique);
		}
		senderColors.put(sender, chosen);
		getPreferences(Context.MODE_PRIVATE).edit().putInt(SENDER_COLOR_PREFIX + sender, chosen).apply();
		return chosen;
	}

	private boolean ensureCallSign() {
		if (callSign != null && !callSign.trim().isEmpty()) return true;
		binding.callsignLayout.setError(getString(R.string.callsign_required));
		binding.callsignInput.requestFocus();
		return false;
	}

	private void showStartupCallSignDialog() {
		EditText input = new EditText(this);
		input.setSingleLine(true);
		input.setHint(R.string.call_hint);
		input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
		input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(9)});
		input.setText(callSign == null ? "" : callSign);
		input.setSelection(input.length());
		LinearLayout container = new LinearLayout(this);
		container.setOrientation(LinearLayout.VERTICAL);
		int padding = (int) (24 * getResources().getDisplayMetrics().density);
		container.setPadding(padding, 0, padding, 0);
		container.addView(input);
		AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.call_sign)
				.setMessage(R.string.callsign_required)
				.setView(container)
				.setCancelable(false)
				.setPositiveButton(R.string.okay, null)
				.create();
		dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
			String normalized = input.getText().toString().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9/]", "");
			if (normalized.isEmpty()) {
				input.setError(getString(R.string.callsign_required));
				return;
			}
			callSign = normalized;
			binding.callsignInput.setText(normalized);
			binding.callsignLayout.setError(null);
			storeSettings();
			if (getPreferences(Context.MODE_PRIVATE).getString(ARCHIVE_URI_KEY, null) == null) requestArchiveFolder(); else tryRestoreArchive();
			dialog.dismiss();
		}));
		dialog.show();
	}

	private void updatePttButtonVisibility() {
		if (binding == null || binding.pttButton == null) return;
		binding.pttButton.setVisibility(configuredPttKeyCode == KeyEvent.KEYCODE_UNKNOWN ? View.VISIBLE : View.GONE);
	}

	private void showPttKeySettings() {
		String selected = configuredPttKeyCode == KeyEvent.KEYCODE_UNKNOWN ? getString(R.string.ptt_key_not_set) : KeyEvent.keyCodeToString(configuredPttKeyCode);
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.ptt_key_title)
				.setMessage(getString(R.string.ptt_key_current, selected))
				.setPositiveButton(R.string.ptt_key_capture, (dialog, which) -> {
					capturingPttKey = true;
					AlertDialog capture = new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
							.setTitle(R.string.ptt_key_press_now).setMessage(R.string.ptt_key_prompt)
							.setNegativeButton(R.string.cancel, (d, w) -> capturingPttKey = false).create();
					capture.setOnKeyListener((d, keyCode, event) -> {
						if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) return true;
						if (keyCode == KeyEvent.KEYCODE_ENDCALL) {
							android.widget.Toast.makeText(this, R.string.ptt_key_forbidden, android.widget.Toast.LENGTH_SHORT).show(); return true;
						}
					if (keyCode == KeyEvent.KEYCODE_UNKNOWN || keyCode == KeyEvent.KEYCODE_POWER || keyCode == KeyEvent.KEYCODE_HOME || keyCode == KeyEvent.KEYCODE_BACK) return true;
					configuredPttKeyCode = keyCode;
					updatePttButtonVisibility();
					getPreferences(Context.MODE_PRIVATE).edit().putInt("or_physical_ptt_key", keyCode).apply();
					capturingPttKey = false; d.dismiss();
					android.widget.Toast.makeText(this, getString(R.string.ptt_key_saved, KeyEvent.keyCodeToString(keyCode)), android.widget.Toast.LENGTH_LONG).show();
					return true;
					});
					capture.setOnCancelListener(d -> capturingPttKey = false); capture.show();
				}).setNeutralButton(R.string.ptt_key_clear, (dialog, which) -> {
					configuredPttKeyCode = KeyEvent.KEYCODE_UNKNOWN;
					updatePttButtonVisibility();
					getPreferences(Context.MODE_PRIVATE).edit().remove("or_physical_ptt_key").apply();
				}).setNegativeButton(R.string.close, null).show();
	}

	private void showGpsSharingSetting() {
		boolean enabled = getPreferences(Context.MODE_PRIVATE).getBoolean("or_gps_sharing_enabled", true);
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.gps_sharing_title)
				.setMultiChoiceItems(new String[]{getString(R.string.gps_sharing_enabled)}, new boolean[]{enabled}, (dialog, which, checked) -> {
					getPreferences(Context.MODE_PRIVATE).edit().putBoolean("or_gps_sharing_enabled", checked).apply();
				}).setPositiveButton(R.string.okay, null).show();
	}

	private void showAudioSettingsMenu() {
		String[] rows = {getString(R.string.input), getString(R.string.output), getString(R.string.audio_route)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.audio_settings)
				.setItems(rows, (dialog, which) -> {
					if (which == 0) showInputSettingsMenu();
					else if (which == 1) showOutputSettingsMenu();
					else showAudioRouteSettings();
				}).setNegativeButton(R.string.close, null).show();
	}

	private void showAudioRouteSettings() {
		String[] options = {getString(R.string.audio_route_auto), getString(R.string.audio_route_jack), getString(R.string.audio_route_internal)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setTitle(R.string.audio_route)
				.setSingleChoiceItems(options, audioRouteMode, (dialog, which) -> {
					audioRouteMode = which;
					storeSettings();
					releaseAudioRecord();
					initAudioRecord(true);
					if (audioTrack != null) {
						if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) audioTrack.stop();
						audioTrack.release();
						audioTrack = null;
					}
					initAudioTrack();
					applyOutputRoute(audioTrack);
					dialog.dismiss();
					if (audioRouteMode == ROUTE_JACK && (findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, true) == null
							|| (findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, false) == null
							&& findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, false) == null))) {
						new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setMessage(R.string.audio_route_jack_missing)
								.setPositiveButton(R.string.okay, null).show();
					}
				}).setNegativeButton(R.string.back, (dialog, which) -> showAudioSettingsMenu()).show();
	}

	private void showInputSettingsMenu() {
		String[] rows = {getString(R.string.audio_source), getString(R.string.channel), getString(R.string.ptt_audio_settings)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.input)
				.setItems(rows, (dialog, which) -> {
					if (which == 0) showAudioSourceSettings();
					else if (which == 1) showInputChannelSettings();
					else showPttAudioSettings();
				}).setNegativeButton(R.string.back, (dialog, which) -> showAudioSettingsMenu()).show();
	}

	private void showPttAudioSettings() {
		LinearLayout panel = new LinearLayout(this);
		panel.setOrientation(LinearLayout.VERTICAL);
		panel.setPadding(24, 8, 24, 8);
		TextView gainLabel = new TextView(this);
		gainLabel.setTextColor(getColor(R.color.white));
		gainLabel.setText(getString(R.string.ptt_mic_gain_value, pttMicGain));
		panel.addView(gainLabel);
		SeekBar gain = new SeekBar(this);
		gain.setMax(40);
		gain.setProgress(Math.round((pttMicGain - 1.0f) * 10.0f));
		panel.addView(gain);
		gain.setOnSeekBarChangeListener(simpleSeekBar(value ->
				gainLabel.setText(getString(R.string.ptt_mic_gain_value, 1.0f + value / 10.0f))));
		CheckBox wakeTone = new CheckBox(this);
		wakeTone.setText(R.string.ptt_vox_wake_tone);
		wakeTone.setTextColor(getColor(R.color.white));
		wakeTone.setChecked(true);
		wakeTone.setEnabled(false);
		panel.addView(wakeTone);
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.ptt_audio_settings)
				.setView(panel)
				.setPositiveButton(R.string.okay, (dialog, which) -> {
					pttMicGain = 1.0f + gain.getProgress() / 10.0f;
					pttWakeToneEnabled = true;
					storeSettings();
				}).setNegativeButton(R.string.cancel, null).show();
	}

	private void showOutputSettingsMenu() {
		String[] rows = {getString(R.string.channel), getString(R.string.carrier_frequency),
				getString(R.string.vox_opening_time)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.output)
				.setItems(rows, (dialog, which) -> {
					switch (which) {
						case 0: showOutputChannelSettings(); break;
						case 1: setCarrierFrequency(); break;
						case 2: showNoiseSettings(); break;
					}
				}).setNegativeButton(R.string.back, (dialog, which) -> showAudioSettingsMenu()).show();
	}

	private void showInputChannelSettings() {
		String[] options = {getString(R.string.channel_default), getString(R.string.channel_first),
				getString(R.string.channel_second), getString(R.string.channel_summation),
				getString(R.string.channel_analytic)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.input)
				.setSingleChoiceItems(options, recordChannel, (dialog, which) -> {
					recordChannel = which;
					storeSettings();
					initAudioRecord(true);
					dialog.dismiss();
					showInputSettingsMenu();
				}).setNegativeButton(R.string.back, (dialog, which) -> showInputSettingsMenu()).show();
	}

	private void showOutputChannelSettings() {
		String[] options = {getString(R.string.output_mono), getString(R.string.output_left),
				getString(R.string.output_right), getString(R.string.output_analytic)};
		int[] values = {0, 1, 2, 4};
		int checked = 0;
		for (int i = 0; i < values.length; i++) if (outputChannel == values[i]) checked = i;
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.output)
				.setSingleChoiceItems(options, checked, (dialog, which) -> {
					outputChannel = values[which];
					initAudioTrack();
					storeSettings();
					dialog.dismiss();
					showOutputSettingsMenu();
				}).setNegativeButton(R.string.back, (dialog, which) -> showOutputSettingsMenu()).show();
	}

	private void showAudioSourceSettings() {
		String[] labels = {getString(R.string.source_default), getString(R.string.source_microphone),
				getString(R.string.source_camcorder), getString(R.string.source_voice_recognition),
				getString(R.string.source_unprocessed)};
		int[] values = {MediaRecorder.AudioSource.DEFAULT, MediaRecorder.AudioSource.MIC,
				MediaRecorder.AudioSource.CAMCORDER, MediaRecorder.AudioSource.VOICE_RECOGNITION,
				MediaRecorder.AudioSource.UNPROCESSED};
		int checked = 0;
		for (int i = 0; i < values.length; i++) if (audioSource == values[i]) checked = i;
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.audio_source)
				.setSingleChoiceItems(labels, checked, (dialog, which) -> {
					audioSource = values[which];
					storeSettings();
					initAudioRecord(true);
					dialog.dismiss();
					showInputSettingsMenu();
				}).setNegativeButton(R.string.back, (dialog, which) -> showInputSettingsMenu()).show();
	}

	private void showNoiseSettings() {
		String[] labels = {getString(R.string.disable), getString(R.string.quarter_second),
				getString(R.string.half_second), getString(R.string.one_second),
				getString(R.string.two_seconds), getString(R.string.four_seconds)};
		int[] values = {0, 1, 3, 6, 11, 22};
		int checked = 0;
		for (int i = 0; i < values.length; i++) if (noiseSymbols == values[i]) checked = i;
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.vox_opening_time)
				.setSingleChoiceItems(labels, checked, (dialog, which) -> {
					setNoiseSymbols(values[which]);
					dialog.dismiss();
					showOutputSettingsMenu();
				}).setNegativeButton(R.string.back, (dialog, which) -> showOutputSettingsMenu()).show();
	}


	private void setNoiseSymbols(int newNoiseSymbols) {
		noiseSymbols = newNoiseSymbols;
		storeSettings();
	}


	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		getMenuInflater().inflate(R.menu.menu_main, menu);
		return true;
	}

	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		int id = item.getItemId();
		if (id == R.id.action_update) {
			AppUpdater.check(this);
			return true;
		}
		if (id == R.id.action_radar) {
			Intent mapIntent = new Intent(this, MapActivity.class);
			mapIntent.putExtra("open_radar", id == R.id.action_radar);
			startActivity(mapIntent);
			return true;
		}
		if (id == R.id.action_call_sign) { editCallSign(); return true; }
		if (id == R.id.action_force_quit) {
			confirmExit();
			return true;
		}
		if (id == R.id.action_audio_settings) {
			showAudioSettingsMenu();
			return true;
		}
		if (id == R.id.action_conversation_backup) {
			showArchiveSettings();
			return true;
		}
		if (id == R.id.action_vibration_settings) {
			showVibrationSettings();
			return true;
		}
		if (id == R.id.action_physical_ptt) {
			showPttKeySettings();
			return true;
		}
		if (id == R.id.action_gps_sharing) {
			showGpsSharingSetting();
			return true;
		}
		if (id == R.id.action_privacy_policy) {
			showTextPage(getString(R.string.privacy_policy), getString(R.string.privacy_policy_text));
			return true;
		}
		if (id == R.id.action_about) {
			showTextPage(getString(R.string.about), getString(R.string.about_text, getVersionString()));
			return true;
		}
		return super.onOptionsItemSelected(item);
	}

	@Nullable
	private String getVersionString() {
		String version;
		try {
			PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
			version = packageInfo.versionName;
		} catch (PackageManager.NameNotFoundException ignored) {
			version = "N/A";
		}
		return version;
	}

	private void deleteMessages() {
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle(R.string.delete_messages)
			.setMessage("Mit szeretnél törölni?")
			.setPositiveButton("Mai nap üzenetei", (dialog, which) -> deleteTodayMessages())
			.setNegativeButton("Összes beszélgetés", (dialog, which) -> deleteAllConversations())
			.setNeutralButton(R.string.cancel, null).show();
	}
	private String todayDatePrefix() { return new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(new Date()); }
	private String privateItemDate(String item) {
		String[] parts = item.split("\\|", 5);
		return parts.length >= 5 ? parts[4] : todayDatePrefix();
	}
	private void deleteTodayMessages() {
		String today = todayDatePrefix();
		List<String> keep = new ArrayList<>();
		for (int i = 0; i < messages.getCount(); i++) {
			String item = messages.getItem(i);
			if (item != null && !item.contains(today.replace(".", "-"))) keep.add(item);
		}
		messages.clear(); for (String item : keep) messages.add(item);
		storeSettings();
		for (String partner : new ArrayList<>(partners)) {
			List<String> saved = loadPrivateMessages(partner);
			saved.removeIf(item -> privateItemDate(item).equals(today));
			savePrivateMessages(partner, saved);
		}
		if (activePrivatePartner != null) refreshPrivateChat();
	}
	private void deleteAllConversations() {
		messages.clear();
		SharedPreferences pref = getPreferences(Context.MODE_PRIVATE);
		SharedPreferences.Editor editor = pref.edit();
		for (String key : pref.getAll().keySet()) if (key.matches("m[0-9]+") || key.startsWith("or_dm_")) editor.remove(key);
		editor.remove("or_partners"); editor.apply();
		partners.clear(); privateDrafts.clear();
		if (activePrivatePartner != null) refreshPrivateChat();
	}

	private boolean exitCleanupDone;

	private void exitNormally() {
		storeSettings();
		exitCleanupDone = true;
		releaseAudioRecord();
		if (audioTrack != null) {
			try {
				if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) audioTrack.stop();
			} catch (IllegalStateException ignored) { }
			audioTrack.release();
			audioTrack = null;
		}
		destroyEncoder();
		destroyDecoder();
		stopService(new Intent(this, BackgroundReceptionService.class));
		finishAndRemoveTask();
	}

	private void confirmExit() {
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle(R.string.quit)
			.setMessage(R.string.quit_prompt)
			.setPositiveButton(R.string.quit, (dialog, which) -> exitNormally())
			.setNegativeButton(R.string.cancel, null)
			.show();
	}

	private void storeChannelSetting(String key, String value) {
		getPreferences(Context.MODE_PRIVATE).edit().putString(key, value).apply();
		scheduleConversationArchiveSave();
	}

	private void setChatChromeVisible(boolean visible) {
		if (binding == null) return;
		setChromeViewVisible(binding.topControls, visible);
		setChromeViewVisible(binding.messageComposer, visible);
		if (privateHeader != null) setChromeViewVisible(privateHeader, visible);
	}
	private void setChromeViewVisible(View view, boolean visible) {
		if (view == null) return;
		if (visible) {
			if (view.getVisibility() == View.VISIBLE) return;
			view.setVisibility(View.VISIBLE);
			view.setAlpha(0f);
			view.setTranslationY(view == binding.messageComposer ? 24f : -24f);
			view.animate().alpha(1f).translationY(0f).setDuration(180).start();
		} else if (view.getVisibility() == View.VISIBLE) {
			view.animate().alpha(0f).translationY(view == binding.messageComposer ? 24f : -24f).setDuration(140)
				.withEndAction(() -> view.setVisibility(View.GONE)).start();
		}
	}
	private boolean isChatListAtBottom(android.widget.AbsListView view) {
		int last = view.getCount() - 1;
		if (last < 0) return true;
		if (view.getLastVisiblePosition() < last) return false;
		View lastChild = view.getChildAt(view.getLastVisiblePosition() - view.getFirstVisiblePosition());
		return lastChild != null && lastChild.getBottom() <= view.getHeight() - view.getPaddingBottom() + 2;
	}
	private void scrollChatToLatest() {
		if (binding == null || binding.messages == null) return;
		binding.messages.post(() -> {
			if (binding == null) return;
			android.widget.ListView list = binding.messages;
			int last = list.getCount() - 1;
			if (last < 0) {
				upwardScrollGestures = 0;
				setChatChromeVisible(true);
				return;
			}
			list.setSelection(last);
			list.post(() -> {
				if (binding == null || binding.messages.getCount() == 0) return;
				android.widget.ListView current = binding.messages;
				int finalPosition = current.getCount() - 1;
				int childIndex = finalPosition - current.getFirstVisiblePosition();
				View lastChild = childIndex >= 0 ? current.getChildAt(childIndex) : null;
				if (lastChild != null) {
					int targetTop = current.getHeight() - current.getPaddingBottom() - lastChild.getHeight();
					current.setSelectionFromTop(finalPosition, Math.max(current.getPaddingTop(), targetTop));
				} else current.setSelection(finalPosition);
				upwardScrollGestures = 0;
				gestureStartFirst = -1;
				gestureStartTop = Integer.MIN_VALUE;
				setChatChromeVisible(true);
			});
		});
	}
	private void resetChatScrollChrome() {
		lastChatFirstVisible = -1;
		lastChatFirstTop = Integer.MIN_VALUE;
		upwardScrollGestures = 0;
		gestureStartFirst = -1;
		gestureStartTop = Integer.MIN_VALUE;
		setChatChromeVisible(true);
		scrollChatToLatest();
	}
	private float chatSwipeStartY = Float.NaN;
	private void trackChatChromeTouch(MotionEvent event) {
		if (event.getAction() == MotionEvent.ACTION_DOWN) {
			chatSwipeStartY = event.getY();
		} else if (event.getAction() == MotionEvent.ACTION_UP) {
			if (!Float.isNaN(chatSwipeStartY)) {
				float distance = event.getY() - chatSwipeStartY;
				float threshold = 40f * getResources().getDisplayMetrics().density;
				// With newest messages at the bottom, a downward finger swipe reveals older messages.
				if (distance >= threshold) {
					upwardScrollGestures++;
					if (upwardScrollGestures >= 2) setChatChromeVisible(false);
				}
			}
			chatSwipeStartY = Float.NaN;
		} else if (event.getAction() == MotionEvent.ACTION_CANCEL) {
			chatSwipeStartY = Float.NaN;
		}
	}

	private void installChatScrollChrome() {
		binding.messages.setTranscriptMode(android.widget.AbsListView.TRANSCRIPT_MODE_DISABLED);
		binding.messages.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
			@Override public void onScrollStateChanged(android.widget.AbsListView view, int scrollState) {
				if (scrollState == android.widget.AbsListView.OnScrollListener.SCROLL_STATE_IDLE
						&& isChatListAtBottom(view)) {
					upwardScrollGestures = 0;
					setChatChromeVisible(true);
				}
			}
			@Override public void onScroll(android.widget.AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
				if (totalItemCount == 0) {
					upwardScrollGestures = 0;
					setChatChromeVisible(true);
				}
			}
		});
		scrollChatToLatest();
	}

	private void updateMessageCapacity(TextView view, String text) {
		int usedBytes = text.getBytes(StandardCharsets.UTF_8).length;
		int overheadBytes = activePrivatePartner == null ? 0
				: ("ORMSG1|D|" + activePrivatePartner + "|12345678|").getBytes(StandardCharsets.UTF_8).length;
		int remainingAsciiCharacters = Math.max(0, 170 - overheadBytes - usedBytes);
		view.setText(String.valueOf(remainingAsciiCharacters));
		view.setTextColor(getColor(remainingAsciiCharacters == 0 ? android.R.color.holo_red_light : R.color.or_text_secondary));
	}
	private void sendCurrentMessage() {
		String text = binding.messageInput.getText().toString().trim();
		if (text.isEmpty()) return;
		if (activePrivatePartner != null) {
			int wireBytes = ("ORMSG1|D|" + activePrivatePartner + "|12345678|" + text).getBytes(StandardCharsets.UTF_8).length;
			if (wireBytes > 170 || text.codePointCount(0, text.length()) > 170 || !ensureCallSign()) return;
			sendPrivateMessage(activePrivatePartner, text);
			if (wireBytes <= 170) binding.messageInput.setText("");
		} else {
			if (text.getBytes(StandardCharsets.UTF_8).length > 170 || text.codePointCount(0, text.length()) > 170 || !ensureCallSign()) return;
			transmitMessage(text);
			binding.messageInput.setText("");
		}
	}

	private void addLocationMessage(String sender, String info, double latitude, double longitude, boolean outgoing) {
		String marker = LOCATION_MARKER + String.format(Locale.US, "%.6f,%.6f", latitude, longitude) + "]]";
		String entry = marker + getString(R.string.title_message, currentTime(), sender, info, getString(R.string.location_shared));
		addString(entry, outgoing);
		if (!outgoing) vibrateForMessage();
	}

	private void displayReceivedLocation(String sender, String encoded) {
		try {
			String[] fields = encoded.split("\\|");
			if (fields.length != 3 || !fields[0].equals("ORLOC1")) return;
			double latitude = Double.parseDouble(fields[1]);
			double longitude = Double.parseDouble(fields[2]);
			if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) return;
			String normalizedSender = sender.trim().toUpperCase(Locale.ROOT);
			if (normalizedSender.isEmpty()) return;
			String coordinates = String.format(Locale.US, "%.6f,%.6f", latitude, longitude);
			long receivedAt = System.currentTimeMillis();
			int senderColor = getSenderColor(normalizedSender);

			// Keep the legacy store for upgrade compatibility and publish each sender's
			// latest position in a dedicated shared store for the live map.
			getPreferences(Context.MODE_PRIVATE).edit()
					.putString("operatorLocation_" + normalizedSender, coordinates)
					.putLong("operatorLocationTime_" + normalizedSender, receivedAt)
					.putInt(SENDER_COLOR_PREFIX + normalizedSender, senderColor)
					.apply();
			getSharedPreferences("operator_locations", Context.MODE_PRIVATE).edit()
					.putString("operatorLocation_" + normalizedSender, coordinates)
					.putLong("operatorLocationTime_" + normalizedSender, receivedAt)
					.putInt(SENDER_COLOR_PREFIX + normalizedSender, senderColor)
					.apply();
			String pendingTarget = getPreferences(Context.MODE_PRIVATE)
					.getString("or_pending_gps_request_target", "");
			String locationInfo = getString(R.string.received);
			if (!pendingTarget.isEmpty() && pendingTarget.equalsIgnoreCase(normalizedSender)) {
				locationInfo = getString(R.string.gps_location_received_from, normalizedSender);
				getPreferences(Context.MODE_PRIVATE).edit()
						.remove("or_pending_gps_request_target").apply();
			}
			addLocationMessage(sender, locationInfo, latitude, longitude, false);
			notifyForMessage();
		} catch (NumberFormatException ignored) { }
	}

	private void requestLocationForSharing() {
		if (!ensureCallSign()) return;
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
				&& ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
			ActivityCompat.requestPermissions(this,
					new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
					LOCATION_PERMISSION_REQUEST);
			return;
		}
		locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
		if (locationManager == null) {
			android.widget.Toast.makeText(this, R.string.location_unavailable, android.widget.Toast.LENGTH_LONG).show();
			return;
		}
		try {
			Location recent = null;
			for (String provider : locationManager.getProviders(true)) {
				Location candidate = locationManager.getLastKnownLocation(provider);
				if (candidate != null && (recent == null || candidate.getTime() > recent.getTime())) recent = candidate;
			}
			if (recent != null && System.currentTimeMillis() - recent.getTime() <= 120000L) {
				sendLocationPayload(recent);
				return;
			}
			android.widget.Toast.makeText(this, R.string.location_sending, android.widget.Toast.LENGTH_SHORT).show();
			pendingLocationListener = new LocationListener() {
				@Override public void onLocationChanged(@NonNull Location location) {
					stopPendingLocationRequest();
					sendLocationPayload(location);
				}
				@Override public void onProviderEnabled(@NonNull String provider) { }
				@Override public void onProviderDisabled(@NonNull String provider) { }
			};
			for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
				if (locationManager.isProviderEnabled(provider))
					locationManager.requestLocationUpdates(provider, 0L, 0f, pendingLocationListener, Looper.getMainLooper());
			}
			locationTimeout = () -> {
				stopPendingLocationRequest();
				android.widget.Toast.makeText(this, R.string.location_unavailable, android.widget.Toast.LENGTH_LONG).show();
			};
			handler.postDelayed(locationTimeout, 20000L);
		} catch (SecurityException | IllegalArgumentException e) {
			stopPendingLocationRequest();
			android.widget.Toast.makeText(this, R.string.location_unavailable, android.widget.Toast.LENGTH_LONG).show();
		}
	}

	private void stopPendingLocationRequest() {
		if (locationManager != null && pendingLocationListener != null) {
			try { locationManager.removeUpdates(pendingLocationListener); } catch (SecurityException ignored) { }
		}
		pendingLocationListener = null;
		if (handler != null && locationTimeout != null) handler.removeCallbacks(locationTimeout);
		locationTimeout = null;
	}

	private void sendLocationPayload(Location location) {
		if (!ensureCallSign()) return;
		String encoded = String.format(Locale.US, "ORLOC1|%.6f|%.6f", location.getLatitude(), location.getLongitude());
		byte[] bytes = encoded.getBytes(StandardCharsets.US_ASCII);
		byte[] data = Arrays.copyOf(bytes, payload.length);
		stopListening();
		getPreferences(Context.MODE_PRIVATE).edit().putString("ownLocation", String.format(Locale.US, "%.6f,%.6f", location.getLatitude(), location.getLongitude())).apply();
		addLocationMessage(callSign.trim(), getString(R.string.transmitted), location.getLatitude(), location.getLongitude(), true);
		configureEncoder(data, callTerm(), carrierFrequency, noiseSymbols, false);
		for (int i = 0; i < 5; ++i) {
			produceEncoder(outputBuffer, outputChannel);
			audioTrack.write(outputBuffer, 0, outputBuffer.length);
		}
		audioTrack.play();
		setStatus(getString(R.string.transmitting));
	}

	private void transmitMessage(String message) {
		if (!ensureCallSign()) return;
		if (message.getBytes(StandardCharsets.UTF_8).length > 170) return;
		stopListening();
		byte[] mesg = Arrays.copyOf(message.getBytes(StandardCharsets.UTF_8), payload.length);
		if (message.length() == 0)
			addLine(callSign.trim(), getString(R.string.sent_ping));
		else
			addMessage(callSign.trim(), getString(R.string.transmitted), new String(mesg).trim());
		configureEncoder(mesg, callTerm(), carrierFrequency, noiseSymbols, false);
		for (int i = 0; i < 5; ++i) {
			produceEncoder(outputBuffer, outputChannel);
			audioTrack.write(outputBuffer, 0, outputBuffer.length);
		}
		audioTrack.play();
		setStatus(getString(R.string.transmitting));
	}

	private void setInputType(ViewGroup np, int it) {
		int count = np.getChildCount();
		for (int i = 0; i < count; i++) {
			final View child = np.getChildAt(i);
			if (child instanceof ViewGroup) {
				setInputType((ViewGroup) child, it);
			} else if (child instanceof EditText) {
				EditText et = (EditText) child;
				et.setInputType(it);
				break;
			}
		}
	}

	private String[] carrierValues(int minCarrierFrequency, int maxCarrierFrequency) {
		int count = (maxCarrierFrequency - minCarrierFrequency) / 50 + 1;
		String[] values = new String[count];
		for (int i = 0; i < count; ++i)
			values[i] = String.format(Locale.US, "%d", i * 50 + minCarrierFrequency);
		return values;
	}

	private void setCarrierFrequency() {
		View view = getLayoutInflater().inflate(R.layout.carrier_frequency, null);
		NumberPicker picker = view.findViewById(R.id.carrier);
		int maxCarrierFrequency = 3000;
		int minCarrierFrequency = outputChannel == 4 ? -maxCarrierFrequency : 1000;
		if (carrierFrequency < minCarrierFrequency || carrierFrequency > maxCarrierFrequency)
			carrierFrequency = 1500;
		picker.setMinValue(0);
		picker.setDisplayedValues(null);
		picker.setMaxValue((maxCarrierFrequency - minCarrierFrequency) / 50);
		picker.setValue((carrierFrequency - minCarrierFrequency) / 50);
		picker.setDisplayedValues(carrierValues(minCarrierFrequency, maxCarrierFrequency));
		setInputType(picker, InputType.TYPE_CLASS_NUMBER);
		AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.Theme_AlertDialog);
		builder.setTitle(R.string.carrier_frequency);
		builder.setView(view);
		builder.setNegativeButton(R.string.cancel, null);
		builder.setPositiveButton(R.string.okay, (dialogInterface, i) -> {
			carrierFrequency = picker.getValue() * 50 + minCarrierFrequency;
			storeSettings();
		});
		AlertDialog dialog = builder.create();
		dialog.setOnDismissListener(ignored -> showOutputSettingsMenu());
		dialog.show();
	}

	private void editCallSign() {
		View view = getLayoutInflater().inflate(R.layout.call_sign, null);
		EditText edit = view.findViewById(R.id.call);
		edit.setText(callSign);
		AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.Theme_AlertDialog);
		builder.setTitle(R.string.call_sign);
		builder.setView(view);
		builder.setNegativeButton(R.string.cancel, null);
		builder.setPositiveButton(R.string.okay, (dialogInterface, i) -> callSign = edit.getText().toString());
		builder.show();
	}

	private void showTextPage(String title, String message) {
		AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.Theme_AlertDialog);
		builder.setNeutralButton(R.string.close, null);
		builder.setTitle(title);
		builder.setMessage(message);
		builder.show();
	}

	@Override
	protected void onResume() {
		super.onResume();
		AppUpdater.checkAutomaticallyIfDue(this);
		resendHintHandler.removeCallbacks(resendHintRunnable);
		resendHintHandler.post(resendHintRunnable);
		if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
			BackgroundReceptionService.retainActivity(this);
			if (audioRecord == null) initAudioRecord(false);
			if (!BackgroundReceptionService.isRunning()) startBackgroundReception();
			startListening();
		}
	}

	@Override
	protected void onPause() {
		stopPttTransmission();
		// The foreground microphone service keeps reception active while the UI is hidden.
		storeSettings();
		super.onPause();
	}

	@Override
	protected void onDestroy() {
		stopPttTransmission();
		resendHintHandler.removeCallbacks(resendHintRunnable);
		receivedSpeechVolumeHandler.removeCallbacksAndMessages(null);
		restoreMediaVolumeAfterReceivedSpeech();
		if (notificationTrack != null) {
			try { notificationTrack.stop(); } catch (IllegalStateException ignored) { }
			notificationTrack.release();
			notificationTrack = null;
		}
		if (!exitCleanupDone && !BackgroundReceptionService.isRunning()) {
			releaseAudioRecord();
			if (audioTrack != null) {
				if (audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING)
					audioTrack.stop();
				audioTrack.release();
				audioTrack = null;
			}
			destroyEncoder();
			destroyDecoder();
		}
		super.onDestroy();
	}
}