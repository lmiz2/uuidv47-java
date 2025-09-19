package io.github.lmiz2.uuidv47;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Random;
import java.util.UUID;

import io.github.lmiz2.uuidv47.UuidV47;
import org.junit.jupiter.api.Test;

public class UuidV47Test {
    @Test
    void roundtrip() {
        UuidV47.Key key = new UuidV47.Key(0x0123456789ABCDEFL, 0x0FEDCBA987654321L);
        for (int i = 0; i < 10000; i++) {
            UUID v7 = fakeV7();
            UUID facade = UuidV47.encode(v7, key);
            UUID back = UuidV47.decode(facade, key);

            assertNotEquals(v7, facade);
            assertNotEquals(facade, back);
            assertEquals(v7, back);
            assertEquals(4, facade.version());
            assertEquals(7, back.version());
        }
    }

    private static UUID fakeV7() {
        long ts48 = Instant.now().toEpochMilli() & 0xFFFFFFFFFFFFL; // 48b
        long randA12 = new Random().nextInt(1 << 12);
        long msb = (ts48 << 16) | (0x7L << 12) | randA12;

        long randB62 = (new Random().nextLong() & 0x3FFFFFFFFFFFFFFFL);
        long lsb = (0x2L << 62) | randB62;
        return new UUID(msb, lsb);
    }
}
