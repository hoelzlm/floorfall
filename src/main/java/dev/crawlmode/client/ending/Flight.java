package dev.crawlmode.client.ending;

import dev.crawlmode.engine.ending.ShardMotion;
import org.joml.Matrix4f;

interface Flight {
    void move(Matrix4f pose, double age);

    double lasts();

    record Breaking(ShardMotion motion, double lasts) implements Flight {
        @Override
        public void move(Matrix4f pose, double age) {
            ShardMotion.Pose at = motion.at(age);
            pose.translate(0, (float) at.up(), 0).rotateX((float) Math.toRadians(at.tiltX())).rotateZ((float) Math.toRadians(at.tiltZ()));
        }
    }

    record Dropping(double height, double hangs, double spinX, double spinZ) implements Flight {
        private static final double GRAVITY = 0.04;

        @Override
        public void move(Matrix4f pose, double age) {
            double falls = Math.max(0, age - hangs);
            double loose = Math.min(1, age / hangs);
            double jitter = 0.05 * loose * (falls > 0 ? 0 : 1);
            pose.translate((float) (jitter * Math.sin(age * 2.7)), (float) (-GRAVITY * falls * falls - 0.18 * loose), (float) (jitter * Math.cos(age * 3.1)))
                    .rotateX((float) (0.05 * loose * spinX + falls * spinX * 0.05)).rotateZ((float) (0.05 * loose * spinZ + falls * spinZ * 0.05));
        }

        @Override
        public double lasts() {
            return hangs + Math.sqrt(height / GRAVITY);
        }
    }

    record Tipping(float axisX, float axisZ, double hangs, double takes) implements Flight {
        @Override
        public void move(Matrix4f pose, double age) {
            double share = Math.clamp((age - hangs) / takes, 0, 1);
            double angle = 0.07 * Math.min(1, age / hangs) + 1.45 * share * share;
            pose.rotate((float) angle, axisX, 0, axisZ);
        }

        @Override
        public double lasts() {
            return hangs + takes;
        }
    }

    record Thrown(double speedX, double speedY, double speedZ, double spin, double lasts) implements Flight {
        private static final double GRAVITY = 0.035;

        @Override
        public void move(Matrix4f pose, double age) {
            pose.translate((float) (speedX * age), (float) (speedY * age - GRAVITY * age * age), (float) (speedZ * age))
                    .rotate((float) (spin * age), 0.6F, 0.48F, 0.64F);
        }
    }
}
