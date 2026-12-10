/*
  Copyright (C), 2018-2020, ZhangYuanSheng
  FileName: Request
  Author:   ZhangYuanSheng
  Date:     2020/5/2 00:43
  Description: 
  History:
  <author>          <time>          <version>          <desc>
  作者姓名            修改时间           版本号              描述
 */
package com.github.restful.tool.beans;

import com.github.restful.tool.view.icon.Icons;
import com.intellij.psi.NavigatablePsiElement;
import com.intellij.psi.PsiAnnotation;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiParameter;
import com.intellij.psi.PsiType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author ZhangYuanSheng
 * @version 1.0
 */
public class Request {

    private final NavigatablePsiElement psiElement;
    @Nullable
    private HttpMethod method;
    @Nullable
    private String path;
    @NotNull
    private Icon icon = Icons.getMethodIcon(null);

    @Nullable
    private String moduleName;
    @Nullable
    private String qualifiedClassName;
    @Nullable
    private String libraryName;
    private boolean fromLibrary;
    @Nullable
    private String serviceName;
    @Nullable
    private String serviceUrl;
    @Nullable
    private String servicePath;

    public Request(HttpMethod method, @Nullable String path, @Nullable NavigatablePsiElement psiElement) {
        this.setMethod(method);
        if (path != null) {
            this.setPath(path);
        }
        this.psiElement = psiElement;
    }

    public NavigatablePsiElement getPsiElement() {
        return psiElement;
    }

    @Nullable
    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(@Nullable String moduleName) {
        this.moduleName = moduleName;
    }

    @Nullable
    public String getLibraryName() {
        return libraryName;
    }

    public void setLibraryName(@Nullable String libraryName) {
        this.libraryName = libraryName;
    }

    public boolean isFromLibrary() {
        return fromLibrary;
    }

    public void setFromLibrary(boolean fromLibrary) {
        this.fromLibrary = fromLibrary;
    }

    @Nullable
    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(@Nullable String serviceName) {
        this.serviceName = serviceName;
    }

    @Nullable
    public String getServiceUrl() {
        return serviceUrl;
    }

    public void setServiceUrl(@Nullable String serviceUrl) {
        this.serviceUrl = serviceUrl;
    }

    @Nullable
    public String getServicePath() {
        return servicePath;
    }

    public void setServicePath(@Nullable String servicePath) {
        this.servicePath = servicePath;
    }

    @Nullable
    public String getQualifiedClassName() {
        if (qualifiedClassName != null) {
            return qualifiedClassName;
        }
        if (psiElement instanceof PsiMethod) {
            com.intellij.psi.PsiClass psiClass = ((PsiMethod) psiElement).getContainingClass();
            if (psiClass != null) {
                return psiClass.getQualifiedName();
            }
        }
        return null;
    }

    public void setQualifiedClassName(@Nullable String qualifiedClassName) {
        this.qualifiedClassName = qualifiedClassName;
    }

    @Nullable
    public String getSimpleClassName() {
        String qualifiedName = getQualifiedClassName();
        if (qualifiedName == null) {
            return null;
        }
        return qualifiedName.substring(qualifiedName.lastIndexOf('.') + 1);
    }

