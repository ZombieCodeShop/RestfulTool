# RestfulTool

<em style="color: red">这不是原插件[~~RestfulToolkit~~]()</u></em>

> - `最小版本`: `233` (IDEA 2023.3)
>   * 低版本请移步[`RESTFulToolkit`](https://plugins.jetbrains.com/plugin/10292-restfultoolkit) 安装使用
> - `支持版本`: IDEA **2023.3 ~ 2026.x** (含 2025.x、2026.x)
> - `插件地址`: [`RestfulTool`](https://plugins.jetbrains.com/plugin/14280-restfultool)

> + [Github](https://github.com/ZombieCodeShop/RestfulTool)
> + [Gitee](https://gitee.com/zys981029/RestfulTool)

> - [English](./README.md)

#### 前言
    由于RESTFulToolkit插件原作者不更新了，IDEA.201及以上版本不再适配，所以参照原作者的插件项目制作了此插件。
    欢迎各位提交 issue | pr
    如果您觉得还不错，麻烦帮我点个start吧(*￣︶￣)

#### 介绍
> 一套 Restful 服务开发辅助工具集。
>> 1. 提供了一个 Services tree 的显示窗口;
>> 2. 点击 URL 直接跳转到对应的方法定义;
>> 3. 一个简单的 http 请求工具;
>> 4. 支持 Spring 体系 (Spring MVC / Spring Boot);
>> 5. 支持 `Navigate -> Request Service` 搜索 Mapping `Ctrl + Alt + /`;
>> 6. **支持 `@FeignClient` 接口扫描** (Spring Cloud OpenFeign);
>> 7. **支持扫描 Maven 依赖 Jar 包中的 API**（含仅带 `@RequestMapping`/`@GetMapping` 等方法的普通接口，如基础服务 API、业务 SDK）。

#### 快速安装
> **方式一（推荐）**: IDEA 插件市场搜索 `RestfulTool` 直接安装
>
> **方式二**: 从 [JetBrains Plugins](https://plugins.jetbrains.com/plugin/14280-restfultool/versions) 下载对应版本安装包
>
> **方式三（本地安装）**: 下载 [releases/RestfulTool-1.3.6-dependency-api.zip](./releases/RestfulTool-1.3.6-dependency-api.zip)，然后在 IDEA 中选择：
> `Settings` → `Plugins` → 齿轮图标 ⚙ → `Install Plugin from Disk...` → 选择 zip 文件 → 重启 IDEA

#### 版本兼容性
| 插件版本 | 支持 IDEA 版本 | 说明 |
|---------|---------------|------|
| 1.3.6-dependency-api | 2023.3 ~ 2026.x | 新增依赖 Jar 包 API 扫描 + 结果去重 |
| 1.3.5-feignclient | 2023.3 ~ 2026.x | 新增 @FeignClient 支持 + 搜索排序优化 |
| 1.3.4 | 233+ | 原版最后更新 |

#### 使用
> * 搜索
>   - `navigation(导航)` > `Request Service`
>   - 快捷键
>       - 默认：`Ctrl + Alt + /`
>       - 更换：`Setting` > `keymap` > `Plug-ins` > `RestfulTool`
> * 视图
>   - `right tool window(右侧工具栏)` > `RestfulTool`
> - ![gif](src/main/resources/tips/images/tip.gif)

****

#### 更新日志

##### v1.3.6-dependency-api (2026-12-09)
> **新增功能**
> - ✅ 扫描范围扩展为「全量 API」：除 class 上的 `@Controller` / `@RestController` / `@FeignClient` 外，还会通过方法级 `@RequestMapping` / `@GetMapping` / `@PostMapping` / `@PutMapping` / `@DeleteMapping` / `@PatchMapping` 发现接口
> - ✅ 支持扫描 Maven 依赖 Jar 包中的 API：如 `com.miniso:miniso-base-service-api` 中 `com.miniso.base.service.api.contract.BaseDataMapApi` 这类接口，无需源码、不依赖反编译，直接读取 Class 元数据
> - ✅ 源码与依赖 Jar 结果统一为一棵 Service 树，并按「类 + 方法签名 + HTTP 方法 + 路径」去重（源码优先，多模块共享依赖只展示一次）
> - ✅ 解析并展示接口元信息：全限定类名、方法签名、参数及参数注解、返回值类型、`@FeignClient` 的 service / url
>
> **配置项**（`Settings` → `Tools` → `Restful Tool` → `System`）
> - ✔ 在依赖 Jar 包中扫描 API（默认开启）
> - ✔ 仅扫描匹配的依赖库（通配符，`;` 分隔，留空表示全部）
> - ✔ 排除的依赖库（默认排除 Spring / Kotlin / Apache 等框架包，可自行调整）
>
> **兼容性**
> - 🔧 原有「Scan service with library」开关语义保持不变
> - 🔧 扫描基于 `JavaAnnotationIndex` + Class Stub，不遍历 Jar 字节码，避免性能问题
> - 🔧 新增 JAX-RS `jakarta.ws.rs.Path` 支持

##### v1.3.5-feignclient (2026-08-11)
> **新增功能**
> - ✅ 支持 `@FeignClient` 接口扫描：Spring Cloud OpenFeign 的 Feign 客户端接口现在可以被自动发现和索引
> - ✅ `Control` 枚举新增 `FeignClient` 类型，与 `@Controller` / `@RestController` 同级处理
>
> **兼容性修复**
> - 🔧 修复 `KotlinAnnotationsIndex.getInstance()` 在新版 Kotlin 插件中的 `NoSuchMethodError`，改用反射动态调用，兼容 IDEA 2024.1 ~ 2026.x
> - 🔧 修复 `ContentFactory.SERVICE.getInstance()` 旧 API，改用 `ContentFactory.getInstance()`
> - 🔧 修复 `ServiceManager.getService()` 旧 API，改用 `project.getService()`
> - 🔧 构建工具升级：Gradle 6.5 → 8.5，Kotlin 1.4.32 → 1.9.22，gradle-intellij-plugin 0.7.2 → 1.17.4
>
> **搜索优化**
> - 🔍 搜索结果按相关度智能排序：精确匹配 > 子串包含 > 路径段前缀 > 驼峰缩写 > 模糊匹配
> - 🔍 保留模糊匹配能力，同时让更相关的结果优先显示
> - 🔍 支持多段 URL 路径分段匹配（如搜索 `departmentGroup/list` 优先显示精确路径）

> **版本支持**
> - 支持 IDEA **2023.3 ~ 2026.x**（`sinceBuild=233`，无上限限制）
> - 编译 SDK：IDEA 2024.1 Community Edition

****
#### Fork
> - 增加适配图标
>   - 将16x16的svg图标文件放入`/icons/method/{图标主题名}`
>   - 图标命名方式（只支持 png | svg 格式）:<br/>
>
>       | FileName | Directions |
>       | :---: | :---: |
>       | `GET.[svg,png]`                    | `GET`方式请求的默认图标          |
>       | `GET_select.[svg,png]`             | `GET`方式请求的选中图标          |
>       | `POST.[svg,png]`                   | `POST`方式请求的默认图标         |
>       | `POST_select.[svg,png]`            | `POST`方式请求的选中图标         |
>       | `${HttpMethod}[_select].[svg,png]` | `HttpMethod`方式请求的(选中)图标 |
>   - 参考`/icons/method/default`或`/icons/method/cute`

#### 参考
> + 插件地址 - [RESTFullToolkit](https://plugins.jetbrains.com/plugin/10292-restfultoolkit/)
> + Github - [RESTFullToolkit](https://github.com/mrmanzhaow/RestfulToolkit)
