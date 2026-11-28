package com.micheanl.netcraftmod.client.model.scene;

import java.util.Objects;

public sealed interface Playback {
    double tick(Animation animation, double seconds);

    Sampling sampling();

    enum Sampling {
        INTERPOLATE, HOLD
    }

    record Frame(double number, Sampling sampling) implements Playback {
        public Frame {
            checkFrame(number);
            Objects.requireNonNull(sampling, "sampling");
        }

        @Override
        public double tick(Animation animation, double seconds) {
            return Math.min(number, animation.duration());
        }
    }

    record TimelineFrame(double number, double framesPerSecond, Sampling sampling) implements Playback {
        public TimelineFrame {
            checkFrame(number);
            if (!Double.isFinite(framesPerSecond) || framesPerSecond <= 0.0) {
                throw new IllegalArgumentException("Frames per second must be finite and positive");
            }
            Objects.requireNonNull(sampling, "sampling");
        }

        @Override
        public double tick(Animation animation, double seconds) {
            return Math.min(number / framesPerSecond * animation.ticksPerSecond(), animation.duration());
        }
    }

    record Clock(double startSeconds, double startFrame, boolean loop, Sampling sampling) implements Playback {
        public Clock {
            checkFrame(startFrame);
            if (!Double.isFinite(startSeconds)) {
                throw new IllegalArgumentException("Animation start time must be finite");
            }
            Objects.requireNonNull(sampling, "sampling");
        }

        @Override
        public double tick(Animation animation, double seconds) {
            double duration = animation.duration();
            double start = Math.min(startFrame, duration);
            double elapsed = Math.max(seconds - startSeconds, 0.0);
            if (duration == 0.0 || elapsed == 0.0) {
                return start;
            }
            if (!loop) {
                return Math.min(start + elapsed * animation.ticksPerSecond(), duration);
            }
            double secondsPerLoop = duration / animation.ticksPerSecond();
            return (start + elapsed % secondsPerLoop * animation.ticksPerSecond()) % duration;
        }
    }

    record Bind() implements Playback {
        @Override
        public double tick(Animation animation, double seconds) {
            return 0.0;
        }

        @Override
        public Sampling sampling() {
            return Sampling.HOLD;
        }
    }

    private static void checkFrame(double frame) {
        if (!Double.isFinite(frame) || frame < 0.0) {
            throw new IllegalArgumentException("Frame must be finite and nonnegative");
        }
    }
}
