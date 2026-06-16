package com.flashsale.auth.infrastructure.adapter.out.cache;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

public final class Crc32BitOffsetCalculator {

    private final long bitmapSize;

    public Crc32BitOffsetCalculator(long bitmapSize) {
        if (bitmapSize <= 0) {
            throw new IllegalArgumentException("bitmap size must be positive");
        }
        this.bitmapSize = bitmapSize;
    }

    public long offset(String value) {
        CRC32 crc32 = new CRC32();
        crc32.update(value.getBytes(StandardCharsets.UTF_8));
        return crc32.getValue() % bitmapSize;
    }
}
