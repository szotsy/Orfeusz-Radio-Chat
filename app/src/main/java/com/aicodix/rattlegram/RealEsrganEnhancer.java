package com.aicodix.rattlegram;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.gpu.GpuDelegate;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

/** Memory-bounded, tiled Real-ESRGAN x4v3 inference. Android API 23 compatible. */
final class RealEsrganEnhancer {
    private static final String TAG = "OrfeuszAI";
    private static final String MODEL = "realesr_general_x4v3.tflite";
    private static final int TILE = 128;
    private static final int SCALE = 4;
    private static final long MAX_OUTPUT_PIXELS = 12000000L;

    private RealEsrganEnhancer() {}

    static Bitmap enhance(Context context, Bitmap source) throws Exception {
        long outWidth = (long) source.getWidth() * SCALE;
        long outHeight = (long) source.getHeight() * SCALE;
        if (outWidth * outHeight > MAX_OUTPUT_PIXELS) {
            throw new IllegalArgumentException("Image is too large for safe on-device enhancement");
        }
        MappedByteBuffer model = loadModel(context);
        Interpreter interpreter = null;
        GpuDelegate gpu = null;
        boolean useGpu = false;
        try {
            // GPU is opportunistic, never required. Do not run CPU and GPU in parallel:
            // that increases thermal and memory pressure on low-end devices.
            try {
                gpu = new GpuDelegate();
                Interpreter.Options gpuOptions = new Interpreter.Options();
                gpuOptions.setNumThreads(1);
                gpuOptions.addDelegate(gpu);
                interpreter = new Interpreter(model, gpuOptions);
                useGpu = true;
                Log.i(TAG, "Real-ESRGAN GPU delegate enabled");
            } catch (Throwable gpuFailure) {
                if (interpreter != null) { interpreter.close(); interpreter = null; }
                if (gpu != null) { try { gpu.close(); } catch (Throwable ignored) {} gpu = null; }
                Log.w(TAG, "GPU delegate unavailable; using CPU", gpuFailure);
            }
            if (interpreter == null) {
                Interpreter.Options cpuOptions = new Interpreter.Options();
                cpuOptions.setNumThreads(Math.max(1, Math.min(2, Runtime.getRuntime().availableProcessors() / 2)));
                cpuOptions.setUseXNNPACK(true);
                interpreter = new Interpreter(model, cpuOptions);
            }
            int width = source.getWidth(), height = source.getHeight();
            Bitmap output = Bitmap.createBitmap(width * SCALE, height * SCALE, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[TILE * TILE];
            ByteBuffer input = ByteBuffer.allocateDirect(TILE * TILE * 3 * 4).order(ByteOrder.nativeOrder());
            ByteBuffer result = ByteBuffer.allocateDirect(3 * TILE * SCALE * TILE * SCALE * 4).order(ByteOrder.nativeOrder());
            float[] rgb = new float[TILE * TILE * 3];
            int[] outTile = new int[TILE * SCALE * TILE * SCALE];
            int[] sourceTile = new int[TILE * TILE];
            for (int top = 0; top < height; top += TILE) {
                for (int left = 0; left < width; left += TILE) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException("Enhancement cancelled");
                    int tileW = Math.min(TILE, width - left);
                    int tileH = Math.min(TILE, height - top);
                    java.util.Arrays.fill(sourceTile, 0xff000000);
                    source.getPixels(sourceTile, 0, TILE, left, top, tileW, tileH);
                    input.clear();
                    for (int i = 0; i < TILE * TILE; i++) {
                        int c = sourceTile[i];
                        input.putFloat(((c >> 16) & 255) / 255f);
                        input.putFloat(((c >> 8) & 255) / 255f);
                        input.putFloat((c & 255) / 255f);
                    }
                    input.rewind();
                    result.clear();
                    interpreter.run(input, result);
                    result.rewind();
                    // Model output is NCHW [1,3,512,512], not NHWC.
                    int plane = TILE * SCALE * TILE * SCALE;
                    for (int y = 0; y < TILE * SCALE; y++) {
                        for (int x = 0; x < TILE * SCALE; x++) {
                            int p = y * TILE * SCALE + x;
                            int r = clamp(result.getFloat(p * 4));
                            int g = clamp(result.getFloat((plane + p) * 4));
                            int b = clamp(result.getFloat((2 * plane + p) * 4));
                            outTile[p] = 0xff000000 | (r << 16) | (g << 8) | b;
                        }
                    }
                    int copyW = tileW * SCALE, copyH = tileH * SCALE;
                    output.setPixels(outTile, 0, TILE * SCALE, left * SCALE, top * SCALE, copyW, copyH);
                }
            }
            return output;
        } catch (Throwable t) {
            throw t;
        } finally {
            if (interpreter != null) interpreter.close();
            if (gpu != null) { try { gpu.close(); } catch (Throwable ignored) {} }
        }
    }

    private static int clamp(float value) {
        if (Float.isNaN(value)) return 0;
        return Math.max(0, Math.min(255, Math.round(value * 255f)));
    }

    private static MappedByteBuffer loadModel(Context context) throws Exception {
        File modelFile = new File(context.getFilesDir(), MODEL);
        if (!modelFile.exists() || modelFile.length() < 1000000L) {
            File temp = new File(context.getFilesDir(), MODEL + ".tmp");
            try (java.io.InputStream in = context.getAssets().open(MODEL);
                 FileOutputStream out = new FileOutputStream(temp)) {
                byte[] buffer = new byte[32768];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                out.getFD().sync();
            }
            if (!temp.renameTo(modelFile)) {
                temp.delete();
                throw new IllegalStateException("Could not install AI model");
            }
        }
        try (FileInputStream stream = new FileInputStream(modelFile);
             FileChannel channel = stream.getChannel()) {
            return channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size());
        }
    }
}
