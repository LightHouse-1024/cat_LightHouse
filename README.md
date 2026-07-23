# 唐师猫谱（cat_LightHouse）

唐师校园流浪猫档案小程序。在开源猫谱基础上做二次开发：保留小程序业务与运营能力，将后端从云函数逐步替换为自建 **Java + MySQL**，便于本地部署、数据可控与后续扩展。

> 上游项目：[中大猫谱 / 笃行猫谱](https://github.com/sysucats/zhongdamaopu) · [maopu-EMAS](https://github.com/Smileye-v/maopu-EMAS)

## 本仓库在做什么

| 方向 | 说明 |
|:----|:----|
| 业务定位 | 「唐师猫谱」校园版：猫档、相册、便利贴、反馈、徽章、科普、管理审核等 |
| 架构调整 | 小程序统一走 HTTP API（`config.js` → `base_url`），不再依赖前端直连 EMAS 云函数 |
| 自建后端 | `cat_java`：Spring Boot，JWT 登录，通用 CRUD + 业务 Action，对接微信与腾讯云 COS |
| 数据层 | MySQL 表结构（`database/init_mysql.sql`）+ EMAS/Mongo 导出迁移脚本（`database/migrate.js`） |
| 兼容参考 | 仍保留 `functionsEMAS/`、`policies/`，便于对照原 EMAS 部署或迁移数据 |

当前小程序默认后端地址（开发环境）：

```js
// miniprogram/config.js
base_url: "http://localhost:8017"
```

接口约定见仓库内 [接口文档.md](./接口文档.md)。

## 当前架构

```text
微信小程序 (miniprogram)
        │  HTTP + Bearer JWT
        ▼
Java 后端 (cat_java :8017)
  ├─ /api/auth/*      微信登录、发 token
  ├─ /api/db          通用库表操作（对齐原云库调用习惯）
  ├─ /api/action/*    业务动作（照片审核、徽章、关系、疫苗等）
  └─ /api/upload      上传至腾讯云 COS
        │
        ▼
     MySQL 8
```

`functionsEMAS/` 是原 EMAS 云函数实现，业务 Action 名称与 Java 侧大致对应，方便对照迁移；**当前主路径以 Java 后端为准**。

## 功能概览（继承自猫谱）

- **猫猫档案**：资料、相册、筛选、人气与评分
- **用户互动**：上传照片、便利贴、点赞、信息反馈
- **运营管理**：小程序内审核照片 / 留言、猫档维护、徽章与管理员
- **扩展能力**：科普、公告、关注动态、关系图谱、疫苗记录、拍照识猫（需另配识别服务）

上游线上体验可搜微信小程序「笃行猫谱」：

<img src="./readme/qrcode1.png" height="140" alt="笃行猫谱菊花码" />

## 仓库结构

```text
miniprogram/       微信小程序（入口配置见 config.js）
cat_java/          Spring Boot 后端（主后端）
database/          MySQL 建表、迁移脚本、密钥示例
functionsEMAS/     原 EMAS 云函数（对照 / 可选部署）
initDatabase/      初始 setting / science 等配置
initStorage/       COS 初始系统图
policies/          EMAS 集合访问策略（参考）
接口文档.md        小程序 ↔ Java 接口说明
```

敏感配置不要提交：

- Java：`application-local.yml`（已在 `.gitignore`）
- 云密钥示例：`database/app_secret.example.json` → 本地复制为 `app_secret.json`

## 快速开始（Java 主路径）

1. **MySQL**  
   创建库后执行 `database/init_mysql.sql`。

2. **（可选）从 EMAS 迁数据**  
   将导出的 JSON 放到 `database/`，根目录执行：

   ```bash
   npm install
   npm run migrate
   ```

3. **启动后端**  
   复制并填写 `cat_java/cat-basic/src/main/resources/application-dev.yml.example`，真实密钥放 `application-local.yml`，启动 `cat-basic`（默认端口 `8017`）。

4. **打开小程序**  
   微信开发者工具打开本仓库根目录，确认 `miniprogram/config.js` 中 `app_id`、`base_url`，编译调试。

更细的请求路径、入参与返回格式见 [接口文档.md](./接口文档.md)。

## EMAS 路径（可选 / 对照）

若仍使用阿里云 EMAS Serverless，可参考：

- [猫谱 EMAS 部署文档](https://docs.qq.com/doc/DSE1vd0p3RERvWXJS)
- 本仓库 `functionsEMAS/`、`policies/`、`initDatabase/`、`initStorage/`

运营侧资料管理可参考上游 [管理员手册](https://docs.qq.com/doc/DSEl0aENOSEx5cmtE)。

## 致谢与协议

本仓库为猫谱的二次开发版本，感谢上游作者与贡献者，以及 [maopu-EMAS](https://github.com/Smileye-v/maopu-EMAS) 的迁移工作。

代码开发：[Zing22](https://github.com/Zing22)、[Jazon](https://github.com/jxzhn)、[Junius](https://github.com/JunDeer)、[yw](https://github.com/WondrousWisdomcard)、[Lauzeyu](https://github.com/parsifal486)、[Smileye-v](https://github.com/Smileye-v)、[xuannfx](https://github.com/xuannfx)、[LightHouse-1024](https://github.com/LightHouse-1024)、[wloop98](https://github.com/wloop98)

UI / 资料：蓝卷、笃行志愿服务队、唐师志愿服务队及各校区小伙伴

问题反馈：GitHub Issue，或猫谱技术交流 QQ 群 956808218。

本仓库遵循 [MIT](./LICENSE)。若你发布新的校园猫谱，建议保留对上游中大猫谱 / 笃行猫谱的友情链接。

<details>
<summary>全国友校猫谱（来自上游 README）</summary>

|小程序|高校|二维码|小程序|高校|二维码|
|:----:|:----:|:----:|:----:|:----:|:----:|
|CQGCZY小猫之家|重庆工程职业技术学院|<img src="./readme/wx965de1cc7764cc8c.jpg" height="100" />|莲峰猫谱|电子科技大学中山学院|<img src="./readme/wxe214252bcfc57eb1.png" height="100" />|
|昆院猫谱|昆明学院KMU|<img src="./readme/wx49ce23a5956ba016.jpg" height="100" />|猫猫家谱|暨南大学|<img src="./readme/wxd78f5d698fc51b30.jpg" height="100" />|
|火大猫谱|火箭军工程大学|<img src="./readme/wx5d52c6c8f098ed5e.png" height="100" />|CW猫咪图鉴|重庆外语外事学院|<img src="./readme/wxf5a6690aef6de08a.jpg" height="100" />|
|龙井是公猫|广东药科大学|<img src="./readme/wxa4ff57cbf8569fbd.png" height="100" />|技大喵喵屋|深圳技术大学|<img src="./readme/wxc0e3f6edf308a23e.jpg" height="100" />|
|招财喵谱|上海财经大学|<img src="./readme/wxbcf1fbad0db85bb2.jpg" height="100" />|崴喵猫谱|山东大学（威海）|<img src="./readme/wx13022ccaecca54cc.png" height="100" />|
|可每猫咪|河海大学|<img src="./readme/wxeb1cddee1c6c4a87.jpg" height="100" />|喵汪图鉴|湖南大学|<img src="./readme/wxc91fb069737b7b84.jpeg" height="100" />|
|青猫图鉴|青岛大学|<img src="./readme/wx885e9b250c98afc0.png" height="100" />|小理猫谱|广州理工学院|<img src="./readme/wx0118c66270fec861.jpg" height="100" />|
|一喵九鼎图鉴|河南科技大学|<img src="./readme/wx133d7943db9b04f5.jpg" height="100" />|财猫之家|浙江财经大学|<img src="./readme/qrcodeCMZJ.png" height="100" />|

</details>
