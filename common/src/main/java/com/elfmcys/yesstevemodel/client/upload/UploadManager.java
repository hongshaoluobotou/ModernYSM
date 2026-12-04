package com.elfmcys.yesstevemodel.client.upload;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.client.texture.OuterFileTexture;
import com.elfmcys.yesstevemodel.util.ResourceCleanupHelper;
import com.google.common.collect.Queues;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.objects.ReferenceIntMutablePair;
import net.minecraft.client.Minecraft;
//#if MC>=260400
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
//#endif
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.time.StopWatch;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class UploadManager {

    private static final int UPLOAD_TIME_LIMIT_MS = 20;

    private static long textureCounter = 0;

    private static final IdentityHashMap<OuterFileTexture, WeakReference<TextureLocatable>> textureCache = new IdentityHashMap<>();

    private static final Queue<Pair<TextureLocatable, OuterFileTexture>> pendingUploads = Queues.newArrayDeque();

    private static final ConcurrentHashMap<OuterFileTexture, ReferenceIntMutablePair<Identifier>> expiredTextures = new ConcurrentHashMap<>();

    private static final Queue<Identifier> pendingReleases = Queues.newArrayDeque();
    //#if MC>=260400
    // ExternalTextureProvider 不拥有纹理，生命周期由本类管理。
    private static final Map<Identifier, TextureResources> externalTextures = new HashMap<>();
    //#endif

    public static IResourceLocatable getOrCreateLocatable(OuterFileTexture texture, boolean register) {
        return getOrCreateLocatableWithSize(texture, register, 200);
    }

    public static IResourceLocatable getOrCreateLocatableWithSize(OuterFileTexture texture, boolean register, int sizeHint) {
        RenderSystem.assertOnRenderThread();
        WeakReference<TextureLocatable> weakReference = textureCache.get(texture);
        if (weakReference != null) {
            TextureLocatable locatable = weakReference.get();
            if (locatable != null) {
                if (register && !locatable.registered) {
                    registerTexture(texture, locatable);
                }
                return locatable;
            }
            textureCache.remove(texture);
        }
        ReferenceIntMutablePair<Identifier> removed = expiredTextures.remove(texture);
        TextureLocatable locatable;
        if (removed != null) {
            locatable = new TextureLocatable(removed.first(), sizeHint);
        } else {
            locatable = new TextureLocatable(sizeHint);
        }
        if (!texture.getSuffixTextures().isEmpty()) {
            for (OuterFileTexture suffixTexture : texture.getSuffixTextures().values()) {
                if (locatable.suffixTextures == null)
                    locatable.suffixTextures = new ArrayList<>(2);

                locatable.suffixTextures.add(getOrCreateLocatableWithSize(suffixTexture, register, sizeHint));
            }
        }
        textureCache.put(texture, new WeakReference<>(locatable));
        if (register) {
            registerTexture(texture, locatable);
        } else {
            pendingUploads.add(Pair.of(locatable, texture));
        }
        return locatable;
    }

    public static void removeTexture(OuterFileTexture abstractTexture) {
        RenderSystem.assertOnRenderThread();
        textureCache.remove(abstractTexture);
    }

    public static void processPendingUploads() {
        RenderSystem.assertOnRenderThread();
        if (!expiredTextures.isEmpty()) {
            Iterator<Map.Entry<OuterFileTexture, ReferenceIntMutablePair<Identifier>>> it = expiredTextures.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<OuterFileTexture, ReferenceIntMutablePair<Identifier>> next = it.next();
                int iSecondInt = next.getValue().secondInt();
                if (iSecondInt <= 0) {
                    pendingReleases.add(next.getValue().first());
                    it.remove();
                } else {
                    next.getValue().second(iSecondInt - 1);
                }
            }
        }
        StopWatch stopWatchCreateStarted = StopWatch.createStarted();
        do {
            Pair<TextureLocatable, OuterFileTexture> pairPoll = pendingUploads.poll();
            if (pairPoll != null) {
                registerTexture(pairPoll.right(), pairPoll.left());
            } else {
                do {
                    Identifier resourceLocationPoll = pendingReleases.poll();
                    if (resourceLocationPoll != null) {
                        releaseTexture(resourceLocationPoll);
                    } else {
                        return;
                    }
                } while (stopWatchCreateStarted.getTime() < UPLOAD_TIME_LIMIT_MS);
                return;
            }
        } while (stopWatchCreateStarted.getTime() < UPLOAD_TIME_LIMIT_MS);
    }

    private static void registerTexture(OuterFileTexture texture, TextureLocatable locatable) {
        if (!locatable.registered && registerTexture(locatable.resourceLocation, texture)) {
            ResourceCleanupHelper.registerBiCleanup(locatable, locatable.resourceLocation, locatable.resolution, (resourceLocation, num) -> {
                expiredTextures.put(texture, ReferenceIntMutablePair.of(resourceLocation, num));
            });
            locatable.markRegistered();
        }
    }

    public static boolean registerTexture(Identifier id, OuterFileTexture texture) {
        RenderSystem.assertOnRenderThread();
        var manager = Minecraft.getInstance().getTextureManager();
        //#if MC>=260400
        if (externalTextures.containsKey(id)) return true;
        try (var image = texture.decode()) {
            if (image == null) return false;
            var resources = TextureResources.from2dImage(id::toString, image);
            try {
                manager.registerProvider(id, new ExternalTextureProvider(resources));
            } catch (RuntimeException e) {
                resources.close();
                throw e;
            }
            externalTextures.put(id, resources);
            return true;
        } catch (RuntimeException e) {
            YesSteveModel.LOGGER.warn("无法加载纹理 {}", id, e);
            return false;
        }
        //#else
        texture.ensureLoaded();
        if (!texture.isLoaded()) return false;
        manager.register(id, texture);
        return true;
        //#endif
    }

    public static void releaseTexture(Identifier id) {
        RenderSystem.assertOnRenderThread();
        Minecraft.getInstance().getTextureManager().release(id);
        //#if MC>=260400
        var resources = externalTextures.remove(id);
        if (resources != null) resources.close();
        //#endif
    }

    //#if MC>=260400
    public static boolean isRegistered(Identifier id) {
        return externalTextures.containsKey(id);
    }

    public static void releaseExternalTextures() {
        for (Identifier id : List.copyOf(externalTextures.keySet())) {
            releaseTexture(id);
        }
    }
    //#endif

    private static class TextureLocatable implements IResourceLocatable {

        private final Identifier resourceLocation;

        private final int resolution;

        private List<IResourceLocatable> suffixTextures;

        private volatile boolean registered;

        public TextureLocatable(Identifier resourceLocation, int resolution) {
            this.resourceLocation = resourceLocation;
            this.resolution = resolution;
        }

        TextureLocatable(int resolution) {
            this.resourceLocation = Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "textures/" + ++textureCounter);
            this.resolution = resolution;
            this.registered = false;
        }

        @Override
        public Optional<Identifier> getIdentifier() {
            return this.registered ? Optional.of(this.resourceLocation) : Optional.empty();
        }

        public void markRegistered() {
            this.registered = true;
        }
    }
}
