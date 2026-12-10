/*
  Copyright (C), 2018-2020, ZhangYuanSheng
  FileName: SpringHelper
  Author:   ZhangYuanSheng
  Date:     2020/5/28 21:08
  Description: 
  History:
  <author>          <time>          <version>          <desc>
  作者姓名            修改时间           版本号              描述
 */
package com.github.restful.tool.utils.scanner;

import com.github.restful.tool.annotation.SpringHttpMethodAnnotation;
import com.github.restful.tool.beans.HttpMethod;
import com.github.restful.tool.beans.Request;
import com.github.restful.tool.utils.DependencyScanUtil;
import com.github.restful.tool.utils.RestUtil;
import com.github.restful.tool.utils.SystemUtil;
import com.intellij.lang.jvm.annotation.*;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.IndexNotReadyException;
import com.intellij.openapi.project.Project;
import com.intellij.psi.*;
import com.intellij.psi.impl.java.stubs.index.JavaAnnotationIndex;
import com.intellij.psi.search.GlobalSearchScope;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * @author ZhangYuanSheng
 * @version 1.0
 */
public class SpringHelper {

    @NotNull
    public static List<Request> getSpringRequestByModule(@NotNull Project project, @NotNull Module module) {
        List<Request> moduleList = new ArrayList<>(0);

        List<PsiClass> controllers = getAllControllerClass(project, module);
        for (PsiClass controllerClass : controllers) {
            moduleList.addAll(getRequests(controllerClass, module.getName()));
        }

        moduleList.addAll(KotlinUtil.getKotlinRequests(project, module));

        return moduleList;
    }

    @NotNull
    public static List<Request> getRequests(@NotNull PsiClass psiClass) {
        return getRequests(psiClass, null);
    }

    @NotNull
    public static List<Request> getRequests(@NotNull PsiClass psiClass, @Nullable String moduleName) {
        List<Request> requests = new ArrayList<>();
        List<Request> parentRequests = new ArrayList<>();
        List<Request> childrenRequests = new ArrayList<>();

        PsiAnnotation psiAnnotation = RestUtil.getClassAnnotation(
                psiClass,
                SpringHttpMethodAnnotation.REQUEST_MAPPING.getQualifiedName(),
                SpringHttpMethodAnnotation.REQUEST_MAPPING.getShortName()
        );
        if (psiAnnotation != null) {
            parentRequests = getRequests(psiAnnotation, null);
        }

        // ==================== [FIX] 新增 @FeignClient path 支持 ====================
        // FeignClient 接口可能没有 @RequestMapping，而是通过 @FeignClient(path=...) 定义基础路径
        if (parentRequests.isEmpty() && psiClass.hasAnnotation(Control.FeignClient.getQualifiedName())) {
            PsiAnnotation feignAnnotation = psiClass.getAnnotation(Control.FeignClient.getQualifiedName());
            if (feignAnnotation != null) {
                String feignPath = getFeignClientPath(feignAnnotation);
                if (feignPath != null && !feignPath.isEmpty()) {
                    parentRequests.add(new Request(HttpMethod.REQUEST, SystemUtil.formatPath(feignPath), null));
                }
            }
        }
        // ==================== [FIX] END ====================

        PsiMethod[] psiMethods = psiClass.getAllMethods();
        for (PsiMethod psiMethod : psiMethods) {
            childrenRequests.addAll(getRequests(psiMethod));
        }
        if (parentRequests.isEmpty()) {
            requests.addAll(childrenRequests);
        } else {
            parentRequests.forEach(parentRequest -> childrenRequests.forEach(childrenRequest -> {
                Request request = childrenRequest.copyWithParent(parentRequest);
                requests.add(request);
            }));
        }

        applyMetadata(requests, psiClass, moduleName);
        return requests;
    }

