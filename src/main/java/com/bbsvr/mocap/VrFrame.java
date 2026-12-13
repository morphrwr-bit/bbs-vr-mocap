package com.bbsvr.mocap;

import net.minecraft.util.math.Vec3d;

/** One raw VR reading in Minecraft world space; hands may be null when not tracked. */
public record VrFrame(float headYaw, float headPitch, Vec3d leftHand, Vec3d rightHand)
{
}
