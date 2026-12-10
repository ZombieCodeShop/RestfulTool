# RestfulTool

<em style="color: red">This is not define in [~~RestfulToolkit~~]()</u></em>

> - `min-version`: `201`
>   * Please move to [`RESTFulToolkit`](https://plugins.jetbrains.com/plugin/10292-restfultoolkit) to install and use that low version
> - `plugin-path`: [`RestfulTool`](https://plugins.jetbrains.com/plugin/14280-restfultool)

> + [Github](https://github.com/ZhangYuanSheng1217/RestfulTool)
> + [Gitee](https://gitee.com/zys981029/RestfulTool)

> - [中文](./README_zh.md)

#### Preface
    Since the original author of the RESTFulToolkit plug-in is not updated, IDEA.201 and above versions are no longer adapted, so this plug-in was made with reference to the plug-in project of the original author.
    Everyone is welcome to submit an issue | pr
    If you think it ’s not bad, please help me to tap start(*￣︶￣)thanks~

#### Info
> A set of auxiliary tools for Restful service development.
>> 1. Provides a display window of Services tree;
>> 2. Click the URL to jump directly to the corresponding method definition;
>> 3. A simple http request tool;
>> 4. Support Spring system (Spring MVC / Spring Boot);
>> 5. Support `Navigate-> Request Service` search Mapping` Ctrl + Alt + / `;
>> 6. Support `@FeignClient` scanning (Spring Cloud OpenFeign);
>> 7. Scan APIs declared in Maven dependency jars, including plain interfaces that only carry method level Spring MVC mappings.

#### Changelog

##### v1.3.6-dependency-api (2026-12-09)
> - Scan APIs from dependency jars (e.g. `com.miniso:miniso-base-service-api`) without sources: class metadata is read from Java stubs, no decompilation required
> - Unified source + dependency Service tree, de-duplicated by class + method signature + HTTP method + path (source wins)
> - Detect interfaces that only declare `@RequestMapping` / `@GetMapping` / `@PostMapping` / `@PutMapping` / `@DeleteMapping` / `@PatchMapping` methods
> - Parse class FQN, method signature, parameters/annotations, return type and `@FeignClient` service/url (tooltip)
> - New settings: scan dependency jars, include patterns, exclude patterns (framework libraries excluded by default)
> - JAX-RS `jakarta.ws.rs.Path` support

##### v1.3.5-feignclient (2026-08-11)
> - `@FeignClient` interface scanning, URL aware search ranking, IDEA 2024.1 ~ 2026.x compatibility fixes

#### Install
> 1. IDEA plugin Search for `RestfulTool` installation (recommended)
> 2. Download the installation package from the [Jetbrains Plugins](https://plugins.jetbrains.com/plugin/14280-restfultool/versions) repository
> 3. Download `Restful Tool.zip` in the root directory of the project and install it locally

#### Use
> * search
>   - `navigation` > `Request Service`
>   - hotKey
>       - default: `Ctrl + Alt + /`
>       - change: `Setting` > `keymap` > `Plug-ins` > `RestfulTool`
> * view
>   - `right tool window` > `RestfulTool`
> - ![gif](src/main/resources/tips/images/tip.gif)

****
#### Fork
> - Add adapter icon scheme
>   - Put the 16 x 16 svg icon file into `/icons/method/{iconThemeName}`
>   - Icon naming method (only supports png | svg format):<br/>
>
>       | FileName | Directions |
>       | :---: | :---: |
>       | `GET.[svg,png]`                    | The default icon requested by `GET`       |
>       | `GET_select.[svg,png]`             | Selected icon requested by `GET` method   |
>       | `POST.[svg,png]`                   | The default icon requested by `POST`      |
>       | `POST_select.[svg,png]`            | Selected icon requested by `POST`         |
>       | `${HttpMethod}[_select].[svg,png]` | (Checked) icon requested by `Http Method` |

>   - Refer to `/icons/method/default` or `/icons/method/cute`

#### Reference
> + Plugin address - [RESTFullToolkit](https://plugins.jetbrains.com/plugin/10292-restfultoolkit/)
> + Github - [RESTFullToolkit](https://github.com/mrmanzhaow/RestfulToolkit)
