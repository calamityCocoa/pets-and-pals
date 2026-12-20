package io.github.aaronateataco.petsandpals.petpack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class PetPackTest {

    @TempDir
    Path dir;

    static final String CUBE_MODEL = "{\"format_version\":\"1.12.0\",\"minecraft:geometry\":[{"
            + "\"description\":{\"identifier\":\"geometry.blob\",\"texture_width\":32,\"texture_height\":32},"
            + "\"bones\":[{\"name\":\"body\",\"pivot\":[0,0,0],\"cubes\":[{\"origin\":[-4,0,-4],\"size\":[8,8,8],\"uv\":[0,0]}]},"
            + "{\"name\":\"head\",\"parent\":\"body\",\"pivot\":[0,8,0],\"cubes\":[{\"origin\":[-2,8,-2],\"size\":[4,4,4],\"uv\":[0,16]}]},"
            + "{\"name\":\"left_leg\",\"parent\":\"body\",\"pivot\":[2,4,0]}]}]}";

    static byte[] png(int width, int height) {
        byte[] data = new byte[40];
        byte[] header = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
        System.arraycopy(header, 0, data, 0, header.length);
        writeInt(data, 16, width);
        writeInt(data, 20, height);
        return data;
    }

    static void writeInt(byte[] data, int offset, int value) {
        data[offset] = (byte) (value >>> 24);
        data[offset + 1] = (byte) (value >>> 16);
        data[offset + 2] = (byte) (value >>> 8);
        data[offset + 3] = (byte) value;
    }

    Path zip(String name, Object... entries) throws IOException {
        Path file = this.dir.resolve(name);
        try (OutputStream raw = Files.newOutputStream(file); ZipOutputStream out = new ZipOutputStream(raw)) {
            for (int i = 0; i < entries.length; i += 2) {
                out.putNextEntry(new ZipEntry((String) entries[i]));
                Object value = entries[i + 1];
                out.write(value instanceof String ? ((String) value).getBytes(StandardCharsets.UTF_8) : (byte[]) value);
                out.closeEntry();
            }
        }
        return file;
    }

    @Test
    void pngHeaderLimits() {
        assertNotNull(PngInfo.check(png(64, 32)));
        assertEquals(64, PngInfo.check(png(64, 32)).width);
        assertNull(PngInfo.check(png(5000, 32)), "too wide");
        assertNull(PngInfo.check(png(0, 32)));
        assertNull(PngInfo.check("not a png at all, just some text here".getBytes(StandardCharsets.UTF_8)));
        assertNull(PngInfo.check(null));
    }

    @Test
    void unsafeNamesAreRefused() {
        assertTrue(SafePackReader.isSafeName("assets/x/geo/a.geo.json"));
        assertFalse(SafePackReader.isSafeName("../evil.png"));
        assertFalse(SafePackReader.isSafeName("a/../../evil.png"));
        assertFalse(SafePackReader.isSafeName("/etc/passwd"));
        assertFalse(SafePackReader.isSafeName("C:/windows/x.png"));
        assertFalse(SafePackReader.isSafeName("a\\b.png"));
        assertFalse(SafePackReader.isSafeName("a\u0000.png"));
        assertFalse(SafePackReader.isSafeName(""));
    }

    @Test
    void readerSkipsCodeAndTraversal() throws IOException {
        Path file = zip("mod.jar",
                "com/example/Evil.class", new byte[]{(byte) 0xCA, (byte) 0xFE},
                "../escape.png", png(16, 16),
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0",
                "assets/x/geo/blob.geo.json", CUBE_MODEL);
        try (SafePackReader pack = SafePackReader.open(file)) {
            assertEquals(1, pack.names().size());
            assertEquals("assets/x/geo/blob.geo.json", pack.names().get(0));
            assertNull(pack.read("com/example/Evil.class"));
        }
    }

    @Test
    void cappedReadStopsAtLimit() throws IOException {
        assertNull(SafePackReader.readCapped(new java.io.ByteArrayInputStream(new byte[101]), 100));
        assertEquals(100, SafePackReader.readCapped(new java.io.ByteArrayInputStream(new byte[100]), 100).length);
    }

    @Test
    void oversizedEntryIsNotRead() throws IOException {
        byte[] huge = new byte[PackLimits.MAX_JSON_BYTES + 10]; // zeros compress extremely well: a tiny bomb
        Path file = zip("bomb.pet", "pet.json", huge);
        try (SafePackReader pack = SafePackReader.open(file)) {
            assertNull(pack.read("pet.json"));
        }
    }

    @Test
    void parsesBoxUvModel() throws Exception {
        GeoModel model = GeoParser.parse(CUBE_MODEL.getBytes(StandardCharsets.UTF_8));
        assertEquals(32, model.textureWidth);
        assertEquals(3, model.bones.size());
        assertEquals(12, model.quadCount(), "two cubes, six faces each");
        assertEquals(0, model.bones.get(1).parent);
        assertEquals(8.0F, model.width, 0.001F);
        assertEquals(12.0F, model.height, 0.001F);
        // the front (north) face of the body uses the region right of the side face: u from 8 to 16
        float[] q = model.bones.get(0).quads;
        float minU = Float.MAX_VALUE, maxU = -Float.MAX_VALUE;
        for (int c = 0; c < 4; c++) {
            minU = Math.min(minU, q[c * 5 + 3]);
            maxU = Math.max(maxU, q[c * 5 + 3]);
            assertEquals(-4.0F, q[c * 5 + 2], 0.001F, "north face sits at z = -4");
        }
        assertEquals(8.0F, minU, 0.001F);
        assertEquals(16.0F, maxU, 0.001F);
    }

    @Test
    void oldGeometryFormatAndBadNumbers() throws Exception {
        String old = "{\"format_version\":\"1.8.0\",\"geometry.old\":{\"texturewidth\":16,\"textureheight\":16,"
                + "\"bones\":[{\"name\":\"b\",\"cubes\":[{\"origin\":[0,0,0],\"size\":[1,1,1],\"uv\":[0,0]}]}]}}";
        assertEquals(6, GeoParser.parse(old.getBytes(StandardCharsets.UTF_8)).quadCount());
        String huge = CUBE_MODEL.replace("[8,8,8]", "[8,1e30,8]");
        assertThrows(GeoParser.InvalidModelException.class, () -> GeoParser.parse(huge.getBytes(StandardCharsets.UTF_8)));
        StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 1000; i++) deep.append('[');
        assertThrows(GeoParser.InvalidModelException.class, () -> GeoParser.parse(deep.toString().getBytes(StandardCharsets.UTF_8)));
        assertThrows(GeoParser.InvalidModelException.class, () -> GeoParser.parse("{}".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void parentCyclesDoNotHang() throws Exception {
        String cyclic = "{\"minecraft:geometry\":[{\"bones\":[{\"name\":\"a\",\"parent\":\"b\",\"cubes\":[{\"origin\":[0,0,0],\"size\":[1,1,1]}]},"
                + "{\"name\":\"b\",\"parent\":\"a\"}]}]}";
        GeoModel model = GeoParser.parse(cyclic.getBytes(StandardCharsets.UTF_8));
        assertEquals(2, model.bones.size());
        for (int i = 0; i < model.bones.size(); i++) assertTrue(model.bones.get(i).parent < i);
    }

    @Test
    void discoversModelsInAModJar() throws IOException {
        Path file = zip("Critters 1.2.jar",
                "assets/critters/geo/otter.geo.json", CUBE_MODEL,
                "assets/critters/geo/armor/otter_hat.geo.json", CUBE_MODEL,
                "assets/critters/textures/entity/otter.png", png(32, 32),
                "assets/critters/textures/entity/otter_glow.png", png(32, 32));
        List<String> warnings = new ArrayList<>();
        try (SafePackReader pack = SafePackReader.open(file)) {
            List<PackPetDef> pets = PetPackParser.parse(pack, "Critters 1.2.jar", warnings);
            assertEquals(1, pets.size(), warnings.toString());
            assertEquals("petpack:critters_1.2/otter", pets.get(0).id);
            assertEquals("Otter", pets.get(0).displayName);
        }
    }

    @Test
    void manifestPetsAndNameCleaning() throws IOException {
        String manifest = "{\"name\":\"\u00a7kDesert\u00a7r Friends\",\"pets\":[{\"id\":\"Fennec Fox\",\"name\":\"\u00a7cSandy\u0007\","
                + "\"model\":\"m.geo.json\",\"texture\":\"t.png\",\"scale\":0.5,\"habitat\":\"sky\"},"
                + "{\"id\":\"bad\",\"model\":\"../m.geo.json\",\"texture\":\"t.png\"}]}";
        Path file = zip("desert.pet", "pet.json", manifest, "m.geo.json", CUBE_MODEL, "t.png", png(32, 32));
        List<String> warnings = new ArrayList<>();
        try (SafePackReader pack = SafePackReader.open(file)) {
            List<PackPetDef> pets = PetPackParser.parse(pack, "desert.pet", warnings);
            assertEquals(1, pets.size());
            PackPetDef pet = pets.get(0);
            assertEquals("petpack:desert/fennec_fox", pet.id);
            assertEquals("Sandy", pet.displayName);
            assertEquals("Desert Friends", pet.packName);
            assertEquals(0.5F, pet.scale, 0.001F);
            assertEquals("sky", pet.habitat);
            assertEquals(1, warnings.size(), "the unsafe path is reported");
        }
    }

    @Test
    void meshPosesAndAnimatesLegs() throws Exception {
        GeoModel model = GeoParser.parse(CUBE_MODEL.getBytes(StandardCharsets.UTF_8));
        PackMesh mesh = new PackMesh(model);
        assertEquals(12, mesh.quadCount());
        float[] still = mesh.pose(0, 0, 0, 0).clone();
        float[] turned = mesh.pose(0, 0, 0, 45).clone();
        // the body doesn't move when the head turns, the head does
        for (int i = 0; i < 6 * 4 * PackMesh.VERTEX_FLOATS; i++) assertEquals(still[i], turned[i], 0.0001F);
        boolean headMoved = false;
        for (int i = 6 * 4 * PackMesh.VERTEX_FLOATS; i < still.length; i++) headMoved |= Math.abs(still[i] - turned[i]) > 0.01F;
        assertTrue(headMoved);
        for (float value : turned) assertFalse(Float.isNaN(value));
    }
}
