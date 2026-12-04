package com.winter.cloud.common.core.utils;

import com.winter.cloud.common.core.utils.function.FunctionTwoAction;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.modelmapper.PropertyMap;
import org.modelmapper.TypeMap;
import org.modelmapper.convention.MatchingStrategies;
import org.modelmapper.convention.NameTransformers;
import org.modelmapper.convention.NamingConventions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Bean / List 转换工具（基于 ModelMapper）。
 * <p>
 * 约定：STRICT 同名映射；源字段为 null 时不覆盖目标；Converter/TypeMap 应在应用启动阶段注册。
 * </p>
 *
 * @author Damien
 */
public final class AutoMapUtils {

    private static final ModelMapper MODEL_MAPPER = new ModelMapper();

    static {
        MODEL_MAPPER.getConfiguration()
                .setSourceNamingConvention(NamingConventions.JAVABEANS_ACCESSOR)
                .setDestinationNamingConvention(NamingConventions.JAVABEANS_MUTATOR)
                .setSourceNameTransformer(NameTransformers.JAVABEANS_ACCESSOR)
                .setDestinationNameTransformer(NameTransformers.JAVABEANS_MUTATOR)
                .setMatchingStrategy(MatchingStrategies.STRICT)
                // 部分更新场景：避免 source 的 null 把 destination 已有值冲掉
                .setSkipNullEnabled(true);
    }

    private AutoMapUtils() {
    }

    /**
     * 将源对象属性加载到已有目标对象（跳过 null 字段）
     *
     * @param source 源对象
     * @param destination 被赋值对象
     */
    public static void mapForLoad(Object source, Object destination) {
        if (source == null || destination == null) {
            return;
        }
        MODEL_MAPPER.map(source, destination);
    }

    /**
     * 集合转换
     *
     * @param sourceList 源列表
     * @param targetClass 目标类型
     * @return 目标列表（源为 null 返回空列表；元素为 null 则跳过）
     */
    public static <Source, Target> List<Target> mapForList(Collection<Source> sourceList, Class<Target> targetClass) {
        return mapForList(sourceList, targetClass, null);
    }

    /**
     * 集合转换，并允许对字段名不一致的属性做二次赋值
     *
     * @param sourceList 源列表
     * @param targetClass 目标类型
     * @param convertAction 自定义赋值（可为 null）
     * @return 目标列表
     */
    public static <Source, Target> List<Target> mapForList(Collection<Source> sourceList, Class<Target> targetClass,
                                                           FunctionTwoAction<Source, Target> convertAction) {
        if (sourceList == null || sourceList.isEmpty()) {
            return new ArrayList<>(0);
        }
        List<Target> items = new ArrayList<>(sourceList.size());
        for (Source source : sourceList) {
            if (source == null) {
                continue;
            }
            Target item = map(source, targetClass);
            if (convertAction != null) {
                convertAction.apply(source, item);
            }
            items.add(item);
        }
        return items;
    }

    /**
     * 新建目标对象并拷贝同名属性
     *
     * @param source 源对象
     * @param targetClass 目标类型
     * @return 目标对象；source 为 null 时返回 null
     */
    public static <Target> Target map(Object source, Class<Target> targetClass) {
        if (source == null || targetClass == null) {
            return null;
        }
        return MODEL_MAPPER.map(source, targetClass);
    }

    /**
     * 新建目标对象并拷贝，再执行自定义赋值
     *
     * @param source 源对象
     * @param targetClass 目标类型
     * @param convertAction 自定义赋值（可为 null）
     * @return 目标对象
     */
    public static <Source, Target> Target map(Source source, Class<Target> targetClass,
                                              FunctionTwoAction<Source, Target> convertAction) {
        if (source == null || targetClass == null) {
            return null;
        }
        Target result = MODEL_MAPPER.map(source, targetClass);
        if (convertAction != null) {
            convertAction.apply(source, result);
        }
        return result;
    }

    /**
     * 按命名 TypeMap 转换
     *
     * @param source 源对象
     * @param targetClass 目标类型
     * @param typeMapName TypeMap 名称
     * @return 目标对象
     */
    public static <Target> Target map(Object source, Class<Target> targetClass, String typeMapName) {
        if (source == null || targetClass == null) {
            return null;
        }
        return MODEL_MAPPER.map(source, targetClass, typeMapName);
    }

    /**
     * 按命名 TypeMap 转换，再执行自定义赋值
     *
     * @param source 源对象
     * @param targetClass 目标类型
     * @param typeMapName TypeMap 名称
     * @param convertAction 自定义赋值（可为 null）
     * @return 目标对象
     */
    public static <Source, Target> Target map(Source source, Class<Target> targetClass, String typeMapName,
                                              FunctionTwoAction<Source, Target> convertAction) {
        if (source == null || targetClass == null) {
            return null;
        }
        Target result = MODEL_MAPPER.map(source, targetClass, typeMapName);
        if (convertAction != null) {
            convertAction.apply(source, result);
        }
        return result;
    }

    /**
     * 注册全局 Converter（建议仅在启动阶段调用）
     *
     * @param converter 转换器
     */
    public static <S, D> void addConverter(Converter<S, D> converter) {
        if (converter == null) {
            return;
        }
        synchronized (MODEL_MAPPER) {
            MODEL_MAPPER.addConverter(converter);
        }
    }

    /**
     * 注册全局 PropertyMap（建议仅在启动阶段调用）
     *
     * @param propertyMap 属性映射
     * @return TypeMap
     */
    public static <S, D> TypeMap<S, D> addMappings(PropertyMap<S, D> propertyMap) {
        if (propertyMap == null) {
            return null;
        }
        synchronized (MODEL_MAPPER) {
            return MODEL_MAPPER.addMappings(propertyMap);
        }
    }
}
