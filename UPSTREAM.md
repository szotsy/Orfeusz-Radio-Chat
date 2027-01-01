# Upstream source

- **Project:** Rattlegram
- **Author:** Ahmet Inan
- **Upstream repository:** https://github.com/aicodix/rattlegram
- **Imported branch:** `master`
- **Reviewed upstream revision:** `ad0b092a516e2ba76b6483259c609789c532b102`
- **Upstream release:** `v1.20` (2026-12-11)
- **Upstream license:** 0BSD

## Upstream v1.20 modem updates

The Orfeusz ARM64 modem source includes the relevant v1.20 reception improvements:

1. Frequency-domain synchronization replaces the Schmidl–Cox correlator and restricts the search to the configured carrier range.
2. Header soft decisions are weighted by tone strength and use OSD order 3.
3. Payload demodulation uses current-tone times the conjugate of the previous tone, avoiding noise amplification from weak previous tones.
4. Payload soft information uses 16-bit precision and the polar list decoder uses a wider list (32).
5. The upstream quantization and ARM NEON SIMD support files required by the modem are present.

## Orfeusz-specific differences

The upstream code is not copied over the application wholesale. Orfeusz-specific behavior must be preserved, including its quality reporting, JNI additions, custom PRNG implementation, Android interface, foreground background-reception service, private/group chat, image transfer and enhancement, GPS payload handling, map/radar views, compass orientation, and extended audio/vibration controls.

The upstream `decoder.hh` and `native-lib.cpp` retain Orfeusz quality-reporting additions. The Orfeusz PRNG implementation is intentionally retained rather than replaced by the upstream generic XorShiftMask implementation. x86-specific upstream SIMD files are not required by the current ARM64-only APK configuration.

## Import and license requirements

1. Preserve upstream copyright and license notices, including the 0BSD license text.
2. Keep the upstream modem functionality and its original license intact.
3. Keep Orfeusz-specific additions identifiable and document significant changes.
4. Do not overwrite Orfeusz changes during future upstream updates.
5. Review the licenses of all third-party dependencies and assets before distributing a release.

The original upstream README is preserved in `UPSTREAM_README.md`. See [LICENSES.md](LICENSES.md) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the licensing boundaries.
