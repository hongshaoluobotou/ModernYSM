package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.geckolib3.core.processor.IBone;
import com.elfmcys.yesstevemodel.geckolib3.core.util.MathUtil;
import com.elfmcys.yesstevemodel.geckolib3.util.RenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

final class CarryOnArm {
    private static final float EPSILON = 0.00001f;
    private final List<IBone> chain;
    private final int upper;
    private final int fore;

    CarryOnArm(List<IBone> chain, String side) {
        this.chain = chain;
        this.upper = indexOf(side + "Arm");
        this.fore = indexOf(side + "ForeArm");
    }

    private int indexOf(String name) {
        for (int i = 0; i < chain.size(); i++) {
            if (chain.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    Vector3f hand() {
        return pivot(chain.size() - 1);
    }

    String upperBoneName() {
        return upper < 0 ? null : chain.get(upper).getName();
    }

    float limitOffset(Vector3f grip, Vector3f offset) {
        if (upper < 0 || fore <= upper || fore >= chain.size() - 1) return 1;
        Vector3f shoulder = pivot(upper), elbow = pivot(fore);
        float reach = shoulder.distance(elbow) + elbow.distance(hand());
        return limitOffset(new Vector3f(grip).sub(shoulder), offset, reach);
    }

    static float limitOffset(Vector3f direction, Vector3f offset, float reach) {
        float a = offset.lengthSquared();
        if (a <= EPSILON * EPSILON) return 1;
        // 太宽的搬运物本来就不一定够得到，但惯性不应把握点再推得更远。
        float radiusSquared = Math.max(reach * reach, direction.lengthSquared());
        float b = direction.dot(offset);
        float remaining = radiusSquared - direction.lengthSquared();
        if (a + 2 * b <= remaining) return 1;
        return Math.clamp(((float) Math.sqrt(b * b + a * remaining) - b) / a, 0, 1);
    }

    private Vector3f pivot(int index) {
        PoseStack pose = parentPose(index);
        IBone bone = chain.get(index);
        RenderUtils.translateMatrixToBone(pose, bone);
        RenderUtils.translateToPivotPoint(pose, bone);
        // 搬运动画把末端 Locator 缩到零以隐藏普通持物，握点只需要它的原点。
        return pose.last().pose().getTranslation(new Vector3f());
    }

    private PoseStack parentPose(int index) {
        PoseStack pose = new PoseStack();
        for (int i = 0; i < index; i++) RenderUtils.prepMatrixForBone(pose, chain.get(i));
        return pose;
    }

    Runnable aim(Vector3f target, float outward) {
        if (upper < 0 || fore <= upper || fore >= chain.size() - 1) return null;
        // 有非均匀臂骨缩放时，旋转会改变有效臂长；首版留给原动画。
        for (int i = 0; i < chain.size() - 1; i++) {
            IBone bone = chain.get(i);
            float scale = bone.getScaleX();
            if (!(scale > EPSILON) || Math.abs(scale - bone.getScaleY()) > EPSILON
                    || Math.abs(scale - bone.getScaleZ()) > EPSILON) return null;
        }
        Vector3f shoulder = pivot(upper);
        Vector3f elbow = pivot(fore);
        Vector3f wrist = hand();
        Vector3f elbowTarget = elbowTarget(shoulder, elbow, wrist, target, outward);
        if (elbowTarget == null) return null;

        IBone upperBone = chain.get(upper), foreBone = chain.get(fore);
        Vector3f oldUpper = angles(upperBone), oldFore = angles(foreBone);
        Runnable restore = () -> {
            setAngles(upperBone, oldUpper);
            setAngles(foreBone, oldFore);
        };
        boolean success = false;
        try {
            if (!rotateToward(upper, elbow.sub(shoulder), elbowTarget.sub(shoulder))) return null;
            Vector3f newElbow = pivot(fore);
            success = rotateToward(fore, hand().sub(newElbow), new Vector3f(target).sub(newElbow));
            return success ? restore : null;
        } finally {
            if (!success) restore.run();
        }
    }

    static Vector3f elbowTarget(Vector3f shoulder, Vector3f elbow, Vector3f wrist, Vector3f target, float outward) {
        float upperLength = elbow.distance(shoulder), foreLength = wrist.distance(elbow);
        Vector3f axis = new Vector3f(target).sub(shoulder);
        float distance = axis.length();
        if (!(upperLength > EPSILON && foreLength > EPSILON && distance > EPSILON) || !Float.isFinite(distance)) return null;
        axis.div(distance);
        float reach = Math.clamp(distance, Math.abs(upperLength - foreLength) + EPSILON, upperLength + foreLength - EPSILON);
        float along = (upperLength * upperLength - foreLength * foreLength + reach * reach) / (2.0f * reach);
        float bend = (float) Math.sqrt(Math.max(0, upperLength * upperLength - along * along));
        Vector3f pole = new Vector3f(elbow).sub(shoulder);
        Vector3f originalAxis = new Vector3f(wrist).sub(shoulder);
        if (originalAxis.lengthSquared() > EPSILON * EPSILON) {
            originalAxis.normalize();
            pole.fma(-pole.dot(originalAxis), originalAxis);
        }
        pole.fma(-pole.dot(axis), axis);
        if (pole.lengthSquared() < 0.0001f) {
            pole.set(outward, -1, 0);
            pole.fma(-pole.dot(axis), axis);
        }
        if (pole.lengthSquared() < EPSILON) return null;
        return new Vector3f(shoulder).fma(along, axis).fma(bend, pole.normalize());
    }

    private boolean rotateToward(int index, Vector3f from, Vector3f to) {
        Matrix4f inverse = new Matrix4f(parentPose(index).last().pose()).invert();
        inverse.transformDirection(from);
        inverse.transformDirection(to);
        if (!from.isFinite() || !to.isFinite() || from.lengthSquared() < EPSILON * EPSILON || to.lengthSquared() < EPSILON * EPSILON) return false;
        IBone bone = chain.get(index);
        Quaternionf rotation = new Quaternionf().rotationTo(from.normalize(), to.normalize());
        rotation.mul(MathUtil.eulerZYXToQuaternion(angles(bone))).normalize();
        Vector3f angles = MathUtil.getEulerAnglesZYX(rotation, new Vector3f());
        if (!angles.isFinite()) return false;
        setAngles(bone, angles);
        return true;
    }

    private static Vector3f angles(IBone bone) {
        return new Vector3f(bone.getRotationX(), bone.getRotationY(), bone.getRotationZ());
    }

    private static void setAngles(IBone bone, Vector3f angles) {
        bone.setRotationX(angles.x);
        bone.setRotationY(angles.y);
        bone.setRotationZ(angles.z);
    }
}
