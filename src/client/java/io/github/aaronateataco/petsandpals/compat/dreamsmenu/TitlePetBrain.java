package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import io.github.aaronateataco.petsandpals.mob.PetBody;
import io.github.aaronateataco.petsandpals.mob.PetHabit;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * What your pet does on a title screen: stands by you, looks around, strolls to another spot,
 * sits down for a bit. Only maths, no Minecraft classes, so it can be unit tested. Distances
 * are blocks, times are seconds and angles are Minecraft's (degrees, yaw 0 looks along +z).
 */
public final class TitlePetBrain {

    /** The scene's ground. */
    public interface Floor {
        /** How high the ground is there, or NaN where nothing can stand. */
        float height(float x, float z);
    }

    /** What the camera sees. */
    public interface View {
        /** How much of a pet standing there would be in plain view, from 0 to 1. */
        float shows(Vector3f spot);
    }

    static final float WALK_SPEED = 1.1F;
    private static final float TURN_SPEED = 260.0F;
    private static final float HEAD_SPEED = 160.0F;
    private static final float MAX_HEAD_TURN = 50.0F;
    private static final float PLAYER_GAP = 0.65F;
    private static final float ANIMAL_GAP = 0.8F;
    private static final float CAMERA_GAP = 1.6F;
    private static final float MAX_STEP = 0.3F;
    private static final float JOY_SECONDS = 1.2F;
    private static final float HOP_SECONDS = 0.38F;
    private static final float TICK = 0.05F;

    /** Things to do; it picks one itself every few seconds. */
    public enum Idea { STROLL, SIT, WATCH_YOU, HABIT }

    private final Random random;
    public final Vector3f pos = new Vector3f();
    public float yaw, headYaw, headPitch;
    public float limbPos, limbSpeed;
    public float age;
    private boolean placed;
    private Vector3f goal;
    private float nextIdea = 5.0F;
    private float nextLook = 1.0F;
    private float sitFor;
    private float watchPlayerFor;
    private float joy;
    /** How big and what kind of pet it is, see {@link #become}. */
    private float width = 0.6F;
    private boolean hops;
    private PetHabit habit;
    /** The same body language pets have in a world: breathing, leaning into turns, habits. */
    private final PetBody body = new PetBody();
    public boolean lively = true;
    /** For pets without a sitting pose of their own: they hunker down instead. */
    public boolean hunkers;
    /** How far its head sticks out in front of it, in blocks, if that's far. */
    public float snout;
    private float tickTime, tickYaw, tickLift;
    private float sitAmount;
    private float pace;
    /** How far through a hop it is, 0 on the ground. */
    private float hop;
    private Idea asked;
    /** Set while it moves in the place of one of the scene's animals, see {@link #follow}. */
    private float carried;
    /** How far it went past the animal's own spot. */
    private final Vector3f extra = new Vector3f();
    private static final float EXTRA_SPEED = 0.8F;
    private static final float JUMP = 0.12F;
    private float nextHabit = 4.0F;
    /** Whether it has a sitting pose. The others stay on their feet while the scene's animal sits. */
    public boolean sits;
    private boolean habitDue;
    private float wiggleIn;
    /** How far the wolf's head is in front of the spot it stands on; your hand reaches there. */
    private static final float REACH = 0.55F;
    private final List<Idea> ideas = new ArrayList<>();

    public TitlePetBrain(Random random) {
        this.random = random;
    }

    /** Tells it which pet it is now. */
    public void become(PetHabit habit, float width, boolean hops) {
        if (Math.abs(width - this.width) > 0.15F) {
            // a pet of another size may not fit where the last one stood
            this.placed = false;
            this.goal = null;
        }
        this.habit = habit;
        this.width = width;
        this.hops = hops;
        if (!hops) this.hop = 0.0F;
    }

    /** Makes it do something now instead of when it feels like it. */
    public void ask(Idea idea) {
        this.asked = idea;
        this.sitFor = 0.0F;
    }

    public PetBody body() {
        return this.body;
    }

    /** How far it is between two ticks of its body language. */
    public float partialTick() {
        return this.tickTime / TICK;
    }

