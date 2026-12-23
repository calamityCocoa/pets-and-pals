package io.github.aaronateataco.petsandpals.mob;

/**
 * The pet's body language: small whole-body movements layered on top of whatever model it has,
 * so every pet breathes, leans into turns, squashes when it lands, shakes itself dry and can
 * do a flip, without a hand-made animation per mob. Only numbers live here (no Minecraft
 * classes), and the renderers apply them around the pet's feet or middle (see BodyPose).
 */
public final class PetBody {

    static final int SHAKE_TICKS = 18;
    static final int WIGGLE_TICKS = 22;
    static final int NIBBLE_TICKS = 30;
    static final int TILT_TICKS = 36;
    static final int FLIP_TICKS = 14;

    private int age;
    /** How far the body is stretched (+) or squashed (-), as a fraction of its height. */
    private float stretch, stretchO, stretchSpeed;
    private float lean, leanO;
    private float droop, droopO;
    private boolean drooping;
    private float settle, settleO;
    private boolean settled;
    private boolean wasOnGround = true;
    private double lastFallSpeed;
    private boolean asleep, lively = true;

    // counted down; 0 = not playing
    private int shake, wiggle, nibble, tilt, flip;
    private int tiltSide = 1;
    private PetHabit habit;
    private int habitAge;

    /**
     * One game tick.
     *
     * @param lively    false leaves only the movements that were asked for (tricks)
     * @param onGround  standing on something (also true for pets that hover or ride)
     * @param motionY   vertical speed in blocks per tick
     * @param yawChange degrees the body turned this tick, right is positive
     */
    public void tick(boolean lively, boolean onGround, double motionY, float yawChange, boolean asleep) {
        this.age++;
        this.lively = lively;
        this.asleep = asleep;
        this.stretchO = this.stretch;
        this.leanO = this.lean;
        this.droopO = this.droop;
        this.settleO = this.settle;
        if (this.shake > 0) this.shake--;
        if (this.wiggle > 0) this.wiggle--;
        if (this.nibble > 0) this.nibble--;
        if (this.tilt > 0) this.tilt--;
        if (this.flip > 0) this.flip--;
        if (this.habit != null && ++this.habitAge >= this.habit.ticks) this.habit = null;

        // a damped spring: stretches while airborne, squashes on landing, settles in half a second
        float target = onGround ? 0.0F : clamp((float) Math.abs(motionY) * 0.25F, 0.0F, 0.12F);
        if (onGround && !this.wasOnGround) {
            this.stretchSpeed -= clamp((float) this.lastFallSpeed * 0.45F, 0.0F, 0.14F);
        }
        this.stretchSpeed = (this.stretchSpeed + (target - this.stretch) * 0.35F) * 0.6F;
        this.stretch = clamp(this.stretch + this.stretchSpeed, -0.25F, 0.2F);
        this.wasOnGround = onGround;
        this.lastFallSpeed = Math.max(0.0, -motionY);

        this.lean += (clamp(yawChange * 0.7F, -10.0F, 10.0F) - this.lean) * 0.25F;
        this.settle += ((this.settled ? 1.0F : 0.0F) - this.settle) * 0.3F;
        this.droop += ((this.drooping ? 1.0F : 0.0F) - this.droop) * 0.12F;
    }

    /** Shakes water off, like a wet dog. */
    public void shake() {
        this.shake = SHAKE_TICKS;
    }

    /** A pleased little wiggle. */
    public void wiggle() {
        this.wiggle = WIGGLE_TICKS;
    }

    /** Head-down munching. */
    void nibble() {
        this.nibble = NIBBLE_TICKS;
    }

    /** Leans its head and body to one side, curious. */
    void tilt() {
        if (this.tilt > 0) return;
        this.tilt = TILT_TICKS;
        this.tiltSide = -this.tiltSide;
    }

    void flip() {
        this.flip = FLIP_TICKS;
    }

