package io.github.dfa1.zstd;

import java.util.Optional;

/// A validated, non-negative byte size or count, replacing a naked `int`/`long`
/// at every public API boundary that takes one.
///
/// Backed by `long` uniformly: some sizes here are native-segment or streaming
/// totals that can exceed [Integer#MAX_VALUE] (e.g.
/// [Zstd#newPledgedOutputStream(java.io.OutputStream, ZstdByteSize)]),
/// while others end up sizing a `byte[]` and so must additionally fit an `int`
/// (e.g. [Zstd#decompress(byte[], ZstdByteSize)]). The latter narrow with
/// [#toArraySize()] rather than silently truncating.
public final class ZstdByteSize implements Comparable<ZstdByteSize> {

    /// Zero bytes: the starting point for a running total built with [#plus(ZstdByteSize)].
    public static final ZstdByteSize ZERO = new ZstdByteSize(0);

    // zstd's own sentinels for "not stored" / "error" on a frame-content-size
    // read (ZSTD_CONTENTSIZE_UNKNOWN / ZSTD_CONTENTSIZE_ERROR) — an implementation
    // detail of interpreting those native results, not part of the public type.
    private static final long CONTENTSIZE_UNKNOWN = -1L;
    private static final long CONTENTSIZE_ERROR = -2L;

    private final long value;

    private ZstdByteSize(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("size " + value + " must not be negative");
        }
        this.value = value;
    }

    /// Wraps `value`, validating it.
    ///
    /// @param value the byte size or count, non-negative
    /// @return the new [ZstdByteSize]
    /// @throws IllegalArgumentException if `value` is negative
    public static ZstdByteSize of(long value) {
        return new ZstdByteSize(value);
    }

    /// Narrows this size to an `int`, for callers that must size a `byte[]`.
    ///
    /// @return this size as an `int`
    /// @throws ZstdException if the size exceeds the maximum array length
    public int toArraySize() {
        try {
            return Math.toIntExact(value);
        } catch (ArithmeticException _) {
            throw new ZstdException("size " + value + " exceeds the maximum array length");
        }
    }

    /// `value` KiB (1024 bytes each) — e.g. `ZstdByteSize.ofKiB(8)` for an 8 KiB
    /// buffer, clearer than spelling out `ZstdByteSize.of(8 * 1024)`.
    ///
    /// @param value the count of KiB
    /// @return a size of `value * 1024` bytes
    /// @throws IllegalArgumentException if `value` is negative
    /// @throws ArithmeticException      if `value * 1024` overflows a `long`
    public static ZstdByteSize ofKiB(long value) {
        return new ZstdByteSize(Math.multiplyExact(value, 1024L));
    }

    /// `value` MiB (1024 * 1024 bytes each).
    ///
    /// @param value the count of MiB
    /// @return a size of `value * 1024 * 1024` bytes
    /// @throws IllegalArgumentException if `value` is negative
    /// @throws ArithmeticException      if `value * 1024 * 1024` overflows a `long`
    public static ZstdByteSize ofMiB(long value) {
        return new ZstdByteSize(Math.multiplyExact(value, 1024L * 1024L));
    }

    /// The sum of this size and `other`, for running totals such as the bytes a
    /// streaming loop has consumed so far.
    ///
    /// @param other the size to add
    /// @return a size of `this.value() + other.value()` bytes
    /// @throws ArithmeticException if the sum overflows a `long`
    public ZstdByteSize plus(ZstdByteSize other) {
        return new ZstdByteSize(Math.addExact(value, other.value));
    }

    /// Orders sizes by their byte count.
    ///
    /// @param other the size to compare with
    /// @return a negative number, zero, or a positive number as this size is
    ///         smaller than, equal to, or larger than `other`
    @Override
    public int compareTo(ZstdByteSize other) {
        return Long.compare(value, other.value);
    }

    /// Wraps a `ZSTD_getFrameContentSize` / `ZSTD_findDecompressedSize` /
    /// `ZSTD_decompressBound` result, turning zstd's negative sentinels — and any
    /// other negative reading, which can only mean the field's true value (zstd
    /// reads it as `unsigned long long`) landed at or above `2^63` and wrapped
    /// around a signed `long` — into a [ZstdException] instead of a bogus
    /// negative size or the wrong exception type.
    ///
    /// @param raw a content size, or a zstd "not stored" / "error" sentinel
    /// @return `raw` wrapped as a [ZstdByteSize] when it is a real length
    /// @throws ZstdException if the size is not stored, or the input is not valid zstd data
    static ZstdByteSize fromFrameContentSize(long raw) {
        if (raw == CONTENTSIZE_UNKNOWN) {
            throw new ZstdException("decompressed size not stored in frame");
        }
        if (raw == CONTENTSIZE_ERROR) {
            throw new ZstdException("not a valid zstd frame");
        }
        if (raw < 0) {
            throw new ZstdException("decompressed size " + raw + " is not a valid zstd frame content size");
        }
        return new ZstdByteSize(raw);
    }

    /// Wraps a `ZSTD_getFrameHeader`-parsed size field — the content size or the
    /// window size — returning empty instead of throwing when the field holds no
    /// representable size, unlike [#fromFrameContentSize(long)]: a
    /// [ZstdFrameHeader] was already validated by the time this runs, so nothing
    /// here is an error.
    ///
    /// Any negative reading maps to empty, not just the "not stored" sentinel:
    /// `ZSTD_getFrameHeader` copies these 8-byte fields verbatim without
    /// validating their magnitude, so a hostile header can declare an unsigned
    /// value at or above `2^63` that wraps negative in a signed `long` (and a
    /// single-segment frame sets `windowSize` equal to the content size) — no
    /// such size is representable in any buffer this library can produce, so
    /// "absent" is the honest answer rather than an exception.
    ///
    /// @param raw a size field reading, the "not stored" sentinel, or an
    ///            unrepresentable declared value read as a negative `long`
    /// @return the wrapped size, or empty if the field holds no representable size
    static Optional<ZstdByteSize> fromUnsignedFrameHeaderField(long raw) {
        return raw < 0 ? Optional.empty() : Optional.of(new ZstdByteSize(raw));
    }

    /// The byte size or count, non-negative.
    ///
    /// @return the byte size or count, non-negative
    public long value() {
        return value;
    }

    /// Value equality over all components.
    ///
    /// @param o the object to compare with
    /// @return `true` if `o` is a [ZstdByteSize] with equal components
    @Override
    public boolean equals(Object o) {
        return o instanceof ZstdByteSize other
                && value == other.value;
    }

    /// Hash code consistent with [#equals(Object)].
    ///
    /// @return the component-based hash code
    @Override
    public int hashCode() {
        return Long.hashCode(value);
    }

    /// Record-style description listing every component.
    ///
    /// @return this value as `ZstdByteSize[component=value, ...]`, naming every component
    @Override
    public String toString() {
        return "ZstdByteSize[value=" + value + "]";
    }
}
