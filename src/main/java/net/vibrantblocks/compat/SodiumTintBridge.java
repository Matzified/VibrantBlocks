package net.vibrantblocks.compat;

import net.vibrantblocks.core.BlockAdjustment;
import net.vibrantblocks.core.ColorTransform;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Wraps Sodium's ColorProviderRegistry entries via reflection so VibrantBlocks
 * needs no compile-time dependency on Sodium across 1.21-26.4.
 */
public final class SodiumTintBridge {
    private static final String COLOR_PROVIDER_CLASS =
            "net.caffeinemc.mods.sodium.client.model.color.ColorProvider";

    private SodiumTintBridge() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int wrapRegistry(
            Object registry,
            Predicate<Object> skipBlock,
            Function<Object, BlockAdjustment> lookupAdjustment) {
        if (registry == null) {
            return 0;
        }
        try {
            Field blocksField = registry.getClass().getDeclaredField("blocks");
            blocksField.setAccessible(true);
            Object rawMap = blocksField.get(registry);
            if (!(rawMap instanceof Map blocksMap)) {
                return 0;
            }
            ClassLoader cl = registry.getClass().getClassLoader();
            Class<?> providerIface = Class.forName(COLOR_PROVIDER_CLASS, false, cl);
            return wrapProviderMap(blocksMap, providerIface, skipBlock, lookupAdjustment);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return 0;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int wrapProviderMap(
            Map blocksMap,
            Class<?> providerIface,
            Predicate<Object> skipBlock,
            Function<Object, BlockAdjustment> lookupAdjustment) {
        if (blocksMap == null || providerIface == null || !providerIface.isInterface()) {
            return 0;
        }
        List<Map.Entry> snapshot = new ArrayList<>(blocksMap.entrySet());
        int wrapped = 0;
        Class<?>[] interfaces = new Class<?>[]{providerIface};
        ClassLoader cl = providerIface.getClassLoader();

        for (Map.Entry entry : snapshot) {
            Object block = entry.getKey();
            Object delegate = entry.getValue();
            if (block == null || delegate == null || skipBlock.test(block)) {
                continue;
            }
            if (Proxy.isProxyClass(delegate.getClass())
                    && Proxy.getInvocationHandler(delegate) instanceof AdjustingHandler) {
                continue;
            }
            Object proxy = Proxy.newProxyInstance(
                    cl,
                    interfaces,
                    new AdjustingHandler(block, delegate, lookupAdjustment));
            blocksMap.put(block, proxy);
            wrapped++;
        }
        return wrapped;
    }

    private static final class AdjustingHandler implements InvocationHandler {
        private final Object block;
        private final Object delegate;
        private final Function<Object, BlockAdjustment> lookupAdjustment;

        private AdjustingHandler(
                Object block,
                Object delegate,
                Function<Object, BlockAdjustment> lookupAdjustment) {
            this.block = block;
            this.delegate = delegate;
            this.lookupAdjustment = lookupAdjustment;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return method.invoke(delegate, args);
            }
            Object result = method.invoke(delegate, args);
            if ("getColors".equals(method.getName()) && args != null && args.length >= 6 && args[5] instanceof int[] colors) {
                BlockAdjustment adj = lookupAdjustment.apply(block);
                if (adj != null && adj.isEffective()) {
                    float sat = adj.saturation();
                    float light = adj.lightness();
                    for (int i = 0; i < colors.length; i++) {
                        int raw = colors[i];
                        if (raw != -1) {
                            colors[i] = ColorTransform.adjustArgb(raw, sat, light);
                        }
                    }
                }
            }
            return result;
        }
    }
}