    @Nullable
    public String getMethodSignature() {
        if (!(psiElement instanceof PsiMethod)) {
            return null;
        }
        PsiMethod psiMethod = (PsiMethod) psiElement;
        StringBuilder signature = new StringBuilder(psiMethod.getName()).append('(');
        PsiParameter[] parameters = psiMethod.getParameterList().getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (i > 0) {
                signature.append(", ");
            }
            signature.append(parameters[i].getType().getCanonicalText());
        }
        return signature.append(')').toString();
    }

    /**
     * Parameter annotations, types and names, e.g. {@code @RequestBody DictReq req}.
     */
    @NotNull
    public List<String> getParameters() {
        List<String> result = new ArrayList<>();
        if (!(psiElement instanceof PsiMethod)) {
            return result;
        }
        for (PsiParameter parameter : ((PsiMethod) psiElement).getParameterList().getParameters()) {
            StringBuilder item = new StringBuilder();
            for (PsiAnnotation annotation : parameter.getAnnotations()) {
                String name = annotation.getQualifiedName();
                if (name != null) {
                    item.append('@').append(name.substring(name.lastIndexOf('.') + 1)).append(' ');
                }
            }
            PsiType type = parameter.getType();
            item.append(type.getCanonicalText()).append(' ').append(parameter.getName());
            result.add(item.toString());
        }
        return result;
    }

    @Nullable
    public String getReturnType() {
        if (!(psiElement instanceof PsiMethod)) {
            return null;
        }
        PsiType returnType = ((PsiMethod) psiElement).getReturnType();
        return returnType == null ? null : returnType.getCanonicalText();
    }

    /**
     * Identity used to drop duplicates that come from both source and dependency jars,
     * or from two versions of the same jar.
     */
    @NotNull
    public String getDedupeKey() {
        String className = getQualifiedClassName() == null ? "" : getQualifiedClassName();
        String signature = getMethodSignature() == null ? "" : getMethodSignature();
        String httpMethod = method == null ? "" : method.name();
        String requestPath = path == null ? "" : path;
        return className + '#' + signature + '#' + httpMethod + '#' + requestPath;
    }

    @Nullable
    public String getTooltipText() {
        StringBuilder tip = new StringBuilder("<html>");
        if (getQualifiedClassName() != null) {
            tip.append("<b>").append(getQualifiedClassName()).append("</b><br/>");
        }
        String signature = getMethodSignature();
        if (signature != null) {
            tip.append(signature).append("<br/>");
        }
        if (getReturnType() != null) {
            tip.append("returns: ").append(getReturnType()).append("<br/>");
        }
        List<String> parameters = getParameters();
        if (!parameters.isEmpty()) {
            tip.append("params:<br/>");
            for (String parameter : parameters) {
                tip.append("&nbsp;&nbsp;").append(parameter).append("<br/>");
            }
        }
        if (serviceName != null) {
            tip.append("feign service: ").append(serviceName).append("<br/>");
        }
        if (serviceUrl != null) {
            tip.append("feign url: ").append(serviceUrl).append("<br/>");
        }
        if (servicePath != null && !servicePath.isEmpty()) {
            tip.append("feign path: ").append(servicePath).append("<br/>");
        }
        if (fromLibrary) {
            tip.append("<i>from dependency: ")
                    .append(libraryName == null ? "unknown" : libraryName)
                    .append("</i>");
        }
        return tip.append("</html>").toString();
    }

    public void navigate(boolean requestFocus) {
        if (psiElement != null) {
            psiElement.navigate(requestFocus);
        }
    }

    @Nullable
    public HttpMethod getMethod() {
        return method;
    }

    public void setMethod(@Nullable HttpMethod method) {
        this.method = method;
        this.icon = Icons.getMethodIcon(method);
    }

    @NotNull
    public Icon getIcon() {
        return icon;
    }

    public Icon getSelectIcon() {
        return Icons.getMethodIcon(this.method, true);
    }

    @Nullable
    public String getPath() {
        return path;
    }

    public void setPath(@NotNull String path) {
        path = path.trim();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        path = path.replaceAll("//", "/");
        this.path = path;
    }

    public void setParent(@NotNull Request parent) {
        if ((this.method == null || this.method == HttpMethod.REQUEST) && parent.getMethod() != null) {
            this.setMethod(parent.getMethod());
        }
        String parentPath = parent.getPath();
        if (parentPath != null && parentPath.endsWith("/")) {
            // 去掉末尾的斜杠
            parentPath = parentPath.substring(0, parentPath.length() - 1);
        }
        this.setPath(parentPath + this.path);
    }

    @NotNull
    public Request copyWithParent(@Nullable Request parent) {
        Request request = new Request(this.method, this.path, this.psiElement);
        request.moduleName = this.moduleName;
        request.qualifiedClassName = this.qualifiedClassName;
        request.libraryName = this.libraryName;
        request.fromLibrary = this.fromLibrary;
        request.serviceName = this.serviceName;
        request.serviceUrl = this.serviceUrl;
        request.servicePath = this.servicePath;
        if (parent != null) {
            request.setParent(parent);
        }
        return request;
    }

    @NotNull
    public String getIdentity(String... itemIds) {
        HttpMethod method = this.method == null ? HttpMethod.REQUEST : this.method;
        String path = this.path == null ? "" : this.path;

        StringBuilder items = new StringBuilder();
        if (itemIds != null) {
            items.append("-[");
            for (int i = 0; i < itemIds.length; i++) {
                if (i > 0) {
                    items.append(", ");
                }
                items.append(itemIds[i]);
            }
            items.append("]");
        }

        return String.format("{}[%s]%s(%s)%s", method, path, icon.getClass(), items.toString());
    }

    @Override
    public String toString() {
        return this.getIdentity();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Request request = (Request) o;
        if (method != request.method) {
            return false;
        }
        return Objects.equals(path, request.path);
    }

    @Override
    public int hashCode() {
        int result = method != null ? method.hashCode() : 0;
        result = 31 * result + (path != null ? path.hashCode() : 0);
        return result;
    }
}
