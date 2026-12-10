package com.github.restful.tool.utils;

import com.github.restful.tool.beans.PropertiesKey;
import com.github.restful.tool.beans.settings.Settings;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ModuleRootManager;
import com.intellij.openapi.roots.OrderRootType;
import com.intellij.openapi.roots.ProjectFileIndex;
import com.intellij.openapi.roots.libraries.Library;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.search.GlobalSearchScope;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controls whether dependency jars participate in API scanning and which libraries are accepted.
 */
public final class DependencyScanUtil {

    /**
     * Libraries that almost never contain business APIs. Users can override this list in settings.
     */
    public static final String DEFAULT_EXCLUDE_PATTERNS =
            "org.springframework*;org.jetbrains*;org.apache*;com.fasterxml*;com.google*;io.netty*;"
                    + "io.projectreactor*;io.micrometer*;org.slf4j*;ch.qos*;org.hibernate*;"
                    + "jakarta*;javax*;org.junit*;org.mockito*;org.assertj*;org.hamcrest*;"
                    + "org.yaml*;org.aspectj*;com.alibaba.fastjson*;com.alibaba.nacos*;";

    private DependencyScanUtil() {
    }

    /**
     * jar class root -> library name, cleared at the beginning of every scan.
     */
    private static final Map<Project, Map<String, String>> LIBRARY_NAME_CACHE = new WeakHashMap<>();

    public static void clearCaches() {
        LIBRARY_NAME_CACHE.clear();
    }

    /**
     * The new dependency-jar scanning switch.
     */
    public static boolean isDependencyScanEnabled(@Nullable Project project) {
        if (project == null) {
            return Settings.SystemOptionForm.SCAN_DEPENDENCY_API.getData();
        }
        return Settings.SystemOptionForm.SCAN_DEPENDENCY_API.getData();
    }

    /**
     * Libraries are read from the index when either the legacy "with library" toggle or the new
     * dependency scanning switch is on.
     */
    public static boolean shouldUseLibraryScope(@NotNull Project project) {
        return PropertiesKey.scanServiceWithLibrary(project) || isDependencyScanEnabled(project);
    }

    @NotNull
    public static GlobalSearchScope getScanScope(@NotNull Module module) {
        if (shouldUseLibraryScope(module.getProject())) {
            return module.getModuleWithLibrariesScope();
        }
        return module.getModuleScope();
    }

    public static boolean isLibraryElement(@Nullable PsiElement element) {
        VirtualFile file = getVirtualFile(element);
        if (file == null) {
            return false;
        }
        return ProjectFileIndex.getInstance(element.getProject()).isInLibrary(file);
    }

    @Nullable
    public static String getLibraryName(@Nullable PsiElement element) {
        VirtualFile file = getVirtualFile(element);
        if (file == null) {
            return null;
        }
        Project project = element.getProject();
        ProjectFileIndex fileIndex = ProjectFileIndex.getInstance(project);
        VirtualFile classRoot = fileIndex.getClassRootForFile(file);
        if (classRoot == null) {
            return null;
        }
        Map<String, String> cache;
        synchronized (LIBRARY_NAME_CACHE) {
            cache = LIBRARY_NAME_CACHE.computeIfAbsent(project, key -> new ConcurrentHashMap<>());
        }
        String cacheKey = classRoot.getPath();
        if (cache.containsKey(cacheKey)) {
            String cached = cache.get(cacheKey);
            return cached.isEmpty() ? null : cached;
        }
        String libraryName = findLibraryName(project, classRoot);
        cache.put(cacheKey, libraryName == null ? "" : libraryName);
        return libraryName;
    }

