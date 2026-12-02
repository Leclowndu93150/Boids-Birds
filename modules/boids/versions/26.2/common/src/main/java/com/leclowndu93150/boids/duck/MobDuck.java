package com.leclowndu93150.boids.duck;

import com.leclowndu93150.boids.BoidBrain;

public interface MobDuck {
    void boids$enable();
    void boids$disable();
    BoidBrain boids$brain();
    void boids$attach(BoidBrain brain);
}