    /** From 0 standing to 1 sitting. */
    public float sitAmount() {
        return this.sitAmount * this.sitAmount * (3.0F - 2.0F * this.sitAmount);
    }

    /** From 0 to 1 through a hop, 0 when it's on the ground. */
    public float hop() {
        return this.hop;
    }

    /** How high it is off the ground, from hopping along or for joy. */
    public float lift() {
        float along = (float) Math.sin(this.hop * Math.PI) * 0.2F;
        float joyful = Math.abs((float) Math.sin((JOY_SECONDS - this.joy) * 10.5F)) * this.joy() * 0.3F;
        return along + joyful + this.carried;
    }

    /** False until there was room for it in the scene. */
    public boolean placed() {
        return this.placed;
    }

    public boolean walking() {
        return this.goal != null;
    }

    public boolean sitting() {
        return this.sitFor > 0.0F;
    }

    /** From 1 right after being petted down to 0. */
    public float joy() {
        return this.joy / JOY_SECONDS;
    }

    public void pet() {
        this.joy = JOY_SECONDS;
        this.body.wiggle();
        this.sitFor = 0.0F;
        this.goal = null;
        this.watchPlayerFor = 0.0F;
        this.nextIdea = Math.max(this.nextIdea, 4.0F);
    }

    public void update(float dt, Floor floor, View view, Vector3f player, Vector3f eye, List<Vector3f> animals) {
        this.age += dt;
        this.joy = Math.max(0.0F, this.joy - dt);
        this.sitFor = Math.max(0.0F, this.sitFor - dt);
        this.watchPlayerFor = Math.max(0.0F, this.watchPlayerFor - dt);
        if (!this.placed) {
            Vector3f spot = this.pickSpot(floor, view, player, eye, animals, false);
            if (spot == null) return;
            this.pos.set(spot);
            this.yaw = this.headYaw = yawTo(this.pos, eye);
            this.placed = true;
        }
        this.think(dt, floor, view, player, eye, animals);
        this.move(dt, player, eye);
        this.carried = 0.0F;
        this.live(dt, this.sitFor > 0.0F && this.goal == null ? 1.0F : 0.0F);
        float ground = floor.height(this.pos.x, this.pos.z);
        if (!Float.isNaN(ground)) this.pos.y += (ground - this.pos.y) * Math.min(1.0F, dt * 14.0F);
    }

    /** What one of the scene's own animals is doing at the moment. */
    public static final class Lead {
        public final Vector3f pos = new Vector3f();
        /** The head's turn and pitch are relative to the body. */
        public float yaw, headTurn, headPitch;
        public float lift, sit;
        public boolean petted;
    }

