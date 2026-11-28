package com.micheanl.netcraftmod.client.player;

enum Action {
    IDLE(true),
    WALK(true),
    RUN(true),
    CROUCH(true),
    JUMP(false),
    FALL(true),
    SWIM(true),
    GLIDE(true),
    CLIMB(true),
    RIDE(true),
    SLEEP(true),
    USE(true),
    ATTACK(false),
    HURT(false),
    DEATH(false);

    final boolean loop;

    Action(boolean loop) {
        this.loop = loop;
    }

    boolean replacesPose() {
        return this == SWIM || this == GLIDE || this == RIDE || this == SLEEP || this == DEATH;
    }
}
