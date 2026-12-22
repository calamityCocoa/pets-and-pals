package io.github.aaronateataco.petsandpals.gui;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.Friendship;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.mob.PetLife;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

/**
 * The pet's interaction menu: crouch and right-click your pet, or press the Pet Menu key.
 * Pet it, ask for one of the tricks your bond has unlocked, call it over, or open the
 * Menagerie. Tricks only ever happen when you ask for them here.
 */
public class PetInteractScreen extends Screen {

    private static final int WIDTH = 150;

    private final AbstractPet pet;

    public PetInteractScreen(AbstractPet pet) {
        super(Component.literal(pet != null && pet.getCustomName() != null ? pet.getCustomName().getString() : "Your pet"));
        this.pet = pet;
    }

    /** Opens the menu for the pet that's out, if there is one. */
    public static void open(AbstractPet pet) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (pet == null || pet.isRemoved() || mc.player == null || ClientCompat.screen(mc) != null) return;
        ClientCompat.setScreen(mc, new PetInteractScreen(pet));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        if (this.pet == null) {
            this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                    .bounds((this.width - WIDTH) / 2, this.height / 2, WIDTH, 20).build());
            return;
        }
        int left = (this.width - WIDTH) / 2;
        int half = (WIDTH - 4) / 2;
        int y = this.height / 2 - 52;

        this.addRenderableWidget(Button.builder(Component.literal("Pet"), b -> {
            this.onClose();
            this.pet.life().onPetted();
        }).bounds(left, y, WIDTH, 20).tooltip(Tooltip.create(Component.literal("Give your pet some love"))).build());
        y += 26;

        int level = CONFIG == null ? 0 : Friendship.levelFor(Friendship.points(CONFIG.activePet));
        PetLife.Trick[] tricks = PetLife.Trick.values();
        for (int i = 0; i < tricks.length; i++) {
            PetLife.Trick trick = tricks[i];
            boolean open = trick.unlocked(level);
            int third = (WIDTH - 4) / 3;
            int x = left + (i % 3) * (third + 2);
            Button button = this.addRenderableWidget(Button.builder(Component.literal(trick.label), b -> {
                // close first so the trick plays out in the world, not behind the menu
                this.onClose();
                this.pet.life().doTrick(trick);
            }).bounds(x, y + (i / 3) * 22, third, 20).tooltip(Tooltip.create(Component.literal(open
                    ? "Ask your pet to " + trick.label.toLowerCase(Locale.ROOT)
                    : "Unlocks when your pet is your " + Friendship.levelName(trick.minLevel)))).build());
            button.active = open;
        }
        y += ((tricks.length + 2) / 3) * 22 + 4;

        this.addRenderableWidget(Button.builder(Component.literal("Come here"), b -> {
            this.onClose();
            Central.callPet();
        }).bounds(left, y, half, 20).tooltip(Tooltip.create(Component.literal("Bring your pet back to your side"))).build());
        this.addRenderableWidget(Button.builder(Component.literal("Menagerie..."), b -> {
            if (this.minecraft != null) ClientCompat.setScreen(this.minecraft, new MenagerieScreen(null));
        }).bounds(left + WIDTH - half, y, half, 20).build());
        y += 26;
        Button nextLook = this.addRenderableWidget(Button.builder(Component.literal("Next look"), b -> {
            this.onClose();
            String said = io.github.aaronateataco.petsandpals.locker.Locker.wearNext();
            if (this.minecraft != null && this.minecraft.player != null) {
                ClientCompat.tell(this.minecraft.player, Component.literal("\u00a7b[Pets&Pals] \u00a77" + said));
            }
        }).bounds(left, y, half, 20).tooltip(Tooltip.create(Component.literal(
                "Changes to the next look saved in your locker"))).build());
        nextLook.active = io.github.aaronateataco.petsandpals.locker.Locker.next() != null;
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                .bounds(left + WIDTH - half, y, half, 20).build());
    }

    @Override
    //? if >=26.4 {
    /*public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
    *///?} else if >=26.1 {
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    //?} else if >=1.20 {
    /*public void render(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    *///?} else {
    /*public void render(com.mojang.blaze3d.vertex.@NotNull PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(poseStack);
        super.render(poseStack, mouseX, mouseY, partialTick);
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(poseStack);
    *///?}
        int top = this.height / 2 - 52;
        String bond = Friendship.levelName(CONFIG == null ? 0 : Friendship.levelFor(Friendship.points(CONFIG.activePet)));
        graphics.text(this.font, this.title, this.width / 2 - this.font.width(this.title) / 2, top - 26, 0xFFFFFFFF);
        Component sub = Component.literal(bond);
        graphics.text(this.font, sub, this.width / 2 - this.font.width(sub) / 2, top - 14, 0xFFFFAAFF);
    }
}
