package io.github.lmiz2.uuidv47;


import io.whitfin.siphash.SipHasher;

import java.nio.ByteBuffer;
import java.util.UUID;

/**
 * Independent Java implementation of UUIDv47:
 * - encode: v7 -> v4 façade (mask v7 timestamp with SipHash-2-4)
 * - decode: v4 façade -> v7 (unmask)
 */
public final class UuidV47 {
    private UuidV47() {
    }

    /**
     * 128-bit key.
     * Recommend deriving via HKDF.
     */
    public static final class Key {
        private final byte[] bytes;

        public Key(byte[] inBytes) {
            bytes = new byte[16];
            System.arraycopy(inBytes, 0, bytes, 0, 16);
        }

        /**
         * Constructs a {@code UuidV47.Key} from two 64-bit values.
         *
         * <p>Bytes are stored in big-endian order:
         * {@code high} occupies bytes [0..7], {@code low} occupies bytes [8..15].</p>
         *
         * @param high the most-significant 64 bits (upper half)
         * @param low  the least-significant 64 bits (lower half)
         */
        public Key(long high, long low) {
            bytes = new byte[16];
            putLongBE(bytes, 0, high);
            putLongBE(bytes, 8, low);
        }

        private static void putLongBE(byte[] a, int off, long v) {
            a[off] = (byte) (v >>> 56);
            a[off + 1] = (byte) (v >>> 48);
            a[off + 2] = (byte) (v >>> 40);
            a[off + 3] = (byte) (v >>> 32);
            a[off + 4] = (byte) (v >>> 24);
            a[off + 5] = (byte) (v >>> 16);
            a[off + 6] = (byte) (v >>> 8);
            a[off + 7] = (byte) (v);
        }

        public byte[] toByteArray() {
            byte[] oBytes = new byte[16];
            System.arraycopy(bytes, 0, oBytes, 0, 16);
            return oBytes;
        }
    }

    public static UUID encode(UUID v7, Key key) {
        if (v7.version() != 7) throw new IllegalArgumentException("input must be UUIDv7");
        byte[] b = toBytes(v7);
        long mask = sipMask64(b, key);
        xorTs48(b, mask);
        setVersion(b, 4);
        setVariantRFC4122(b);
        return fromBytes(b);
    }

    public static UUID decode(UUID facade, Key key) {
        if (facade.version() != 4) throw new IllegalArgumentException("input must be UUIDv4 facade");
        byte[] b = toBytes(facade);
        long mask = sipMask64(b, key);
        xorTs48(b, mask); // same mask restores original timestamp
        setVersion(b, 7);
        setVariantRFC4122(b);
        return fromBytes(b);
    }

    // ---- internals ----
    private static long sipMask64(byte[] u, Key k) {
        // 10-byte message from random field (uuidv47 spec)
        byte[] m = new byte[10];
        m[0] = (byte) (u[6] & 0x0F);
        m[1] = u[7];
        m[2] = (byte) (u[8] & 0x3F);
        System.arraycopy(u, 9, m, 3, 7);
        return SipHasher.hash(k.toByteArray(), m, 2, 4); // 64-bit SipHash-2-4
    }

    private static void xorTs48(byte[] u, long sip) {
        // Use the upper 48 bits of the 64-bit SipHash result (big-endian order)
        for (int i = 0; i < 6; i++) {
            int shift = 56 - 8 * i; // 56,48,40,32,24,16
            u[i] ^= (byte) ((sip >>> shift) & 0xFF);
        }
    }

    private static void setVersion(byte[] u, int ver) {
        u[6] = (byte) ((u[6] & 0x0F) | ((ver & 0x0F) << 4));
    }

    private static void setVariantRFC4122(byte[] u) {
        u[8] = (byte) ((u[8] & 0x3F) | 0x80); // 10xx xxxx
    }

    private static byte[] toBytes(UUID u) {
        byte[] b = new byte[16];
        ByteBuffer bb = ByteBuffer.wrap(b);
        bb.putLong(u.getMostSignificantBits());
        bb.putLong(u.getLeastSignificantBits());
        return b;
    }

    private static UUID fromBytes(byte[] b) {
        ByteBuffer bb = ByteBuffer.wrap(b);
        return new UUID(bb.getLong(), bb.getLong());
    }
}
