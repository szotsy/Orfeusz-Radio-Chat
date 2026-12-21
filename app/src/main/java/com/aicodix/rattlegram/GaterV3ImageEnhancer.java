package com.aicodix.rattlegram;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.TensorInfo;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.util.Map;

/** CPU-only FP32 GaterV3 Restore inference. Input/output contract: NCHW, 3 channels, 1x scale. */
final class GaterV3ImageEnhancer {
    private static final String MODEL_ASSET = "1xgaterv3_r_restore_fp32.onnx";
    private static volatile GaterV3ImageEnhancer instance;
    private final OrtEnvironment environment;
    private final OrtSession session;
    private final String inputName;

    static synchronized GaterV3ImageEnhancer get(Context context) throws Exception {
        if (instance == null) instance = new GaterV3ImageEnhancer(context.getApplicationContext());
        return instance;
    }

    private GaterV3ImageEnhancer(Context context) throws Exception {
        File model = new File(context.getFilesDir(), MODEL_ASSET);
        if (!model.exists() || model.length() < 80000000L) {
            File temp = new File(model.getAbsolutePath() + ".tmp");
            try (java.io.InputStream in = context.getAssets().open(MODEL_ASSET);
                 FileOutputStream out = new FileOutputStream(temp)) {
                byte[] buffer = new byte[1024 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                out.getFD().sync();
            }
            if (!temp.renameTo(model)) {
                temp.delete();
                throw new IllegalStateException("GaterV3 model copy failed");
            }
        }
        environment = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        options.setIntraOpNumThreads(2);
        options.setInterOpNumThreads(1);
        session = environment.createSession(model.getAbsolutePath(), options);
        if (session.getInputNames().size() != 1) throw new IllegalStateException("Unexpected GaterV3 input count");
        inputName = session.getInputNames().iterator().next();
        TensorInfo input = (TensorInfo) session.getInputInfo().get(inputName).getInfo();
        long[] shape = input.getShape();
        if (input.type != ai.onnxruntime.OnnxJavaType.FLOAT || shape.length != 4 || shape[1] != 3)
            throw new IllegalStateException("Unsupported GaterV3 FP32 NCHW input");
    }

    synchronized Bitmap enhance(Bitmap source) throws Exception {
        if (source == null || source.isRecycled()) throw new IllegalArgumentException("Invalid source image");
        int width = source.getWidth(), height = source.getHeight();
        if (width < 1 || height < 1 || (long) width * height > 480L * 480L)
            throw new IllegalArgumentException("Image dimensions exceed supported limits");
        int[] pixels = new int[width * height];
        source.getPixels(pixels, 0, width, 0, 0, width, height);
        float[] input = new float[3 * width * height];
        int plane = width * height;
        for (int i = 0; i < plane; i++) {
            int p = pixels[i];
            input[i] = Color.red(p) / 255.0f;
            input[plane + i] = Color.green(p) / 255.0f;
            input[2 * plane + i] = Color.blue(p) / 255.0f;
        }
        long[] shape = new long[]{1, 3, height, width};
        try (OnnxTensor tensor = OnnxTensor.createTensor(environment, FloatBuffer.wrap(input), shape);
             OrtSession.Result result = session.run(Collections.singletonMap(inputName, tensor))) {
            if (result.size() != 1) throw new IllegalStateException("Unexpected GaterV3 output count");
            Object value = result.get(0).getValue();
            if (!(value instanceof float[][][][])) throw new IllegalStateException("Unexpected GaterV3 output type");
            float[][][][] output = (float[][][][]) value;
            if (output.length != 1 || output[0].length != 3) throw new IllegalStateException("Unexpected GaterV3 output shape");
            int outHeight = output[0][0].length;
            int outWidth = output[0][0][0].length;
            if (outWidth < 1 || outHeight < 1 || outWidth > 960 || outHeight > 960)
                throw new IllegalStateException("Unexpected GaterV3 output dimensions");
            int[] enhanced = new int[outWidth * outHeight];
            for (int y = 0; y < outHeight; y++) {
                for (int x = 0; x < outWidth; x++) {
                    int red = Math.round(clamp(output[0][0][y][x]) * 255f);
                    int green = Math.round(clamp(output[0][1][y][x]) * 255f);
                    int blue = Math.round(clamp(output[0][2][y][x]) * 255f);
                    enhanced[y * outWidth + x] = Color.rgb(red, green, blue);
                }
            }
            Bitmap bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(enhanced, 0, outWidth, 0, 0, outWidth, outHeight);
            return bitmap;
        }
    }

    private static float clamp(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0f;
        return Math.max(0f, Math.min(1f, value));
    }
}
