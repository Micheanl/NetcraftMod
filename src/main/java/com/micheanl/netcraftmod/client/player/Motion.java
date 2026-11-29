package com.micheanl.netcraftmod.client.player;

import com.micheanl.netcraftmod.client.model.scene.Animation;
import com.micheanl.netcraftmod.client.model.scene.Playback;
import com.micheanl.netcraftmod.client.model.scene.Pose;
import com.micheanl.netcraftmod.client.model.scene.Transition;

final class Motion {
    private static final Pose POSE = new Pose();
    private final AvatarConfig.Visual visual;
    private Action action;
    private AvatarConfig.Sequence sequence;
    private Playback playback;
    private Transition transition;
    private Object swing;
    private int hurtTime;
    private double ends;
    private double lastSeconds = Double.NEGATIVE_INFINITY;
    private Request lastManual;

    Motion(AvatarConfig.Visual visual) {
        this.visual = visual;
    }

    Frame sample(Action posture, Object swing, int hurtTime, double seconds, Request manual) {
        if (seconds < lastSeconds) {
            action = null;
            transition = null;
            this.swing = null;
            this.hurtTime = 0;
            lastManual = null;
        }
        boolean attacked = swing != null && swing != this.swing;
        boolean hurt = hurtTime > this.hurtTime;
        this.swing = swing;
        this.hurtTime = hurtTime;
        lastSeconds = seconds;

        if (manual != null) {
            lastManual = manual;
            action = null;
            transition = null;
            return new Frame(manual.clip(), manual.playback(), null);
        }

        Action next = posture;
        boolean restart = false;
        if (!posture.replacesPose()) {
            if (hurt && visual.actions().containsKey(Action.HURT)) {
                next = Action.HURT;
                restart = true;
            } else if (attacked && posture != Action.USE && visual.actions().containsKey(Action.ATTACK)) {
                next = Action.ATTACK;
                restart = true;
            } else if ((action == Action.ATTACK || action == Action.HURT) && seconds < ends) {
                next = action;
            }
        }
        if (transition != null && transition.finished(seconds)) {
            transition = null;
        }

        if (action != next || restart) {
            var selected = visual.sequence(next);
            Animation animation = visual.body().selectAnimation(selected.clip());
            double duration = animation == null ? 0.0 : animation.duration() / animation.ticksPerSecond();
            double fade = !selected.loop() && duration > 0.0 ? Math.min(visual.fade(), duration * 0.5) : visual.fade();
            if (action == null || restart || !selected.equals(sequence)) {
                if (fade == 0.0 || (action == null && lastManual == null)) {
                    transition = null;
                } else {
                    String from = lastManual == null ? sequence.clip() : lastManual.clip();
                    Playback outgoing = lastManual == null ? playback : lastManual.playback();
                    transition = POSE.transition(visual.body().scene(), visual.body().selectAnimation(from), outgoing,
                            seconds, fade, transition);
                }
                playback = animation == null ? new Playback.Bind()
                        : new Playback.Clock(seconds, 0.0, selected.loop(), selected.sampling());
            }
            sequence = selected;
            action = next;
            ends = seconds + duration;
            lastManual = null;
        }
        return new Frame(sequence.clip(), playback, transition);
    }

    record Frame(String clip, Playback playback, Transition transition) {
    }

    record Request(String clip, Playback playback) {
    }
}
