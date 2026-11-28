# ffmpeg-ape-wma tasks

- [x] Vendor `lib-decoder-ffmpeg` (Media3 1.10.1 Java sources + proguard rules)
- [x] Build FFmpeg 6.0.1 (LGPL) with ape/wmav1/wmav2/wmapro for 4 ABIs
- [x] Build and check in `libffmpegJNI.so` for 4 ABIs
- [x] Extend JNI init with bit_rate/block_align/bits_per_coded_sample and channel layout
- [x] Add APE/WMA codec mapping + `Format.codecs` selection in the vendored library
- [x] Implement `ApeExtractor` (descriptor, seek table, frame packets, seek map)
- [x] Implement `AsfExtractor` (header objects, WAVEFORMATEX, packets, seek index)
- [x] Register extractors and enable APE/WMA in `ExtraFormatSupport`
- [x] Add APE/ASF duration probes for the supplementary scanner
- [x] Replace the Jellyfin AAR with the local module and add proguard keeps
- [x] Compile gate passes (Kotlin + Java)
- [x] DOCS_DELTA + APK size delta + STATUS
