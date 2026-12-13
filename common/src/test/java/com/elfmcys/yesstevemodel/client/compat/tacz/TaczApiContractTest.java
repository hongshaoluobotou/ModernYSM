package com.elfmcys.yesstevemodel.client.compat.tacz;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** 对实际发行 jar 做离线契约检查，不把 TACZ 及其依赖加载进 JUnit。 */
class TaczApiContractTest {
    @Test
    void releaseJarsExposeSharedApi() throws IOException {
        String paths = System.getProperty("ysm.tacz.contractJars", "");
        assumeTrue(!paths.isBlank(), "请为 Fabric 26.3 指定 -Ptacz_263_contract_jars，或为 Fabric 26.4 指定 -Ptacz_264_contract_jars");
        Map<String, Set<String>> required = Map.of(
                "com/tacz/guns/api/item/IGun", Set.of(
                        "getGunId(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/resources/Identifier;",
                        "getFireMode(Lnet/minecraft/world/item/ItemStack;)Lcom/tacz/guns/api/item/gun/FireMode;"),
                "com/tacz/guns/api/entity/IGunOperator", Set.of(
                        "getSynShootCoolDown()J", "getSynMeleeCoolDown()J", "getSynDrawCoolDown()J",
                        "getSynAimingProgress()F", "getSynReloadState()Lcom/tacz/guns/api/entity/ReloadState;"),
                "com/tacz/guns/api/client/gameplay/IClientPlayerGunOperator", Set.of("getClientShootCoolDown()J"),
                "com/tacz/guns/api/entity/ReloadState", Set.of("getCountDown()J"),
                "com/tacz/guns/resource/index/CommonGunIndex", Set.of("getType()Ljava/lang/String;"),
                "com/tacz/guns/api/TimelessAPI", Set.of("static getCommonGunIndex(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;"));
        checkJars(paths, required);
    }

    @Test
    void refabricated264ExposesRenderHooks() throws IOException {
        assumeTrue(Boolean.getBoolean("ysm.tacz.refabricated264"));
        checkJars(System.getProperty("ysm.tacz.contractJars"), Map.of(
                "com/tacz/guns/compat/firstperson/FirstPersonAnimationCompat", Set.of(
                        "static shouldUseTaczRenderer(Lnet/minecraft/client/player/LocalPlayer;)Z"),
                "com/tacz/guns/client/model/functional/MuzzleFlashRender", Set.of("static isSelf:Z"),
                "com/tacz/guns/client/model/functional/ShellRender", Set.of("static isSelf:Z"),
                "com/tacz/guns/client/renderer/item/GunItemRendererWrapper", Set.of("static IS_MAIN_HAND_SUBMIT:Z")));
    }

    private static void checkRefabricated264Version(ZipFile zip) throws IOException {
        var metadata = zip.getEntry("fabric.mod.json");
        assertNotNull(metadata, zip.getName() + " 缺少 fabric.mod.json");
        try (var reader = new InputStreamReader(zip.getInputStream(metadata), StandardCharsets.UTF_8)) {
            var depends = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("depends");
            assertNotNull(depends, zip.getName() + " 缺少 depends");
            assertEquals(new JsonPrimitive("26.4"), depends.get("minecraft"), zip.getName() + " 的 depends.minecraft");
        }
    }

    private static void checkJars(String paths, Map<String, Set<String>> required) throws IOException {
        for (String path : paths.split(java.io.File.pathSeparator)) {
            try (ZipFile zip = new ZipFile(path)) {
                if (Boolean.getBoolean("ysm.tacz.refabricated264")) {
                    checkRefabricated264Version(zip);
                }
                for (var contract : required.entrySet()) {
                    var entry = zip.getEntry(contract.getKey() + ".class");
                    assertNotNull(entry, path + ": " + contract.getKey());
                    Set<String> missing = new HashSet<>(contract.getValue());
                    try (var stream = zip.getInputStream(entry)) {
                        new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                            @Override
                            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                                if ((access & Opcodes.ACC_PUBLIC) != 0) {
                                    String prefix = (access & Opcodes.ACC_STATIC) != 0 ? "static " : "";
                                    missing.remove(prefix + name + descriptor);
                                }
                                return null;
                            }

                            @Override
                            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                                int writable = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
                                if ((access & (writable | Opcodes.ACC_FINAL)) == writable) {
                                    missing.remove("static " + name + ":" + descriptor);
                                }
                                return null;
                            }
                        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    }
                    assertTrue(missing.isEmpty(), path + ": " + contract.getKey() + " 缺少 " + missing);
                }
            }
        }
    }
}
