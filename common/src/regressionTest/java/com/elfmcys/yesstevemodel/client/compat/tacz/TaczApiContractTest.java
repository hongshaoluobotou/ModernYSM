package com.elfmcys.yesstevemodel.client.compat.tacz;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** 对实际发行 jar 做离线契约检查，不把 TACZ 及其依赖加载进 JUnit。 */
class TaczApiContractTest {
    @Test
    void releaseJarsExposeSharedApi() throws Exception {
        String paths = System.getProperty("ysm.tacz.contractJars", "");
        assumeTrue(!paths.isBlank(), "使用 -P tacz_contract_jars 指定需要验证的发行 jar");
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
                "com/tacz/guns/api/TimelessAPI", Set.of("getCommonGunIndex(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;"));
        for (String path : paths.split(java.io.File.pathSeparator)) {
            try (ZipFile zip = new ZipFile(Path.of(path).toFile())) {
                for (var contract : required.entrySet()) {
                    var entry = zip.getEntry(contract.getKey() + ".class");
                    assertNotNull(entry, path + ": " + contract.getKey());
                    Set<String> methods = new HashSet<>();
                    try (var stream = zip.getInputStream(entry)) {
                        new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                            @Override
                            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                                if ((access & Opcodes.ACC_PUBLIC) != 0) methods.add(name + descriptor);
                                return null;
                            }
                        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    }
                    assertTrue(methods.containsAll(contract.getValue()), path + ": " + contract.getKey() + " 缺少 " + contract.getValue());
                }
            }
        }
    }
}
