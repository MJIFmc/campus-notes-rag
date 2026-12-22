# 第三方软件声明

本项目在实现过程中使用了以下开源软件。列表按前端、后端分组，版本与 `package.json` / `pom.xml` 保持一致。

本项目新引入的第三方库优先选择 MIT / Apache-2.0 / BSD 等允许商用、义务少的宽松许可；不新增 copyleft 依赖。下列现有框架依赖保留其各自许可证。分发本项目时请同时保留各依赖的 LICENSE / NOTICE 文件。

## 前端运行时依赖

| 项目 | 版本 | 许可证 | 地址 |
|---|---|---|---|
| Vue | 3.5.46 | MIT | https://github.com/vuejs/core |
| Vue Router | 5.5.1 | MIT | https://github.com/vuejs/router |
| Pinia | 4.1.0 | MIT | https://github.com/vuejs/pinia |
| Element Plus | 2.14.8 | MIT | https://github.com/element-plus/element-plus |
| Element Plus Icons | 2.3.2 | MIT | https://github.com/element-plus/element-plus-icons |
| md-editor-v3 | 7.1.1 | MIT | https://github.com/imzbf/md-editor-v3 |
| markdown-it | 14.3.3 | MIT | https://github.com/markdown-it/markdown-it |
| markdown-it-footnote | 4.0.0 | MIT | https://github.com/markdown-it/markdown-it-footnote |
| Mermaid | 12.4.0 | MIT | https://github.com/mermaid-js/mermaid |
| DOMPurify | 3.5.0 | MPL-2.0 OR Apache-2.0 | https://github.com/cure53/DOMPurify |
| Apache ECharts | 6.1.0 | Apache-2.0 | https://github.com/apache/echarts |
| axios | 1.21.1 | MIT | https://github.com/axios/axios |

## 后端运行时依赖

| 项目 | 版本 | 许可证 | 地址 |
|---|---|---|---|
| Spring Boot | 3.5.16 | Apache-2.0 | https://github.com/spring-projects/spring-boot |
| Spring Security | 6.5.11 | Apache-2.0 | https://github.com/spring-projects/spring-security |
| EasyCaptcha | 1.6.2 | Apache-2.0 | https://github.com/whvcse/EasyCaptcha |
| MyBatis-Plus | 3.5.12 | Apache-2.0 | https://github.com/baomidou/mybatis-plus |
| Flyway | 11.7.2 | Apache-2.0 | https://github.com/flyway/flyway |
| JJWT | 0.12.6 | Apache-2.0 | https://github.com/jwtk/jjwt |
| MySQL Connector/J | 9.7.0 | GPL-2.0 with FOSS exception | https://github.com/mysql/mysql-connector-j |
| Lombok | 1.18.x | MIT | https://github.com/projectlombok/lombok |
| MySQL Server | 8.0 | GPL-2.0 | https://github.com/mysql/mysql-server |

## 开发与测试依赖

| 项目 | 版本 | 许可证 | 地址 |
|---|---|---|---|
| Vite | 8.3.8 | MIT | https://github.com/vitejs/vite |
| TypeScript | 6.0.3 | Apache-2.0 | https://github.com/microsoft/TypeScript |
| Vitest | 4.1.12 | MIT | https://github.com/vitest-dev/vitest |
| jsdom | 30.1.3 | MIT | https://github.com/jsdom/jsdom |
| Vue Test Utils | 2.6.0 | MIT | https://github.com/vuejs/test-utils |
| @vitejs/plugin-vue | 6.0.11 | MIT | https://github.com/vitejs/vite-plugin-vue |
| vite-plugin-vue-devtools | 8.2.1 | MIT | https://github.com/vuejs/devtools |
| vue-tsc | 3.3.14 | MIT | https://github.com/vuejs/language-tools |
| @types/node | 24.19.2 | MIT | https://github.com/DefinitelyTyped/DefinitelyTyped |
| @types/jsdom | 30.0.0 | MIT | https://github.com/DefinitelyTyped/DefinitelyTyped |
| @tsconfig/node24 | 24.0.6 | MIT | https://github.com/tsconfig/bases |
| @vue/tsconfig | 0.9.1 | MIT | https://github.com/vuejs/tsconfig |
| npm-run-all2 | 9.1.0 | MIT | https://github.com/bcomnes/npm-run-all2 |
| Prettier | 3.9.6 | MIT | https://github.com/prettier/prettier |
| Spring Boot Test | 3.5.16 | Apache-2.0 | https://github.com/spring-projects/spring-boot |
| Spring Security Test | 6.5.11 | Apache-2.0 | https://github.com/spring-projects/spring-security |

## 说明

本清单只列出直接依赖，不包含全部传递依赖。应用内“关于”页面（`/about`）同步展示同一份清单。新增复用第三方代码时，应优先选择 MIT / Apache-2.0 / BSD 等允许商用、义务少的宽松许可，并在本文件与关于页面中登记。
