package io.github.aaronateataco.petsandpals.petpack;

/** Reads a PNG's size from its header, so oversized images are refused before decoding. */
public final class PngInfo {
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    public final int width;
    public final int height;

    private PngInfo(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** The image's size, or null if this isn't a PNG whose size is within the limits. */
    public static PngInfo check(byte[] data) {
        if (data == null || data.length < 33) return null;
        for (int i = 0; i < SIGNATURE.length; i++) {
            if (data[i] != SIGNATURE[i]) return null;
        }
        // the first chunk must be IHDR, 13 bytes long
        if (readInt(data, 8) != 13 || data[12] != 'I' || data[13] != 'H' || data[14] != 'D' || data[15] != 'R') return null;
        int width = readInt(data, 16);
        int height = readInt(data, 20);
        if (width <= 0 || height <= 0 || width > PackLimits.MAX_TEXTURE_SIZE || height > PackLimits.MAX_TEXTURE_SIZE) return null;
        return new PngInfo(width, height);
    }

    private static int readInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24) | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8) | (data[offset + 3] & 0xFF);
    }
}
