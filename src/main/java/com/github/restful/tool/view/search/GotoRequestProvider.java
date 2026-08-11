/*
  Copyright (C), 2018-2020, ZhangYuanSheng
  FileName: GotoRequestMappingProvider
  Author:   ZhangYuanSheng
  Date:     2020/5/12 20:49
  Description: 
  History:
  <author>          <time>          <version>          <desc>
  作者姓名            修改时间           版本号              描述
 */
package com.github.restful.tool.view.search;

import com.intellij.ide.util.gotoByName.ChooseByNameViewModel;
import com.intellij.ide.util.gotoByName.DefaultChooseByNameItemProvider;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.psi.PsiElement;
import com.intellij.psi.codeStyle.MinusculeMatcher;
import com.intellij.psi.codeStyle.NameUtil;
import com.intellij.util.Processor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * @author ZhangYuanSheng
 * @version 1.0
 */
public class GotoRequestProvider extends DefaultChooseByNameItemProvider {

    public GotoRequestProvider(@Nullable PsiElement context) {
        super(context);
    }

    @NotNull
    private static MinusculeMatcher buildPatternMatcher(@NotNull String pattern, @NotNull NameUtil.MatchingCaseSensitivity caseSensitivity) {
        return NameUtil.buildMatcher(pattern, caseSensitivity);
    }

    @NotNull
    public static String removeRedundancyMarkup(@NotNull String pattern) {
        String localhostRegex = "(http(s?)://)?(localhost)(:\\d+)?";
        String hostAndPortRegex = "(http(s?)://)?" +
                "( " +
                "([a-zA-Z0-9]([a-zA-Z0-9\\\\-]{0,61}[a-zA-Z0-9])?\\\\.)+[a-zA-Z]{2,6} |" +  // domain
                "((2[0-4]\\d|25[0-5]|[01]?\\d\\d?)\\.){3}(2[0-4]\\d|25[0-5]|[01]?\\d\\d?)" + // ip address
                ")";

        String localhost = "localhost";
        if (pattern.contains(localhost)) {
            pattern = pattern.replaceFirst(localhostRegex, "");
        }

        if (pattern.contains("http:") || pattern.contains("https:")) {
            // quick test if reg exp should be used
            pattern = pattern.replaceFirst(hostAndPortRegex, "");
        }

        // 包含参数
        if (pattern.contains("?")) {
            pattern = pattern.substring(0, pattern.indexOf("?"));
        }
        return pattern;
    }

    /**
     * [OPTIMIZE] Override filterElements to add URL-aware relevance sorting.
     * Results are ranked by match quality:
     *   Rank 0: Exact match (case-insensitive)
     *   Rank 1: URL ends with the pattern as a path suffix
     *   Rank 2: URL contains the full pattern as a substring
     *   Rank 3: Each '/'-segment of the pattern matches at the START of a URL segment
     *   Rank 4: Fuzzy / camelCase match (IDEA default)
     * Within each rank, shorter URLs rank first (more specific paths).
     */
    @Override
    public boolean filterElements(@NotNull ChooseByNameViewModel base,
                                  @NotNull String pattern,
                                  boolean everywhere,
                                  @NotNull ProgressIndicator indicator,
                                  @NotNull Processor<Object> consumer) {
        // Collect all matched items first
        List<Object> collected = new ArrayList<>();
        super.filterElements(base, pattern, everywhere, indicator, item -> {
            collected.add(item);
            return true;
        });

        if (collected.isEmpty()) {
            return true;
        }

        // Sort by relevance rank, then by URL length (shorter = more specific)
        String cleanPattern = removeRedundancyMarkup(pattern);
        String normalizedPattern = cleanPattern.startsWith("/") ? cleanPattern.substring(1) : cleanPattern;

        collected.sort((a, b) -> {
            int rankA = (a instanceof RestServiceItem) ? computeRelevanceRank(((RestServiceItem) a).getUrl(), normalizedPattern) : 4;
            int rankB = (b instanceof RestServiceItem) ? computeRelevanceRank(((RestServiceItem) b).getUrl(), normalizedPattern) : 4;
            if (rankA != rankB) return rankA - rankB;
            // Secondary sort: shorter URLs first (more specific)
            int lenA = (a instanceof RestServiceItem) ? ((RestServiceItem) a).getUrl().length() : Integer.MAX_VALUE;
            int lenB = (b instanceof RestServiceItem) ? ((RestServiceItem) b).getUrl().length() : Integer.MAX_VALUE;
            return lenA - lenB;
        });

        // Feed sorted items to the consumer
        for (Object item : collected) {
            indicator.checkCanceled();
            if (!consumer.process(item)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Compute relevance rank for a URL path against the user's search pattern.
     * Lower rank = higher priority (shown first).
     *
     * @param url     the API URL path (e.g., "/departmentGroup/list")
     * @param pattern the user's search input (without leading /)
     * @return relevance rank (0 = best, 4 = worst)
     */
    private static int computeRelevanceRank(@Nullable String url, @NotNull String pattern) {
        if (url == null || pattern.isEmpty()) return 4;

        String normalizedUrl = url.startsWith("/") ? url.substring(1) : url;
        String urlLower = normalizedUrl.toLowerCase();
        String patternLower = pattern.toLowerCase();

        // Rank 0: Exact match
        if (urlLower.equals(patternLower)) {
            return 0;
        }

        // Rank 1: URL ends with the pattern (e.g., pattern "list" matches "/departmentGroup/list")
        if (urlLower.endsWith("/" + patternLower) || urlLower.equals(patternLower)) {
            return 1;
        }

        // Rank 2: Full pattern is a direct substring of the URL
        if (urlLower.contains(patternLower)) {
            return 2;
        }

        // Rank 3: Multi-segment path prefix matching
        if (pattern.contains("/")) {
            String[] patternSegments = pattern.split("/");
            String[] urlSegments = normalizedUrl.split("/");

            boolean allSegmentsMatch = true;
            for (String pSeg : patternSegments) {
                if (pSeg.isEmpty()) continue;
                String pSegLower = pSeg.toLowerCase();
                boolean segMatched = false;
                for (String uSeg : urlSegments) {
                    if (uSeg.isEmpty()) continue;
                    if (uSeg.toLowerCase().startsWith(pSegLower)) {
                        segMatched = true;
                        break;
                    }
                }
                if (!segMatched) {
                    allSegmentsMatch = false;
                    break;
                }
            }
            if (allSegmentsMatch) {
                return 3;
            }
        }

        // Rank 4: Fuzzy / camelCase match (default)
        return 4;
    }
}