    /**
     * Instead of {@link #update}: goes where the animal goes, on its own legs. How it moves them
     * comes from how far it really went, as in a world, so its feet never slide or run on the spot.
     */
    public void follow(float dt, Lead lead) {
        this.age += dt;
        this.joy = Math.max(0.0F, this.joy - dt);
        this.goal = null;
        this.sitFor = 0.0F;
        this.asked = null;
        boolean arrives = !this.placed || flat(this.pos, lead.pos) > 3.0F;

        // short pets take a few more steps to your hand, or you'd be petting the air; long ones stay back
        double way = Math.toRadians(lead.yaw);
        float gap = lead.petted ? Math.max(0.0F, REACH - this.width * 0.5F) - this.snout : 0.0F;
        Vector3f more = new Vector3f((float) -Math.sin(way) * gap, 0.0F, (float) Math.cos(way) * gap).sub(this.extra);
        float left = more.length(), most = EXTRA_SPEED * dt;
        this.extra.add(left > most ? more.mul(most / left) : more);

        float oldX = this.pos.x, oldZ = this.pos.z, oldYaw = this.yaw;
        this.pos.set(lead.pos).add(this.extra);
        this.yaw = lead.yaw;
        if (arrives) {
            this.placed = true;
            this.tickYaw = this.yaw;
            this.limbSpeed = this.pace = 0.0F;
        } else if (dt > 0.0F) {
            float dx = this.pos.x - oldX, dz = this.pos.z - oldZ;
            float speed = (float) Math.sqrt(dx * dx + dz * dz) / dt;
            float turning = Math.abs(wrap(this.yaw - oldYaw)) / dt;
            // a step or two to turn on the spot as well
            float stride = Math.min(1.0F, Math.max(speed * 0.35F, Math.min(0.3F, turning / 700.0F)));
            float ease = 1.0F - (float) Math.exp(-dt * 10.0F);
            this.limbSpeed += (stride - this.limbSpeed) * ease;
            this.pace += (Math.min(1.0F, speed) - this.pace) * ease;
        }
        if (this.limbSpeed < 0.005F) this.limbSpeed = 0.0F;
        this.limbPos += this.limbSpeed * dt * 20.0F;
        this.headYaw = lead.yaw + Math.max(-MAX_HEAD_TURN, Math.min(MAX_HEAD_TURN, lead.headTurn));
        this.headPitch = Math.max(-40.0F, Math.min(40.0F, lead.headPitch));
        // the wolf's gallop bounces a little all the time; only a real jump leaves the ground
        this.carried = lead.lift > JUMP ? lead.lift : 0.0F;

        boolean still = this.pace < 0.1F && this.carried == 0.0F && !lead.petted;
        if (!still || !this.lively || this.habit == null) {
            this.habitDue = false;
            this.nextHabit = Math.max(this.nextHabit, 2.0F);
        } else if (this.body.habit() == null) {
            // the wolf sits for ages; a pet that can't has something to do more often
            this.nextHabit -= dt;
            if (this.nextHabit <= 0.0F) this.habitDue = true;
        }
        if (this.habitDue && this.sitAmount <= 0.05F) {
            this.habitDue = false;
            this.nextHabit = (this.sits ? 16.0F : 6.0F) + this.random.nextFloat() * 8.0F;
            this.body.play(this.habit);
        }
        // it stands up for its habit and sits down again after
        boolean up = !this.sits || this.habitDue || this.body.habit() != null;
        this.wiggleIn -= dt;
        if (lead.petted && this.wiggleIn <= 0.0F) {
            this.wiggleIn = 2.5F;
            this.body.wiggle();
        }
        this.live(dt, up ? 0.0F : lead.sit);
    }

    /** Plays its habit once it's up on its feet, if it isn't busy. */
    public void showOff() {
        this.habitDue = true;
    }

    /** Shakes the snow off. */
    public void shake() {
        this.body.shake();
    }

    private void live(float dt, float sit) {
        this.sitAmount += Math.max(-dt * 2.2F, Math.min(dt * 2.2F, sit - this.sitAmount));
        if (this.hops && (this.hop > 0.0F || this.pace > 0.3F)) {
            this.hop += dt / HOP_SECONDS;
            if (this.hop >= 1.0F) this.hop = this.pace > 0.3F ? this.hop % 1.0F : 0.0F;
        }
        this.body.setSettled(this.hunkers && sit > 0.5F);
        this.tickTime += dt;
        while (this.tickTime >= TICK) {
            this.tickTime -= TICK;
            float lift = this.lift();
            this.body.tick(this.lively, lift < 0.01F, lift - this.tickLift, wrap(this.yaw - this.tickYaw), false);
            this.tickLift = lift;
            this.tickYaw = this.yaw;
        }
    }

