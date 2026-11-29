# Changelog

All notable changes to this project are documented here. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/); versions are released as `v*`
git tags, which trigger publication to Maven Central.

## [Unreleased]

### Added
- `ZstdStreamResult.produced(MemorySegment)` and `unconsumed(MemorySegment)` slice a streaming step's
  output and remaining input. ([#199](https://github.com/dfa1/zstd-ffm/pull/199))
- `ZstdByteSize.ZERO`, `plus(ZstdByteSize)` and `Comparable`, for running totals. ([#199](https://github.com/dfa1/zstd-ffm/pull/199))

### Changed
- Bundled zstd upgraded to 1.6.0, a security release (CVE-2026-124851) fixing malformed-input bugs in
  streaming decompression, dictionary training and multithreaded compression. ([#191](https://github.com/dfa1/zstd-ffm/issues/191))
- Loading a corrupted dictionary into a decompress context or stream now fails with
  `ZstdErrorCode.DICTIONARY_CORRUPTED` instead of `MEMORY_ALLOCATION`. ([#191](https://github.com/dfa1/zstd-ffm/issues/191))
- `ZstdDictionary.train*` may produce a different (equally valid) dictionary from the same samples
  than 0.17 did. ([#191](https://github.com/dfa1/zstd-ffm/issues/191))
- **Breaking:** `ZstdFrameProgression.ingested()`, `consumed()`, `produced()` and `flushed()` return
  `ZstdByteSize` instead of `long`; call `.value()` for the raw count. ([#167](https://github.com/dfa1/zstd-ffm/issues/167))
- **Breaking:** `ZstdStreamResult.bytesConsumed()`, `bytesProduced()` and `remaining()` return
  `ZstdByteSize` instead of `long`. Streaming loops can use the new `produced(dst)` / `unconsumed(src)`
  instead of offsets. ([#199](https://github.com/dfa1/zstd-ffm/pull/199))

### Removed
- **Breaking:** pre-1.0 zstd frames (formats v0.4–v0.7, from 2015–2016) no longer decode, as in zstd 1.6.0
  and zstd-jni since 1.5.7-12; re-compress such data with 0.17 or earlier. ([#191](https://github.com/dfa1/zstd-ffm/issues/191))

## [0.17] - 2026-11-26

### Added
- One set of setters per side, shared by the context and both streams:
  `ZstdCompressSettings` and `ZstdDecompressSettings` (adding `magicless` to the decompress streams). ([#166](https://github.com/dfa1/zstd-ffm/issues/166))
- `ZstdDecompressContext#ignoreChecksum(boolean)` skips content-checksum
  validation (experimental upstream). ([#148](https://github.com/dfa1/zstd-ffm/issues/148))
- `ignoreChecksum(boolean)` and the window-log limit on `ZstdInputStream`
  and `ZstdDecompressStream`. ([#154](https://github.com/dfa1/zstd-ffm/pull/154))
- Magicless frames (experimental upstream): `magicless(boolean)` on both
  contexts, compatible with zstd-jni's `setMagicless`; `ZstdFrame` helpers don't
  recognize them. ([#147](https://github.com/dfa1/zstd-ffm/issues/147))

### Changed
- **Breaking:** `parameter(…, int)` is gone from `ZstdCompressContext`, `ZstdCompressStream`,
  `ZstdOutputStream` and `ZstdDecompressContext`; every parameter has a named setter instead.
  ([#166](https://github.com/dfa1/zstd-ffm/issues/166))
  - `parameter(HASH_LOG, n)` → `hashLog(n)`, `parameter(NB_WORKERS, n)` → `workers(n)`, and so on;
    `jobSize` and `targetCBlockSize` take a `ZstdByteSize`.
  - `parameter(STRATEGY, n)` → `strategy(ZstdStrategy)`; the flags → `contentSize(boolean)`, `dictId(boolean)`.
  - `level(ZstdCompressionLevel)` now works on the compress streams, replacing the factory overloads
    that took a level: `newCompressStream(level)` → `newCompressStream().level(level)`, likewise for
    `newOutputStream`; `newPledgedOutputStream(out, level, size)` → `newPledgedOutputStream(out, size)`.
  - `ZstdWindowLog` is gone: `windowLog(ZstdWindowLog.of(n))` → `windowLog(n)`, same for `windowLogMax`.
  - Out-of-range values now throw `IllegalArgumentException` naming the valid range, instead of a
    native `ZstdException` (or silent clamping, for the multithreading parameters).
  - `ZstdCompressParameter`, `ZstdDecompressParameter`, `ZstdBounds`, `NativeObject` and
    `NativePointerWithRefCount` are no longer public.

### Fixed
- Closing a shared `ZstdCompressDictionary` / `ZstdDecompressDictionary` while another
  thread uses it no longer frees it mid-call. ([#164](https://github.com/dfa1/zstd-ffm/issues/164))
- `refPrefix` crashed the JVM when the prefix's arena was closed before a frame
  used it; it now throws `IllegalStateException`.
  ([#162](https://github.com/dfa1/zstd-ffm/issues/162))
- `longDistanceMatching(false)` selected zstd's automatic mode instead of
  disabling long-distance matching. ([#165](https://github.com/dfa1/zstd-ffm/issues/165))
- `windowLogMax` javadoc: it limits streaming decompression only; one-shot
  `ZstdDecompressContext` decoding ignores it. ([#157](https://github.com/dfa1/zstd-ffm/pull/157))
- A read-only `dst` segment crashed the JVM or was silently overwritten; it now
  throws `IllegalArgumentException`. ([#163](https://github.com/dfa1/zstd-ffm/issues/163))
- The segment streams crashed the JVM on a `dst`/`src` from a closed arena or
  another thread; they now throw. ([#161](https://github.com/dfa1/zstd-ffm/issues/161))
- A failed stream constructor could leak its native context or arena; it now
  releases both. ([#169](https://github.com/dfa1/zstd-ffm/issues/169))
- Closing any of the four streams from a thread other than the one that created it leaked
  native memory; streams can now be closed from any thread. ([#186](https://github.com/dfa1/zstd-ffm/issues/186))
- Dictionary training and `finalizeFrom` crashed the JVM when the samples list changed size
  during the call; they now use one consistent copy of it. ([#184](https://github.com/dfa1/zstd-ffm/issues/184))
- `ZstdOutputStream.close()` crashed the JVM when the wrapped stream closed it again from its
  `write` or `flush`; the nested close now returns at once. ([#183](https://github.com/dfa1/zstd-ffm/issues/183))
- A `refPrefix` prefix in a shared arena closed by another thread mid-frame could be read after
  it was freed; both contexts now hand zstd a copy of it. ([#185](https://github.com/dfa1/zstd-ffm/issues/185))

## [0.16] - 2026-11-23

### Changed
- **Breaking:** no public type has a public constructor any more.
  ([#143](https://github.com/dfa1/zstd-ffm/issues/143))
  - Native-backed resources now come from factories on `Zstd`, one per old
    constructor (same parameter lists), and the caller still owns and must
    `close()` the result:
    `Zstd.newCompressContext()`, `Zstd.newDecompressContext()`,
    `Zstd.newCompressDictionary(...)` (4 overloads),
    `Zstd.newDecompressDictionary(...)` (2), `Zstd.newCompressStream(...)` (3),
    `Zstd.newDecompressStream(...)` (2), `Zstd.newOutputStream(...)` (4), and
    `Zstd.newInputStream(...)` (2). Replace `new ZstdCompressContext()` with
    `Zstd.newCompressContext()`, `new ZstdOutputStream(out, level)` with
    `Zstd.newOutputStream(out, level)`, and so on.
  - `ZstdOutputStream.withPledgedSize(OutputStream, ZstdCompressionLevel, ZstdByteSize)`
    moved to `Zstd.newPledgedOutputStream(...)` (same parameters).
  - `ZstdDictionary.compressDict()`, `compressDict(ZstdCompressionLevel)`, and
    `decompressDict()` are removed: `Zstd` is the only way to create a
    resource. Use `Zstd.newCompressDictionary(dict)`,
    `Zstd.newCompressDictionary(dict, level)`, and
    `Zstd.newDecompressDictionary(dict)`.
  - `NativeObject` and `NativePointerWithRefCount` can no longer be subclassed
    outside the library (their constructors are package-private).
  - Value types are now `final` classes instead of records, built with
    `of(...)`: `ZstdCompressionLevel.of(int)`, `ZstdByteSize.of(long)`,
    `ZstdWindowLog.of(int)`, `ZstdMagicVariant.of(int)`,
    `ZstdVersion.of(int, int, int)`, `ZstdDictionaryId.of(int)` (unchanged),
    and in `zstd-rfc9842` `DictionaryIdHeader.of(String)` and
    `UseAsDictionaryHeader.of(String)` / `of(String, String)` /
    `of(String, String, String)` (replacing its two convenience constructors).
    Validation, accessor names, `equals`/`hashCode`, and the record-style
    `toString` (`ZstdByteSize[value=8]`; `ZstdVersion` still prints `x.y.z`) are
    unchanged. Record deconstruction patterns no longer apply to them.
  - Library-built result types are now `final` classes with no public way to
    construct them: `ZstdBounds`, `ZstdFrameHeader`, `ZstdFrameProgression`,
    `ZstdStreamResult`, and `Rfc9842Negotiation` (use
    `Rfc9842Negotiation.from(byte[], String)`). Their accessors are unchanged.

### Fixed
- `Zstd.newPledgedOutputStream` (formerly `ZstdOutputStream.withPledgedSize`)
  no longer leaks the native context and buffers when configuring the pledged
  size fails, and rejects a `null` size before allocating anything.
- A closed `ZstdCompressDictionary` / `ZstdDecompressDictionary` now throws
  `IllegalStateException` on use (`id()`, `sizeOf()`, passing it to
  `compress`/`decompress`/`refDictionary`) even while a context that
  referenced it keeps the native dictionary alive. Previously the closed handle
  kept working until the last context let go. Contexts that retained the
  dictionary are unaffected.
- `ZstdDictionary` dictionary optimization chose the `ZDICT_*_params_t`
  layout and the native optimizer with two independent conditionals: had they
  disagreed, a 48-byte `ZDICT_cover_params_t` would have reached
  `ZDICT_optimizeTrainFromBuffer_fastCover`, which reads and writes back
  56 bytes, an 8-byte native heap overrun. Each optimizer is now bound to its
  layout, so the mismatch is unrepresentable. Shipped behavior is unchanged:
  the conditionals always agreed; only a PIT mutant could split them.
  ([#141](https://github.com/dfa1/zstd-ffm/issues/141),
  [#142](https://github.com/dfa1/zstd-ffm/pull/142))

## [0.15] - 2026-09-29

### Changed
- `zstd-bom`'s published POM is now flattened via `flatten-maven-plugin`: no
  `zstd-ffm` parent reference, every managed version written out literally.
  Importing the BOM no longer pulls in the `zstd-ffm` parent. Consumers are
  unchanged — still `<type>pom</type><scope>import</scope>`.

## [0.14] - 2026-09-18

### Added
- [docs/how-to.md](docs/how-to.md): "Stream over pooled `DirectByteBuffer`s
  (Netty-style)" recipe, combining the existing `ByteBuffer`-wrapping and
  `ZstdCompressStream` recipes into a zero-allocation pattern for pooled-buffer
  network stacks. No new API. ([#99](https://github.com/dfa1/zstd-ffm/issues/99))
- New module `io.github.dfa1.zstd:zstd-rfc9842` — RFC 9842 (Compression
  Dictionary Transport) support.
  - `Rfc9842Frame.wrap`/`unwrap` add or verify the `dcz` wire format (a
    skippable-frame header carrying a SHA-256 dictionary hash around a zstd
    frame), so a decoder can self-verify the right dictionary is in hand
    before decompressing. No HTTP dependency.
    ([#91](https://github.com/dfa1/zstd-ffm/issues/91))
  - `UseAsDictionaryHeader`, `AvailableDictionaryHeader`, and
    `DictionaryIdHeader` parse/build the three RFC 9842 HTTP headers as a
    framework-agnostic model, backed by a minimal hand-rolled RFC 8941
    (Structured Field Values) parser and `Use-As-Dictionary` path matching.
    `Rfc9842Negotiation.from(byte[], String)` composes a fetched dictionary
    and its header into everything a client needs for later requests.
    ([#92](https://github.com/dfa1/zstd-ffm/issues/92))
  - A runnable HTTP/1.1 + HTTP/2 (h2c) demo on embedded Jetty (`rfc9842`'s
    test classpath), and an ArchUnit rule enforcing the module's sans-io
    design (no `java.net`/`java.nio.channels`/`javax.net` outside the demo).
    ([#124](https://github.com/dfa1/zstd-ffm/pull/124))
  - Usage docs: a [how-to recipe](docs/how-to.md#negotiate-and-use-an-rfc-9842-dictionary),
    a [reference entry](docs/reference.md#rfc-9842-compression-dictionary-transport),
    and the sans-io rationale in [docs/explanation.md](docs/explanation.md).

## [0.13] - 2026-09-12

- Project renamed `zstd-java` → `zstd-ffm` (GitHub repo, parent POM
  `artifactId`, SonarCloud project key). Published Maven coordinates
  (`io.github.dfa1.zstd:zstd`, `:zstd-platform`, `:bom`, native classifiers)
  are unaffected — only the internal parent-aggregator `artifactId` changed.

### Fixed
- `ZstdCompressContext`/`ZstdDecompressContext.refDictionary(...)` held a raw
  native pointer to the referenced `ZstdCompressDictionary`/
  `ZstdDecompressDictionary`: closing that dictionary while a context still
  referenced it freed the pointer out from under the context, corrupting or
  crashing every subsequent compress/decompress call. Both dictionary types
  now share ownership with every referencing context via
  `NativePointerWithRefCount`, so the native dictionary is freed only once
  every borrower — including the dictionary's own constructor reference —
  has let go. `refDictionary(...)` on an already-closed context, and
  `loadDictionary(...)`/`refPrefix(...)` superseding a referenced dictionary,
  now also drop the reference correctly instead of leaking it.
  ([#119](https://github.com/dfa1/zstd-ffm/pull/119))

## [0.12] - 2026-07-26

This cycle completes a sweep replacing naked primitives at the public API with
validated **domain primitives** — `ZstdByteSize`, `ZstdCompressionLevel`,
`ZstdWindowLog`, `ZstdMagicVariant`, `ZstdVersion`, and `ZstdFrameHeader`'s size
fields. Each validates once, at construction, so a value is proof of its own
validity and illegal states are unrepresentable rather than guarded by scattered
runtime checks (a hostile frame field that cannot be a real size parses to an
empty `Optional<ZstdByteSize>` instead of throwing). The rationale — types as the
first line of defense — is laid out in
[Your compiler is already part of your security team](https://dfa1.github.io/articles/your-compiler-is-already-part-of-your-security-team.html).

### Added
- `ZstdDecompressContext.decompress(byte[])` — decompresses a trusted frame using
  the decompressed size stored in its header, mirroring the static
  `Zstd.decompress(byte[])`. For untrusted input keep the bounded
  `decompress(byte[], ZstdByteSize)` overload, now documented as the safe entry
  point.
- `ZstdWindowLog` and `ZstdMagicVariant` value types, validated at construction —
  the window log against the linked libzstd's accepted range (with `0` /
  `ZstdWindowLog.AUTO` for "library chooses"), the magic variant to `0..15`.
- `ZstdVersion` value type — a comparable `(major, minor, patch)` with `number()`
  (the packed form) and `toString()` (`x.y.z`), for feature-gating against the
  linked libzstd.

### Changed
- **Breaking:** the compression-level bound queries `Zstd.maxCompressionLevel()`,
  `minCompressionLevel()`, and `defaultCompressionLevel()` are no longer public.
  The naked-`int` queries now live internally on `ZstdCompressionLevel`; get the
  levels as value objects via the `ZstdCompressionLevel.MAX`/`FASTEST`/`DEFAULT`
  constants (call `.value()` for the raw `int` when handing one to a native or
  third-party API that takes `int`).
- **Breaking:** renamed `ZstdByteSize.toIntExact()` to `toArraySize()`, which now
  throws `ZstdException` (was `ArithmeticException`) when the size exceeds the
  maximum array length — the narrowing happens at the API boundary, so callers
  no longer catch a raw `ArithmeticException`.
- **Breaking:** `ZstdDecompressContext.decompress` now takes a `ZstdByteSize`
  bound instead of a naked `int` (all three overloads: plain, `+ ZstdDictionary`,
  `+ ZstdDecompressDictionary`), completing the `ZstdByteSize` migration. Wrap the
  bound in `new ZstdByteSize(n)`.
- **Breaking:** the frame-size probes `ZstdFrame.compressedSize`, `headerSize`,
  and `decompressionMargin` now return `ZstdByteSize` instead of `long`, and
  `ZstdDictionary.size()`/`headerSize()` return `ZstdByteSize` instead of `int`,
  matching the other size accessors — call `.value()` for the raw number. The
  zero-copy segment `compress`/`decompress` overloads still return a raw `long`
  by design (the count feeds straight into `MemorySegment.asSlice`).
- **Breaking:** `ZstdCompressContext.windowLog` and
  `ZstdDecompressContext.windowLogMax` now take a `ZstdWindowLog`, and
  `ZstdFrame.writeSkippableFrame` / `ZstdSkippableContent.magicVariant()` now use
  `ZstdMagicVariant`. Wrap the raw `int` (`new ZstdWindowLog(n)` /
  `new ZstdMagicVariant(n)`), or use `ZstdWindowLog.AUTO`.
- **Breaking:** `Zstd.version()` now returns a `ZstdVersion` instead of a
  `String`, and `Zstd.versionNumber()` is removed. Use
  `Zstd.version().toString()` for the `x.y.z` string and
  `Zstd.version().number()` for the packed number.
- **Breaking:** `ZstdFrameHeader` no longer exposes any naked numeric field.
  `blockSizeMax()` and `headerSize()` now return `ZstdByteSize` (were `long`/
  `int`; call `.value()` for the raw number). The raw `long frameContentSize`
  component is gone — `contentSize()` is now a real `Optional<ZstdByteSize>`
  record component — and `windowSize()` likewise returns `Optional<ZstdByteSize>`.
  Both are `Optional` because a hostile header can declare either as an
  unrepresentable value at or above `2^63`, which maps to empty rather than
  throwing while the header is parsed.

## [0.11] - 2026-07-24

### Changed
- **Breaking:** every public API that took or returned a naked `int`/`long` byte
  size or count now takes/returns a `ZstdByteSize` value type, which rejects
  negative values at construction (throwing `IllegalArgumentException`) — once
  you hold a `ZstdByteSize` it is guaranteed valid, no more wondering whether a
  raw `long` from the library still needs checking. Sizes that must fit a
  `byte[]` narrow via `ZstdByteSize.toIntExact()` (throwing
  `ArithmeticException` above `Integer.MAX_VALUE`), matching the JDK's own
  `Math.toIntExact`; native and streaming totals pass through as `long`. A
  frame-declared content size that is a zstd sentinel, or otherwise invalid
  (including the unsigned range above `Long.MAX_VALUE`, read as a negative
  `long`), fails fast with `ZstdException` via
  `ZstdByteSize.fromFrameContentSize(long)` rather than reaching the
  constructor's generic negative-value guard; `ZstdFrameHeader.contentSize()`
  is now `Optional<ZstdByteSize>` (was `OptionalLong`) via the sibling
  `ZstdByteSize.fromFrameHeaderContentSize(long)`, which treats any negative
  reading — not just the sentinel — as absent, since it can only mean an
  unrepresentable declared size. Affects
  `Zstd.decompress(byte[], …)`, `Zstd.compressBound`,
  `Zstd.estimateCompressContextSize`/`estimateDecompressContextSize`/
  `estimateCompressDictSize`/`estimateDecompressDictSize`,
  `Zstd.decompressedSize(MemorySegment)`,
  `ZstdDictionary.train`/`trainCover`/`trainFastCover`/`finalizeFrom`,
  `ZstdOutputStream.withPledgedSize`, `ZstdFrame.decompressedSize`/
  `decompressedBound`, `ZstdFrameHeader.contentSize`, and `sizeOf()` on
  `ZstdCompressContext`/`ZstdDecompressContext`/`ZstdCompressStream`/
  `ZstdDecompressStream`/`ZstdCompressDictionary`/`ZstdDecompressDictionary`.
  Use `new ZstdByteSize(n)`, or `ZstdByteSize.ofKiB(n)`/`ofMiB(n)` for a size
  expressed in KiB/MiB.
  ([#96](https://github.com/dfa1/zstd-ffm/issues/96))
- **Breaking:** every public API that took a raw `int` compression level now
  takes a `ZstdCompressionLevel` value type, which validates the level against
  the linked libzstd's accepted range at construction (throwing
  `IllegalArgumentException`) rather than deferring to native clamping/errors.
  Affects `Zstd.compress(byte[], …)`, `Zstd.estimateCompressContextSize`,
  `Zstd.estimateCompressDictSize`, `ZstdCompressContext.level`,
  `ZstdCompressStream`, `ZstdOutputStream`, `ZstdCompressDictionary`,
  `ZstdDictionary.compressDict`/`trainCover`/`trainFastCover`/`finalizeFrom`.
  Use `new ZstdCompressionLevel(19)` or the `DEFAULT`/`FASTEST`/`MAX` constants.
  The `Zstd.min/max/defaultCompressionLevel()` bound queries still return `int`.
  ([#93](https://github.com/dfa1/zstd-ffm/issues/93))

## [0.10] - 2026-07-18

### Added
- Native builds now compile with `ZSTD_MULTITHREAD`, making
  `ZstdCompressParameter.NB_WORKERS` (plus `JOB_SIZE` and `OVERLAP_LOG`)
  functional instead of a silent no-op. Workers engage above zstd's 512 KiB
  job-size minimum; multithreaded frames are format-valid but not
  byte-identical to single-threaded output. A context that compressed with
  workers holds its native worker threads until `close()` — `reset()` does
  not release them, so give such contexts a dedicated owner (never pool
  them). See [ADR 0015](adr/0015-enable-zstd-multithread.md), which
  supersedes ADR 0014.
  ([#80](https://github.com/dfa1/zstd-ffm/issues/80))

## [0.9] - 2026-07-18

### Added
- Native builds now decode legacy zstd frame formats v0.4-v0.7
  (`ZSTD_LEGACY_SUPPORT=4`, matching zstd-jni's default). v0.1-v0.3 stay
  unsupported — they predate zstd's 1.0 stabilization and are essentially
  never seen in practice. Verified against a real fixture of five concatenated
  legacy frames extracted from zstd's own test suite. ([#73](https://github.com/dfa1/zstd-ffm/pull/73))

### Changed
- `linux-x86_64`/`osx-x86_64`/`windows-x86_64` native builds now include
  zstd's hand-written BMI2 Huffman-decode assembly (previously disabled). It
  is a no-op on non-x86_64 targets and only activates via zstd's own runtime
  CPU detection; benchmarked as throughput-neutral on this project's
  synthetic workload but carries no measured downside either.
  ([#71](https://github.com/dfa1/zstd-ffm/pull/71))
- `aarch64` native builds now target an ARMv8-A + CRC baseline
  (`-mcpu=generic+crc`, zig's spelling of `-march=armv8-a+crc`), instead of
  the fully generic baseline. Measured +6.9% compress / +12-14% decompress
  throughput on Apple Silicon. ([#71](https://github.com/dfa1/zstd-ffm/pull/71))

### Security
- `linux-x86_64`/`linux-aarch64` native builds now link with full RELRO and
  immediate binding (`-Wl,-z,relro,-z,now`), closing off the classic
  GOT-overwrite exploit primitive. Verified with `llvm-readelf`.
  ([#71](https://github.com/dfa1/zstd-ffm/pull/71))
- `windows-x86_64`/`windows-aarch64` native builds now export only zstd's
  public API (`ZSTD_*`/`ZDICT_*`) from the DLL, via `-DZSTD_DLL_EXPORT=1`
  (the PE analogue of the `-fvisibility=hidden` surface already used on
  ELF/Mach-O), instead of dumping every internal symbol
  (`FSE_*`/`HUF_*`/`COVER_*`/...) into the export table via
  `--export-all-symbols`. Cut the windows-x86_64 export table from 576 to
  185 symbols. ([#79](https://github.com/dfa1/zstd-ffm/pull/79))

### Fixed
- Building the native library from source on Windows was silently broken:
  Maven's exec plugin tried to execute `build-zstd.sh` directly, which only
  works via a shebang on macOS/Linux. Windows builds now invoke it through
  `bash` explicitly. A second latent bug this surfaced — unrecognized/Windows
  host OS detection crashed the build script under `set -u` — is fixed
  alongside it. ([#75](https://github.com/dfa1/zstd-ffm/pull/75))
- Native library compilation now runs every translation unit through a real
  parallel work queue (`xargs -P`) instead of a fixed-size batch-then-wait
  loop, and aborts immediately if any `zig cc` invocation fails. Previously a
  failed compile under `&`/`wait` was invisible to `set -e` — it could
  silently produce no `.o` and only surface later as a cryptic link error, or
  worse, a link that "succeeded" against a stale `.o` left over from a
  previous run. ([#78](https://github.com/dfa1/zstd-ffm/pull/78))

Investigated and **rejected** as part of the same effort (see
[#70](https://github.com/dfa1/zstd-ffm/issues/70) for full benchmark data):
LTO (real compress regression on x86_64, unsupported on macOS entirely — zig's
Mach-O linker has no LTO support, tracked in
[#77](https://github.com/dfa1/zstd-ffm/issues/77)) and an `x86-64-v3`
baseline (mixed result, hurts compress more than it helps decompress). Both
would have traded away this project's existing compress-side edge over
zstd-jni for a smaller decompress-side gain.

## [0.8] - 2026-07-12

### Added
- `module-info.java`: `zstd` now ships as a named JPMS module
  (`module io.github.dfa1.zstd`), exporting the single public API package.
  Module-path consumers grant `--enable-native-access=io.github.dfa1.zstd`
  instead of `ALL-UNNAMED`; classpath consumers are unaffected. See
  [ADR 0011](adr/0011-jpms-module-descriptor.md).

## [0.7] - 2026-06-28

### Changed
- **Breaking:** renamed public types to spell out abbreviations, matching the
  `Zstd<Compress|Decompress><Stream|Parameter>` family and zstd's own prose
  ("compression context", "dictionary"): `ZstdCompressCtx` → `ZstdCompressContext`,
  `ZstdDecompressCtx` → `ZstdDecompressContext`, `ZstdCompressDict` →
  `ZstdCompressDictionary`, `ZstdDecompressDict` → `ZstdDecompressDictionary`.

## [0.6] - 2026-06-27

### Added
- `ZstdCompressCtx.refPrefix(MemorySegment)` / `ZstdDecompressCtx.refPrefix(...)`
  — reference native content as a single-use prefix (raw-content dictionary) for
  the next frame only: the building block for delta compression (compress a new
  version against a similar previous one). The prefix is referenced, not copied
  or digested, and writes no dictionary ID; the decompressor must reference the
  same prefix to decode. Binds `ZSTD_CCtx_refPrefix` / `ZSTD_DCtx_refPrefix`.
  Segment-only by design — heap callers that need a copy should use
  `loadDictionary` instead.
- `Zstd.dictId(byte[])` / `Zstd.dictId(MemorySegment)` — read the dictionary id
  stamped in raw dictionary bytes without wrapping them in a `ZstdDictionary`.
  Binds `ZSTD_getDictID_fromDict`.
- `ZstdDictionaryId` value type — a `record` wrapping the 32-bit dictionary id
  with an unsigned `value()`, `isPresent()`, and the `NONE` sentinel for "no id".
- `ZstdFrame.decompressedSize(byte[])` / `ZstdFrame.decompressedSize(MemorySegment)`
  — the exact combined decompressed size of all concatenated frames, summed from
  each frame header (throws if any frame does not record its size). Complements
  `decompressedBound` (upper bound). Binds `ZSTD_findDecompressedSize`.
- `ZstdFrame.headerSize(byte[])` / `ZstdFrame.headerSize(MemorySegment)` — the size
  of a frame's header computed from just its leading bytes (as few as 5), without a
  full parse. Binds `ZSTD_frameHeaderSize`.
- `ZstdFrame.decompressionMargin(byte[])` / `ZstdFrame.decompressionMargin(MemorySegment)`
  — the extra room needed to decompress a frame **in place** (output buffer overlaps
  the compressed input at its tail), sized `decompressedSize + margin`. Binds
  `ZSTD_decompressionMargin`.
- `ZstdDictionary.compressDict(int)` / `compressDict()` / `decompressDict()` —
  factories for digested dictionaries, e.g. `dict.compressDict(19)` instead of
  `new ZstdCompressDict(dict, 19)`. They signal that the result is `AutoCloseable`
  and are for sharing one digest across contexts via `refDictionary`; a single
  context should prefer the context-owned `loadDictionary`.

### Changed
- Every dictionary-id accessor now returns `ZstdDictionaryId` instead of `int`:
  `ZstdDictionary.id()`, `ZstdCompressDict.id()`, `ZstdDecompressDict.id()`,
  `ZstdFrame.dictId(...)`, and `ZstdFrameHeader.dictId()`. The `0` sentinel is now
  `ZstdDictionaryId.NONE`, and the id reads as unsigned via `value()`.
- `Zstd.decompress(byte[])` now throws `ZstdException` (instead of letting a raw
  `ArithmeticException` escape) when a frame declares a content size larger than a
  Java array can hold. The size comes from the untrusted frame header; use
  `decompress(byte[], int)` to bound output for untrusted input.

## [0.5]

### Added
- `ZstdCompressCtx.reset(ZstdResetDirective)` / `ZstdDecompressCtx.reset(...)` —
  recycle a context's native state between frames without freeing and recreating
  it. `SESSION_ONLY` keeps the level, parameters, and dictionary; `PARAMETERS` /
  `SESSION_AND_PARAMETERS` restore the defaults. Binds `ZSTD_CCtx_reset` /
  `ZSTD_DCtx_reset`.
  ([3dfd5b8](https://github.com/dfa1/zstd-ffm/commit/3dfd5b8))
- `ZstdCompressCtx.loadDictionary(...)` / `ZstdDecompressCtx.loadDictionary(...)`
  (a `ZstdDictionary` or a native `MemorySegment`) and `refDictionary(...)` (a
  pre-digested `ZstdCompressDict` / `ZstdDecompressDict`, attached by reference,
  no copy). A sticky dictionary on the context lets compression combine a
  dictionary with the advanced parameters (checksum, window log, long-distance
  matching) — impossible through the per-call `compress(src, dict)` overloads,
  which route the legacy dictionary path. A parameter `reset(...)` clears it.
  Binds `ZSTD_CCtx_loadDictionary` / `ZSTD_DCtx_loadDictionary` (now on contexts,
  not just streams), `ZSTD_CCtx_refCDict`, `ZSTD_DCtx_refDDict`.
  ([3dfd5b8](https://github.com/dfa1/zstd-ffm/commit/3dfd5b8))

### Changed
- `NativeLibrary.classifier()` now throws a clear `UnsatisfiedLinkError` naming
  the unsupported CPU arch instead of silently mapping it to x86_64 (which
  deferred failure to a cryptic `dlopen` error). Added an explicit `amd64`
  branch so Linux JVMs (which report `os.arch=amd64`) still resolve x86_64.
  ([ea1ac84](https://github.com/dfa1/zstd-ffm/commit/ea1ac84))

### Fixed
- Native JARs are much smaller. The ELF shared library is now stripped at link
  time (`-s`), dropping debug info (`libzstd.so` 4.0M -> ~650K), and the
  multi-MB `.pdb` debug database and `.lib` import library that lld emits next
  to the Windows `.dll` are no longer bundled (neither is needed at runtime).
  Net: linux-x86_64 native jar 1.2M -> 285K, windows-x86_64 1.2M -> 372K.
  ([ea1ac84](https://github.com/dfa1/zstd-ffm/commit/ea1ac84))

## [0.4]

### Added
- `Zstd.versionNumber()` — the linked zstd version as a single integer
  (`MAJOR * 10000 + MINOR * 100 + PATCH`, e.g. `10507` for `1.5.7`), for
  programmatic version checks alongside `version()`.

### Changed
- `ZstdSkippableContent` is now a true immutable value: it defensively copies its
  bytes on the way in and out, and compares by content
  (`equals` / `hashCode` / `toString` over the payload, not array identity).
- Public methods fail fast with a named `NullPointerException` on null `byte[]`,
  dictionary, or sample arguments, instead of an opaque failure deep in native
  code. Streams are documented as not thread-safe; digested dictionaries
  (`ZstdCompressDict` / `ZstdDecompressDict`) as immutable and safe to share.

### Fixed
- A streaming wrapper that failed partway through construction (e.g. an invalid
  parameter or dictionary) leaked the native context. The context is now freed
  on every constructor error path.

### Security
- The bundled library is extracted into a directory created owner-only
  (`rwx------`) atomically at creation, not just by default. The third-party
  `setup-zig` CI action is pinned to a full commit SHA.

## [0.3]

- [`zstd-platform` is now an empty convenience jar (not a `pom`)](https://github.com/dfa1/zstd-ffm/commit/ba5593a)
- [Bundled-only native loader; fix Sonar vulnerability + bug](https://github.com/dfa1/zstd-ffm/commit/8d0ea6a)
- [`ByteBuffer` interop + pledged-size zero-copy decode](https://github.com/dfa1/zstd-ffm/commit/8bfe272)

## [0.2]

- [`zstd-platform` aggregator; off-heap `MemorySegment` dictionary constructors](https://github.com/dfa1/zstd-ffm/releases/tag/v0.2)

## [0.1]

- [First release: JDK 25 FFM bindings for Zstandard 1.5.7, built with `zig cc`](https://github.com/dfa1/zstd-ffm/releases/tag/v0.1)

[Unreleased]: https://github.com/dfa1/zstd-ffm/compare/v0.17...HEAD
