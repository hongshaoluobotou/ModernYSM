package com.elfmcys.yesstevemodel.client.compat.tacz;

import com.elfmcys.yesstevemodel.YesSteveModel;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** 可选的提交期上下文；不同移植版缺少的扩展字段不影响核心兼容。 */
public final class TaczRenderScope implements AutoCloseable {
    private static final class Fields {
        static final Field SELF_FLASH = find("com.tacz.guns.client.model.functional.MuzzleFlashRender", "isSelf");
        static final Field SELF_SHELL = find("com.tacz.guns.client.model.functional.ShellRender", "isSelf");
        static final Field MAIN_HAND = find("com.tacz.guns.client.renderer.item.GunItemRendererWrapper", "IS_MAIN_HAND_SUBMIT");

        private static Field find(String owner, String name) {
            try {
                Field field = Class.forName(owner).getField(name);
                return field.getType() == boolean.class ? field : null;
            } catch (ReflectiveOperationException | LinkageError e) {
                return null;
            }
        }
    }

    private final List<Field> changed = new ArrayList<>();
    private final List<Boolean> previous = new ArrayList<>();

    public TaczRenderScope(boolean self, boolean mainHand) {
        set(Fields.SELF_FLASH, self);
        set(Fields.SELF_SHELL, self);
        set(Fields.MAIN_HAND, mainHand);
    }

    private void set(Field field, boolean value) {
        if (field == null) return;
        try {
            boolean old = field.getBoolean(null);
            field.setBoolean(null, value);
            changed.add(field);
            previous.add(old);
        } catch (IllegalAccessException e) {
            YesSteveModel.LOGGER.warn("[YSM] 无法设置 TACZ 渲染上下文 {}", field, e);
        }
    }

    @Override
    public void close() {
        for (int i = changed.size() - 1; i >= 0; i--) {
            try {
                changed.get(i).setBoolean(null, previous.get(i));
            } catch (IllegalAccessException e) {
                YesSteveModel.LOGGER.warn("[YSM] 无法恢复 TACZ 渲染上下文 {}", changed.get(i), e);
            }
        }
    }
}