    private void think(float dt, Floor floor, View view, Vector3f player, Vector3f eye, List<Vector3f> animals) {
        if (this.goal != null || this.joy > 0.0F || this.body.habit() != null) return;
        // make way when one of the scene's own animals (or you) comes through
        if (this.crowded(this.pos, player, animals, 0.7F)) {
            this.goal = this.pickSpot(floor, view, player, eye, animals, true);
            if (this.goal != null) this.sitFor = 0.0F;
            return;
        }
        // come back into the picture, for example after the window got narrower
        this.nextLook -= dt;
        if (this.nextLook <= 0.0F) {
            this.nextLook = 1.0F;
            float now = view.shows(this.pos);
            if (now < 0.7F) {
                Vector3f spot = this.pickSpot(floor, view, player, eye, animals, true);
                if (spot != null && view.shows(spot) > now + 0.2F) {
                    this.goal = spot;
                    this.sitFor = 0.0F;
                    return;
                }
            }
        }
        if (this.sitFor > 0.0F) return;
        this.nextIdea -= dt;
        Idea idea = this.asked;
        if (idea == null) {
            if (this.nextIdea > 0.0F) return;
            // everything once before anything again, in a random order
            if (this.ideas.isEmpty()) this.ideas.addAll(Arrays.asList(Idea.values()));
            idea = this.ideas.remove(this.random.nextInt(this.ideas.size()));
        }
        if (idea == Idea.HABIT && this.sitAmount > 0.0F) {
            this.asked = idea; // once it's up
            return;
        }
        this.asked = null;
        this.nextIdea = 5.0F + this.random.nextFloat() * 7.0F;
        switch (idea) {
            case STROLL:
                this.goal = this.pickSpot(floor, view, player, eye, animals, true);
                break;
            case SIT:
                this.sitFor = 6.0F + this.random.nextFloat() * 6.0F;
                break;
            case HABIT:
                if (this.habit != null && this.lively) {
                    this.body.play(this.habit);
                    break;
                }
                // fall through
            default:
                this.watchPlayerFor = 3.0F + this.random.nextFloat() * 2.0F;
        }
    }

    private void move(float dt, Vector3f player, Vector3f eye) {
        float wantPace = 0.0F;
        // it gets up before it walks off
        if (this.goal != null && this.sitAmount <= 0.05F) {
            float dx = this.goal.x - this.pos.x, dz = this.goal.z - this.pos.z;
            float left = (float) Math.sqrt(dx * dx + dz * dz);
            if (left < 0.04F) {
                this.goal = null;
            } else {
                float turn = turnTowards(this.yaw, yawTo(this.pos, this.goal), TURN_SPEED, dt);
                this.yaw = turn;
                // turn first, then set off
                if (Math.abs(wrap(yawTo(this.pos, this.goal) - this.yaw)) < 35.0F) {
                    // sets off and slows down gently
                    wantPace = Math.min(1.0F, 0.25F + left * 2.5F);
                    float step = Math.min(left, WALK_SPEED * Math.max(0.15F, this.pace) * dt);
                    this.pos.x += dx / left * step;
                    this.pos.z += dz / left * step;
                }
            }
        }
        this.pace += (wantPace - this.pace) * Math.min(1.0F, dt * 9.0F);
        this.limbSpeed = 0.6F * this.pace;
        this.limbPos += this.limbSpeed * dt * 20.0F;

        Vector3f look = this.watchPlayerFor > 0.0F ? new Vector3f(player).add(0.0F, 1.5F, 0.0F) : eye;
        float wantHead = this.goal != null ? this.yaw : yawTo(this.pos, look);
        if (this.goal == null && this.sitFor <= 0.0F && Math.abs(wrap(wantHead - this.yaw)) > MAX_HEAD_TURN * 0.7F) {
            this.yaw = turnTowards(this.yaw, wantHead, TURN_SPEED * 0.6F, dt);
        }
        this.headYaw = turnTowards(this.headYaw, wantHead, HEAD_SPEED, dt);
        float off = wrap(this.headYaw - this.yaw);
        if (Math.abs(off) > MAX_HEAD_TURN) this.headYaw = this.yaw + Math.copySign(MAX_HEAD_TURN, off);
        float dx = look.x - this.pos.x, dz = look.z - this.pos.z;
        float pitch = this.goal != null ? 0.0F
                : (float) -Math.toDegrees(Math.atan2(look.y - this.pos.y - 0.5F, Math.sqrt(dx * dx + dz * dz)));
        this.headPitch += (Math.max(-30.0F, Math.min(30.0F, pitch)) - this.headPitch) * Math.min(1.0F, dt * 5.0F);
    }

