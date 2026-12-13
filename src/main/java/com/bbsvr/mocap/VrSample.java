package com.bbsvr.mocap;

import org.joml.Quaternionf;

/** One recorded tick, already converted to what the replay stores. Angles are degrees. */
public class VrSample
{
    public int tick;

    public double x;
    public double y;
    public double z;

    public double yaw;
    public double pitch;
    public double headYaw;
    public double bodyYaw;

    /** Rotation of the model's arm bones; null when that hand was not tracked. */
    public Quaternionf leftArm;
    public Quaternionf rightArm;
}
