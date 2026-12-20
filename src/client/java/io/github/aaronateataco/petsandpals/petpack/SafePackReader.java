package io.github.aaronateataco.petsandpals.petpack;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads data files out of a pet pack ({@code .pet}, {@code .jar} or {@code .zip}, which are
 * all zip files) without ever running anything in it.
 *
 * <p>This is the only place pack files are opened. It never creates a class loader and
 * never looks at {@code .class} files: it lists entry names, then reads only JSON and PNG
 * entries, each through a stream that stops at a fixed byte cap, whatever size the zip
 * claims. Names that could escape a folder ({@code ..}, absolute paths, backslashes) are
 * refused, and nothing is ever written to disk.
 */
public final class SafePackReader implements AutoCloseable {

    private final ZipFile zip;
    private Path path;
    private final List<String> names;
    private final Map<String, ZipEntry> entries = new LinkedHashMap<>();
    private long bytesRead = 0;

    private SafePackReader(ZipFile zip) throws IOException {
        this.zip = zip;
        List<String> names = new ArrayList<>();
        Enumeration<? extends ZipEntry> all = zip.entries();
        int scanned = 0;
        while (all.hasMoreElements()) {
            if (++scanned > PackLimits.MAX_ENTRIES_SCANNED) throw new IOException("too many entries");
            ZipEntry entry = all.nextElement();
            if (entry.isDirectory() || !isSafeName(entry.getName())) continue;
            String lower = entry.getName().toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".json") && !lower.endsWith(".png")) continue;
            if (this.entries.containsKey(entry.getName())) continue; // duplicate names: first wins
            this.entries.put(entry.getName(), entry);
            names.add(entry.getName());
        }
        this.names = Collections.unmodifiableList(names);
    }

    /** Opens a pack file. Links and anything but a regular file are refused. */
    public static SafePackReader open(Path file) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("not a regular file");
        ZipFile zip = new ZipFile(file.toFile());
        try {
            SafePackReader reader = new SafePackReader(zip);
            reader.path = file;
            return reader;
        } catch (IOException | RuntimeException e) {
            zip.close();
            throw e;
        }
    }

    /** The pack file. */
    public Path path() {
        return this.path;
    }

    /** Every JSON and PNG entry with a safe name, in zip order. */
    public List<String> names() {
        return this.names;
    }

    public boolean has(String name) {
        return this.entries.containsKey(name);
    }

    /** The entry's bytes, or null if it's missing, over its cap, or over the pack's budget. */
    public byte[] read(String name) {
        ZipEntry entry = this.entries.get(name);
        if (entry == null) return null;
        int cap = name.toLowerCase(Locale.ROOT).endsWith(".png") ? PackLimits.MAX_PNG_BYTES : PackLimits.MAX_JSON_BYTES;
        long declared = entry.getSize();
        long compressed = entry.getCompressedSize();
        if (declared > cap) return null;
        if (declared > 0 && compressed > 0 && declared / compressed > PackLimits.MAX_COMPRESSION_RATIO) return null;
        long budget = PackLimits.MAX_BYTES_PER_PACK - this.bytesRead;
        if (budget <= 0) return null;
        int limit = (int) Math.min(cap, budget);
        try (InputStream in = this.zip.getInputStream(entry)) {
            byte[] data = readCapped(in, limit);
            if (data != null) this.bytesRead += data.length;
            return data;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Reads at most {@code limit} bytes; null if the stream has more than that. */
    static byte[] readCapped(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(limit, 64 * 1024));
        byte[] buffer = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            total += n;
            if (total > limit) return null;
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    /** True for a plain relative path that can't point outside the pack. */
    public static boolean isSafeName(String name) {
        if (name == null || name.isEmpty() || name.length() > PackLimits.MAX_ENTRY_NAME) return false;
        if (name.startsWith("/") || name.indexOf('\\') >= 0 || name.indexOf(':') >= 0) return false;
        for (int i = 0; i < name.length(); i++) {
            if (name.charAt(i) < 0x20 || name.charAt(i) == 0x7F) return false;
        }
        for (String part : name.split("/", -1)) {
            if (part.equals("..") || part.equals(".")) return false;
        }
        return true;
    }

    @Override
    public void close() throws IOException {
        this.zip.close();
    }
}
