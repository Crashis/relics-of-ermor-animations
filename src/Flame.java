package cz.sturc.caliburn;

/** One effect of one player: whether it is lit and how far it has grown. */
public final class Flame {
    boolean burning;
    private float progress;
    private long updated;
    long started;

    void light(boolean on, long now, float light, float fade) {
        advance(now, light, fade);
        if (on && !burning && progress == 0) started = now;
        burning = on;
    }

    float advance(long now, float light, float fade) {
        float change = (now - updated) / (burning ? light : -fade);
        updated = now;
        return progress = Math.clamp(progress + change, 0f, 1f);
    }

    void reset() {
        burning = false;
        progress = 0;
    }

    boolean rests() { return !burning && progress == 0; }
}
