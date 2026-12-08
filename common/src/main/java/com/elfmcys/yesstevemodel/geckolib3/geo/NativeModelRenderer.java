

package com.elfmcys.yesstevemodel.geckolib3.geo;

import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Arrays;
import java.util.List;

public class NativeModelRenderer {

    private static final ThreadLocal<MeshScratch> MESH_SCRATCH = ThreadLocal.withInitial(MeshScratch::new);

    /** 只在同步构建网格时使用，不把这些矩阵交给延迟绘制回调。 */
    private static final class MeshScratch {
        final Matrix4f identity = new Matrix4f();
        final Matrix4f globalBone = new Matrix4f();
        final Matrix3f localNormal = new Matrix3f();
        final Matrix3f globalNormal = new Matrix3f();
        final Vector4f position = new Vector4f();
        final Vector3f normal = new Vector3f();
        Matrix4f[] transforms = new Matrix4f[0];
        boolean[] calculated = new boolean[0];
        boolean[] visible = new boolean[0];
        boolean[] hideDescendants = new boolean[0];

        void reset(int size) {
            if (size > transforms.length) {
                transforms = Arrays.copyOf(transforms, size);
                calculated = new boolean[size];
                visible = new boolean[size];
                hideDescendants = new boolean[size];
            } else {
                Arrays.fill(calculated, 0, size, false);
            }
        }
    }

    public static void renderMesh(VertexConsumer buffer, PoseStack.Pose pose, GeoModel model, float[] boneParams, float[] stateBuffer, int textureIndex, int renderPartMask, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        renderMeshWithBackdrop(buffer, pose, model, boneParams, stateBuffer, textureIndex, renderPartMask, packedLight, packedOverlay, red, green, blue, alpha, PreviewBackdrop.NONE);
    }

    public static void renderMesh(VertexConsumer buffer, PoseStack.Pose pose, GeoModel model, float[] boneParams, float[] stateBuffer, int textureIndex, int renderPartMask, int packedLight, int packedOverlay, float red, float green, float blue, float alpha, net.minecraft.resources.Identifier textureLocation) {
        renderMesh(buffer, pose, model, boneParams, stateBuffer, textureIndex, renderPartMask, packedLight, packedOverlay, red, green, blue, alpha);
    }

    static void renderMeshWithBackdrop(VertexConsumer buffer, PoseStack.Pose pose, GeoModel model, float[] boneParams, float[] stateBuffer, int textureIndex, int renderPartMask, int packedLight, int packedOverlay, float red, float green, float blue, float alpha, PreviewBackdrop backdrop) {
        // 渲染管线原生适配（阶段①）：旧 GPU/SIMD native 分流（GpuRenderPath/IrisRenderPath + ysm-core natives）
        // 已整体移除，统一走 CPU 骨骼变换 + GeoBufferSource→SubmitNodeCollector 提交。
        // 世界和预览共用骨骼、法线及网格生成算法。
        renderModel(
                buffer,
                pose,
                model,
                boneParams,
                stateBuffer,
                textureIndex,
                renderPartMask,
                packedLight,
                packedOverlay,
                red, green, blue, alpha,
                backdrop
        );
    }

    private static void renderModel(
            VertexConsumer vertexConsumer,
            PoseStack.Pose pose,
            GeoModel mesh,
            float[] boneParams,
            float[] stateBuffer,
            int textureIndex, int renderPartMask,
            int packedLight, int packedOverlay,
            float r, float g, float b, float a,
            PreviewBackdrop backdrop) {

        if (mesh.bakedBones == null || mesh.bakedBones.isEmpty()) return;

        Matrix4f rootPoseMat = pose.pose();
        Matrix3f rootNormalMC = pose.normal();

        MeshScratch scratch = MESH_SCRATCH.get();
        scratch.reset(mesh.bakedBones.size());
        Matrix4f globalBoneMat = scratch.globalBone;
        Matrix3f globalNormalMat = scratch.globalNormal;
        Vector4f tempPos = scratch.position;
        Vector3f tempNorm = scratch.normal;

        for (int i = 0; i < mesh.bakedBones.size(); i++) {
            calculateBoneMatrix(i, mesh.bakedBones, boneParams, scratch, stateBuffer);
        }

        // 只统计本帧会提交的面，避免按隐藏骨骼预分配；容量提示不改变任何渲染判定。
        int vertices = 0;
        for (int i = 0; i < mesh.bakedBones.size(); i++) {
            if (!scratch.visible[i]) continue;
            GeoModel.BakedBone bone = mesh.bakedBones.get(i);
            if (renderPartMask != 0 && bone.partMask != renderPartMask && bone.partMask != 3) continue;
            if (backdrop.bone() != null && backdrop.bone().equals(bone.name) && backdrop.shade() == 0.0f) continue;
            for (GeoModel.BakedCube cube : bone.cubes) vertices += cube.quads.size() * 4;
        }
        GeoBufferSource.reserveVertices(vertexConsumer, vertices);

        for (int i = 0; i < mesh.bakedBones.size(); i++) {
            if (!scratch.visible[i]) {
                continue;
            }

            GeoModel.BakedBone bone = mesh.bakedBones.get(i);
            if (bone.cubes.isEmpty() || (renderPartMask != 0 && bone.partMask != renderPartMask && bone.partMask != 3)) {
                continue;
            }

            float shade = backdrop.bone() != null && backdrop.bone().equals(bone.name) ? backdrop.shade() : 1.0f;
            if (shade == 0.0f) {
                continue;
            }
            int color = (((int) (a * 255.0f) & 0xFF) << 24)
                    | (((int) (r * shade * 255.0f) & 0xFF) << 16)
                    | (((int) (g * shade * 255.0f) & 0xFF) << 8)
                    | ((int) (b * shade * 255.0f) & 0xFF);
            Matrix4f localBoneMat = scratch.transforms[i];
            globalBoneMat.set(rootPoseMat).mul(localBoneMat);
            boolean keepNormalLength = buildBoneNormal(scratch.localNormal, localBoneMat);
            globalNormalMat.set(rootNormalMC).mul(scratch.localNormal);
            int currentPackedLight = bone.glow ? FULLBRIGHT_LIGHT : packedLight;

            for (GeoModel.BakedCube cube : bone.cubes) {
                for (GeoModel.BakedQuad quad : cube.quads) {
                    // 暂不做 CPU 逐面剔除；与实体双面管线配合，避免单面特效丢失。
                    tempNorm.set(quad.normal[0], quad.normal[1], quad.normal[2]).mul(globalNormalMat);
                    if (!keepNormalLength && tempNorm.lengthSquared() > 0.0f) {
                        tempNorm.normalize();
                    }
                    for (int v = 0; v < 4; v++) {
                        int positionOffset = v * 3;
                        int uvOffset = v * 2;
                        tempPos.set(quad.positions[positionOffset], quad.positions[positionOffset + 1], quad.positions[positionOffset + 2], 1.0f).mul(globalBoneMat);
                        vertexConsumer.addVertex(tempPos.x(), tempPos.y(), tempPos.z(), color,
                                quad.uvs[uvOffset], quad.uvs[uvOffset + 1], packedOverlay, currentPackedLight,
                                tempNorm.x(), tempNorm.y(), tempNorm.z());
                    }
                }
            }
        }
    }

