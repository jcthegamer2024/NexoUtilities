package org.sylvarion.nexoutilities.launchpad;

import org.bukkit.util.Vector;

record LaunchVelocity(double vertical, double horizontal) {
    static final double MAX_SPEED = 3.9;
    private static final double GRAVITY = 0.08;
    private static final double VERTICAL_DRAG = 0.98;
    private static final double AIR_DRAG = 0.91;
    private static final double GROUND_DRAG = 0.6 * AIR_DRAG;

    static LaunchVelocity calculate(double height, double distance) {
        if (!Double.isFinite(height) || !Double.isFinite(distance) || height < 0 || distance < 0
                || (height == 0 && distance == 0)) {
            throw new IllegalArgumentException("distances must be finite and non-negative, with at least one above zero");
        }
        if (height > apex(MAX_SPEED)) throw tooFast();

        double vertical = 0;
        double travelFactor = 1 / (1 - GROUND_DRAG);
        if (height > 0) {
            double low = 0;
            double high = MAX_SPEED;
            for (int i = 0; i < 48; i++) {
                double middle = (low + high) / 2;
                if (apex(middle) < height) low = middle;
                else high = middle;
            }
            vertical = high;
            travelFactor = airTravelFactor(vertical);
        }
        double horizontal = distance / travelFactor;
        if (Math.hypot(vertical, horizontal) > MAX_SPEED) throw tooFast();
        return new LaunchVelocity(vertical, horizontal);
    }

    private static IllegalArgumentException tooFast() {
        return new IllegalArgumentException("distances require a launch speed above " + MAX_SPEED + " blocks per tick");
    }

    private static double apex(double speed) {
        double height = 0;
        for (; speed > 0; speed = nextVertical(speed)) height += speed;
        return height;
    }

    private static double airTravelFactor(double speed) {
        double height = 0;
        double distance = 0;
        double horizontal = 1;
        while (height + speed > 0) {
            height += speed;
            speed = nextVertical(speed);
            distance += horizontal;
            horizontal *= AIR_DRAG;
        }
        return distance + horizontal * (height / -speed);
    }

    private static double nextVertical(double speed) {
        return (speed - GRAVITY) * VERTICAL_DRAG;
    }

    Vector atYaw(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vector(-Math.sin(angle) * horizontal, vertical, Math.cos(angle) * horizontal);
    }
}
