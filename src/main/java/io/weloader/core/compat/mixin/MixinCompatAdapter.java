package io.weloader.core.compat.mixin;

import io.weloader.core.compat.ReflectionMapping;
import io.weloader.integrate.weave.WeaveAdapter;
import weave.intercept.InterceptorCallback;
import weave.registration.MixinPhase;
import weave.registration.TargetMatcher;
import weave.registration.TargetType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 最小 Mixin 兼容面：把 {@link MixinSpec} 逐条委托登记到既有 weave 注册接缝。
 *
 * <h3>职责范围（本子集实际完成的事）</h3>
 * <ul>
 *   <li>规格解析：见 {@link MixinSpecParser}；</li>
 *   <li>按目标类型内部名等值匹配构造 {@link TargetMatcher}；</li>
 *   <li>把每条注入规格委托到 {@link WeaveAdapter#registerInterceptor}，
 *       注入点映射为 {@code HookKind.HEAD} / {@code HookKind.RETURN_MODIFY}；</li>
 *   <li>保留已登记绑定的只读快照，供断言 target/method/at/kind。</li>
 * </ul>
 *
 * <h3>运行时边界（BLOCKED-on-real-MC，本子集不做）</h3>
 * <p>真实 Mixin 对 Minecraft 类的字节应用、注入点在真实 MC 方法体内的定位与回调求值，
 * 都依赖真实运行时（类加载期字节改写、真实方法字节码扫描、真实参数/返回值求值）。
 * 本子集只做规格解析与绑定登记，不加载、不改写任何真实 MC 类；离线环境下回调仅以
 * {@code InterceptionOutcome.passThrough()} 占位。</p>
 */
public final class MixinCompatAdapter {

    private final WeaveAdapter delegate;
    private final List<BindingSnapshot> snapshots = Collections.synchronizedList(new ArrayList<>());

    /**
     * @param delegate 既有 weave 适配器（绑定实际登记到该适配器）
     */
    public MixinCompatAdapter(WeaveAdapter delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * 登记整条 Mixin 规格：逐条注入点注册为 interceptor 绑定。
     *
     * @param spec 已解析的 Mixin 规格
     */
    public void register(MixinSpec spec) {
        Objects.requireNonNull(spec, "spec");
        // target 内部名已由 MixinSpecParser 归一化并翻译为 obf；TargetMatcher 与快照统一使用该名。
        String target = spec.targetInternalName();
        TargetMatcher matcher = (TargetType t) -> target.equals(t.internalName());
        List<InjectSpec> injections = spec.injections();
        for (int i = 0; i < injections.size(); i++) {
            InjectSpec inject = injections.get(i);
            // 方法名 / 描述符内 intermediary 名经 resolver 门面查 obf，未命中保留原名；
            // 快照保留原始展示名（便于排障对照 Mixin 源码声明）。
            String resolvedMethod = ReflectionMapping.methodName(target, inject.descriptor(), inject.methodName());
            String resolvedDescriptor = ReflectionMapping.translateDescriptor(inject.descriptor());
            String id = spec.mixClassName() + "#" + inject.methodName() + "@" + inject.at();
            MixinPhase phase = inject.phase();
            InterceptorCallback callback = invocation -> weave.intercept.InterceptionOutcome.passThrough();
            delegate.registerInterceptor(id, matcher, phase, i,
                    resolvedMethod, resolvedDescriptor, inject.hookKind(), callback);
            snapshots.add(new BindingSnapshot(id, target, inject.methodName(), inject.descriptor(),
                    inject.at(), phase, inject.hookKind()));
        }
    }

    /**
     * @return 委托适配器上的绑定总数（三类绑定合计）
     */
    public int registrationCount() {
        return delegate.registrationCount();
    }

    /**
     * @return 已登记绑定的只读快照副本（按登记顺序）
     */
    public List<BindingSnapshot> bindings() {
        synchronized (snapshots) {
            return new ArrayList<>(snapshots);
        }
    }
}
