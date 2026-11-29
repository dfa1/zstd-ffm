package io.github.dfa1.zstd;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZstdStreamResultTest {

    private static final MemorySegment SEGMENT = MemorySegment.ofArray(new byte[] {0, 1, 2, 3, 4, 5, 6, 7});

    @Nested
    class Produced {

        @Test
        void slicesTheBytesWrittenFromTheStart() {
            // Given
            ZstdStreamResult sut = result(0, 3);

            // When
            MemorySegment result = sut.produced(SEGMENT);

            // Then
            assertThat(result.byteSize()).isEqualTo(3);
            assertThat(result.address()).isEqualTo(SEGMENT.address());
        }

        @Test
        void isEmptyWhenNothingWasProduced() {
            // Given
            ZstdStreamResult sut = result(0, 0);

            // When
            MemorySegment result = sut.produced(SEGMENT);

            // Then
            assertThat(result.byteSize()).isZero();
        }

        @Test
        void rejectsADestinationSmallerThanTheCount() {
            // Given
            ZstdStreamResult sut = result(0, SEGMENT.byteSize() + 1);

            // When
            ThrowingCallable result = () -> sut.produced(SEGMENT);

            // Then
            assertThatThrownBy(result).isInstanceOf(IndexOutOfBoundsException.class);
        }
    }

    @Nested
    class Unconsumed {

        @Test
        void dropsTheBytesRead() {
            // Given
            ZstdStreamResult sut = result(3, 0);

            // When
            MemorySegment result = sut.unconsumed(SEGMENT);

            // Then
            assertThat(result.byteSize()).isEqualTo(5);
            assertThat(result.address()).isEqualTo(SEGMENT.address() + 3);
        }

        @Test
        void isTheWholeSourceWhenNothingWasRead() {
            // Given
            ZstdStreamResult sut = result(0, 0);

            // When
            MemorySegment result = sut.unconsumed(SEGMENT);

            // Then
            assertThat(result.byteSize()).isEqualTo(SEGMENT.byteSize());
        }

        @Test
        void isEmptyOnceEverythingWasRead() {
            // Given
            ZstdStreamResult sut = result(SEGMENT.byteSize(), 0);

            // When
            MemorySegment result = sut.unconsumed(SEGMENT);

            // Then
            assertThat(result.byteSize()).isZero();
        }

        @Test
        void rejectsASourceSmallerThanTheCount() {
            // Given
            ZstdStreamResult sut = result(SEGMENT.byteSize() + 1, 0);

            // When
            ThrowingCallable result = () -> sut.unconsumed(SEGMENT);

            // Then
            assertThatThrownBy(result).isInstanceOf(IndexOutOfBoundsException.class);
        }
    }

    private static ZstdStreamResult result(long consumed, long produced) {
        return ZstdStreamResult.of(ZstdByteSize.of(consumed), ZstdByteSize.of(produced), ZstdByteSize.ZERO);
    }
}