    // 26.3 port: LightTexture 已删除；fullbright 打包光值 (block=15, sky=15) 直接使用常量 0xF000F0。
    private static final int FULLBRIGHT_LIGHT = 0xF000F0;

    static boolean buildBoneNormal(Matrix3f normal, Matrix4f bone) {
        float determinant = Math.abs(bone.determinant3x3());
        if (!Float.isFinite(determinant)) {
            normal.zero();
            return false;
        }
        if (determinant == 0.0f) {
            // 缩放到零轴时逆矩阵不存在；用余因子保留未退化面的法线。
            normal.set(bone).cofactor();
            return false;
        }
        // 26.1.2 官方预览的顶点输出：按缩放的几何平均值补偿逆转置法线，
        // 不再逐面归一化，交给 BufferBuilder 做分量钳位。
        bone.normal(normal).scale((float) Math.cbrt(determinant));
        return true;
    }

    private static Matrix4f calculateBoneMatrix(int idx, List<GeoModel.BakedBone> bones, float[] boneParams,
                                                 MeshScratch scratch, float[] stateBuffer) {
        if (scratch.calculated[idx]) return scratch.transforms[idx];

        GeoModel.BakedBone bone = bones.get(idx);
        Matrix4f parentMatrix = scratch.identity;
        boolean hiddenByParent = false;

        if (bone.parentIdx != -1) {
            parentMatrix = calculateBoneMatrix(bone.parentIdx, bones, boneParams, scratch, stateBuffer);
            hiddenByParent = scratch.hideDescendants[bone.parentIdx];
        }

        Matrix4f localMat = scratch.transforms[idx];
        if (localMat == null) {
            localMat = scratch.transforms[idx] = new Matrix4f();
        }
        localMat.set(parentMatrix);

        int pOffset = idx * 12;
        float animRx = boneParams[pOffset];
        float animRy = boneParams[pOffset + 1];
        float animRz = boneParams[pOffset + 2];
        float animTx = boneParams[pOffset + 3];
        float animTy = boneParams[pOffset + 4];
        float animTz = boneParams[pOffset + 5];
        float animSx = boneParams[pOffset + 6];
        float animSy = boneParams[pOffset + 7];
        float animSz = boneParams[pOffset + 8];

        boolean hidden = boneParams[pOffset + 9] == 1.0f;
        boolean hideChildren = boneParams[pOffset + 10] == 1.0f;
        boolean capturePivot = boneParams[pOffset + 11] == 1.0f;
        boolean zeroScale = animSx == 0.0f && animSy == 0.0f && animSz == 0.0f;

        localMat.translate(
                (bone.pivotX - animTx) * 0.0625f,
                (bone.pivotY + animTy) * 0.0625f,
                (bone.pivotZ + animTz) * 0.0625f
        );
        localMat.rotateZ(animRz);
        localMat.rotateY(animRy);
        localMat.rotateX(animRx);

//        if (bone.name.equals("gun")) {
//            //"".hashCode();
//        }

        if (animSx != 1.0f || animSy != 1.0f || animSz != 1.0f) {
            localMat.scale(animSx, animSy, animSz);
        }

        if (capturePivot && stateBuffer != null && !hiddenByParent && !zeroScale) {
            int offset = idx * 4;
            // bone pivot abs
            if (offset + 2 < stateBuffer.length) {
                stateBuffer[offset + 0] =-localMat.m30() * 16;
                stateBuffer[offset + 1] = localMat.m31() * 16;
                stateBuffer[offset + 2] = localMat.m32() * 16;
            }
        }

        localMat.translate(-bone.pivotX / 16f, -bone.pivotY / 16f, -bone.pivotZ / 16f);

        scratch.calculated[idx] = true;
        // 隐藏本骨骼与隐藏子树是两个独立标志；全零缩放仍隐藏整棵子树。
        scratch.visible[idx] = !hiddenByParent && !zeroScale && !hidden;
        scratch.hideDescendants[idx] = hiddenByParent || zeroScale || hideChildren;
        return localMat;
    }

}
