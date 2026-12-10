package com.github.restful.tool.annotation;


import com.github.restful.tool.beans.HttpMethod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author ZhangYuanSheng
 */
@SuppressWarnings("ALL")
public enum JaxrsHttpMethodAnnotation {

    /**
     * GET
     */
    GET("javax.ws.rs.GET", HttpMethod.GET),
    /**
     * POST
     */
    POST("javax.ws.rs.POST", HttpMethod.POST),
    /**
     * PUT
     */
    PUT("javax.ws.rs.PUT", HttpMethod.PUT),
    /**
     * DELETE
     */
    DELETE("javax.ws.rs.DELETE", HttpMethod.DELETE),
    /**
     * HEAD
     */
    HEAD("javax.ws.rs.HEAD", HttpMethod.HEAD),
    /**
     * PATCH
     */
    PATCH("javax.ws.rs.PATCH", HttpMethod.PATCH),
    /**
     * Jakarta GET
     */
    JAKARTA_GET("jakarta.ws.rs.GET", HttpMethod.GET),
    /**
     * Jakarta POST
     */
    JAKARTA_POST("jakarta.ws.rs.POST", HttpMethod.POST),
    /**
     * Jakarta PUT
     */
    JAKARTA_PUT("jakarta.ws.rs.PUT", HttpMethod.PUT),
    /**
     * Jakarta DELETE
     */
    JAKARTA_DELETE("jakarta.ws.rs.DELETE", HttpMethod.DELETE),
    /**
     * Jakarta HEAD
     */
    JAKARTA_HEAD("jakarta.ws.rs.HEAD", HttpMethod.HEAD),
    /**
     * Jakarta PATCH
     */
    JAKARTA_PATCH("jakarta.ws.rs.PATCH", HttpMethod.PATCH);

    private String qualifiedName;
    private HttpMethod method;

    JaxrsHttpMethodAnnotation(String qualifiedName, HttpMethod method) {
        this.qualifiedName = qualifiedName;
        this.method = method;
    }

    @Nullable
    public static JaxrsHttpMethodAnnotation getByQualifiedName(String qualifiedName) {
        for (JaxrsHttpMethodAnnotation springRequestAnnotation : JaxrsHttpMethodAnnotation.values()) {
            if (springRequestAnnotation.getQualifiedName().equals(qualifiedName)) {
                return springRequestAnnotation;
            }
        }
        return null;
    }

    public HttpMethod getMethod() {
        return this.method;
    }

    public String getQualifiedName() {
        return qualifiedName;
    }

    @NotNull
    public String getShortName() {
        return qualifiedName.substring(qualifiedName.lastIndexOf(".") - 1);
    }
}