    /**
     * Attaches class / module / dependency information to every scanned request.
     */
    private static void applyMetadata(@NotNull List<Request> requests,
                                      @NotNull PsiClass psiClass,
                                      @Nullable String moduleName) {
        if (requests.isEmpty()) {
            return;
        }
        String qualifiedClassName = psiClass.getQualifiedName();
        boolean fromLibrary = DependencyScanUtil.isLibraryElement(psiClass);
        String libraryName = fromLibrary ? DependencyScanUtil.getLibraryName(psiClass) : null;

        String serviceName = null;
        String serviceUrl = null;
        String servicePath = null;
        PsiAnnotation feignAnnotation = psiClass.getAnnotation(Control.FeignClient.getQualifiedName());
        if (feignAnnotation != null) {
            serviceName = firstNonEmpty(
                    getAnnotationString(feignAnnotation, "value"),
                    getAnnotationString(feignAnnotation, "name")
            );
            serviceUrl = getAnnotationString(feignAnnotation, "url");
            servicePath = getFeignClientPath(feignAnnotation);
        }

        for (Request request : requests) {
            request.setModuleName(moduleName);
            request.setQualifiedClassName(qualifiedClassName);
            request.setFromLibrary(fromLibrary);
            request.setLibraryName(libraryName);
            request.setServiceName(serviceName);
            request.setServiceUrl(serviceUrl);
            request.setServicePath(servicePath);
        }
    }

    @Nullable
    private static String firstNonEmpty(@Nullable String first, @Nullable String second) {
        if (first != null && !first.isEmpty()) {
            return first;
        }
        return second != null && !second.isEmpty() ? second : null;
    }

    @Nullable
    private static String getAnnotationString(@NotNull PsiAnnotation annotation, @NotNull String attributeName) {
        for (JvmAnnotationAttribute attribute : annotation.getAttributes()) {
            if (!attributeName.equals(attribute.getAttributeName())) {
                continue;
            }
            Object value = RestUtil.getAttributeValue(attribute.getAttributeValue());
            if (value instanceof String) {
                return (String) value;
            }
        }
        return null;
    }

    // ==================== [FIX] 新增方法：提取 @FeignClient 的 path 属性 ====================
    @Nullable
    private static String getFeignClientPath(@NotNull PsiAnnotation annotation) {
        for (JvmAnnotationAttribute attribute : annotation.getAttributes()) {
            String name = attribute.getAttributeName();
            if ("path".equals(name) || "value".equals(name)) {
                // 优先使用 path，其次 value（但 FeignClient 的 value 是服务名，不是路径）
                if ("value".equals(name)) {
                    continue; // FeignClient 的 value 是服务名，跳过
                }
                Object value = RestUtil.getAttributeValue(attribute.getAttributeValue());
                if (value instanceof String) {
                    return (String) value;
                }
            }
        }
        // 尝试读取 contextId 对应的 path 属性
        for (JvmAnnotationAttribute attribute : annotation.getAttributes()) {
            if ("path".equals(attribute.getAttributeName())) {
                Object value = RestUtil.getAttributeValue(attribute.getAttributeValue());
                if (value instanceof String) {
                    return (String) value;
                }
            }
        }
        return null;
    }
    // ==================== [FIX] END ====================