    /**
     * The best free spot around you: a step to one side and slightly nearer the camera, where it
     * is in full view. Null if there's no room. {@code stroll}: somewhere else it can walk to.
     */
    private Vector3f pickSpot(Floor floor, View view, Vector3f player, Vector3f eye, List<Vector3f> animals, boolean stroll) {
        float cx = eye.x - player.x, cz = eye.z - player.z;
        float length = (float) Math.sqrt(cx * cx + cz * cz);
        if (length < 0.01F) return null;
        cx /= length;
        cz /= length;
        Vector3f best = null;
        float bestScore = Float.NEGATIVE_INFINITY;
        List<Vector3f> options = new ArrayList<>();
        for (int ring = 0; ring < 4; ring++) {
            float radius = Math.max(0.9F, this.playerGap() + 0.1F) + ring * 0.35F;
            for (int i = 0; i < 24; i++) {
                double angle = Math.PI * 2.0 * i / 24;
                options.add(new Vector3f(player.x + (float) Math.sin(angle) * radius, player.y,
                        player.z + (float) Math.cos(angle) * radius));
            }
        }
        for (Vector3f spot : options) {
            if (!this.free(floor, spot, player, eye, animals)) continue;
            if (stroll && (flat(spot, this.pos) < 0.7F || !this.clearWay(floor, spot, player))) continue;
            float ox = spot.x - player.x, oz = spot.z - player.z;
            float front = ox * cx + oz * cz;
            float side = Math.abs(ox * cz - oz * cx);
            float score = -Math.abs(side - Math.max(1.2F, this.playerGap() + 0.1F)) - Math.abs(front - 0.5F) * 0.7F;
            score -= 10.0F * (1.0F - view.shows(spot));
            if (stroll) score += this.random.nextFloat() * 1.2F;
            if (score > bestScore) {
                bestScore = score;
                best = spot.setComponent(1, floor.height(spot.x, spot.z));
            }
        }
        return best;
    }

    private boolean free(Floor floor, Vector3f spot, Vector3f player, Vector3f eye, List<Vector3f> animals) {
        return onFloor(floor, spot.x, spot.z, player.y) && flat(spot, eye) > CAMERA_GAP && !crowded(spot, player, animals, 1.0F);
    }

    /** Whether the spot and a little room around it can be stood on, without climbing anything. */
    private boolean onFloor(Floor floor, float x, float z, float level) {
        float r = Math.max(0.2F, this.width * 0.35F);
        for (int i = 0; i < 4; i++) {
            float ground = floor.height(x + (i % 2 == 0 ? -r : r), z + (i < 2 ? -r : r));
            if (!(Math.abs(ground - level) <= MAX_STEP)) return false; // also when it's NaN
        }
        return true;
    }

    /** Big pets keep more distance, so they stand beside you and not in front of you. */
    private float playerGap() {
        return Math.max(PLAYER_GAP, 0.3F + this.width * 0.8F);
    }

    private boolean crowded(Vector3f spot, Vector3f player, List<Vector3f> animals, float share) {
        if (flat(spot, player) < this.playerGap() * share) return true;
        for (Vector3f animal : animals) {
            if (flat(spot, animal) < (ANIMAL_GAP + Math.max(0.0F, this.width - 0.7F)) * share) return true;
        }
        return false;
    }

    private boolean clearWay(Floor floor, Vector3f to, Vector3f player) {
        int steps = Math.max(1, (int) (flat(this.pos, to) / 0.15F));
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            Vector3f at = new Vector3f(this.pos).lerp(to, t);
            if (!onFloor(floor, at.x, at.z, player.y) || flat(at, player) < this.playerGap() * 0.8F) return false;
        }
        return true;
    }

    static float flat(Vector3f a, Vector3f b) {
        float dx = a.x - b.x, dz = a.z - b.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    static float yawTo(Vector3f from, Vector3f to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    static float wrap(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) d -= 360.0F;
        if (d < -180.0F) d += 360.0F;
        return d;
    }

    /** Turns at most {@code speed} degrees a second, slowing down before it gets there. */
    private static float turnTowards(float from, float to, float speed, float dt) {
        float d = wrap(to - from);
        float most = Math.min(speed, 8.0F + Math.abs(d) * 7.0F) * dt;
        return from + Math.max(-most, Math.min(most, d));
    }
}
