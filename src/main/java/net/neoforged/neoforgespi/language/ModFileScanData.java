package net.neoforged.neoforgespi.language;

import org.objectweb.asm.Type;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 模组文件扫描记录门面。对应上游
 * {@code net.neoforged.neoforgespi.language.ModFileScanData}。
 *
 * <p>自研兼容实现：类/注解记录以 ASM {@link Type} 描述；真实扫描由类扫描器在真实链路
 * 填充（BLOCKED-on-real-MC）。</p>
 */
public class ModFileScanData {

    private final Set<ClassData> classes = new LinkedHashSet<>();
    private final Set<AnnotationData> annotations = new LinkedHashSet<>();
    private final List<IModFileInfo> modFiles = new ArrayList<>();

    /**
     * @return 扫描到的类记录
     */
    public Set<ClassData> getClasses() {
        return classes;
    }

    /**
     * @return 扫描到的注解记录
     */
    public Set<AnnotationData> getAnnotations() {
        return annotations;
    }

    /**
     * 按注解类型与目标元素类型过滤。
     *
     * @param type        注解类型
     * @param elementType 目标元素类型
     * @return 命中注解记录流
     */
    public Stream<AnnotationData> getAnnotatedBy(Class<? extends Annotation> type, ElementType elementType) {
        Type anType = Type.getType(type);
        return getAnnotations().stream()
                .filter(ad -> ad.targetType == elementType && ad.annotationType.equals(anType));
    }

    /**
     * 追加所属文件元信息。
     *
     * @param info 文件元信息
     */
    public void addModFileInfo(IModFileInfo info) {
        this.modFiles.add(info);
    }

    /**
     * @return 已登记的文件元信息
     */
    public List<IModFileInfo> getIModInfoData() {
        return modFiles;
    }

    /**
     * 类记录。
     *
     * @param clazz      类类型
     * @param parent     父类类型
     * @param interfaces 实现接口类型集合
     */
    public record ClassData(Type clazz, Type parent, Set<Type> interfaces) {
    }

    /**
     * 注解记录。
     *
     * @param annotationType 注解类型
     * @param targetType     目标元素类型
     * @param clazz           所属类类型
     * @param memberName      成员名（类级为 null）
     * @param annotationData 注解属性表
     */
    public record AnnotationData(Type annotationType, ElementType targetType, Type clazz,
                                 String memberName, Map<String, Object> annotationData) {
    }
}