    /**
     * Maps a jar class root to the owning library by comparing it with every module's libraries.
     */
    @Nullable
    private static String findLibraryName(@NotNull Project project, @NotNull VirtualFile classRoot) {
        final List<String> found = new ArrayList<>(1);
        for (Module module : ModuleManager.getInstance(project).getModules()) {
            ModuleRootManager.getInstance(module).orderEntries().forEachLibrary(library -> {
                for (VirtualFile root : getLibraryRoots(library)) {
                    if (root.equals(classRoot)) {
                        String name = library.getName();
                        if (name != null) {
                            found.add(name);
                        }
                        return false;
                    }
                }
                return true;
            });
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        return null;
    }

    @NotNull
    private static VirtualFile[] getLibraryRoots(@NotNull Library library) {
        VirtualFile[] roots = library.getFiles(OrderRootType.CLASSES);
        return roots == null ? VirtualFile.EMPTY_ARRAY : roots;
    }

    /**
     * Whether an element found in library scope may be reported as an API.
     * Legacy "scan with library" keeps its old semantics (all libraries);
     * the new dependency scanning applies user include/exclude patterns.
     */
    public static boolean isAcceptedLibraryElement(@Nullable PsiElement element) {
        if (element == null) {
            return false;
        }
        if (!isLibraryElement(element)) {
            return true;
        }
        Project project = element.getProject();
        if (PropertiesKey.scanServiceWithLibrary(project)) {
            return true;
        }
        if (!isDependencyScanEnabled(project)) {
            return false;
        }
        return matchesFilter(getLibraryName(element));
    }

    /**
     * Method-level mapping discovery is much broader than class-level annotation discovery,
     * so it is only enabled for libraries when the user explicitly keeps dependency scanning on.
     */
    public static boolean isMethodLevelDiscoveryAllowed(@Nullable PsiElement element) {
        if (element == null) {
            return false;
        }
        if (!isLibraryElement(element)) {
            return true;
        }
        Project project = element.getProject();
        return isDependencyScanEnabled(project) && matchesFilter(getLibraryName(element));
    }

    /**
     * Accepts a library when it matches an include pattern (if any) and does not match an exclude
     * pattern. A non-empty include list acts as an allowlist.
     */
    public static boolean matchesFilter(@Nullable String libraryName) {
        if (libraryName == null || libraryName.isEmpty()) {
            return false;
        }
        List<String> includes = getPatterns(Settings.SystemOptionForm.DEPENDENCY_INCLUDE_PATTERNS.getData());
        List<String> excludes = getPatterns(Settings.SystemOptionForm.DEPENDENCY_EXCLUDE_PATTERNS.getData());
        return matchesFilter(libraryName, includes, excludes);
    }

    static boolean matchesFilter(@NotNull String libraryName,
                                 @NotNull List<String> includes,
                                 @NotNull List<String> excludes) {
        if (libraryName.isEmpty()) {
            return false;
        }
        String normalized = normalizeLibraryName(libraryName);

        if (!includes.isEmpty()) {
            return matchesAny(includes, normalized);
        }
        if (!excludes.isEmpty() && matchesAny(excludes, normalized)) {
            return false;
        }
        // Keep the old behaviour when users clear the exclude list: scan everything.
        return true;
    }

    @NotNull
    private static List<String> getPatterns(@Nullable String raw) {
        List<String> patterns = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return patterns;
        }
        for (String item : raw.split("[\\s,;]+")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                patterns.add(trimmed);
            }
        }
        return patterns;
    }

    private static boolean matchesAny(@NotNull List<String> patterns, @NotNull String libraryName) {
        String[] candidates = libraryName.split("\\s+");
        for (String pattern : patterns) {
            Pattern regex = wildcardToRegex(pattern);
            for (String candidate : candidates) {
                if (regex.matcher(candidate).matches()) {
                    return true;
                }
            }
        }
        return false;
    }

    @NotNull
    private static Pattern wildcardToRegex(@NotNull String wildcard) {
        StringBuilder regex = new StringBuilder("^");
        for (char c : wildcard.toCharArray()) {
            switch (c) {
                case '*':
                    regex.append(".*");
                    break;
                case '?':
                    regex.append('.');
                    break;
                default:
                    if ("\\.[]{}()+-^$|".indexOf(c) >= 0) {
                        regex.append('\\');
                    }
                    regex.append(c);
            }
        }
        return Pattern.compile(regex.append('$').toString(), Pattern.CASE_INSENSITIVE);
    }

    /**
     * Produces both a full library name and a "groupId:artifactId" form:
     * "Maven: com.miniso:miniso-base-service-api:2.5.0.1" ->
     * "com.miniso:miniso-base-service-api:2.5.0.1" and "com.miniso:miniso-base-service-api".
     */
    @NotNull
    private static String normalizeLibraryName(@NotNull String libraryName) {
        String name = libraryName.trim();
        if (name.startsWith("Maven: ")) {
            name = name.substring("Maven: ".length()).trim();
        }
        // "com.miniso:miniso-base-service-api:2.5.0.1 (sources)" or similar
        int suffix = name.indexOf(" (");
        if (suffix > 0) {
            name = name.substring(0, suffix).trim();
        }
        String[] parts = name.split(":");
        if (parts.length >= 3) {
            // match patterns against the full coordinate, groupId:artifactId and artifactId
            return name + " " + parts[0] + ":" + parts[1] + " " + parts[1];
        }
        return name;
    }

    @Nullable
    private static VirtualFile getVirtualFile(@Nullable PsiElement element) {
        if (element == null) {
            return null;
        }
        PsiFile psiFile = element.getContainingFile();
        if (psiFile == null) {
            return null;
        }
        return psiFile.getVirtualFile();
    }
}
