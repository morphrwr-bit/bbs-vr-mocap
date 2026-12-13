package com.bbsvr.mocap;

import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.film.replays.tracks.TrackId;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Arms a replay, samples Vivecraft every tick while recording, and writes keyframes on stop.
 *
 * Workflow: click "Arm VR recording" in the replay panel, close the editor, go into VR, press the
 * bound controller button to start, press it again to stop. Keyframes land in the armed replay.
 */
public final class VrRecorder
{
    /* The default BBS player model (player/steve_3d, alex_3d) bone names. */
    public static final String LEFT_ARM_BONE = "left_arm";
    public static final String RIGHT_ARM_BONE = "right_arm";

    /* Shoulder placement relative to the feet, in blocks. */
    private static final double SHOULDER_HEIGHT = 1.35D;
    private static final double SHOULDER_OFFSET = 0.31D;

    /* How quickly the body yaw follows the head yaw, per tick (0..1). */
    private static final float BODY_FOLLOW = 0.12F;

    private static Replay replay;
    private static UIFilmPanel panel;
    private static int startTick;

    private static boolean recording;
    private static int elapsed;
    private static double headYawUnwrapped;
    private static double bodyYawUnwrapped;
    private static final List<VrSample> samples = new ArrayList<>();

    private VrRecorder()
    {}

    public static boolean isRecording()
    {
        return recording;
    }

    public static boolean isArmed()
    {
        return replay != null;
    }

    public static void arm(UIFilmPanel filmPanel, Replay target)
    {
        if (recording)
        {
            return;
        }

        panel = filmPanel;
        replay = target;
        startTick = filmPanel.getCursor();

        say("VR mocap armed at tick " + startTick + ". Close the editor, enter VR and press the record button.");
    }

    public static void toggle()
    {
        if (recording)
        {
            stop();
        }
        else
        {
            start();
        }
    }

    private static void start()
    {
        if (replay == null)
        {
            say("VR mocap: nothing armed. Open a film, select a replay and press \"Arm VR recording\".");

            return;
        }

        if (VrPoseSource.read() == null)
        {
            say("VR mocap: Vivecraft is not in VR mode.");

            return;
        }

        samples.clear();
        elapsed = 0;
        recording = true;
        headYawUnwrapped = Double.NaN;
        bodyYawUnwrapped = Double.NaN;

        say("VR mocap: RECORDING...");
    }

    private static void stop()
    {
        recording = false;

        if (samples.isEmpty())
        {
            say("VR mocap: nothing was recorded.");

            return;
        }

        write();
        say("VR mocap: stopped, " + samples.size() + " ticks written to the replay.");
        samples.clear();
    }

    /** Called once per client tick. */
    public static void tick(MinecraftClient client)
    {
        if (!recording)
        {
            return;
        }

        ClientPlayerEntity player = client.player;

        if (player == null)
        {
            return;
        }

        VrFrame frame = VrPoseSource.read();

        if (frame == null)
        {
            return;
        }

        VrSample sample = new VrSample();

        sample.tick = startTick + elapsed;
        sample.x = player.getX();
        sample.y = player.getY();
        sample.z = player.getZ();
        sample.pitch = frame.headPitch();

        /* Keep angles continuous so interpolation never spins the long way around. */
        headYawUnwrapped = unwrap(headYawUnwrapped, frame.headYaw());

        if (Double.isNaN(bodyYawUnwrapped))
        {
            bodyYawUnwrapped = headYawUnwrapped;
        }
        else
        {
            bodyYawUnwrapped += (headYawUnwrapped - bodyYawUnwrapped) * BODY_FOLLOW;
        }

        sample.headYaw = headYawUnwrapped;
        sample.bodyYaw = bodyYawUnwrapped;
        sample.yaw = bodyYawUnwrapped;

        sample.leftArm = armRotation(sample, frame.leftHand(), -1D);
        sample.rightArm = armRotation(sample, frame.rightHand(), 1D);

        samples.add(sample);
        elapsed += 1;
    }

    private static double unwrap(double previous, double angle)
    {
        if (Double.isNaN(previous))
        {
            return angle;
        }

        return previous + MathHelper.wrapDegrees(angle - previous);
    }

    /**
     * Rotation that turns an arm bone (pointing down, -Y, at rest) towards the hand.
     *
     * @param side +1 for the right shoulder, -1 for the left one
     */
    private static Quaternionf armRotation(VrSample sample, Vec3d hand, double side)
    {
        if (hand == null)
        {
            return null;
        }

        double yaw = Math.toRadians(sample.bodyYaw);

        /* Minecraft: forward = (-sin, 0, cos), the player's right = (-cos, 0, -sin). */
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);

        double shoulderX = sample.x + rightX * SHOULDER_OFFSET * side;
        double shoulderY = sample.y + SHOULDER_HEIGHT;
        double shoulderZ = sample.z + rightZ * SHOULDER_OFFSET * side;

        double dx = hand.x - shoulderX;
        double dy = hand.y - shoulderY;
        double dz = hand.z - shoulderZ;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < 1.0E-4D)
        {
            return null;
        }

        dx /= length;
        dy /= length;
        dz /= length;

        /* World direction -> model space: the model's right is +X and it faces -Z. */
        float mx = (float) (dx * rightX + dz * rightZ);
        float my = (float) dy;
        float mz = (float) -(dx * forwardX + dz * forwardZ);

        return new Quaternionf().rotationTo(new Vector3f(0F, -1F, 0F), new Vector3f(mx, my, mz));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void write()
    {
        final Replay target = replay;
        final List<VrSample> data = new ArrayList<>(samples);

        BaseValue.edit(target.keyframes, (keyframes) ->
        {
            for (VrSample s : data)
            {
                float tick = s.tick;

                keyframes.x.insert(tick, s.x);
                keyframes.y.insert(tick, s.y);
                keyframes.z.insert(tick, s.z);
                keyframes.yaw.insert(tick, s.yaw);
                keyframes.pitch.insert(tick, s.pitch);
                keyframes.headYaw.insert(tick, s.headYaw);
                keyframes.bodyYaw.insert(tick, s.bodyYaw);
            }
        });

        BaseValue.edit(target.properties, (properties) ->
        {
            KeyframeChannel left = properties.getOrCreate(TrackId.bone("", LEFT_ARM_BONE));
            KeyframeChannel right = properties.getOrCreate(TrackId.bone("", RIGHT_ARM_BONE));

            for (VrSample s : data)
            {
                if (s.leftArm != null && left != null)
                {
                    left.insert((float) s.tick, pose(s.leftArm));
                }

                if (s.rightArm != null && right != null)
                {
                    right.insert((float) s.tick, pose(s.rightArm));
                }
            }

            if (left != null)
            {
                left.simplify();
            }

            if (right != null)
            {
                right.simplify();
            }
        });

        try
        {
            if (panel != null && panel.replayEditor != null)
            {
                panel.replayEditor.updateChannelsList();
            }
        }
        catch (RuntimeException ignored)
        {
            /* The editor refreshes itself next time it is opened. */
        }
    }

    private static PoseTransform pose(Quaternionf rotation)
    {
        PoseTransform transform = new PoseTransform();

        transform.quat.set(rotation);
        transform.rotationMode = Transform.RotationMode.QUATERNION;

        return transform;
    }

    private static void say(String message)
    {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client != null && client.inGameHud != null)
        {
            client.inGameHud.setOverlayMessage(Text.literal(message), false);
        }
    }
}
