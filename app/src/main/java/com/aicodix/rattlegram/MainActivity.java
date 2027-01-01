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
import android.os.Build;
import android.os.Bundle;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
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
import java.io.File;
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
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.ImageDecoder;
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
import android.widget.ProgressBar;

import com.aicodix.rattlegram.databinding.ActivityMainBinding;

import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.AbstractMap;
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
import java.util.zip.CRC32;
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
	private static final int IMAGE_PICK_REQUEST = 732;
	private static final String PRIVATE_IMAGE_PREFIX = "ORPHOTO1|";
	private static final String PRIVATE_IMAGE_PENDING_PREFIX = "ORIMGPENDING1|";
	private static final String PRIVATE_IMAGE_FAILED_PREFIX = "ORIMGFAILED1|";
	private final ArrayDeque<String> imageTransmitQueue = new ArrayDeque<>();
	private final ArrayDeque<String> deferredTransmitQueue = new ArrayDeque<>();
	private final Map<String, ImageTransfer> incomingImages = new HashMap<>();
	private final Map<String, List<String>> outgoingImagePackets = new HashMap<>();
	private boolean imageSending;
	private boolean imagePacketInFlight;
	private boolean imageRetrySending;
	private String imageRetryPartner;
	private int imageTransmitSentCount;
	private int imageTransmitTotal;
	private String imageTransmitId;
	private String imageTransmitPartner;
	private String imageTransmitEncoded;
	// Keep the private-chat viewport anchored while the external photo picker is open.
	private boolean privateImageMonochrome;
	private boolean imagePickerActive;
	private int imagePickerAnchorPosition = -1;
	private int imagePickerAnchorTop;
	private static final String RASTER_PREFIX = "ORRASTER2|";
	private static final String AI_IMAGE_MARKER = "[[ORAI:";
	private final Map<String, RasterTileTransfer> incomingRasterTiles = new HashMap<>();
	private static class RasterTileTransfer {
		final int width,height,tile,total; final String crc; final String[] fragments; Runnable timeout;
		RasterTileTransfer(int w,int h,int t,int n,String c){width=w;height=h;tile=t;total=n;crc=c;fragments=new String[n];}
	}

	private static class ImageTransfer {
		final String[] chunks; final String crc;
		Runnable timeout;
		int retryCount;
		ImageTransfer(int total, String crc) { chunks = new String[total]; this.crc = crc; }
		int receivedCount() { int count = 0; for (String chunk : chunks) if (chunk != null) count++; return count; }
	}
	private static final String ARCHIVE_NAME = "orfeusz_conversations";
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
			String aiImageId = null;
			int aiMarkerStart = item.indexOf(AI_IMAGE_MARKER);
			if (aiMarkerStart >= 0) {
				int aiMarkerEnd = item.indexOf("]]", aiMarkerStart);
				if (aiMarkerEnd > aiMarkerStart) {
					aiImageId = item.substring(aiMarkerStart + AI_IMAGE_MARKER.length(), aiMarkerEnd);
					item = item.substring(0, aiMarkerStart) + item.substring(aiMarkerEnd + 2);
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
			boolean deliveredPrivateMessage = alternateItems != null && item.startsWith(OUTGOING_MARKER + DELIVERED_MARKER);
			boolean showResendHint = false;
			if (decodingFailedItem && isLatestRealMessage) {
				String[] failedLines = item.split("\\n", 2);
				String[] failedHeader = failedLines[0].split(" - ", 3);
				try {
					long failedAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(failedHeader[0]).getTime();
					showResendHint = System.currentTimeMillis() - failedAt < DECODE_FAILED_HINT_DURATION_MS;
				} catch (Exception ignored) { showResendHint = false; }
			}
			if (isLatestRealMessage && item.startsWith(OUTGOING_MARKER) && !deliveredPrivateMessage) {
				String rawHint = item.substring(OUTGOING_MARKER.length());
				if (rawHint.startsWith(DELIVERED_MARKER)) rawHint = rawHint.substring(DELIVERED_MARKER.length());
				if (!rawHint.startsWith(LOCATION_MARKER) && !rawHint.startsWith(PRIVATE_IMAGE_PREFIX)
						&& !rawHint.startsWith(PRIVATE_IMAGE_PENDING_PREFIX) && !rawHint.startsWith(PRIVATE_IMAGE_FAILED_PREFIX)) {
					long sentAt = 0L;
					if (alternateItems == null) {
						sentAt = conversationPrefs().getLong("or_last_group_outgoing_at", 0L);
					} else if (!privateChatMessages.isEmpty()) {
						String lastPrivateBody = decodePrivateBody(privateChatMessages.get(privateChatMessages.size() - 1));
						if (lastPrivateBody.startsWith(PRIVATE_IMAGE_PREFIX) || lastPrivateBody.startsWith(PRIVATE_IMAGE_PENDING_PREFIX)
								|| lastPrivateBody.startsWith(PRIVATE_IMAGE_FAILED_PREFIX)) sentAt = 0L;
						else {
							String[] privateParts = privateChatMessages.get(privateChatMessages.size() - 1).split("\\|", 6);
							if (privateParts.length > 5) try { sentAt = Long.parseLong(privateParts[5]); } catch (NumberFormatException ignored) { }
						}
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
			ImageView messageImage = row.findViewById(R.id.message_image);
			boolean imagePending = body.startsWith(PRIVATE_IMAGE_PENDING_PREFIX);
			boolean imageFailed = body.startsWith(PRIVATE_IMAGE_FAILED_PREFIX);
			boolean rasterMessage = body.startsWith(RASTER_PREFIX);
			boolean imageMessage = body.startsWith(PRIVATE_IMAGE_PREFIX) || rasterMessage;
			boolean imageDecodeFailed = false;
			String imagePayload = body;
			String imageStatusText = null;
			int imageProgressValue = -1;
			if (imageMessage && !rasterMessage) {
				String encodedPart = body.substring(PRIVATE_IMAGE_PREFIX.length());
				if (encodedPart.startsWith("TX|") || encodedPart.startsWith("DONE|")) {
					String[] transfer = encodedPart.split("\\|", 4);
					if (transfer.length == 4) {
						try {
							int sent = Integer.parseInt(transfer[1]), total = Math.max(1, Integer.parseInt(transfer[2]));
							imageProgressValue = Math.max(0, Math.min(100, sent * 100 / total));
							imageStatusText = transfer[0].equals("DONE") ? "✓ Elküldve" : "Küldés folyamatban · " + sent + "/" + total + " csomag";
						} catch (NumberFormatException ignored) { }
						imagePayload = PRIVATE_IMAGE_PREFIX + transfer[3];
					}
				} else imageStatusText = outgoing ? "✓ Elküldve" : "✓ Kép megérkezett";
			}
			if (imagePending || imageFailed) {
				String[] transfer = body.split("\\|");
				if (transfer.length >= 4) {
					try {
						int received = Integer.parseInt(transfer[2]), total = Math.max(1, Integer.parseInt(transfer[3]));
						imageProgressValue = Math.max(0, Math.min(100, received * 100 / total));
						imageStatusText = imageFailed ? "Kép fogadása sikertelen · " + received + "/" + total + " csomag"
								: "Kép érkezik · " + received + "/" + total + " csomag";
					} catch (NumberFormatException ignored) { }
				} else imageStatusText = imageFailed ? "Kép fogadása sikertelen" : "Kép érkezik…";
			}
			String aiImageState = aiImageId != null ? getAiImageState(sender, aiImageId) : "";
			if ("processing".equals(aiImageState)) imageStatusText = "AI-képjavítás folyamatban…";
			else if ("done".equals(aiImageState)) imageStatusText = "✓ AI-képjavítás kész";
			else if ("failed".equals(aiImageState)) imageStatusText = "AI-képjavítás nem sikerült · eredeti kép";
			TextView imageStatus = row.findViewById(R.id.message_image_status);
			ProgressBar imageProgress = row.findViewById(R.id.message_image_progress);
			if (imageStatus != null) {
				imageStatus.setText(imageStatusText == null ? "" : imageStatusText);
				imageStatus.setTextColor(getColor(outgoing ? android.R.color.black : R.color.or_green));
				imageStatus.setVisibility(imageStatusText == null ? View.GONE : View.VISIBLE);
			}
			if (imageProgress != null) {
				imageProgress.setIndeterminate("processing".equals(aiImageState));
				imageProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(
						getColor(outgoing ? android.R.color.black : R.color.or_green)));
				if ("processing".equals(aiImageState)) {
					imageProgress.setVisibility(View.VISIBLE);
				} else if (!imageFailed && imageProgressValue >= 0 && imageProgressValue < 100) {
					imageProgress.setMax(100);
					imageProgress.setProgress(imageProgressValue);
					imageProgress.setVisibility(View.VISIBLE);
				} else imageProgress.setVisibility(View.GONE);
			}
			if (messageImage != null) {
				if (imageMessage) { try {
					Bitmap bmp = null;
					if ("done".equals(aiImageState) && aiImageId != null) {
						File enhancedFile = getAiImageFile(sender, aiImageId);
						if (enhancedFile != null && enhancedFile.isFile()) bmp = BitmapFactory.decodeFile(enhancedFile.getAbsolutePath());
					}
					if (bmp == null && rasterMessage){
						String[] rp=body.split("\\|",7);if(rp.length!=7)throw new IllegalArgumentException("Bad raster");
						bmp=Bitmap.createBitmap(320,320,Bitmap.Config.RGB_565);Canvas canvas=new Canvas(bmp);canvas.drawColor(Color.rgb(105,105,105));Paint pp=new Paint(Paint.FILTER_BITMAP_FLAG);
						for(int ti=0;ti<4;ti++)if(!rp[ti+3].equals("-")){byte[] tb=android.util.Base64.decode(rp[ti+3],android.util.Base64.DEFAULT);Bitmap part=BitmapFactory.decodeByteArray(tb,0,tb.length);if(part!=null){canvas.drawBitmap(part,null,new android.graphics.Rect((ti%2)*160,(ti/2)*160,(ti%2+1)*160,(ti/2+1)*160),pp);part.recycle();}}
					}else if (bmp == null){byte[] bytes=android.util.Base64.decode(imagePayload.substring(PRIVATE_IMAGE_PREFIX.length()),android.util.Base64.DEFAULT);bmp=BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(bmp==null)throw new IllegalArgumentException("Invalid image");}
					messageImage.setImageBitmap(bmp);
                    final Bitmap imageToSave = bmp;
                    messageImage.setOnLongClickListener(null);
                    messageImage.setOnClickListener(v -> {
                        int pad = (int)(12 * getResources().getDisplayMetrics().density);
                        int buttonHeight = (int)(52 * getResources().getDisplayMetrics().density);
                        LinearLayout previewLayout = new LinearLayout(MainActivity.this);
                        previewLayout.setOrientation(LinearLayout.VERTICAL);
                        previewLayout.setGravity(Gravity.CENTER);
                        previewLayout.setPadding(pad, pad, pad, pad);
                        previewLayout.setBackgroundColor(Color.BLACK);

                        ImageView fullImage = new ImageView(MainActivity.this);
                        fullImage.setImageBitmap(imageToSave);
                        fullImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        previewLayout.addView(fullImage, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

                        android.widget.Button saveButton = new android.widget.Button(MainActivity.this);
                        saveButton.setText(R.string.image_save_to_gallery);
                        saveButton.setTextColor(Color.WHITE);
                        GradientDrawable saveBackground = new GradientDrawable();
                        saveBackground.setColor(getColor(R.color.or_green));
                        saveBackground.setCornerRadius(10 * getResources().getDisplayMetrics().density);
                        saveButton.setBackground(saveBackground);
                        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, buttonHeight);
                        saveParams.topMargin = pad;
                        previewLayout.addView(saveButton, saveParams);

                        android.widget.Button closeButton = new android.widget.Button(MainActivity.this);
                        closeButton.setText(R.string.close);
                        closeButton.setTextColor(Color.WHITE);
                        GradientDrawable closeBackground = new GradientDrawable();
                        closeBackground.setColor(0xFF333333);
                        closeBackground.setCornerRadius(10 * getResources().getDisplayMetrics().density);
                        closeButton.setBackground(closeBackground);
                        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, buttonHeight);
                        closeParams.topMargin = (int)(6 * getResources().getDisplayMetrics().density);
                        previewLayout.addView(closeButton, closeParams);

                        android.app.Dialog dialog = new android.app.Dialog(
                                MainActivity.this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
                        dialog.setContentView(previewLayout);
                        saveButton.setOnClickListener(button -> saveImageToGallery(imageToSave));
                        closeButton.setOnClickListener(button -> dialog.dismiss());
                        android.view.Window window = dialog.getWindow();
                        if (window != null) {
                            window.setBackgroundDrawableResource(android.R.color.black);
                            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
                            window.getDecorView().setSystemUiVisibility(
                                    View.SYSTEM_UI_FLAG_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                        }
                        dialog.show();
                        if (window != null) {
                            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                        }
                    });
                    messageImage.setContentDescription(getString(R.string.image_preview_content_description));
                    android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
                    int availableWidth=(int)(metrics.widthPixels*.90f);
                    int availableHeight=(int)(metrics.heightPixels*.58f);
                    float scale=Math.min(4f,Math.min((float)availableWidth/bmp.getWidth(),(float)availableHeight/bmp.getHeight()));
                    android.widget.LinearLayout.LayoutParams ip=new android.widget.LinearLayout.LayoutParams(
                            Math.max(1,Math.round(bmp.getWidth()*scale)),Math.max(1,Math.round(bmp.getHeight()*scale)));
                    ip.topMargin=(int)(4*metrics.density);
                    messageImage.setLayoutParams(ip);
                    messageImage.setVisibility(View.VISIBLE);
				} catch(Exception ignored){imageDecodeFailed=true;messageImage.setVisibility(View.GONE);} }
				else { messageImage.setOnLongClickListener(null); messageImage.setContentDescription(null); messageImage.setImageDrawable(null); messageImage.setVisibility(View.GONE); }
			}
			if (rasterMessage) { String[] rp=body.split("\\|",7); int got=0; if(rp.length==7)for(int ri=3;ri<7;ri++)if(!rp[ri].equals("-"))got++; body=got==4?"":getString(R.string.image_raster_partial,got); }
			if (imagePending || imageFailed) body = "";
			if (imageDecodeFailed) body = getString(R.string.image_receive_failed);
			if (imageMessage && !imageDecodeFailed && (!rasterMessage || body.isEmpty())) body = "";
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
			String clock = timestamp.matches("\\d{2}:\\d{2}") ? timestamp : (timestamp.length() >= 16 ? timestamp.substring(11, 16) : "");
			if (gpsSenderView != null && locationMessage) gpsSenderView.setText(sender + (clock.isEmpty() ? "" : "  •  " + clock));
			String metaText = locationMessage ? (sender + (clock.isEmpty() ? "" : "  •  " + clock)) :
				(sender + (clock.isEmpty() ? "" : "  •  " + clock));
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
			text.setVisibility(locationMessage || imagePending || imageFailed || (imageMessage && !imageDecodeFailed && (!rasterMessage || body.isEmpty())) ? View.GONE : View.VISIBLE);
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
			if (w <= 0f || h <= 0f) return;			float density = getResources().getDisplayMetrics().density;
			meterPaint.setShader(null);
			meterPaint.setColor(0xffb0bec5);
			meterPaint.setTextSize(9f * density);			meterPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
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

	private ReceiveLevelView receiveLevelView;
	private long lastReceiveMeterUpdateMs;
	private AudioRecord audioRecord;
	private HandlerThread audioCallbackThread;
	private Handler audioCallbackHandler;
	private AudioTrack audioTrack;
	private AudioTrack notificationTrack;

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
				if (imageSending) handler.post(() -> continueImageTransmission());
				else handler.post(() -> sendNextDeferredPayloadOrListen());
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
		@Override public void onMarkerReached(AudioRecord ignore) { }
		@Override public void onPeriodicNotification(AudioRecord source) {
			if (source != audioRecord || recordBuffer == null) return;
			int samplesRead = 0;
			while (samplesRead < recordBuffer.length) {
				int count = source.read(recordBuffer, samplesRead, recordBuffer.length - samplesRead, AudioRecord.READ_BLOCKING);
				if (count <= 0) return;
				samplesRead += count;
			}
			updateReceiveLevel(recordBuffer);
			if (!feedDecoder(recordBuffer, recordCount, recordChannel)) {
				return;
			}
			int status = processDecoder();
			final int STATUS_OKAY = 0, STATUS_FAIL = 1, STATUS_SYNC = 2, STATUS_DONE = 3, STATUS_HEAP = 4, STATUS_NOPE = 5, STATUS_PING = 6;
			switch (status) {
				case STATUS_OKAY: break;
				case STATUS_FAIL: handler.post(() -> setStatus(getString(R.string.preamble_fail), true)); break;
				case STATUS_NOPE:
					stagedDecoder(stagedCFO, stagedMode, stagedCall);
					final String unsupportedSender = new String(stagedCall).trim();
					final String unsupportedInfo = getString(R.string.preamble_nope, stagedMode[0]);
					handler.post(() -> addLine(unsupportedSender, unsupportedInfo)); break;
				case STATUS_PING:
					stagedDecoder(stagedCFO, stagedMode, stagedCall);
					final String pingSender = new String(stagedCall).trim();
					handler.post(() -> addLine(pingSender, getString(R.string.preamble_ping))); break;
				case STATUS_HEAP:
					handler.post(() -> setStatus(getString(R.string.heap_error)));
					try { source.stop(); } catch (IllegalStateException ignored) { } break;
				case STATUS_SYNC: stagedDecoder(stagedCFO, stagedMode, stagedCall); break;
				case STATUS_DONE:
					int result = fetchDecoder(payload);
					if (result < 0) {
						final String failedSender = new String(stagedCall).trim();
						handler.post(() -> {
							// Image fragments are private-chat traffic. Do not leak their
							// transient RF decode failures into the shared group timeline.
							if (imageSending || (activePrivatePartner != null
									&& failedSender.equalsIgnoreCase(activePrivatePartner))) return;
							addLine(failedSender, getString(R.string.decoding_failed), "R");
						});
					} else {
						final String receivedSender = new String(stagedCall).trim();
						final String receivedText = new String(payload, StandardCharsets.UTF_8).trim();
						final String receivedQuality = qualityColor(fetchDecoderQuality());
						handler.post(() -> {
							if (!callSign.isEmpty() && receivedSender.equalsIgnoreCase(callSign)) {
								// Ignore our own RF echo for protocol/control packets. In particular,
								// every private image fragment is heard locally and must not create
								// a "message forwarded" row in the shared conversation.
								if (!receivedText.startsWith("ORI1|") && !receivedText.startsWith("ORMSG1|")
										&& !receivedText.startsWith("ORPING1|") && !receivedText.startsWith("ORPONG1|")
										&& !receivedText.startsWith("ORCTRL1|") && !receivedText.startsWith("ORIMGACK1|")
										&& !receivedText.startsWith("ORIMGNACK1|")) {
									addLine(receivedSender, getString(R.string.message_forwarded));
								}
							}
							else if (receivedText.startsWith("ORHELLO1|")) { if (receivedText.substring(9).trim().equalsIgnoreCase(receivedSender)) { addPartner(receivedSender); addLine(receivedSender, getString(R.string.availability_message, receivedSender)); } }
							else if (receivedText.startsWith("ORPING1|")) handleNetworkPing(receivedSender, receivedText);
							else if (receivedText.startsWith("ORPONG1|")) handleNetworkPong(receivedSender, receivedText);
							else if (receivedText.startsWith("ORCTRL1|RESEND|G|")) { String[] request = receivedText.split("\\|", 5); if (request.length == 5) resendLastGroupMessage(receivedSender, request[3], request[4]); }
							else if (receivedText.equals("ORCTRL1|RESEND|G")) resendLastGroupMessage(receivedSender, callSign, "0");
							else if (receivedText.startsWith("ORCTRL1|GPS|G|")) handleGroupGpsRequest(receivedSender, receivedText);
							else if (receivedText.startsWith("ORI1|")) receiveCompactPrivateImageChunk(receivedSender, receivedText);
							else if (receivedText.startsWith("ORMSG1|D|")) handlePrivateMessage(receivedSender, receivedText, receivedQuality);
							else if (receivedText.startsWith("ORMSG1|A|")) handlePrivateAck(receivedSender, receivedText);
							else if (receivedText.startsWith("ORIMGNACK1|")) handlePrivateImageNack(receivedSender, receivedText);
							else if (receivedText.startsWith("ORIMGACK1|")) handlePrivateImageAck(receivedSender, receivedText);
							else if (receivedText.startsWith(LOCATION_PAYLOAD_PREFIX)) displayReceivedLocation(receivedSender, receivedText);
							else { addPartner(receivedSender); addMessage(receivedSender, getString(R.string.received), receivedText, receivedQuality); }
						});
					} break;
			}
		}
	};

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
		return snrDb >= 8.0 ? "G" : (snrDb >= 4.0 ? "Y" : "R");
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
		if (recorder == null) return false;
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;

		android.media.AudioDeviceInfo headsetMic =
				findAudioDevice(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, true);
		android.media.AudioDeviceInfo builtInMic =
				findAudioDevice(android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC, true);

		android.media.AudioDeviceInfo selected = null;
		if (audioRouteMode == ROUTE_JACK) {
			selected = headsetMic;
			if (selected == null) {
				android.util.Log.e("OrfeuszAudio", "Jack input selected but headset microphone is not connected");
				return false;
			}
		} else if (audioRouteMode == ROUTE_INTERNAL) {
			selected = builtInMic;
		} else {
			// AUTO prefers a connected headset, otherwise use the phone's own microphone.
			selected = headsetMic != null ? headsetMic : builtInMic;
		}

		// If Android does not expose a built-in mic device entry, leave routing to
		// the system default instead of disabling recording altogether.
		if (selected == null) {
			android.util.Log.w("OrfeuszAudio", "No explicit input device found; keeping Android default route");
			return audioRouteMode != ROUTE_JACK;
		}
		boolean accepted = recorder.setPreferredDevice(selected);
		if (!accepted) {
			android.util.Log.w("OrfeuszAudio", "Input route preference rejected: " + selected.getType());
			return audioRouteMode != ROUTE_JACK;
		}
		android.util.Log.i("OrfeuszAudio", "Input route selected: " + selected.getType());
		return true;
	}	private void applyOutputRoute(AudioTrack track) {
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
		if (!messageSoundEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
		AudioTrack toneTrack = null;
		try {
			// Message alerts are hard-routed to the built-in loudspeaker, regardless of
			// the radio input/output route selected by the user. Never fall back to jack.
			android.media.AudioDeviceInfo speaker = findAudioDevice(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, false);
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
		while (messages.getCount() > count - 2) messages.remove(messages.getItem(0));		messages.add((outgoing ? OUTGOING_MARKER : "") + qualityPrefix(quality) + str);
		if (outgoing && !str.startsWith(LOCATION_MARKER)) {
			conversationPrefs().edit().putLong("or_last_group_outgoing_at", System.currentTimeMillis()).apply();			scheduleResendHint();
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
		if (requestCode == IMAGE_PICK_REQUEST) {
			if (resultCode == RESULT_OK && data != null) {
				Uri selected = data.getData();
				if (selected == null && data.getClipData() != null && data.getClipData().getItemCount() > 0)
					selected = data.getClipData().getItemAt(0).getUri();
				if (selected == null && data.getDataString() != null) selected = Uri.parse(data.getDataString());
				if (selected != null) {
					// Persist the grant when the selected provider supports it; Photo Picker grants remain temporary.
					int grantFlags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
					try {
						if ((data.getFlags() & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0)
							getContentResolver().takePersistableUriPermission(selected, grantFlags);
					} catch (SecurityException ignored) { }
					sendSelectedImage(selected);
					imagePickerActive = false;
					imagePickerAnchorPosition = -1;
				} else {
					imagePickerActive = false;
					restoreImagePickerViewport();
					android.widget.Toast.makeText(this, "A képválasztó nem adott vissza képfájlt.", android.widget.Toast.LENGTH_LONG).show();
				}
			} else {
				imagePickerActive = false;
				restoreImagePickerViewport();
			}
			return;
		}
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
				if (archiveNameForCallSign(callSign).equals(name)) return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
			}
		}
		return null;
	}
	private Uri findLegacyArchiveFile(Uri tree) throws Exception {
		String treeId = DocumentsContract.getTreeDocumentId(tree);
		Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, treeId);
		try (Cursor cursor = getContentResolver().query(children, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
			if (cursor != null) while (cursor.moveToNext()) {
				if ("orfeusz_conversations.orc".equals(cursor.getString(1)))
					return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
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
			SharedPreferences prefs = conversationPrefs();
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
				// Include completed AI-enhanced image files in the encrypted archive.
				Map<String,?> aiEntries = aiImagePrefs().getAll();
				List<Map.Entry<String,File>> archivedImages = new ArrayList<>();
				for (Map.Entry<String,?> entry : aiEntries.entrySet()) {
					if (!entry.getKey().startsWith("file_") || !(entry.getValue() instanceof String)) continue;
					String imageKey = entry.getKey().substring(5);
					if (!imageKey.matches("[a-fA-F0-9]{64}")) continue;
					File imageFile = new File((String)entry.getValue());
					if (imageFile.isFile() && imageFile.length() > 0L && imageFile.length() <= 10L * 1024L * 1024L)
						archivedImages.add(new AbstractMap.SimpleImmutableEntry<>(imageKey, imageFile));
				}
				out.writeInt(archivedImages.size());
				for (Map.Entry<String,File> image : archivedImages) {
					byte[] imageBytes = new byte[(int)image.getValue().length()];
					try (InputStream imageIn = new java.io.FileInputStream(image.getValue())) {
						int offset = 0, count;
						while (offset < imageBytes.length && (count = imageIn.read(imageBytes, offset, imageBytes.length - offset)) > 0) offset += count;
						if (offset != imageBytes.length) throw new IllegalStateException("AI image changed during archive");
					}
					out.writeUTF(image.getKey());
					out.writeInt(imageBytes.length);
					out.write(imageBytes);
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
				out.write(new byte[]{'O','R','C','H'}); out.writeInt(2); out.write(archiveCallSignHash(owner)); out.write(salt); out.write(nonce); out.writeInt(encrypted.length); out.write(encrypted);
			}
			ContentResolver resolver = getContentResolver();
			Uri existing = findArchiveFile(tree);
			if (existing != null) DocumentsContract.deleteDocument(resolver, existing);
			Uri created = DocumentsContract.createDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)), "application/octet-stream", archiveNameForCallSign(owner));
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
			if (file == null) file = findLegacyArchiveFile(tree);
			if (file == null) { saveConversationArchive(); return; }
			byte[] bytes;
			try (InputStream in = getContentResolver().openInputStream(file); ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
				if (in == null) return; byte[] chunk = new byte[8192]; int n; while ((n=in.read(chunk))>0) buffer.write(chunk,0,n); bytes=buffer.toByteArray();
			}
			try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
				byte[] magic=new byte[4]; in.readFully(magic);
				int archiveVersion = in.readInt();
				if (magic[0]!='O'||magic[1]!='R'||magic[2]!='C'||magic[3]!='H'||(archiveVersion!=1 && archiveVersion!=2)) return;
				byte[] hash=new byte[32]; in.readFully(hash);
				if (!MessageDigest.isEqual(hash, archiveCallSignHash(owner))) {
					new AlertDialog.Builder(this, R.style.Theme_AlertDialog).setTitle("Másik hívójel").setMessage("A mentés másik hívójelhez tartozik, ezért nem állítható vissza.").setPositiveButton("Rendben", null).show(); return;
				}
				byte[] salt=new byte[16], nonce=new byte[12]; in.readFully(salt); in.readFully(nonce);
				int length=in.readInt(); if(length<0||length>bytes.length) return; byte[] encrypted=new byte[length]; in.readFully(encrypted);
				Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
				cipher.init(Cipher.DECRYPT_MODE, archiveKey(owner,salt), new GCMParameterSpec(128,nonce)); cipher.updateAAD(hash);
				byte[] plain=cipher.doFinal(encrypted);
				SharedPreferences.Editor edit=conversationPrefs().edit();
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
					if (archiveVersion >= 2) {
						int imageCount = data.readInt();
						if (imageCount < 0 || imageCount > 1000) return;
						File imageDirectory = new File(getFilesDir(), "ai_images");
						if (!imageDirectory.exists() && !imageDirectory.mkdirs()) throw new IllegalStateException("Cannot restore AI image directory");
						SharedPreferences.Editor aiEdit = aiImagePrefs().edit();
						for (int i = 0; i < imageCount; i++) {
							String imageKey = data.readUTF();
							int imageLength = data.readInt();
							if (!imageKey.matches("[a-fA-F0-9]{64}") || imageLength < 1 || imageLength > 10 * 1024 * 1024) return;
							byte[] imageBytes = new byte[imageLength];
							data.readFully(imageBytes);
							File imageFile = new File(imageDirectory, imageKey + ".jpg");
						try (OutputStream imageOut = new java.io.FileOutputStream(imageFile)) {
							imageOut.write(imageBytes);
							imageOut.flush();
						}
						aiEdit.putString("file_" + imageKey, imageFile.getAbsolutePath()).putString("state_" + imageKey, "done");
					}
					aiEdit.apply();
					}
				}
				edit.putString(ARCHIVE_URI_KEY, tree.toString()).apply();
				SharedPreferences restored = conversationPrefs();
				messages.clear();
				for (int i = 0; i < 100; i++) { String item = restored.getString("m" + i, null); if (item != null) messages.add(item); }
				Set<String> restoredPartners = restored.getStringSet("or_partners", new LinkedHashSet<>());
				partners.clear(); if (restoredPartners != null) partners.addAll(restoredPartners);
				pruneEmptyPrivatePartners();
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
		SharedPreferences conversation = conversationPrefs();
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
		edit.putInt("vibrationDuration", vibrationDuration);
		edit.putInt("vibrationPause", vibrationPause);
		edit.putInt("vibrationRepeats", vibrationRepeats);
		conversation.edit().putString("draftText", draftText).apply();
		SharedPreferences.Editor conversationEdit = conversation.edit();
		for (String key : conversation.getAll().keySet()) if (key.matches("m[0-9]+")) conversationEdit.remove(key);
		for (int i = 0; i < messages.getCount(); ++i) conversationEdit.putString("m" + i, messages.getItem(i));
		conversationEdit.apply();
		edit.apply();
	}

	private void scheduleConversationArchiveSave() {
		archiveDebounceHandler.removeCallbacks(archiveSaveRunnable);
		archiveDebounceHandler.postDelayed(archiveSaveRunnable, 1200L);
	}
	private void saveConversationArchiveImmediately() {
		archiveDebounceHandler.removeCallbacks(archiveSaveRunnable);
		archiveExecutor.execute(this::saveConversationArchive);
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
			SharedPreferences conversation = conversationPrefs();
			vibrationEnabled = pref.getBoolean("vibrationEnabled", true);
			messageSoundEnabled = pref.getBoolean("messageSoundEnabled", true);
			audioRouteMode = pref.getInt("audioRouteMode", ROUTE_AUTO);
			vibrationDuration = pref.getInt("vibrationDuration", 180);
			vibrationPause = pref.getInt("vibrationPause", 120);
			vibrationRepeats = pref.getInt("vibrationRepeats", 2);
			for (Map.Entry<String,?> entry : pref.getAll().entrySet())
				if (entry.getKey().startsWith(SENDER_COLOR_PREFIX) && entry.getValue() instanceof Integer)
					senderColors.put(entry.getKey().substring(SENDER_COLOR_PREFIX.length()), (Integer) entry.getValue());
			partners.addAll(conversation.getStringSet("or_partners", Collections.emptySet()));
			pruneEmptyPrivatePartners();
			draftText = conversation.getString("draftText", defaultDraftText);
			for (int i = 0; i < 100; ++i) {
				String mesg = conversation.getString("m" + i, null);
				if (mesg != null)
					messages.add(mesg);
			}
		} else {
			AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
			outputRate = defaultSampleRate;
			recordRate = outputRate;
			outputChannel = state.getInt("outputChannel", 0);
			recordChannel = state.getInt("recordChannel", 0);
			audioSource = state.getInt("audioSource", MediaRecorder.AudioSource.DEFAULT);			carrierFrequency = state.getInt("carrierFrequency", defaultCarrierFrequency);
			noiseSymbols = state.getInt("noiseSymbols", defaultNoiseSymbols);
			callSign = state.getString("callSign", defaultCallSign);
			audioRouteMode = getPreferences(Context.MODE_PRIVATE).getInt("audioRouteMode", ROUTE_AUTO);
			messageSoundEnabled = getPreferences(Context.MODE_PRIVATE).getBoolean("messageSoundEnabled", true);
			if ("ANONYMOUS".equalsIgnoreCase(callSign)) callSign = "";
			SharedPreferences savedPrefs = getPreferences(Context.MODE_PRIVATE);			for (Map.Entry<String,?> entry : savedPrefs.getAll().entrySet())
				if (entry.getKey().startsWith(SENDER_COLOR_PREFIX) && entry.getValue() instanceof Integer)
					senderColors.put(entry.getKey().substring(SENDER_COLOR_PREFIX.length()), (Integer) entry.getValue());
			partners.addAll(conversationPrefs().getStringSet("or_partners", Collections.emptySet()));
			draftText = state.getString("draftText", defaultDraftText);
			for (int i = 0; i < 100; ++i) {
				String mesg = state.getString("m" + i, null);
				if (mesg != null)
					messages.add(mesg);
			}
		}
		EdgeToEdge.enable(this);
		binding = ActivityMainBinding.inflate(getLayoutInflater());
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
		binding.callsignInput.setText(conversationPrefs().getString("groupChannel", ""));
		binding.callsignLayout.setError(null);
		binding.pingButton.setOnClickListener(v -> {
			if (activePrivatePartner != null) {
				// A private ping is a direct control frame, not a broadcast or chat text.
				String partner = activePrivatePartner;
				String id = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
				String pingWire = "ORMSG1|D|" + partner + "|" + id + "|ORCTRL1|PING|P";
				List<String> pingSaved = loadPrivateMessages(partner);
				pingSaved.add(encodePrivateItemWithTimestamp("S", id, "Privát ping elküldve: " + partner, "sent", null));
				savePrivateMessages(partner, pingSaved);
				refreshPrivateChat();
				transmitRawPayload(pingWire);
			} else {
				transmitAvailability();
			}
		});
		binding.partnersButton.setOnClickListener(v -> showPartnerList());
		binding.sendLocationButton.setOnClickListener(v -> requestLocationForSharing());
		binding.imageAttachButton.setVisibility(View.GONE);
		binding.imageAttachButton.setOnClickListener(v -> chooseImageForPrivateChat());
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
				switchCallSign(normalized); binding.callsignLayout.setError(null);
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
				float dy = e2.getY() - e1.getY();
				// Avoid changing conversations during ordinary vertical list scrolling.
				// Require a deliberate horizontal swipe with a strong distance and velocity.
				if (Math.abs(dx) < 180 || Math.abs(dx) < Math.abs(dy) * 1.8f || Math.abs(vx) < 900f) return false;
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
				// The displayed quality indicator is persisted before the timestamp.
				// Strip it before parsing the decode-failure header and its timestamp.
				String failedEntry = stored;
				if (failedEntry.startsWith(QUALITY_MARKER)) {
					int qualityEnd = failedEntry.indexOf("]]");
					if (qualityEnd >= 0) failedEntry = failedEntry.substring(qualityEnd + 2);
				}
				String[] failedLines = failedEntry.split("\\n", 2);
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
			if (privateMode && (resendText.startsWith(PRIVATE_IMAGE_PREFIX) || resendText.startsWith(PRIVATE_IMAGE_PENDING_PREFIX)
					|| resendText.startsWith(PRIVATE_IMAGE_FAILED_PREFIX))) return true;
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

	private void pruneEmptyPrivatePartners() {
		SharedPreferences prefs = conversationPrefs();
		Set<String> kept = new LinkedHashSet<>();
		SharedPreferences.Editor edit = prefs.edit();
		for (String partner : partners) {
			String raw = prefs.getString(privateStoreKey(partner), "");
			if (raw != null && !raw.trim().isEmpty()) kept.add(partner);
			else edit.remove("privateChannel_" + partner);
		}
		if (!kept.equals(partners)) {
			partners.clear(); partners.addAll(kept);
			edit.putStringSet("or_partners", new LinkedHashSet<>(partners)).apply();
		}
	}
	private void addPartner(String sender) {
		String key = sender == null ? "" : sender.trim().toUpperCase(Locale.ROOT);
		if (key.isEmpty() || key.equalsIgnoreCase(callSign)) return;
		if (partners.add(key)) {
			getSenderColor(key);
			conversationPrefs().edit().putStringSet("or_partners", new LinkedHashSet<>(partners)).apply();
			scheduleConversationArchiveSave();
		}
	}
	private SharedPreferences conversationPrefs() {
		String identity = callSign == null ? "" : callSign.trim().toUpperCase(Locale.ROOT);
		if (identity.isEmpty()) identity = "UNASSIGNED";
		String safe = identity.replaceAll("[^A-Z0-9_-]", "_");
		SharedPreferences scoped = getSharedPreferences("or_conversations_" + safe, Context.MODE_PRIVATE);
		SharedPreferences legacy = getPreferences(Context.MODE_PRIVATE);
		String migrationKey = "or_conversations_migrated_" + safe;
		if (!legacy.getBoolean(migrationKey, false)) {
			SharedPreferences.Editor target = scoped.edit();
			for (Map.Entry<String,?> entry : legacy.getAll().entrySet()) {
				String key = entry.getKey(); Object value = entry.getValue();
				if (key.matches("m[0-9]+") || key.startsWith("or_dm_") || key.equals("or_partners") || key.equals("draftText") || key.equals("archiveRestoreNoticeShown") || key.equals("or_last_group_outgoing_at") || key.equals("groupChannel") || key.startsWith("privateChannel_")) {
					if (value instanceof String) target.putString(key, (String)value);
					else if (value instanceof Long) target.putLong(key, (Long)value);
					else if (value instanceof Integer) target.putInt(key, (Integer)value);
					else if (value instanceof Boolean) target.putBoolean(key, (Boolean)value);
					else if (value instanceof Set) { Set<String> copy = new LinkedHashSet<>(); for (Object item : (Set<?>)value) copy.add(String.valueOf(item)); target.putStringSet(key, copy); }
				}
			}
			target.apply();
			SharedPreferences.Editor legacyCleanup = legacy.edit();
			for (String oldKey : legacy.getAll().keySet()) {
				if (oldKey.matches("m[0-9]+") || oldKey.startsWith("or_dm_") || oldKey.equals("or_partners")
						|| oldKey.equals("draftText") || oldKey.equals("archiveRestoreNoticeShown")
						|| oldKey.equals("or_last_group_outgoing_at") || oldKey.equals("groupChannel") || oldKey.startsWith("privateChannel_")) legacyCleanup.remove(oldKey);
			}
			legacyCleanup.putBoolean(migrationKey, true).apply();
		}
		// Channel values were historically stored with app settings. Move them even for
		// installs that already completed the older conversation migration.
		SharedPreferences.Editor channelMigration = scoped.edit();
		SharedPreferences.Editor legacyChannelCleanup = legacy.edit();
		boolean movedChannel = false;
		for (Map.Entry<String,?> entry : legacy.getAll().entrySet()) {
			String key = entry.getKey();
			if ((key.equals("groupChannel") || key.startsWith("privateChannel_")) && entry.getValue() instanceof String) {
				if (!scoped.contains(key)) channelMigration.putString(key, (String) entry.getValue());
				legacyChannelCleanup.remove(key); movedChannel = true;
			}
		}
		if (movedChannel) { channelMigration.apply(); legacyChannelCleanup.apply(); }
		return scoped;
	}
	private String archiveNameForCallSign(String owner) {
		String normalized = owner == null ? "" : owner.trim().toUpperCase(Locale.ROOT);
		String safe = normalized.replaceAll("[^A-Z0-9_-]", "_");
		return ARCHIVE_NAME + "_" + (safe.isEmpty() ? "UNASSIGNED" : safe) + ".orc";
	}
	private String privateStoreKey(String partner) { return "or_dm_" + partner.toUpperCase(Locale.ROOT); }
	private List<String> loadPrivateMessages(String partner) {
		String raw = conversationPrefs().getString(privateStoreKey(partner), "");
		List<String> items = new ArrayList<>();
		if (!raw.isEmpty()) for (String line : raw.split("\\\\n|\\n")) if (!line.isEmpty()) items.add(line);
		return items;
	}
	private void savePrivateMessages(String partner, List<String> items) {
		conversationPrefs().edit().putString(privateStoreKey(partner), android.text.TextUtils.join("\n", items)).apply();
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
	private String encodePrivateItemWithTimestamp(String direction, String id, String body, String state, String quality) {
		String encoded = android.util.Base64.encodeToString(body.getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
		String item = direction + "|" + id + "|" + encoded + "|" + state + "|"
				+ new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(new Date()) + "|" + System.currentTimeMillis();
		return quality == null ? item : item + "|" + quality;
	}
	private String decodePrivateBody(String item) {
		try { String[] parts = item.split("\\|", 4); return new String(android.util.Base64.decode(parts[2], android.util.Base64.NO_WRAP), StandardCharsets.UTF_8); }
		catch (Exception ignored) { return ""; }
	}

	private void saveImageToGallery(Bitmap bitmap) {
		if (bitmap == null || bitmap.isRecycled()) return;
		String filename = "Orfeusz_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg";
		ContentValues values = new ContentValues();
		values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
		values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Orfeusz");
			values.put(MediaStore.Images.Media.IS_PENDING, 1);
		}
		Uri imageUri = null;
		try {
			imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
			if (imageUri == null) throw new IllegalStateException("Gallery insert failed");
			try (OutputStream output = getContentResolver().openOutputStream(imageUri)) {
				if (output == null || !bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output))
					throw new IllegalStateException("Image write failed");
			}
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				ContentValues ready = new ContentValues();
				ready.put(MediaStore.Images.Media.IS_PENDING, 0);
				getContentResolver().update(imageUri, ready, null, null);
			}
			android.widget.Toast.makeText(this, "Kép elmentve a galériába.", android.widget.Toast.LENGTH_SHORT).show();
		} catch (Exception e) {
			if (imageUri != null) try { getContentResolver().delete(imageUri, null, null); } catch (Exception ignored) { }
			android.widget.Toast.makeText(this, "Nem sikerült elmenteni a képet.", android.widget.Toast.LENGTH_LONG).show();
		}
	}

	private void chooseImageForPrivateChat() {
		if (activePrivatePartner == null) {
			android.widget.Toast.makeText(this, R.string.image_private_only, android.widget.Toast.LENGTH_SHORT).show();
			return;
		}
		privateImageMonochrome = false;
		openPrivateImagePicker();
	}

	private void openPrivateImagePicker() {
		captureImagePickerViewport();
		imagePickerActive = true;
		try {
			Intent intent;
			if (Build.VERSION.SDK_INT >= 33) {
				intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
				intent.setType("image/*");
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			} else {
				intent = new Intent(Intent.ACTION_GET_CONTENT);
				intent.addCategory(Intent.CATEGORY_OPENABLE);
				intent.setType("image/*");
				intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			}
			startActivityForResult(intent, IMAGE_PICK_REQUEST);
		} catch (android.content.ActivityNotFoundException e) {
			Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
			fallback.addCategory(Intent.CATEGORY_OPENABLE);
			fallback.setType("image/*");
			fallback.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
			startActivityForResult(Intent.createChooser(fallback, getString(R.string.image_picker_title)), IMAGE_PICK_REQUEST);
		} catch (Exception launchError) {
			imagePickerActive = false;
			restoreImagePickerViewport();
			android.widget.Toast.makeText(this, "A képválasztó nem indítható el.", android.widget.Toast.LENGTH_LONG).show();
		}
	}

	private void captureImagePickerViewport() {
		android.widget.ListView list = binding == null ? null : binding.messages;
		if (list == null) return;
		imagePickerAnchorPosition = list.getFirstVisiblePosition();
		View first = list.getChildAt(0);
		imagePickerAnchorTop = first == null ? 0 : first.getTop();
	}

	private void restoreImagePickerViewport() {
		final int position = imagePickerAnchorPosition;
		final int top = imagePickerAnchorTop;
		imagePickerAnchorPosition = -1;
		if (binding == null || binding.messages == null || position < 0) return;
		android.widget.ListView list = binding.messages;
		list.post(() -> {
			if (binding != null && binding.messages == list && list.getCount() > 0)
				list.setSelectionFromTop(Math.min(position, list.getCount() - 1), top);
		});
	}

	private final ExecutorService aiImageExecutor = Executors.newSingleThreadExecutor();
	private volatile boolean aiImageProcessing;
	private java.util.concurrent.Future<?> aiImageTask;

	private Bitmap decodeSelectedImage(Uri uri) throws Exception {
		Exception decoderError = null;
		if (Build.VERSION.SDK_INT >= 28) {			try {
				ImageDecoder.Source imageSource = ImageDecoder.createSource(getContentResolver(), uri);
				return ImageDecoder.decodeBitmap(imageSource, (decoder, info, source) -> {
					int width = info.getSize().getWidth();
					int height = info.getSize().getHeight();
					int sample = 1;
					while (width / sample > 640 || height / sample > 640) sample *= 2;
					decoder.setTargetSampleSize(sample);
					decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
				});
			} catch (Exception ex) {
				decoderError = ex;
				android.util.Log.w("OrfeuszImage", "ImageDecoder failed; trying sampled BitmapFactory decode", ex);
			}
		}

		BitmapFactory.Options bounds = new BitmapFactory.Options();
		bounds.inJustDecodeBounds = true;
		try (InputStream input = getContentResolver().openInputStream(uri)) {
			if (input == null) throw new IllegalArgumentException("A kiválasztott kép nem olvasható.");
			BitmapFactory.decodeStream(input, null, bounds);
		}
		if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
			if (decoderError != null) throw new IllegalArgumentException("Az Android nem tudta dekódolni ezt a képformátumot.", decoderError);
			throw new IllegalArgumentException("A kiválasztott fájl nem támogatott kép.");
		}
		BitmapFactory.Options options = new BitmapFactory.Options();
		options.inSampleSize = 1;
		while (bounds.outWidth / options.inSampleSize > 640 || bounds.outHeight / options.inSampleSize > 640)
			options.inSampleSize *= 2;
		options.inPreferredConfig = Bitmap.Config.RGB_565;		options.inDither = true;
		try (InputStream input = getContentResolver().openInputStream(uri)) {
			if (input == null) throw new IllegalArgumentException("A kiválasztott kép nem olvasható.");
			Bitmap decoded = BitmapFactory.decodeStream(input, null, options);
			if (decoded == null) throw new IllegalArgumentException("A kép dekódolása nem sikerült.", decoderError);
			return decoded;
		}
	}

	private void sendSelectedImage(Uri uri) {
		if(activePrivatePartner==null||!ensureCallSign())return;
		try {
			Bitmap src = decodeSelectedImage(uri);
			byte[] jpeg;
			try {
				jpeg = compressRadioImage(src, privateImageMonochrome);
			} finally { src.recycle(); }
			String id=UUID.randomUUID().toString().replace("-","").substring(0,8).toUpperCase(Locale.ROOT);
			String encoded=android.util.Base64.encodeToString(jpeg,android.util.Base64.NO_WRAP);
			CRC32 crc=new CRC32();crc.update(jpeg);
			String crcText=String.format(Locale.US,"%08X",crc.getValue());
			// Image fragments have their own transfer ID and sequence number, so the
			// per-message ORMSG1 ID/ACK envelope is redundant. Keep only the recipient.
			String imageHeader="ORI1|"+activePrivatePartner+"|"+id+"|00|00|"+crcText+"|";
			int chunkSize=170-imageHeader.getBytes(StandardCharsets.US_ASCII).length;
			int total=(encoded.length()+chunkSize-1)/chunkSize;
			if(total<1||total>48)throw new IllegalStateException("A kép túl nagy a rádiós átvitelhez.");
			List<String> packets=new ArrayList<>(total);
			for(int i=0;i<total;i++) {
				String part=encoded.substring(i*chunkSize,Math.min(encoded.length(),(i+1)*chunkSize));
				String wire="ORI1|"+activePrivatePartner+"|"+id+"|"+String.format(Locale.US,"%02d",i)+"|"+String.format(Locale.US,"%02d",total)+"|"+crcText+"|"+part;
				if(wire.getBytes(StandardCharsets.US_ASCII).length>170)throw new IllegalStateException("A képcsomag túllépi a modem keretméretét.");
				packets.add(wire);
			}
			outgoingImagePackets.put(id, new ArrayList<>(packets));
			List<String> saved=loadPrivateMessages(activePrivatePartner);
			imageTransmitId=id;
			imageTransmitPartner=activePrivatePartner;
			imageTransmitEncoded=encoded;
			imageTransmitSentCount=0;
			imageTransmitTotal=packets.size();
			imagePacketInFlight=false;
			saved.add(encodePrivateItem("O",id,PRIVATE_IMAGE_PREFIX+"TX|0|"+packets.size()+"|"+encoded,"sending")+"|"+System.currentTimeMillis());
			savePrivateMessages(activePrivatePartner,saved);
			imageTransmitQueue.clear();
			imageTransmitQueue.addAll(packets);
			// Lock the current chat viewport before refreshing the newly-added image row.
			imageSending=true;
			updateIncomingImageComposerLock();
			refreshPrivateChat(false, true);
			stopListening();
			continueImageTransmission();
			android.widget.Toast.makeText(this,getString(R.string.image_sending,jpeg.length,packets.size()),android.widget.Toast.LENGTH_LONG).show();
		}catch(Exception ex){
			android.util.Log.e("OrfeuszImage","Image preparation failed",ex);
			String why=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();
			android.widget.Toast.makeText(this,"A kép rádiós előkészítése sikertelen: "+why,android.widget.Toast.LENGTH_LONG).show();
		}
	}

	private void receiveRasterTile(String sender,String wire){
		String[] f=wire.split("\\|",9);
		if(f.length!=9||!f[1].matches("[A-Fa-f0-9]{8}")||!f[2].matches("\\d{3}")||!f[3].matches("\\d{3}")||!f[4].matches("[0-3]")||!f[5].matches("\\d{2}")||!f[6].matches("\\d{2}")||!f[7].matches("[A-Fa-f0-9]{8}"))return;
		try{
			int w=Integer.parseInt(f[2]),h=Integer.parseInt(f[3]),tile=Integer.parseInt(f[4]),seq=Integer.parseInt(f[5]),total=Integer.parseInt(f[6]);
			if(w!=320||h!=320||total<1||total>16||seq>=total||f[8].length()>64)return;
			String id=f[1],key=sender.toUpperCase(Locale.ROOT)+":"+id+":"+tile;RasterTileTransfer tr=incomingRasterTiles.get(key);
			if(tr==null){if(incomingRasterTiles.size()>=8)return;tr=new RasterTileTransfer(w,h,tile,total,f[7]);incomingRasterTiles.put(key,tr);ensureRasterMessage(sender,id);}
			if(tr.total!=total||!tr.crc.equalsIgnoreCase(f[7]))return;tr.fragments[seq]=f[8];
			if(tr.timeout!=null)handler.removeCallbacks(tr.timeout);final RasterTileTransfer timed=tr;
			tr.timeout=()->{if(incomingRasterTiles.get(key)==timed){incomingRasterTiles.remove(key);updateRasterStatus(sender,id);}};handler.postDelayed(tr.timeout,20000L);
			for(String part:tr.fragments)if(part==null)return;StringBuilder joined=new StringBuilder();for(String part:tr.fragments)joined.append(part);
			byte[] jpg=android.util.Base64.decode(joined.toString(),android.util.Base64.DEFAULT);CRC32 crc=new CRC32();crc.update(jpg);
			if(jpg.length<20||jpg.length>700||!String.format(Locale.US,"%08X",crc.getValue()).equalsIgnoreCase(tr.crc))throw new IllegalArgumentException("Tile CRC mismatch");
			Bitmap decoded=BitmapFactory.decodeByteArray(jpg,0,jpg.length);if(decoded==null)throw new IllegalArgumentException("Invalid JPEG tile");decoded.recycle();
			incomingRasterTiles.remove(key);storeRasterTile(sender,id,tile,android.util.Base64.encodeToString(jpg,android.util.Base64.NO_WRAP));updateRasterStatus(sender,id);
		}catch(Exception ex){android.util.Log.w("OrfeuszImage","Rejected raster tile",ex);}
	}
	private void ensureRasterMessage(String sender,String id){
		List<String> saved=loadPrivateMessages(sender);for(String item:saved){String[] old=item.split("\\|",4);if(old.length>1&&old[1].equalsIgnoreCase(id))return;}
		saved.add(encodePrivateItem("I",id,RASTER_PREFIX+"320|320|-|-|-|-","receiving"));savePrivateMessages(sender,saved);
		if(activePrivatePartner!=null&&sender.equalsIgnoreCase(activePrivatePartner))refreshPrivateChat();notifyForMessage();
	}
	private void storeRasterTile(String sender,String id,int tile,String encoded){
		List<String> saved=loadPrivateMessages(sender);
		for(int i=0;i<saved.size();i++){String[] old=saved.get(i).split("\\|",4);if(old.length<3||!old[1].equalsIgnoreCase(id))continue;
			String[] p=decodePrivateBody(saved.get(i)).split("\\|",7);if(p.length!=7||!p[0].equals("ORRASTER2"))return;p[tile+3]=encoded;
			saved.set(i,encodePrivateItem(old[0],id,p[0]+"|"+p[1]+"|"+p[2]+"|"+p[3]+"|"+p[4]+"|"+p[5]+"|"+p[6],"receiving"));savePrivateMessages(sender,saved);
			if(activePrivatePartner!=null&&sender.equalsIgnoreCase(activePrivatePartner))refreshPrivateChat(true, false);return;}
	}
	private void updateRasterStatus(String sender,String id){
		List<String> saved=loadPrivateMessages(sender);
		for(int i=0;i<saved.size();i++){String[] old=saved.get(i).split("\\|",4);if(old.length<3||!old[1].equalsIgnoreCase(id))continue;
			String body=decodePrivateBody(saved.get(i));if(!body.startsWith(RASTER_PREFIX))return;String[] p=body.split("\\|",7);int count=0;for(int n=3;n<7;n++)if(!p[n].equals("-"))count++;
			saved.set(i,encodePrivateItem(old[0],id,body,count==4?"received":"partial"));
			if(count==4){
				// Once all image tiles have arrived, remove the temporary incomplete-image notice.
				for(int n=saved.size()-1;n>=0;n--){
					String[] notice=saved.get(n).split("\\|",4);
					if(notice.length>=3&&notice[0].equals("S")&&decodePrivateBody(saved.get(n)).equals("A kép hiányosan érkezett meg. A hiányzó képcsomagok újraküldése folyamatban."))saved.remove(n);
				}
			}
			savePrivateMessages(sender,saved);
			if(activePrivatePartner!=null&&sender.equalsIgnoreCase(activePrivatePartner))refreshPrivateChat(true, false);
			if(count==4) startAiImageEnhancement(sender,id);
			return;}
	}

	private byte[] compressRadioImage(Bitmap source, boolean monochrome) throws Exception {
		int width = source.getWidth(), height = source.getHeight();
		// Preserve the original full-colour image quality and radio payload limit.
		final int maxDimension = 480;
		final int maxBytes = 4500;
		float scale = Math.min(1f, Math.min((float)maxDimension / width, (float)maxDimension / height));
		width = Math.max(1, Math.round(width * scale)); height = Math.max(1, Math.round(height * scale));
		Bitmap resized = Bitmap.createScaledBitmap(source, width, height, true);
		Bitmap scaled = monochrome ? resized.copy(Bitmap.Config.ARGB_8888, true) : resized;
		if (monochrome && scaled != resized) resized.recycle();
		try {
			// Work on a mutable copy: createScaledBitmap may return the original immutable bitmap.
			if (monochrome) {
				int[] pixels = new int[width * height];
				scaled.getPixels(pixels, 0, width, 0, 0, width, height);
				for (int p = 0; p < pixels.length; p++) {
					int color = pixels[p];
					int gray = (int)(0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color));
					pixels[p] = Color.rgb(gray, gray, gray);
				}
				scaled.setPixels(pixels, 0, width, 0, 0, width, height);
			}
			// The radio protocol allows at most 48 chunks; keep each radio frame unchanged.
			// Keep reducing dimensions until the JPEG is guaranteed to fit, including
			// very narrow portrait photos; do not stop at an arbitrary width threshold.
			for (int pass = 0; pass < 24; pass++) {
				for (int quality : new int[]{90, 86, 82, 78, 74, 70, 66, 62, 58, 54, 50, 46, 42, 38, 34, 30}) {
					ByteArrayOutputStream out = new ByteArrayOutputStream();
					if (!scaled.compress(Bitmap.CompressFormat.JPEG, quality, out))
						throw new IllegalStateException("JPEG compression failed");
					byte[] bytes = out.toByteArray();
					if (bytes.length <= maxBytes) return bytes;
				}
				if (width <= 12 || height <= 12) break;
				int nextW = Math.max(12, Math.round(width * 0.88f));
				int nextH = Math.max(12, Math.round(height * 0.88f));
				if (nextW == width && nextH == height) break;
				Bitmap smaller = Bitmap.createScaledBitmap(scaled, nextW, nextH, true);
				scaled.recycle(); scaled = smaller; width = nextW; height = nextH;
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			scaled.compress(Bitmap.CompressFormat.JPEG, 20, out);
			byte[] result = out.toByteArray();
			if (result.length > maxBytes) throw new IllegalStateException("Image exceeds selected radio transfer size limit");
			return result;
		} finally { if (!scaled.isRecycled()) scaled.recycle(); }
	}
	private void continueImageTransmission() {
		if (!imageSending || audioTrack == null) return;
		if (imagePacketInFlight) {
			imagePacketInFlight = false;
			imageTransmitSentCount = Math.min(imageTransmitTotal, imageTransmitSentCount + 1);
			updateOutgoingImageProgress(false);
		}
		if (imageTransmitQueue.isEmpty()) {
			if (imageRetrySending) {
				finishMissingImageRetry();
			} else {
				updateOutgoingImageProgress(true);
				// Enhance the sender's local copy only after every radio packet is sent.
				startAiImageEnhancement(imageTransmitPartner, imageTransmitId);
			}
			imageSending = false;
			updateIncomingImageComposerLock();
			imageTransmitId = null;
			imageTransmitPartner = null;
			imageTransmitEncoded = null;
			handler.post(this::sendNextDeferredPayloadOrListen);
			return;
		}
		String wire = imageTransmitQueue.removeFirst();
		imagePacketInFlight = true;
		transmitRawPayload(wire, true);
	}

	private void sendNextDeferredPayloadOrListen() {
		if (imageSending) return;
		if (!deferredTransmitQueue.isEmpty()) {
			String next = deferredTransmitQueue.removeFirst();
			if (next != null && !next.isEmpty()) transmitRawPayload(next);
			else handler.post(this::sendNextDeferredPayloadOrListen);
			return;
		}
		handler.postDelayed(this::startListening, 500L);
	}

	private void updateOutgoingImageProgress(boolean completed) {
		if (imageTransmitId == null || imageTransmitPartner == null || imageTransmitEncoded == null) return;
		List<String> saved = loadPrivateMessages(imageTransmitPartner);
		for (int i = 0; i < saved.size(); i++) {
			String[] fields = saved.get(i).split("\\|", 7);
			if (fields.length < 3 || !fields[1].equalsIgnoreCase(imageTransmitId) || !fields[0].equals("O")) continue;
			String status = completed ? "DONE" : "TX";
			int sent = completed ? imageTransmitTotal : imageTransmitSentCount;
			String updated = encodePrivateItem("O", imageTransmitId,
					PRIVATE_IMAGE_PREFIX + status + "|" + sent + "|" + imageTransmitTotal + "|" + imageTransmitEncoded,
					completed ? "sent" : "sending");
			if (fields.length >= 6) updated += "|" + fields[5];
			if (fields.length >= 7) updated += "|" + fields[6];
			saved.set(i, updated);
			savePrivateMessages(imageTransmitPartner, saved);
			if (activePrivatePartner != null && activePrivatePartner.equalsIgnoreCase(imageTransmitPartner))
				updatePrivateImageRow(imageTransmitPartner, imageTransmitId, updated);
			return;
		}
	}

	private void receiveCompactPrivateImageChunk(String sender, String wire) {
		String[] fields=wire.split("\\|",7);
		if(fields.length!=7||!fields[1].equalsIgnoreCase(callSign))return;
		// A private image may be the first contact from this partner. Open the
		// same private conversation used by normal ORMSG1 messages before handling
		// image progress, so RF decode failures are not shown in the group timeline
		// and the operator receives the usual private-channel switch reminder.
		if (sender != null && !sender.trim().isEmpty()
				&& (activePrivatePartner == null || !sender.equalsIgnoreCase(activePrivatePartner))) {
				openPrivateChat(sender);
		}
		String legacy="ORIMG1|"+fields[2]+"|"+fields[3]+"|"+fields[4]+"|"+fields[5]+"|"+fields[6];
		receivePrivateImageChunk(sender,legacy);
	}

	private void scheduleIncomingImageRetry(String key, String sender, String imageId, ImageTransfer transfer) {
		if (incomingImages.get(key) != transfer) return;
		if (transfer.retryCount >= 5) {
			incomingImages.remove(key);
			updateIncomingImageComposerLock();
			markIncomingImageFailed(sender, imageId, transfer.receivedCount(), transfer.chunks.length);
			return;
		}
		transfer.retryCount++;
		StringBuilder missing = new StringBuilder();
		for (int i = 0; i < transfer.chunks.length; i++) {
			if (transfer.chunks[i] == null) {
				if (missing.length() > 0) missing.append(",");
				missing.append(i);
			}
		}
		// "*" means every fragment arrived but the assembled JPEG failed CRC/validation.
		transmitRawPayload("ORIMGNACK1|" + imageId + "|" + (missing.length() == 0 ? "*" : missing.toString()));
		transfer.timeout = () -> scheduleIncomingImageRetry(key, sender, imageId, transfer);
		handler.postDelayed(transfer.timeout, 10000L);
	}

	private boolean isIncomingImageTransferActive() {
		return !incomingImages.isEmpty() || imageSending;
	}

	private void updateIncomingImageComposerLock() {
		if (binding == null || binding.messageInput == null) return;
		boolean locked = isIncomingImageTransferActive();
		binding.messageInput.setEnabled(!locked);
		binding.messageInput.setFocusable(!locked);
		binding.messageInput.setFocusableInTouchMode(!locked);
		if (locked) {
			((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
				.hideSoftInputFromWindow(binding.messageInput.getWindowToken(), 0);
		}
	}


	private SharedPreferences aiImagePrefs() { return getSharedPreferences("or_ai_image_status", Context.MODE_PRIVATE); }

	private String aiImageKey(String sender, String imageId) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest((sender.toUpperCase(Locale.ROOT) + "|" + imageId.toUpperCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
			StringBuilder out = new StringBuilder();
			for (byte b : digest) out.append(String.format(Locale.US, "%02x", b & 0xff));
			return out.toString();
		} catch (Exception e) { throw new IllegalStateException(e); }
	}

	private String getAiImageState(String sender, String imageId) {
		return aiImagePrefs().getString("state_" + aiImageKey(sender, imageId), "");
	}

	private File getAiImageFile(String sender, String imageId) {
		String path = aiImagePrefs().getString("file_" + aiImageKey(sender, imageId), "");
		return path.isEmpty() ? null : new File(path);
	}

	private Bitmap buildRasterBitmap(String body) throws Exception {
		String[] rp = body.split("\\|", 7);
		if (rp.length != 7 || !RASTER_PREFIX.equals(rp[0] + "|")) throw new IllegalArgumentException("Invalid raster image");
		Bitmap bitmap = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
		Canvas canvas = new Canvas(bitmap);
		canvas.drawColor(Color.rgb(105, 105, 105));
		Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
		for (int tile = 0; tile < 4; tile++) {
			if (rp[tile + 3].equals("-")) throw new IllegalArgumentException("Raster image is incomplete");
			byte[] bytes = android.util.Base64.decode(rp[tile + 3], android.util.Base64.DEFAULT);
			Bitmap part = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
			if (part == null) throw new IllegalArgumentException("Invalid raster tile");
			try { canvas.drawBitmap(part, null, new android.graphics.Rect((tile % 2) * 160, (tile / 2) * 160, (tile % 2 + 1) * 160, (tile / 2 + 1) * 160), paint); }
			finally { part.recycle(); }
		}
		return bitmap;
	}

	private void startAiImageEnhancement(String sender, String imageId) {
		if (sender == null || imageId == null || imageId.isEmpty()) return;
		final String key = aiImageKey(sender, imageId);
		SharedPreferences prefs = aiImagePrefs();
		String state = prefs.getString("state_" + key, "");
		String existingPath = prefs.getString("file_" + key, "");
		if ("done".equals(state) && !existingPath.isEmpty() && new File(existingPath).isFile()) return;
		if ("processing".equals(state)) return;
		prefs.edit().putString("state_" + key, "processing").remove("error_" + key).apply();
		if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat(true, false);
		aiImageExecutor.execute(() -> {
			Bitmap original = null;
			Bitmap enhanced = null;
			try {
				String body = null;
				for (String item : loadPrivateMessages(sender)) {
					String[] fields = item.split("\\|", 4);
					if (fields.length > 2 && fields[1].equalsIgnoreCase(imageId)) { body = decodePrivateBody(item); break; }
				}
				if (body == null) throw new IllegalStateException("Received image not found");
				if (body.startsWith(RASTER_PREFIX)) original = buildRasterBitmap(body);
				else if (body.startsWith(PRIVATE_IMAGE_PREFIX)) {
					byte[] bytes = android.util.Base64.decode(body.substring(PRIVATE_IMAGE_PREFIX.length()), android.util.Base64.DEFAULT);
					original = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
				}
				if (original == null) throw new IllegalStateException("Image decode failed");
				enhanced = GaterV3ImageEnhancer.get(getApplicationContext()).enhance(original);
				File directory = new File(getFilesDir(), "ai_images");
				if (!directory.exists() && !directory.mkdirs()) throw new IllegalStateException("Cannot create AI image directory");
				File output = new File(directory, key + ".jpg");
				File temporary = new File(directory, key + ".tmp");
				try (OutputStream stream = new java.io.FileOutputStream(temporary)) {
					if (!enhanced.compress(Bitmap.CompressFormat.JPEG, 94, stream)) throw new IllegalStateException("Enhanced image encoding failed");
					stream.flush();
				}
				if (!temporary.renameTo(output)) { temporary.delete(); throw new IllegalStateException("Enhanced image save failed"); }
				aiImagePrefs().edit().putString("file_" + key, output.getAbsolutePath()).putString("state_" + key, "done").apply();
				scheduleConversationArchiveSave();
				handler.post(() -> { if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat(true, false); });
			} catch (OutOfMemoryError oom) {
				android.util.Log.e("OrfeuszAI", "GaterV3 ran out of memory", oom);
				aiImagePrefs().edit().putString("state_" + key, "failed").putString("error_" + key, "out_of_memory").apply();
				handler.post(() -> { if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat(true, false); });
			} catch (Exception error) {
				android.util.Log.e("OrfeuszAI", "GaterV3 enhancement failed", error);
				aiImagePrefs().edit().putString("state_" + key, "failed").putString("error_" + key, error.getClass().getSimpleName()).apply();
				handler.post(() -> { if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat(true, false); });
			} finally {
				if (enhanced != null && !enhanced.isRecycled()) enhanced.recycle();
				if (original != null && !original.isRecycled()) original.recycle();
			}
		});
	}

	private void receivePrivateImageChunk(String sender, String wire) {
		String[] fields = wire.split("\\|", 6);
		if (fields.length != 6 || !fields[1].matches("[A-Fa-f0-9]{8}") || !fields[2].matches("\\d{2}")
				|| !fields[3].matches("\\d{2}") || !fields[4].matches("[A-Fa-f0-9]{8}")) return;
		String key = sender.toUpperCase(Locale.ROOT) + ":" + fields[1];
		try {
			int sequence = Integer.parseInt(fields[2]), total = Integer.parseInt(fields[3]);
			if (total < 1 || total > 48 || sequence < 0 || sequence >= total || fields[5].length() > 140) return;
			ImageTransfer transfer = incomingImages.get(key);
			if (transfer == null) {
				if (incomingImages.size() >= 3) return;
				transfer = new ImageTransfer(total, fields[4]); incomingImages.put(key, transfer);
				updateIncomingImageComposerLock();
				List<String> saved = loadPrivateMessages(sender);
				boolean alreadyNotified = false;
				for (String item : saved) { String[] old = item.split("\\|", 4); if (old.length > 1 && old[1].equalsIgnoreCase(fields[1])) { alreadyNotified = true; break; } }
				if (!alreadyNotified) {
					saved.add(encodePrivateItem("I", fields[1], PRIVATE_IMAGE_PENDING_PREFIX + fields[1], "receiving"));
					savePrivateMessages(sender, saved);
					if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
					notifyForMessage();
				}
			}
			if (transfer.chunks.length != total || !transfer.crc.equalsIgnoreCase(fields[4])) return;
			transfer.chunks[sequence] = fields[5];
			updateIncomingImageProgress(sender, fields[1], transfer);
			if (transfer.timeout != null) handler.removeCallbacks(transfer.timeout);
			final ImageTransfer timedTransfer = transfer;
			transfer.timeout = () -> scheduleIncomingImageRetry(key, sender, fields[1], timedTransfer);
			handler.postDelayed(transfer.timeout, 8000L);
			for (String chunk : transfer.chunks) if (chunk == null) return;
			StringBuilder joined = new StringBuilder(); for (String chunk : transfer.chunks) joined.append(chunk);
			byte[] jpeg = android.util.Base64.decode(joined.toString(), android.util.Base64.DEFAULT);
			CRC32 crc = new CRC32(); crc.update(jpeg);
			if (!String.format(Locale.US, "%08X", crc.getValue()).equalsIgnoreCase(transfer.crc)
					|| jpeg.length < 100 || jpeg.length > 4500 || jpeg[0] != (byte)0xFF || jpeg[1] != (byte)0xD8) {
				// CRC/decode corruption is treated like a lost fragment: request a clean replay.
				scheduleIncomingImageRetry(key, sender, fields[1], transfer);
				return;
			}
			String body = PRIVATE_IMAGE_PREFIX + android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP);
			List<String> saved = loadPrivateMessages(sender);
			boolean replaced = false;
			for (int i = 0; i < saved.size(); i++) {
				String[] old = saved.get(i).split("\\|", 4);
				if (old.length > 1 && old[1].equalsIgnoreCase(fields[1])) { saved.set(i, encodePrivateItem("I", fields[1], body, "received")); replaced = true; break; }
			}
			if (!replaced) saved.add(encodePrivateItem("I", fields[1], body, "received"));
			savePrivateMessages(sender, saved);
			incomingImages.remove(key);
			updateIncomingImageComposerLock();
			if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat(true, false);
			startAiImageEnhancement(sender, fields[1]);
			handler.postDelayed(() -> transmitRawPayload("ORIMGACK1|" + fields[1]), 1800L);
		} catch (Exception error) {
			ImageTransfer failedTransfer = incomingImages.remove(key);
			updateIncomingImageComposerLock();
			if (failedTransfer != null) {
				if (failedTransfer.timeout != null) handler.removeCallbacks(failedTransfer.timeout);
				markIncomingImageFailed(sender, fields[1], failedTransfer.receivedCount(), failedTransfer.chunks.length);
			} else markIncomingImageFailed(sender, fields[1]);
			android.util.Log.w("OrfeuszImage", "Image receive failed for " + fields[1], error);
		}
	}


	private void updateIncomingImageProgress(String sender, String imageId, ImageTransfer transfer) {
		List<String> saved = loadPrivateMessages(sender);
		for (int i = 0; i < saved.size(); i++) {
			String[] old = saved.get(i).split("\\|", 4);
			if (old.length > 1 && old[1].equalsIgnoreCase(imageId)) {
				saved.set(i, encodePrivateItem(old[0], imageId,
						PRIVATE_IMAGE_PENDING_PREFIX + imageId + "|" + transfer.receivedCount() + "|" + transfer.chunks.length, "receiving"));
				savePrivateMessages(sender, saved);
				if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner))
					updatePrivateImageRow(sender, imageId, saved.get(i));
				return;
			}
		}
	}
	private void markIncomingImageFailed(String sender, String imageId) { markIncomingImageFailed(sender, imageId, 0, 0); }

	private void markIncomingImageFailed(String sender, String imageId, int received, int total) {
		List<String> saved = loadPrivateMessages(sender);
		boolean changed = false;
		for (int i = 0; i < saved.size(); i++) {
			String[] old = saved.get(i).split("\\|", 4);
			if (old.length > 1 && old[1].equalsIgnoreCase(imageId) && old.length > 2) {
				String body = decodePrivateBody(saved.get(i));
				if (body.startsWith(PRIVATE_IMAGE_PENDING_PREFIX)) {
					saved.set(i, encodePrivateItem(old[0], imageId, PRIVATE_IMAGE_FAILED_PREFIX + imageId + "|" + received + "|" + total, "failed"));
					changed = true;
				}
				break;
			}
		}
		if (changed) {
			savePrivateMessages(sender, saved);
			if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
		}
	}

	private void transmitRawPayload(String text) {
		transmitRawPayload(text, false);
	}

	// Image fragments use the exact same encoder/AudioTrack path as private text
	// payloads. The flag only lets the active image queue enter while all other
	// transmissions remain deferred until the image transfer has finished.
	private void transmitRawPayload(String text, boolean imagePacket) {
		if (imageSending && !imagePacket) { deferredTransmitQueue.addLast(text); return; }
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
		addLine(sender, getString(R.string.availability_message, sender));
		handler.postDelayed(() -> sendNetworkPong(id, 0), 2000L + pingRandom.nextInt(13001));
	}

	private void sendNetworkPong(String id, int attempt) {
		if (attempt >= 12 || callSign == null || callSign.trim().isEmpty()) return;
		boolean busy = audioTrack != null && audioTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING;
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
		if (parts[4].startsWith("ORIMG2|")) { receiveRasterTile(sender, parts[4]); return; }
		if (parts[4].startsWith("ORIMG1|")) { receivePrivateImageChunk(sender, parts[4]); return; }
		if ("ORCTRL1|PING|P".equals(parts[4])) {
			handler.postDelayed(() -> {
				transmitRawPayload("ORMSG1|A|" + parts[3]);
				String responseId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
				transmitRawPayload("ORMSG1|D|" + sender + "|" + responseId + "|ORCTRL1|PONG|P");
			}, 1800L);
			return;
		}
		if ("ORCTRL1|PONG|P".equals(parts[4])) {
			handler.postDelayed(() -> transmitRawPayload("ORMSG1|A|" + parts[3]), 1800L);
			List<String> pingSaved = loadPrivateMessages(sender);
			pingSaved.add(encodePrivateItemWithTimestamp("S",
					UUID.randomUUID().toString().replace("-", "").substring(0, 8),
					"Privát ping válasz érkezett: " + sender, "received", null));
			savePrivateMessages(sender, pingSaved);
			if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
			return;
		}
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
					saved.add(encodePrivateItemWithTimestamp("I", parts[3], "GPS: " + coordinates, "received", null));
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
			saved.add(encodePrivateItemWithTimestamp("I", parts[3], parts[4], "received", receivedQuality));
			savePrivateMessages(sender, saved);
		}
		if (activePrivatePartner == null || !sender.equalsIgnoreCase(activePrivatePartner)) openPrivateChat(sender);
		else refreshPrivateChat(false, true);
		handler.postDelayed(() -> transmitRawPayload("ORMSG1|A|" + parts[3] + "|" + receivedQuality), 1800L);
		notifyForMessage();
	}
	private void handlePrivateImageNack(String sender, String wire) {
		String[] parts = wire.split("\\|", 3);
		if (parts.length < 2 || !parts[1].matches("[A-Fa-f0-9]{8}")) return;
		List<String> packets = outgoingImagePackets.get(parts[1].toUpperCase(Locale.ROOT));
		if (packets == null || packets.isEmpty()) return;
		List<String> retry = new ArrayList<>();
		if (parts.length < 3 || parts[2].equals("*")) {
			retry.addAll(packets);
		} else {
			for (String value : parts[2].split(",")) {
				try {
					int sequence = Integer.parseInt(value);
					if (sequence >= 0 && sequence < packets.size() && !retry.contains(packets.get(sequence)))
						retry.add(packets.get(sequence));
				} catch (NumberFormatException ignored) { return; }
			}
		}
		if (retry.isEmpty()) return;
		imageRetrySending = true;
		imageRetryPartner = sender;
		List<String> saved = loadPrivateMessages(sender);
		saved.add(encodePrivateItemWithTimestamp("S",
				UUID.randomUUID().toString().replace("-", "").substring(0, 8),
				"A kép hiányosan érkezett meg. A hiányzó képcsomagok újraküldése folyamatban.",
				"received", null));
		savePrivateMessages(sender, saved);
		if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
		if (imageSending) {
			imageTransmitQueue.addAll(retry);
			return;
		}
		imageTransmitQueue.clear();
		imageTransmitQueue.addAll(retry);
		imageSending = true;
		updateIncomingImageComposerLock();
		stopListening();
		continueImageTransmission();
	}
	private void finishMissingImageRetry() {
		if (!imageRetrySending || imageRetryPartner == null) return;
		String partner = imageRetryPartner;
		List<String> saved = loadPrivateMessages(partner);
		for (int i = saved.size() - 1; i >= 0; i--) {
			String item = saved.get(i);
			if (!item.startsWith("S|")) continue;
			if (decodePrivateBody(item).equals("A kép hiányosan érkezett meg. A hiányzó képcsomagok újraküldése folyamatban.")) saved.remove(i);
		}
		saved.add(encodePrivateItemWithTimestamp("S",
				UUID.randomUUID().toString().replace("-", "").substring(0, 8),
				"Hiányzó képcsomagok sikeresen újraküldve.", "sent", null));
		savePrivateMessages(partner, saved);
		imageRetrySending = false;
		imageRetryPartner = null;
		if (activePrivatePartner != null && partner.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat(true, false);
	}

	private void handlePrivateImageAck(String sender, String wire) {
		String[] parts = wire.split("\\|", 2);
		if (parts.length != 2 || !parts[1].matches("[A-Fa-f0-9]{8}")) return;
		outgoingImagePackets.remove(parts[1].toUpperCase(Locale.ROOT));
		List<String> saved = loadPrivateMessages(sender);
		for (int i = 0; i < saved.size(); i++) {
			String[] item = saved.get(i).split("\\|", 6);
			if (item.length >= 4 && item[0].equals("O") && item[1].equalsIgnoreCase(parts[1]))
				saved.set(i, item[0] + "|" + item[1] + "|" + item[2] + "|delivered"
						+ (item.length >= 5 ? "|" + item[4] : "")
						+ (item.length >= 6 ? "|" + item[5] : ""));
		}
		savePrivateMessages(sender, saved);
		if (activePrivatePartner != null && sender.equalsIgnoreCase(activePrivatePartner)) refreshPrivateChat();
	}
	private void handlePrivateAck(String sender, String wire) {
		String[] parts = wire.split("\\|", 4);
		if (parts.length < 3) return;
		String remoteQuality = parts.length >= 4 && (parts[3].equals("G") || parts[3].equals("Y") || parts[3].equals("R")) ? parts[3] : null;
		List<String> saved = loadPrivateMessages(sender);
		for (int i = 0; i < saved.size(); i++) {
			String[] item = saved.get(i).split("\\|", 7);
			if (item.length >= 4 && item[0].equals("O") && item[1].equals(parts[2])) {
				String updated = item[0] + "|" + item[1] + "|" + item[2] + "|delivered"
						+ (item.length >= 5 ? "|" + item[4] : "")
						+ (item.length >= 6 ? "|" + item[5] : "");
				if (remoteQuality != null) updated += "|" + remoteQuality;
				else if (item.length >= 7) updated += "|" + item[6];
				saved.set(i, updated);
			}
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
		refreshPrivateChat(false, true);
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
			boolean privateGpsAllowed = activePrivatePartner == null || activePrivatePartner.equalsIgnoreCase(name);
			gps.setEnabled(privateGpsAllowed);
			gps.setAlpha(privateGpsAllowed ? 1f : 0.3f);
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
		if (activePrivatePartner != null) {
			// In a private conversation, GPS requests must stay on the private
			// control-message path and may target only the current conversation partner.
			if (!activePrivatePartner.equalsIgnoreCase(target)) {
				android.widget.Toast.makeText(this,
						"Privát beszélgetésben csak " + activePrivatePartner + " helyzete kérhető le.",
						android.widget.Toast.LENGTH_LONG).show();
				return;
			}
			String id = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
			transmitRawPayload("ORMSG1|D|" + activePrivatePartner + "|" + id + "|ORCTRL1|GPS|P");
			android.widget.Toast.makeText(this, "Privát GPS-helyzetkérés elküldve: " + activePrivatePartner,
					android.widget.Toast.LENGTH_SHORT).show();
			return;
		}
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
		binding.imageAttachButton.setVisibility(View.VISIBLE);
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
			privateChannelInput.setText(conversationPrefs().getString("privateChannel_" + activePrivatePartner, ""));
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
		String savedPrivateChannel = conversationPrefs().getString("privateChannel_" + activePrivatePartner, "").trim();
		privateChannelInput.setText(savedPrivateChannel);
		// Remind the operator on every entry: the radio must be switched to this
		// partner's saved private channel, not merely have the channel stored.
		if (savedPrivateChannel.isEmpty()) showPrivateChannelDialog(activePrivatePartner);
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
		channel.setText(conversationPrefs().getString("privateChannel_" + partner, ""));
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
		binding.imageAttachButton.setVisibility(View.GONE);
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
		binding.callsignInput.setText(conversationPrefs().getString("groupChannel", ""));
		binding.messages.setAdapter(messages);
		binding.messageInput.setText(draftText);
		// Adapter replacement resets ListView selection to the first row.
		// Re-apply the chat's newest-message position after the group adapter is attached.
		resetChatScrollChrome();
		binding.messages.post(this::scrollChatToLatest);

		showGroupChannelDialog();
	}
	private void showGroupChannelDialog() {
		String groupChannel = conversationPrefs().getString("groupChannel", "").trim();
		String message = "Most állítsd vissza a rádiódat a csoportos beszélgetés csatornájára.";
		if (!groupChannel.isEmpty()) message += "\n\nCsoportos csatorna: CH " + groupChannel;
		message += "\n\nA csoportos kommunikáció folytatásához válts vissza erre a csatornára.";
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
			.setTitle("Vissza a csoportos csatornára")
			.setMessage(message)
			.setPositiveButton("Rendben", null)
			.show();
	}
	// Update only the image row in place. Rebuilding the whole ListView for every
	// radio fragment decodes every visible bitmap again and makes the chat jump.
	private void updatePrivateImageRow(String partner, String imageId, String storedItem) {
		if (activePrivatePartner == null || !activePrivatePartner.equalsIgnoreCase(partner)) return;
		String[] parts = storedItem.split("\\|", 7);
		if (parts.length < 3 || !parts[1].equalsIgnoreCase(imageId)) return;
		String date = parts.length >= 5 ? parts[4] : todayDatePrefix();
		String sender = parts[0].equals("O") ? (callSign == null ? "" : callSign.trim())
				: (parts[0].equals("S") ? "ORFEUSZ" : activePrivatePartner);
		String sentTime = "";
		String quality = null;
		if (parts.length >= 6) {
			try { sentTime = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(Long.parseLong(parts[5]))); }
			catch (NumberFormatException legacyQuality) { quality = parts[5]; }
		}
		if (parts.length >= 7) quality = parts[6];
		String messageInfo = parts[0].equals("S") ? "Figyelmeztetés"
				: (parts[0].equals("O") ? getString(R.string.transmitted) : getString(R.string.received));
		String entry = getString(R.string.title_message, sentTime, sender, messageInfo, decodePrivateBody(storedItem));
		entry = (parts[0].equals("O") ? OUTGOING_MARKER + (parts.length >= 4 && parts[3].equals("delivered") ? DELIVERED_MARKER : "") : "")
				+ qualityPrefix(quality) + entry;

		int displayPosition = 0;
		String previousDate = "";
		for (String saved : privateChatMessages) {
			String[] current = saved.split("\\|", 7);
			if (current.length < 3) continue;
			String itemDate = current.length >= 5 ? current[4] : todayDatePrefix();
			if (!itemDate.equals(previousDate)) {
				if (itemDate.equals(date) && current[1].equalsIgnoreCase(imageId)) {
					// The date divider is immediately before this image.
					displayPosition++;
				} else displayPosition++;
				previousDate = itemDate;
			}
			if (current[1].equalsIgnoreCase(imageId)) {
				if (displayPosition >= 0 && displayPosition < privateDisplayMessages.size())
					privateDisplayMessages.set(displayPosition, entry);
				updateVisibleImageStatus(displayPosition, decodePrivateBody(storedItem));
				return;
			}
			displayPosition++;
		}
	}

	private void updateVisibleImageStatus(int displayPosition, String body) {
		if (binding == null || binding.messages == null) return;
		String status = null;
		int progressValue = -1;
		if (body.startsWith(PRIVATE_IMAGE_PREFIX)) {
			String encoded = body.substring(PRIVATE_IMAGE_PREFIX.length());
			String[] fields = encoded.split("\\|", 4);
			if (fields.length == 4 && (fields[0].equals("TX") || fields[0].equals("DONE"))) {
				try {
					int sent = Integer.parseInt(fields[1]), total = Math.max(1, Integer.parseInt(fields[2]));
					progressValue = Math.max(0, Math.min(100, sent * 100 / total));
					status = fields[0].equals("DONE") ? "✓ Elküldve" : "Küldés folyamatban · " + sent + "/" + total + " csomag";
				} catch (NumberFormatException ignored) { }
			}
		} else if (body.startsWith(PRIVATE_IMAGE_PENDING_PREFIX) || body.startsWith(PRIVATE_IMAGE_FAILED_PREFIX)) {
			String[] fields = body.split("\\|");
			if (fields.length >= 4) {
				try {
					int received = Integer.parseInt(fields[2]), total = Math.max(1, Integer.parseInt(fields[3]));
					progressValue = Math.max(0, Math.min(100, received * 100 / total));
					status = body.startsWith(PRIVATE_IMAGE_FAILED_PREFIX)
							? "Kép fogadása sikertelen · " + received + "/" + total + " csomag"
							: "Kép érkezik · " + received + "/" + total + " csomag";
				} catch (NumberFormatException ignored) { }
			}
		}
		android.widget.ListView list = binding.messages;
		int first = list.getFirstVisiblePosition();
		if (displayPosition < first || displayPosition > list.getLastVisiblePosition()) return;
		View row = list.getChildAt(displayPosition - first);
		if (row == null) return;
		TextView label = row.findViewById(R.id.message_image_status);
		ProgressBar bar = row.findViewById(R.id.message_image_progress);
		if (label != null) {
			label.setText(status == null ? "" : status);
			label.setVisibility(status == null ? View.GONE : View.VISIBLE);
		}
		if (bar != null) {
			if (!body.startsWith(PRIVATE_IMAGE_FAILED_PREFIX) && progressValue >= 0 && progressValue < 100) {
				bar.setMax(100);
				bar.setProgress(progressValue);
				bar.setVisibility(View.VISIBLE);
			} else bar.setVisibility(View.GONE);
		}
	}

	private void refreshPrivateChat() { refreshPrivateChat(false, false); }

	private void refreshPrivateChat(boolean preserveImagePosition, boolean followLatest) {
		if (activePrivatePartner == null) return;
		// Preserve the reader's viewport when a message/status update rebuilds the adapter.
		android.widget.ListView chatList = binding == null ? null : binding.messages;
		// During radio image transmission, never auto-follow the growing chat.
		// Keep the exact visible row anchored, even if a refresh is triggered by an ACK/NACK.
		boolean preserveViewport = (imagePickerActive && !followLatest) || preserveImagePosition;
		boolean keepAtBottom = !preserveViewport && (chatList == null || chatList.getCount() == 0 || isChatListAtBottom(chatList));
		int anchorPosition = imagePickerActive && imagePickerAnchorPosition >= 0 ? imagePickerAnchorPosition
				: (chatList == null ? 0 : chatList.getFirstVisiblePosition());
		View anchorChild = chatList == null ? null : chatList.getChildAt(0);
		int anchorTop = imagePickerActive && imagePickerAnchorPosition >= 0 ? imagePickerAnchorTop
				: (anchorChild == null ? 0 : anchorChild.getTop());
		privateChatMessages.clear(); privateChatMessages.addAll(loadPrivateMessages(activePrivatePartner));
		privateDisplayMessages.clear();
		String previousDate = "";
		for (String item : privateChatMessages) {
			String[] parts = item.split("\\|", 7);
			if (parts.length < 3) continue;
			String itemDate = parts.length >= 5 ? parts[4] : todayDatePrefix();
			if (!itemDate.equals(previousDate)) {
				privateDisplayMessages.add(DATE_MARKER + itemDate);
				previousDate = itemDate;
			}
			String sender = parts[0].equals("O") ? (callSign == null ? "" : callSign.trim())
					: (parts[0].equals("S") ? "ORFEUSZ" : activePrivatePartner);
			String sentTime = "";
			String quality = null;
			// Stored layout: direction|id|body|state|date|timestamp|quality.
			// Older records may have quality in field 5 without a timestamp.
			if (parts.length >= 6) {
				try { sentTime = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(Long.parseLong(parts[5]))); }
				catch (NumberFormatException legacyQuality) { quality = parts[5]; }
			}
			if (parts.length >= 7) quality = parts[6];
			String messageInfo = parts[0].equals("S") ? "Figyelmeztetés"
					: (parts[0].equals("O") ? getString(R.string.transmitted) : getString(R.string.received));
			String messageBody = decodePrivateBody(item);
			String entry = getString(R.string.title_message, sentTime, sender, messageInfo, messageBody);
			String aiMarker = (messageBody.startsWith(PRIVATE_IMAGE_PREFIX) || messageBody.startsWith(RASTER_PREFIX))
					? AI_IMAGE_MARKER + parts[1] + "]]" : "";
			privateDisplayMessages.add((parts[0].equals("O") ? OUTGOING_MARKER + (parts.length >= 4 && parts[3].equals("delivered") ? DELIVERED_MARKER : "") : "")
					+ qualityPrefix(quality) + aiMarker + entry);
		}
		if (privateMessageAdapter != null) privateMessageAdapter.notifyDataSetChanged();
		if (followLatest || keepAtBottom) {
			scrollChatToLatest();
		} else if (chatList != null) {
			chatList.post(() -> {
				if (binding != null && binding.messages == chatList && chatList.getCount() > 0) {
					chatList.setSelectionFromTop(Math.min(anchorPosition, chatList.getCount() - 1), anchorTop);
				}
			});
		}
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
	}	private void showGpsSharingSetting() {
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
					initAudioRecord(true);					if (audioTrack != null) {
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
		String[] rows = {getString(R.string.audio_source), getString(R.string.channel)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.input)
				.setItems(rows, (dialog, which) -> {
					if (which == 0) showAudioSourceSettings();
					else if (which == 1) showInputChannelSettings();
				}).setNegativeButton(R.string.back, (dialog, which) -> showAudioSettingsMenu()).show();
	}	private void showOutputSettingsMenu() {
		String[] rows = {getString(R.string.channel), getString(R.string.carrier_frequency),
				getString(R.string.vox_opening_time)};
		new AlertDialog.Builder(this, R.style.Theme_AlertDialog)
				.setTitle(R.string.output)
				.setItems(rows, (dialog, which) -> {					switch (which) {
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
				getString(R.string.one_and_half_seconds), getString(R.string.two_seconds),
				getString(R.string.two_and_half_seconds), getString(R.string.four_seconds)};
		int[] values = {0, 1, 3, 6, 8, 11, 14, 22};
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
		for (String partner : new ArrayList<>(partners)) {
			if (loadPrivateMessages(partner).isEmpty()) partners.remove(partner);
		}
		conversationPrefs().edit().putStringSet("or_partners", new LinkedHashSet<>(partners)).apply();
		if (activePrivatePartner != null) {
			if (!partners.contains(activePrivatePartner)) closePrivateChat();
			else refreshPrivateChat();
		}
		// Persist deletions to the encrypted external archive immediately.
		saveConversationArchiveImmediately();
	}
	private void deleteAllConversations() {
		messages.clear();
		SharedPreferences conversation = conversationPrefs();
		SharedPreferences.Editor conversationEditor = conversation.edit();
		for (String key : conversation.getAll().keySet()) if (key.matches("m[0-9]+") || key.startsWith("or_dm_")) conversationEditor.remove(key);
		conversationEditor.remove("or_partners");
		conversationEditor.apply();
		partners.clear();
		privateDrafts.clear();
		if (activePrivatePartner != null) refreshPrivateChat();
		// Persist the empty conversation state locally and replace the old archive immediately.
		storeSettings();
		saveConversationArchiveImmediately();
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
		conversationPrefs().edit().putString(key, value).apply();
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
		if (isIncomingImageTransferActive()) {
			android.widget.Toast.makeText(this, imageSending
					? "Képküldés folyamatban. Üzenetküldés most nem lehetséges."
					: "Kép fogadása folyamatban. Üzenetküldés most nem lehetséges.", android.widget.Toast.LENGTH_SHORT).show();
			return;
		}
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
			audioTrack.write(outputBuffer, 0, outputBuffer.length);		}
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
			} else if (child instanceof EditText) {				EditText et = (EditText) child;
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
		builder.setPositiveButton(R.string.okay, (dialogInterface, i) -> {
			String normalized = edit.getText().toString().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9/]", "");
			switchCallSign(normalized);
		});
		builder.show();
	}

	private void switchCallSign(String newCallSign) {
		String normalized = newCallSign == null ? "" : newCallSign.trim().toUpperCase(Locale.ROOT);
		if (normalized.equals(callSign == null ? "" : callSign.trim().toUpperCase(Locale.ROOT))) return;
		storeSettings();
		callSign = normalized;
		messages.clear();
		partners.clear();
		privateDrafts.clear();
		SharedPreferences conversations = conversationPrefs();
		for (int i = 0; i < 100; i++) {
			String item = conversations.getString("m" + i, null);
			if (item != null) messages.add(item);
		}
		partners.addAll(conversations.getStringSet("or_partners", Collections.emptySet()));
		pruneEmptyPrivatePartners();
		draftText = conversations.getString("draftText", "");
		if (binding != null) {
			binding.messages.setAdapter(messages);
			binding.messageInput.setText(draftText);
			scrollChatToLatest();
		}
		storeSettings();
		archiveRestoreAttempted = false;
		tryRestoreArchive();
		scheduleConversationArchiveSave();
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
		// The foreground microphone service keeps reception active while the UI is hidden.
		storeSettings();
		super.onPause();
	}

	@Override
	protected void onDestroy() {
		resendHintHandler.removeCallbacks(resendHintRunnable);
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