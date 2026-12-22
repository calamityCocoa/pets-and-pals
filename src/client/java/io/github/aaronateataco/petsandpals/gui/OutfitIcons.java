package io.github.aaronateataco.petsandpals.gui;

import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.outfit.OutfitItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.DyeColor;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Little 14x12 pictures of everything a pet can wear, drawn with plain fills so they need no
 * texture and take on the chosen dye. {@code d} is the dye and {@code D} its shade; the other
 * letters are listed in {@link #color}.
 */
final class OutfitIcons {

    static final int WIDTH = 14;
    static final int HEIGHT = 12;

    private static final Map<OutfitItem, String[]> ART = new EnumMap<>(OutfitItem.class);
    private static final String[] NOTHING = {
            "",
            "    rrrrrr",
            "   r      r",
            "  r      r r",
            "  r     r  r",
            "  r    r   r",
            "  r   r    r",
            "  r  r     r",
            "  r r      r",
            "   r      r",
            "    rrrrrr"};

    static {
        ART.put(OutfitItem.STRAW_HAT, new String[]{
                "", "",
                "    hhhhhh",
                "   hhHhhHhh",
                "   hhhhhhhh",
                "   dddddddd",
                "   DDDDDDDD",
                " hhhhhhhhhhhh",
                "hhHhhhHhhhHhhh",
                " HHHHHHHHHHHH"});
        ART.put(OutfitItem.FLOWER_CROWN, new String[]{
                "", "",
                "      pp",
                "  yy pyyp bb",
                " yooy pp byyb",
                "  yyggggggbb",
                " gg        gg",
                " gg        gg",
                " rrgggwwgggmm",
                "ryyr wyyw myym",
                " rr   ww   mm"});
        ART.put(OutfitItem.WINTER_HAT, new String[]{
                "      ww",
                "     wwww",
                "      ww",
                "    dddddd",
                "   dddddddd",
                "  dddddddddd",
                "  dDddDDddDd",
                "  dDddDDddDd",
                " wwwwwwwwwwww",
                " wwwwwwwwwwww",
                " WWWWWWWWWWWW"});
        ART.put(OutfitItem.TOP_HAT, new String[]{
                "   KKKKKKKK",
                "   Kkkkkkkk",
                "   Kkkkkkkk",
                "   Kkkkkkkk",
                "   Kkkkkkkk",
                "   dddddddd",
                "   DDDDDDDD",
                "   Kkkkkkkk",
                "KKKKKKKKKKKKKK",
                " kkkkkkkkkkkk"});
        ART.put(OutfitItem.WIZARD_HAT, new String[]{
                "        ddd",
                "       ddDDd",
                "      ddd",
                "     dddd",
                "     ddddD",
                "    dddddD",
                "    ddddddD",
                "   DDDccDDD",
                "   ddddddddD",
                " dddddddddddd",
                "DDDDDDDDDDDDDD"});
        ART.put(OutfitItem.CROWN, new String[]{
                "", "",
                " c    cc    c",
                " cc   cc   cc",
                " ccc cccc ccc",
                " cccccccccccc",
                " cccccccccccc",
                " cbbccrrccbbc",
                " cbbccrrccbbc",
                " CCCCCCCCCCCC"});
        ART.put(OutfitItem.BELL_COLLAR, new String[]{
                "", "",
                "dd          dd",
                "ddd        ddd",
                " dddddddddddd",
                "  DDDDDDDDDD",
                "     cccc",
                "    cccccc",
                "    cckkcc",
                "    Cckkcc",
                "     CkkC"});
        ART.put(OutfitItem.BANDANA, new String[]{
                "", "",
                "dddddddddddddd",
                "dDddddddddddDd",
                " ddddddddddd",
                "  dddwwdddd",
                "   ddwwddd",
                "    ddddd",
                "    Ddddd",
                "     DdD",
                "      D"});
        ART.put(OutfitItem.SCARF, new String[]{
                "",
                "  dddddddddd",
                " dddddddddddd",
                " dDDDDDDDDDDd",
                " dddddddddddd",
                "  DDDDDDDDDD",
                "       dddd",
                "       dddd",
                "       wwww",
                "       dddd",
                "       D DD"});
        ART.put(OutfitItem.BOW_TIE, new String[]{
                "", "", "",
                "dd          dd",
                "dddd      dddd",
                "dddddkkkkddddd",
                "ddDDdkkkkdDDdd",
                "dddddkkkkddddd",
                "dddd      dddd",
                "DD          DD"});
    }

    private OutfitIcons() {
    }

    /** The item's picture, or a "nothing" sign for null. */
    static void draw(GuiGraphicsExtractor graphics, OutfitItem item, int x, int y, String dye) {
        String[] art = item == null ? NOTHING : ART.get(item);
        if (art == null) return;
        int cloth = dyeColor(dye);
        for (int row = 0; row < art.length; row++) {
            String line = art[row];
            int start = 0;
            // one fill per run of the same colour
            for (int i = 1; i <= line.length(); i++) {
                if (i < line.length() && line.charAt(i) == line.charAt(start)) continue;
                if (line.charAt(start) != ' ') {
                    graphics.fill(x + start, y + row, x + i, y + row + 1, color(line.charAt(start), cloth));
                }
                start = i;
            }
        }
    }

    static int dyeColor(String dye) {
        try {
            return ClientCompat.dyeTint(DyeColor.valueOf(dye.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return 0xFFB02E26;
        }
    }

    private static int color(char pixel, int cloth) {
        switch (pixel) {
            case 'd': return cloth;
            case 'D': return shade(cloth);
            case 'h': return 0xFFD9B53A; // hay
            case 'H': return 0xFFA9841F;
            case 'c': return 0xFFF8D33F; // gold
            case 'C': return 0xFFC08A1E;
            case 'k': return 0xFF1D1D24; // black
            case 'K': return 0xFF44444F;
            case 'w': return 0xFFF4F6F6; // white
            case 'W': return 0xFFC4CCCC;
            case 'g': return 0xFF4F8A2B; // leaves
            case 'p': return 0xFFF08CB0; // petals, and the crown's jewels
            case 'y': return 0xFFF7D23E;
            case 'o': return 0xFFE8801D;
            case 'b': return 0xFF3A7FDB;
            case 'm': return 0xFFC74EBD;
            default: return 0xFFC8322B; // r
        }
    }

    private static int shade(int color) {
        int r = ((color >> 16) & 0xFF) * 7 / 10, g = ((color >> 8) & 0xFF) * 7 / 10, b = (color & 0xFF) * 7 / 10;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
