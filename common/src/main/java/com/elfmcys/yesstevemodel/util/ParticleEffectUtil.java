package com.elfmcys.yesstevemodel.util;

import com.elfmcys.yesstevemodel.geckolib3.core.molang.context.IContext;
import com.elfmcys.yesstevemodel.molang.runtime.ExecutionContext;
import com.elfmcys.yesstevemodel.molang.runtime.Function;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import rip.ysm.api.env.EnvType;
import rip.ysm.api.env.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.commands.arguments.ParticleArgument;
//#if MC>=260400
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.storage.loot.Validatable;
//#endif
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import org.apache.commons.lang3.StringUtils;
import org.joml.Vector3d;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Environment(EnvType.CLIENT)
public class ParticleEffectUtil {
    private static final Cache<String, ParticleOptions> particleCache = CacheBuilder.newBuilder().expireAfterAccess(60, TimeUnit.SECONDS).build();

    public static boolean handleParticle(ExecutionContext<IContext<Entity>> context, Function.ArgumentCollection arguments, boolean isAbsolute) throws ExecutionException, CommandSyntaxException {
        String particleId = arguments.getAsString(context, 0);
        if (StringUtils.isBlank(particleId)) {
            return false;
        }

        Vector3d offset = new Vector3d(0.0d, 0.0d, 0.0d);
        Vector3d delta = new Vector3d(0.0d, 0.0d, 0.0d);
        double speed = 0.0d;
        int count = 0;
        int lifetime = 20;
        int argCount = arguments.size();

        if (argCount > 1) {
            offset.x = arguments.getAsDouble(context, 1);
        }
        if (argCount > 2) {
            offset.y = arguments.getAsDouble(context, 2);
        }
        if (argCount > 3) {
            offset.z = arguments.getAsDouble(context, 3);
        }
        if (argCount > 4) {
            delta.x = arguments.getAsDouble(context, 4);
        }
        if (argCount > 5) {
            delta.y = arguments.getAsDouble(context, 5);
        }
        if (argCount > 6) {
            delta.z = arguments.getAsDouble(context, 6);
        }
        if (argCount > 7) {
            speed = arguments.getAsDouble(context, 7);
        }
        if (argCount > 8) {
            count = Math.max(arguments.getAsInt(context, 8), 0);
        }
        if (argCount > 9) {
            lifetime = Math.max(arguments.getAsInt(context, 9), 1);
        }

        spawnParticles(context.entity().entity(), particleId, offset, delta, speed, count, lifetime, isAbsolute, context.entity().random());
        return true;
    }

    private static void spawnParticles(Entity entity, String particleId, Vector3d offset, Vector3d delta, double speed, int count, int lifetime, boolean isAbsolute, RandomSource random) throws ExecutionException, CommandSyntaxException {
        ParticleOptions particleOptions = particleCache.get(particleId, () -> {
            //#if MC>=260400
            // 粒子选项只依赖客户端世界的注册表，不要求存在服务端命令源。
            return ParticleArgument.INSTANCE.parse(new StringReader(particleId), new ParseContext() {
                @Override
                public HolderGetter.Provider holderGetters() { return entity.level().registryAccess(); }

                @Override
                public FeatureFlagSet enabledFeatures() { return entity.level().enabledFeatures(); }

                @Override
                public PermissionSet permissions() { return PermissionSet.NO_PERMISSIONS; }

                @Override
                public <T extends Validatable> ValidationWrapper<T> getOrCreateValidationWrapper(Holder<T> holder, ContextKeySet keys) {
                    throw new UnsupportedOperationException("Particle arguments do not validate loot objects");
                }
            });
            //#else
            return ParticleArgument.readParticle(new StringReader(particleId), entity.level().registryAccess());
            //#endif
        });

        if (particleOptions == null) {
            return;
        }

        ParticleEngine particleEngine = Minecraft.getInstance().particleEngine;

        if (count == 0) {
            Vec3 spawnPos = new Vec3(offset.x(), offset.y(), offset.z());
            if (!isAbsolute) {
                if (entity instanceof Player) {
                    spawnPos = spawnPos.yRot((-((Player) entity).yBodyRot) * 0.017453292f);
                } else {
                    spawnPos = spawnPos.yRot((-entity.getYRot()) * 0.017453292f);
                }
            }

            double x = entity.getX() + spawnPos.x();
            double y = entity.getY() + spawnPos.y();
            double z = entity.getZ() + spawnPos.z();
            double velocityX = speed * delta.x();
            double velocityY = speed * delta.y();
            double velocityZ = speed * delta.z();

            Minecraft.getInstance().execute(() -> {
                Particle particle = particleEngine.createParticle(particleOptions, x, y, z, velocityX, velocityY, velocityZ);
                if (particle != null) {
                    particle.setLifetime(lifetime);
                }
            });
            return;
        }

        for (int i = 0; i < count; i++) {
            emitParticle(entity, offset, delta, speed, lifetime, particleEngine, particleOptions, isAbsolute, random);
        }
    }

    private static void emitParticle(Entity entity, Vector3d offset, Vector3d delta, double speed, int lifetime, ParticleEngine particleEngine, ParticleOptions particleOptions, boolean isAbsolute, RandomSource random) {
        double spreadX = random.nextGaussian() * delta.x();
        double spreadY = random.nextGaussian() * delta.y();
        double spreadZ = random.nextGaussian() * delta.z();
        double velocityX = random.nextGaussian() * speed;
        double velocityY = random.nextGaussian() * speed;
        double velocityZ = random.nextGaussian() * speed;

        Vec3 spawnPos = new Vec3(offset.x() + spreadX, offset.y() + spreadY, offset.z() + spreadZ);

        if (!isAbsolute) {
            spawnPos = spawnPos.yRot((-entity.getYRot()) * 0.017453292f);
        }

        double x = entity.getX() + spawnPos.x();
        double y = entity.getY() + spawnPos.y();
        double z = entity.getZ() + spawnPos.z();

        Minecraft.getInstance().execute(() -> {
            Particle particle = particleEngine.createParticle(particleOptions, x, y, z, velocityX, velocityY, velocityZ);
            if (particle != null) {
                particle.setLifetime(lifetime);
            }
        });
    }
}
