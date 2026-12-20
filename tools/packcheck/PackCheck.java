import io.github.aaronateataco.petsandpals.petpack.PackPetDef;
import io.github.aaronateataco.petsandpals.petpack.PetPackParser;
import io.github.aaronateataco.petsandpals.petpack.SafePackReader;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** Reads each file given as a pet pack, exactly as the game does, and prints what it finds. */
public class PackCheck {
    public static void main(String[] args) throws Exception {
        for (String arg : args) {
            Path file = Paths.get(arg);
            List<String> warnings = new ArrayList<>();
            long start = System.nanoTime();
            try (SafePackReader pack = SafePackReader.open(file)) {
                long models = pack.names().stream().filter(n -> n.endsWith(".geo.json") || n.contains("/geo/")).count();
                List<PackPetDef> pets = PetPackParser.parse(pack, file.getFileName().toString(), warnings);
                System.out.printf("PACK %s: %d json/png entries, %d model files, %d pets, %d warnings, %d ms%n",
                        file.getFileName(), pack.names().size(), models, pets.size(), warnings.size(), (System.nanoTime() - start) / 1_000_000);
                int ok = 0, animated = 0, skinned = 0;
                List<String> failures = new ArrayList<>();
                for (PackPetDef pet : pets) {
                    PackPetDef.Loaded data = pet.load();
                    if (data == null) { failures.add(pet.id + ": " + pet.failure()); continue; }
                    ok++;
                    if (data.animations != null && (data.animations.walk(pet.habitat) != null || data.animations.idle(pet.habitat) != null)) animated++;
                    if (!data.skinTextures.isEmpty()) skinned++;
                    if (ok <= 6) System.out.printf("  pet %s \"%s\" bones=%d quads=%d tex=%dx%d hitbox=%.2fx%.2f skins=%s anims=%s%n", pet.id, pet.displayName,
                            data.model.bones.size(), data.model.quadCount(), data.model.textureWidth, data.model.textureHeight, pet.hitboxWidth(), pet.hitboxHeight(),
                            pet.skinNames(), data.animations == null ? "none" : data.animations.animations.size());
                }
                System.out.printf("  loaded %d/%d, animated %d, with skins %d%n", ok, pets.size(), animated, skinned);
                for (int i = 0; i < Math.min(8, failures.size()); i++) System.out.println("  fail " + failures.get(i));
                for (int i = 0; i < Math.min(8, warnings.size()); i++) System.out.println("  warn " + warnings.get(i));
                pack.names().stream().filter(n -> n.endsWith(".json") && (n.contains("model") || n.contains("geo") || n.contains("bedrock"))).limit(5).forEach(n -> System.out.println("  sample " + n));
            } catch (Exception e) {
                System.out.println("PACK " + file.getFileName() + ": FAILED " + e);
            }
        }
    }
}
