package com.elfmcys.yesstevemodel.geckolib3.geo;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreviewNormalTest {
    @Test
    void preservesCapturedHongNormalAfterNonUniformScaling() {
        Matrix4f bone = new Matrix4f().scaling(9.42f, 1.63f, 0.56f);
        Matrix3f localNormal = new Matrix3f();
        assertTrue(NativeModelRenderer.buildPreviewBoneNormal(localNormal, bone));
        Matrix3f normal = new Matrix3f().setColumn(2, -0.342020f, 0.243211f, 0.907673f).mul(localNormal);

        Vector3f transformed = normal.transform(0.0f, 0.0f, 1.0f, new Vector3f());
        assertEquals(-1.251237f, transformed.x, 0.00001f);
        assertEquals(0.889756f, transformed.y, 0.00001f);
        assertEquals(3.320607f, transformed.z, 0.00001f);
    }

    @Test
    void matchesCapturedFrameNormalsOnOtherNonUniformBones() {
        Matrix3f normal = new Matrix3f();
        // 官方顶点流按 UV 识别到的 lan 和 lan3 正面，去掉相机旋转后比较长度。
        assertTrue(NativeModelRenderer.buildPreviewBoneNormal(normal, new Matrix4f().scaling(0.23f, 11.90125f, 1)));
        assertEquals(1.39886f, normal.transform(0, 0, 1, new Vector3f()).length(), 0.00001f);
        assertTrue(NativeModelRenderer.buildPreviewBoneNormal(normal, new Matrix4f().scaling(8.09125f, 0.5f, 1)));
        assertEquals(1.59341f, normal.transform(0, 0, 1, new Vector3f()).length(), 0.00001f);
    }

    @Test
    void uniformScaleKeepsUnitLengthAndReflection() {
        Matrix3f normal = new Matrix3f();
        assertTrue(NativeModelRenderer.buildPreviewBoneNormal(normal, new Matrix4f().scaling(-2, 2, 2)));
        assertEquals(new Vector3f(-1, 0, 0), normal.transform(1, 0, 0, new Vector3f()));
    }

    @Test
    void collapsedAxisKeepsNormalOfSurvivingPlane() {
        Matrix3f normal = new Matrix3f();
        assertFalse(NativeModelRenderer.buildPreviewBoneNormal(normal, new Matrix4f().scaling(2, 3, 0)));
        assertEquals(new Vector3f(0, 0, 6), normal.transform(0, 0, 1, new Vector3f()));
    }
}
