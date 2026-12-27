package net.fabricmc.fabric.api.biome.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.util.Identifier;
import net.fabricmc.fabric.api.util.TriState;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.Function;
import java.util.function.BiFunction;

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.biome.v1.BiomeModificationContext。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public interface BiomeModificationContext {
    Object getWeather();
    Object getEffects();
    Object getGenerationSettings();
    Object getSpawnSettings();
    void setPrecipitation(boolean hasPrecipitation);
    void setTemperature(float temperature);
    void setTemperatureModifier(Object temperatureModifier);
    void setDownfall(float downfall);
    void setFogColor(int color);
    void setWaterColor(int color);
    void setWaterFogColor(int color);
    void setSkyColor(int color);
    void setFoliageColor(Optional color);
    void setGrassColor(Optional color);
    void setGrassColorModifier(Object colorModifier);
    void setParticleConfig(Optional particleConfig);
    void setAmbientSound(Optional sound);
    void setMoodSound(Optional sound);
    void setAdditionsSound(Optional sound);
    void setMusic(Optional sound);
    boolean removeFeature(Object step, Object placedFeatureKey);
    void addFeature(Object step, Object placedFeatureKey);
    void addCarver(Object step, Object carverKey);
    boolean removeCarver(Object step, Object configuredCarverKey);
    void setCreatureSpawnProbability(float probability);
    void addSpawn(Object spawnGroup, Object spawnEntry);
    boolean removeSpawns(Object arg0, Object predicate);
    void setSpawnCost(Object entityType, double mass, double gravityLimit);
    void clearSpawnCost(Object entityType);
}