    public static boolean hasRestful(@NotNull PsiClass psiClass) {
        // ==================== [FIX] 新增 @FeignClient 判断 ====================
        if (psiClass.hasAnnotation(Control.Controller.getQualifiedName())
                || psiClass.hasAnnotation(Control.RestController.getQualifiedName())
                || psiClass.hasAnnotation(Control.FeignClient.getQualifiedName())) {
            return true;
        }
        // ==================== [FIX] END ====================
        // Interfaces / classes may only declare mapping annotations on their methods.
        for (PsiMethod method : psiClass.getMethods()) {
            for (PsiAnnotation annotation : method.getModifierList().getAnnotations()) {
                if (SpringHttpMethodAnnotation.getByQualifiedName(annotation.getQualifiedName()) != null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 获取所有的控制器类。
     * <p>
     * Discovery is source-first and unified:
     * <ol>
     *     <li>classes annotated with {@code @Controller}, {@code @RestController} or {@code @FeignClient};</li>
     *     <li>classes / interfaces that only declare method level mappings such as
     *     {@code @RequestMapping}, {@code @GetMapping} ... (this is how API interfaces packaged
     *     inside dependency jars are found).</li>
     * </ol>
     * Library elements are kept only when {@link DependencyScanUtil} accepts them.
     *
     * @param project project
     * @param module  module
     * @return Collection<PsiClass>
     */
    @NotNull
    private static List<PsiClass> getAllControllerClass(@NotNull Project project, @NotNull Module module) {
        if (DumbService.isDumb(project)) {
            return Collections.emptyList();
        }
        Map<String, PsiClass> controllers = new LinkedHashMap<>();

        GlobalSearchScope moduleScope = DependencyScanUtil.getScanScope(module);
        try {
            for (Control control : Control.values()) {
                for (PsiAnnotation annotation : JavaAnnotationIndex.getInstance().get(
                        control.getName(), project, moduleScope)) {
                    PsiClass owner = getOwnerClass(annotation);
                    if (owner == null || !DependencyScanUtil.isAcceptedLibraryElement(owner)) {
                        continue;
                    }
                    addControllerClass(controllers, owner);
                }
            }

            for (String annotationName : getMappingAnnotationNames()) {
                for (PsiAnnotation annotation : JavaAnnotationIndex.getInstance().get(
                        annotationName, project, moduleScope)) {
                    if (SpringHttpMethodAnnotation.getByQualifiedName(annotation.getQualifiedName()) == null) {
                        continue;
                    }
                    PsiClass owner = getOwnerClass(annotation);
                    if (owner == null || !DependencyScanUtil.isMethodLevelDiscoveryAllowed(owner)) {
                        continue;
                    }
                    addControllerClass(controllers, owner);
                }
            }
        } catch (IndexNotReadyException ignored) {
            return Collections.emptyList();
        }
        return new ArrayList<>(controllers.values());
    }

    /**
     * Resolves the class that declares the annotation. Both class level and method level
     * annotations are supported.
     */
    @Nullable
    private static PsiClass getOwnerClass(@NotNull PsiAnnotation annotation) {
        PsiElement modifierList = annotation.getParent();
        if (modifierList == null) {
            return null;
        }
        PsiElement owner = modifierList.getParent();
        if (owner instanceof PsiClass) {
            return (PsiClass) owner;
        }
        if (owner instanceof PsiMethod) {
            return ((PsiMethod) owner).getContainingClass();
        }
        return null;
    }

    private static void addControllerClass(@NotNull Map<String, PsiClass> controllers, @NotNull PsiClass psiClass) {
        if (psiClass.isAnnotationType()) {
            return;
        }
        String qualifiedName = psiClass.getQualifiedName();
        if (qualifiedName == null) {
            qualifiedName = psiClass.getName();
        }
        if (qualifiedName == null) {
            return;
        }
        PsiClass existing = controllers.get(qualifiedName);
        if (existing == null) {
            controllers.put(qualifiedName, psiClass);
            return;
        }
        // Prefer the project source over a class with the same name packaged in a jar.
        boolean newIsSource = !DependencyScanUtil.isLibraryElement(psiClass);
        boolean oldIsSource = !DependencyScanUtil.isLibraryElement(existing);
        if (newIsSource && !oldIsSource) {
            controllers.put(qualifiedName, psiClass);
        }
    }

    @NotNull
    private static Set<String> getMappingAnnotationNames() {
        Set<String> names = new LinkedHashSet<>();
        for (SpringHttpMethodAnnotation annotation : SpringHttpMethodAnnotation.values()) {
            if (annotation.getMethod() != null) {
                names.add(annotation.getShortName());
            }
        }
        return names;
    }

    /**
     * 获取注解中的参数，生成RequestBean
     *
     * @param annotation annotation
     * @return list
     * @see SpringHelper#getRequests(PsiMethod)
     */
    @NotNull
    private static List<Request> getRequests(@NotNull PsiAnnotation annotation, @Nullable PsiMethod psiMethod) {
        String annotationQualifiedName = annotation.getQualifiedName();
        SpringHttpMethodAnnotation spring = SpringHttpMethodAnnotation.getByQualifiedName(
                annotationQualifiedName
        );
        if (spring == null && annotationQualifiedName != null && annotation.getResolveScope().isSearchInLibraries()) {
            spring = SpringHttpMethodAnnotation.getByShortName(annotationQualifiedName);
        }
        Set<HttpMethod> methods = new HashSet<>();
        List<String> paths = new ArrayList<>();
        CustomRefAnnotation refAnnotation = null;
        if (spring == null) {
            refAnnotation = findCustomAnnotation(annotation);
            if (refAnnotation == null) {
                return Collections.emptyList();
            }
            methods.addAll(refAnnotation.getMethods());
        } else {
            methods.add(spring.getMethod());
        }

        // 是否为隐式的path（未定义value或者path）
        boolean hasImplicitPath = true;
        List<JvmAnnotationAttribute> attributes = annotation.getAttributes();
        for (JvmAnnotationAttribute attribute : attributes) {
            String name = attribute.getAttributeName();

            if (methods.contains(HttpMethod.REQUEST) && "method".equals(name)) {
                // method可能为数组
                Object value = RestUtil.getAttributeValue(attribute.getAttributeValue());
                if (value instanceof String) {
                    methods.add(HttpMethod.parse(value));
                } else if (value instanceof List) {
                    //noinspection unchecked,rawtypes
                    List<String> list = (List) value;
                    for (String item : list) {
                        if (item != null) {
                            item = item.substring(item.lastIndexOf(".") + 1);
                            methods.add(HttpMethod.parse(item));
                        }
                    }
                }
            }

            boolean flag = false;
            for (String path : new String[]{"value", "path"}) {
                if (path.equals(name)) {
                    flag = true;
                    break;
                }
            }
            if (!flag) {
                continue;
            }
            Object value = RestUtil.getAttributeValue(attribute.getAttributeValue());
            if (value instanceof String) {
                paths.add(SystemUtil.formatPath(value));
                hasImplicitPath = false;
            } else if (value instanceof List) {
                //noinspection unchecked,rawtypes
                List<Object> list = (List) value;
                boolean added = false;
                for (Object item : list) {
                    if (item != null) {
                        paths.add(SystemUtil.formatPath(item));
                        added = true;
                    }
                }
                if (added) {
                    hasImplicitPath = false;
                }
            }
            // Jar constants that cannot be resolved are ignored instead of aborting the scan.
        }
        if (hasImplicitPath) {
            if (psiMethod != null) {
                List<String> loopPaths;
                if (refAnnotation != null && !(loopPaths = refAnnotation.getPaths()).isEmpty()) {
                    paths.addAll(loopPaths);
                } else {
                    paths.add("/");
                }
            }
        }

        List<Request> requests = new ArrayList<>(paths.size());

        paths.forEach(path -> {
            for (HttpMethod method : methods) {
                if (method.equals(HttpMethod.REQUEST) && methods.size() > 1) {
                    continue;
                }
                requests.add(new Request(
                        method,
                        path,
                        psiMethod
                ));
            }
        });
        return requests;
    }

    /**
     * 获取方法中的参数请求，生成RequestBean
     *
     * @param method Psi方法
     * @return list
     */
    @NotNull
    private static List<Request> getRequests(@NotNull PsiMethod method) {
        List<Request> requests = new ArrayList<>();
        for (PsiAnnotation annotation : RestUtil.getMethodAnnotations(method)) {
            requests.addAll(getRequests(annotation, method));
        }

        return requests;
    }

    @Nullable
    private static CustomRefAnnotation findCustomAnnotation(@NotNull PsiAnnotation psiAnnotation) {
        PsiAnnotation qualifiedAnnotation = RestUtil.getQualifiedAnnotation(
                psiAnnotation,
                SpringHttpMethodAnnotation.REQUEST_MAPPING.getQualifiedName()
        );
        if (qualifiedAnnotation == null) {
            return null;
        }
        CustomRefAnnotation otherAnnotation = new CustomRefAnnotation();

        for (JvmAnnotationAttribute attribute : qualifiedAnnotation.getAttributes()) {
            Object methodValues = getAnnotationValue(attribute, "method");
            if (methodValues != null) {
                List<?> methods = methodValues instanceof List ? ((List<?>) methodValues) : Collections.singletonList(methodValues);
                if (methods.isEmpty()) {
                    continue;
                }
                for (Object method : methods) {
                    if (method == null) {
                        continue;
                    }
                    otherAnnotation.addMethods(HttpMethod.parse(method));
                }
                continue;
            }

            Object pathValues = getAnnotationValue(attribute, "path", "value");
            if (pathValues != null) {
                List<?> paths = pathValues instanceof List ? ((List<?>) pathValues) : Collections.singletonList(pathValues);
                if (!paths.isEmpty()) {
                    for (Object path : paths) {
                        if (path == null) {
                            continue;
                        }
                        otherAnnotation.addPath((String) path);
                    }
                }
            }
        }
        return otherAnnotation;
    }

    @Nullable
    private static Object getAnnotationValue(@NotNull JvmAnnotationAttribute attribute, @NotNull String... attrNames) {
        String attributeName = attribute.getAttributeName();
        if (attrNames.length < 1) {
            return null;
        }
        boolean matchAttrName = false;
        for (String attrName : attrNames) {
            if (attributeName.equals(attrName)) {
                matchAttrName = true;
                break;
            }
        }
        if (!matchAttrName) {
            return null;
        }
        JvmAnnotationAttributeValue attributeValue = attribute.getAttributeValue();
        return getAttributeValue(attributeValue);
    }

    private static Object getAttributeValue(@Nullable JvmAnnotationAttributeValue attributeValue) {
        if (attributeValue == null) {
            return null;
        }
        if (attributeValue instanceof JvmAnnotationConstantValue) {
            Object constantValue = ((JvmAnnotationConstantValue) attributeValue).getConstantValue();
            return constantValue == null ? null : constantValue.toString();
        } else if (attributeValue instanceof JvmAnnotationEnumFieldValue) {
            return ((JvmAnnotationEnumFieldValue) attributeValue).getFieldName();
        } else if (attributeValue instanceof JvmAnnotationArrayValue) {
            List<String> values = new ArrayList<>();
            for (JvmAnnotationAttributeValue value : ((JvmAnnotationArrayValue) attributeValue).getValues()) {
                values.add((String) getAttributeValue(value));
            }
            return values;
        }
        return null;
    }

    /**
     * 是否是Restful的项目
     *
     * @param project project
     * @param module  module
     * @return bool
     */
    public static boolean isRestfulProject(@NotNull final Project project, @NotNull final Module module) {
        try {
            GlobalSearchScope scope = DependencyScanUtil.getScanScope(module);
            JavaAnnotationIndex index = JavaAnnotationIndex.getInstance();
            for (Control control : Control.values()) {
                for (PsiAnnotation annotation : index.get(control.getName(), project, scope)) {
                    PsiClass owner = getOwnerClass(annotation);
                    if (owner != null && DependencyScanUtil.isAcceptedLibraryElement(owner)) {
                        return true;
                    }
                }
            }
            for (String annotationName : getMappingAnnotationNames()) {
                for (PsiAnnotation annotation : index.get(annotationName, project, scope)) {
                    if (SpringHttpMethodAnnotation.getByQualifiedName(annotation.getQualifiedName()) == null) {
                        continue;
                    }
                    PsiClass owner = getOwnerClass(annotation);
                    if (owner != null && DependencyScanUtil.isMethodLevelDiscoveryAllowed(owner)) {
                        return true;
                    }
                }
            }
        } catch (Exception ignore) {
        }
        return false;
    }

    enum Control {

        /**
         * <p>@Controller</p>
         */
        Controller("Controller", "org.springframework.stereotype.Controller"),

        /**
         * <p>@RestController</p>
         */
        RestController("RestController", "org.springframework.web.bind.annotation.RestController"),

        // ==================== [FIX] 新增 @FeignClient 枚举值 ====================
        /**
         * <p>@FeignClient</p>
         */
        FeignClient("FeignClient", "org.springframework.cloud.openfeign.FeignClient");
        // ==================== [FIX] END ====================

        private final String name;
        private final String qualifiedName;

        Control(String name, String qualifiedName) {
            this.name = name;
            this.qualifiedName = qualifiedName;
        }

        public String getName() {
            return name;
        }

        public String getQualifiedName() {
            return qualifiedName;
        }
    }

    private static class CustomRefAnnotation {

        private final List<String> paths;
        private final List<HttpMethod> methods;

        public CustomRefAnnotation() {
            this.paths = new ArrayList<>();
            this.methods = new ArrayList<>();
        }

        public void addPath(@NotNull String... paths) {
            if (paths.length < 1) {
                return;
            }
            this.paths.addAll(Arrays.asList(paths));
        }

        public void addMethods(@NotNull HttpMethod... methods) {
            if (methods.length < 1) {
                return;
            }
            this.methods.addAll(Arrays.asList(methods));
        }

        public List<String> getPaths() {
            return paths;
        }

        public List<HttpMethod> getMethods() {
            return methods;
        }
    }
}
