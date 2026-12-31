package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.Person;
import net.fabricmc.loader.api.metadata.VersionPredicate;
import net.fabricmc.loader.util.version.VersionParsingException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Fabric 元数据门面实现，包装内部 {@link io.weloader.mod.ModMetadata}。
 */
public final class FabricMetadata implements ModMetadata {

    private final io.weloader.mod.ModMetadata delegate;

    /**
     * @param delegate 内部元数据
     */
    public FabricMetadata(io.weloader.mod.ModMetadata delegate) {
        this.delegate = delegate;
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public Version getVersion() {
        return Version.of(delegate.getVersion());
    }

    @Override
    public List<Person> getAuthors() {
        return toPersons(delegate.getAuthors());
    }

    @Override
    public String getDescription() {
        return delegate.getDescription();
    }

    @Override
    public List<Person> getContributors() {
        return toPersons(delegate.getContributors());
    }

    @Override
    public String getType() {
        return delegate.getType();
    }

    @Override
    public Collection<String> getProvides() {
        return new ArrayList<>(delegate.getProvides());
    }

    @Override
    public ModEnvironment getEnvironment() {
        String env = delegate.getEnvironment();
        if ("client".equalsIgnoreCase(env)) {
            return ModEnvironment.CLIENT;
        }
        if ("server".equalsIgnoreCase(env)) {
            return ModEnvironment.SERVER;
        }
        return ModEnvironment.UNIVERSAL;
    }

    @Override
    public Collection<ModDependency> getDependencies() {
        List<ModDependency> deps = new ArrayList<>();
        addDeps(deps, ModDependency.Kind.DEPENDS, delegate.getDepends());
        addDeps(deps, ModDependency.Kind.RECOMMENDS, delegate.getOptionalDepends());
        addDeps(deps, ModDependency.Kind.SUGGESTS, delegate.getSuggests());
        addDeps(deps, ModDependency.Kind.CONFLICTS, delegate.getConflicts());
        addDeps(deps, ModDependency.Kind.BREAKS, delegate.getBreaks());
        return deps;
    }

    @Override
    public ContactInformation getContact() {
        return new ContactInformation(delegate.getContact());
    }

    @Override
    public List<String> getLicense() {
        return new ArrayList<>(delegate.getLicense());
    }

    @Override
    public Optional<String> getIconPath(int size) {
        String icon = delegate.getIconPath();
        return icon == null || icon.isBlank() ? Optional.empty() : Optional.of(icon);
    }

    @Override
    public Map<String, CustomValue> getCustomValues() {
        Map<String, CustomValue> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : delegate.getCustomValues().entrySet()) {
            out.put(e.getKey(), CustomValue.of(e.getValue()));
        }
        return out;
    }

    private static void addDeps(List<ModDependency> target, ModDependency.Kind kind,
                               Map<String, String> ranges) {
        for (Map.Entry<String, String> e : ranges.entrySet()) {
            List<VersionPredicate> requirements = new ArrayList<>();
            try {
                requirements.add(VersionPredicate.parse(e.getValue()));
            } catch (VersionParsingException ex) {
                // 非法范围串回落任意版本，不阻断依赖登记
            }
            target.add(new ModDependency(kind, e.getKey(), requirements, List.of()));
        }
    }

    private static List<Person> toPersons(String raw) {
        List<Person> persons = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return persons;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String name = part.trim();
            if (!name.isEmpty() && seen.add(name)) {
                persons.add(new Person(name, ContactInformation.EMPTY));
            }
        }
        return persons;
    }
}