    /** Starts a habit from the beginning. */
    public void play(PetHabit habit) {
        this.habit = habit;
        this.habitAge = 0;
    }

    /** The habit it's in the middle of, or null. */
    public PetHabit habit() {
        return this.habit;
    }

    private float habitProgress(float partial) {
        return clamp((this.habitAge + partial) / this.habit.ticks, 0.0F, 1.0F);
    }

    /** Sad and low, until told otherwise. */
    void setDrooping(boolean drooping) {
        this.drooping = drooping;
    }

    /** Hunkers down low: how pets whose model has no sitting pose sit and nap. */
    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    /** How sad it looks, 0 to 1. */
    public float droopAmount(float partial) {
        return this.lively ? lerp(partial, this.droopO, this.droop) : 0.0F;
    }

    public boolean isFlipping() {
        return this.flip > 0;
    }

    /** Height multiplier; the width changes the other way so the pet keeps its volume. */
    public float heightScale(float partial) {
        float low = 1.0F - 0.22F * lerp(partial, this.settleO, this.settle); // sitting is a trick too
        if (this.habit != null) low += this.habit.height(this.habitProgress(partial));
        if (!this.lively) return low;
        float breath = this.asleep
                ? (float) Math.sin((this.age + partial) * 0.07F) * 0.03F
                : (float) Math.sin((this.age + partial) * 0.12F) * 0.012F;
        return low + breath + lerp(partial, this.stretchO, this.stretch) - 0.08F * lerp(partial, this.droopO, this.droop);
    }

    public float widthScale(float partial) {
        return clamp(1.0F / (float) Math.sqrt(this.heightScale(partial)), 0.8F, 1.1F);
    }

    /** Degrees the body rolls to its right. */
    public float roll(float partial) {
        float roll = this.habit == null ? 0.0F : this.habit.roll(this.habitProgress(partial));
        if (!this.lively) return roll;
        return roll + lerp(partial, this.leanO, this.lean)
                + wave(this.shake, SHAKE_TICKS, partial, 2.0F) * 13.0F
                + wave(this.wiggle, WIGGLE_TICKS, partial, 1.1F) * 6.0F
                + envelope(this.tilt, TILT_TICKS, partial) * 11.0F * this.tiltSide;
    }

    /** Degrees the body turns to its right, on top of the way it faces. */
    public float yaw(float partial) {
        return this.habit == null ? 0.0F : this.habit.yaw(this.habitProgress(partial));
    }

    /** Degrees the nose points up; a flip goes all the way round. */
    public float pitch(float partial) {
        float pitch = this.habit == null ? 0.0F : this.habit.pitch(this.habitProgress(partial));
        if (this.flip > 0) {
            float t = progress(this.flip, FLIP_TICKS, partial);
            pitch += 360.0F * t * t * (3.0F - 2.0F * t);
        }
        if (!this.lively) return pitch;
        pitch -= 8.0F * lerp(partial, this.droopO, this.droop);
        pitch -= 12.0F * envelope(this.nibble, NIBBLE_TICKS, partial)
                * (0.6F + 0.4F * (float) Math.sin(progress(this.nibble, NIBBLE_TICKS, partial) * NIBBLE_TICKS * 0.9F));
        return pitch;
    }

    /** 0 at the start of a movement, 1 at its end (1 when it isn't playing). */
    private static float progress(int left, int total, float partial) {
        return left <= 0 ? 1.0F : clamp((total - left + partial) / total, 0.0F, 1.0F);
    }

    /** Fades in quickly and out again, 0 when not playing. */
    private static float envelope(int left, int total, float partial) {
        if (left <= 0) return 0.0F;
        return (float) Math.sin(progress(left, total, partial) * Math.PI);
    }

    private static float wave(int left, int total, float partial, float speed) {
        if (left <= 0) return 0.0F;
        return envelope(left, total, partial) * (float) Math.sin((total - left + partial) * speed);
    }

    private static float lerp(float t, float from, float to) {
        return from + (to - from) * t;
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }
}
