# Third-party notices

Orfeusz Rattlegram includes third-party software. Its original copyright and license terms remain in effect and are separate from the GNU GPL-3.0-only license used for original Orfeusz-specific contributions.

## Rattlegram — 0BSD

- Author: Ahmet Inan
- Upstream: https://github.com/aicodix/rattlegram
- Imported version: 1.19
- Imported commit: `c850991f74970b382790d87565388adadb3ea95a`
- License text: [THIRD_PARTY_LICENSES/RATTLEGRAM-0BSD.txt](THIRD_PARTY_LICENSES/RATTLEGRAM-0BSD.txt)

The original copyright and 0BSD license notice must be retained with the relevant source files and distributions.

## AndroidX and Material Components — Apache License 2.0

Direct Android dependencies include AndroidX AppCompat and ConstraintLayout, and Google's Material Components for Android. These projects are distributed under the Apache License 2.0.

- Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
- AndroidX: https://developer.android.com/jetpack/androidx
- Material Components: https://github.com/material-components/material-components-android

Organic Maps is an optional, separately installed application. Orfeusz only shares GPX files with it; no Organic Maps source code, map data, SDK or map tiles are bundled in Orfeusz.

Before redistributing an APK, retain all applicable third-party notices and verify the licenses of the exact dependency versions included in that build.

## OR Raster v2 image transfer

Orfeusz private images use four independently JPEG-encoded image quadrants. Each quadrant is fragmented into small radio frames and protected by its own CRC32. Receivers display successfully decoded quadrants immediately and retain neutral-gray placeholders for missing quadrants. The original ORIMG1 full-JPEG transfer remains supported for compatibility.

## GaterV3 Restore FP32 model — CC BY 4.0

- Model: `1xgaterv3_r_restore_fp32_op17_onnxslim.onnx`
- Author: Philip Hofmann (Phhofm)
- Source and model release: https://github.com/Phhofm/models/releases/tag/1xgaterv3_r_restore
- License: Creative Commons Attribution 4.0 International (CC BY 4.0): https://creativecommons.org/licenses/by/4.0/

The model is included unmodified. Attribution is provided to identify the author and source; the license permits redistribution and adaptation subject to its terms.

## ONNX Runtime Android — MIT

- Package: `com.microsoft.onnxruntime:onnxruntime-android:1.20.0`
- Project: https://github.com/microsoft/onnxruntime
- License: MIT: https://github.com/microsoft/onnxruntime/blob/main/LICENSE
