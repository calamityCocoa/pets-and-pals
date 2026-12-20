package io.github.aaronateataco.petsandpals.petpack;

/**
 * Hard limits for everything read out of a pet pack. A pack is untrusted input: it may
 * come from any mod jar or from another player, so every size is capped before it is
 * read, and anything over a cap is skipped, never trusted.
 */
public final class PackLimits {
    private PackLimits() {}

    /** Packs read from the pets folder. */
    public static final int MAX_PACKS = 128;
    /** Skins one pet may have. */
    public static final int MAX_SKINS = 16;
    /** Pets one pack may define. */
    public static final int MAX_PETS_PER_PACK = 2048;
    /** Zip entries looked at (names only) before giving up on a pack. */
    public static final int MAX_ENTRIES_SCANNED = 100_000;
    /** Longest entry name accepted. */
    public static final int MAX_ENTRY_NAME = 256;
    /** Largest JSON file read (manifest or model), uncompressed. */
    public static final int MAX_JSON_BYTES = 2 * 1024 * 1024;
    /** Largest PNG file read, uncompressed. */
    public static final int MAX_PNG_BYTES = 4 * 1024 * 1024;
    /** Total bytes read out of one pack. */
    public static final long MAX_BYTES_PER_PACK = 32L * 1024 * 1024;
    /** A compressed entry may expand at most this many times (zip-bomb guard). */
    public static final int MAX_COMPRESSION_RATIO = 200;
    /** Texture width and height cap, checked in the PNG header before decoding. */
    public static final int MAX_TEXTURE_SIZE = 1024;
    /** JSON nesting cap, checked before parsing. */
    public static final int MAX_JSON_DEPTH = 32;
    /** Model caps. */
    public static final int MAX_BONES = 256;
    public static final int MAX_CUBES = 2048;
    public static final float MAX_COORD = 2048.0F;
    public static final float MAX_CUBE_SIZE = 512.0F;
    /** Display names are trimmed to this many characters. */
    public static final int MAX_NAME_LENGTH = 48;
}
