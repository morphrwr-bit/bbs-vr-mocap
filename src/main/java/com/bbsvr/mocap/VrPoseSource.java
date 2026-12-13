package com.bbsvr.mocap;

import net.minecraft.util.math.Vec3d;
import org.vivecraft.api.client.VRClientAPI;
import org.vivecraft.api.data.VRBodyPartData;
import org.vivecraft.api.data.VRPose;

/**
 * The only class that touches Vivecraft. If Vivecraft's API changes, this is the one file to fix.
 */
public final class VrPoseSource
{
    private VrPoseSource()
    {}

    /** @return null when the player is not in VR (or the pose is not available yet) */
    public static VrFrame read()
    {
        VRClientAPI api = VRClientAPI.instance();

        if (api == null || !api.isVRActive())
        {
            return null;
        }

        VRPose pose = api.getPreTickWorldPose();

        if (pose == null)
        {
            return null;
        }

        VRBodyPartData head = pose.getHead();

        if (head == null)
        {
            return null;
        }

        VRBodyPartData main = pose.getMainHand();
        VRBodyPartData off = pose.getOffHand();

        /* Main hand is the dominant one: it is the left one in left-handed mode. */
        VRBodyPartData left = api.isLeftHanded() ? main : off;
        VRBodyPartData right = api.isLeftHanded() ? off : main;

        return new VrFrame((float) head.getYaw(), (float) head.getPitch(), pos(left), pos(right));
    }

    private static Vec3d pos(VRBodyPartData part)
    {
        return part == null ? null : part.getPos();
    }
}
