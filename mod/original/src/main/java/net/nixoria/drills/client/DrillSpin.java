package net.nixoria.drills.client;

/** Frame-rate independent rotation; accelerates and coasts smoothly. */
final class DrillSpin {
    static final double IDLE_SPEED = 90; // 1 revolution every 4 seconds
    static final double MINING_SPEED = 1440; // 4 revolutions per second
    private long previous = Long.MIN_VALUE;
    private double angle;
    private double speed = IDLE_SPEED;

    float update(long now, boolean mining) {
        if (previous != Long.MIN_VALUE) {
            double dt = Math.max(0, Math.min(0.10, (now - previous) / 1e9));
            double target = mining ? MINING_SPEED : IDLE_SPEED;
            // Exact integral of exponential convergence, so speed changes smoothly.
            double blend = -Math.expm1(-12 * dt);
            angle = (angle + target * dt + (speed - target) * blend / 12) % 360;
            speed += (target - speed) * blend;
        }
        previous = now;
        return (float)angle;
    }
}
