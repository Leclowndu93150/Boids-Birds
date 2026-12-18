package com.leclowndu93150.birds.entities.bird;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.StandardLookControl;

public class BirdLookControl extends StandardLookControl {
    public BirdLookControl(Mob mob) {
        super(mob);
    }

    @Override
    protected boolean resetXRotOnTick() {
        return false;
    }
}
