package com.elfmcys.yesstevemodel.client.renderer.pip;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

/**
 * 按 {@link YsmPreviewRenderState#key() 预览键} 隔离同一帧的 PiP 渲染目标。
 *
 * <p>同一帧的预览在合成前不能共用纹理，否则后准备的画面会覆盖前面的画面。
 * 预览离开可视区后，其渲染器在帧末进入空闲池，供后续帧中像素尺寸相同的预览复用。</p>
 *
 * <p>渲染器池由 GUI 渲染器持有，在 GUI 渲染完成后回收闲置项，并在 GUI 渲染器关闭时释放全部资源。</p>
 */
public final class YsmPreviewRendererPool {

    private static final int MAX_IDLE_RENDERERS = 12;
    // RGBA8 + D32：最多保留约 8 MiB 的空闲附件（不计驱动对齐开销）。
    private static final long MAX_IDLE_PIXELS = 1024 * 1024;
    private static final long IDLE_NANOS = 1_000_000_000L;

    private final Map<Object, ActivePreview> renderers = new LinkedHashMap<>();
    private final ArrayDeque<IdlePreview> idle = new ArrayDeque<>();
    private long idlePixels;

    private record Size(int width, int height) {
        long pixels() {
            return (long) width * height;
        }
    }

    private record ActivePreview(YsmPreviewRenderer renderer, Size size) {}
    private record IdlePreview(ActivePreview preview, long expiresAt) {}

    public void prepare(YsmPreviewRenderState renderState, GuiRenderState guiRenderState,
                        FeatureRenderDispatcher featureRenderDispatcher, int guiScale) {
        int width = YsmPreviewRenderer.textureSize((renderState.x1() - renderState.x0()) * guiScale, YsmPreviewRenderer.resolutionPercent());
        int height = YsmPreviewRenderer.textureSize((renderState.y1() - renderState.y0()) * guiScale, YsmPreviewRenderer.resolutionPercent());
        ActivePreview preview = this.renderers.get(renderState.key());
        if (preview == null) {
            Size size = new Size(width, height);
            preview = acquire(size);
            this.renderers.put(renderState.key(), preview);
        } else if (preview.size.width != width || preview.size.height != height) {
            preview = new ActivePreview(preview.renderer, new Size(width, height));
            this.renderers.put(renderState.key(), preview);
        }
        preview.renderer.prepare(renderState, guiRenderState, featureRenderDispatcher, guiScale);
    }

    private ActivePreview acquire(Size size) {
        expireIdle(System.nanoTime());
        for (var iterator = this.idle.descendingIterator(); iterator.hasNext(); ) {
            ActivePreview preview = iterator.next().preview;
            if (preview.size.equals(size)) {
                iterator.remove();
                this.idlePixels -= size.pixels();
                return preview;
            }
        }
        return new ActivePreview(new YsmPreviewRenderer(Minecraft.getInstance().getEntityRenderDispatcher()), size);
    }

    /**
     * 在 GUI 合成完成后回收本帧未使用的渲染器。
     * 空闲项不保留旧预览键；复用时会清空纹理并重新绘制。
     */
    public void endFrame() {
        long now = System.nanoTime();
        expireIdle(now);
        Iterator<ActivePreview> iterator = this.renderers.values().iterator();
        while (iterator.hasNext()) {
            ActivePreview preview = iterator.next();
            if (!preview.renderer.usedOnThisFrame()) {
                iterator.remove();
                long pixels = preview.size.pixels();
                if (pixels > MAX_IDLE_PIXELS) {
                    preview.renderer.close();
                    continue;
                }
                while (this.idle.size() >= MAX_IDLE_RENDERERS || this.idlePixels + pixels > MAX_IDLE_PIXELS) {
                    closeOldestIdle();
                }
                this.idle.addLast(new IdlePreview(preview, now + IDLE_NANOS));
                this.idlePixels += pixels;
            } else {
                preview.renderer.resetUsedOnThisFrame();
            }
        }
    }

    private void expireIdle(long now) {
        while (!this.idle.isEmpty() && now - this.idle.getFirst().expiresAt >= 0) {
            closeOldestIdle();
        }
    }

    private void closeOldestIdle() {
        ActivePreview preview = this.idle.removeFirst().preview;
        this.idlePixels -= preview.size.pixels();
        preview.renderer.close();
    }

    public void close() {
        for (ActivePreview preview : this.renderers.values()) {
            preview.renderer.close();
        }
        this.renderers.clear();
        while (!this.idle.isEmpty()) {
            closeOldestIdle();
        }
    }
}
