# BiliBili-Restart · 哔哩重构

基于手机版哔哩哔哩交互逻辑重新设计的第三方 Android 客户端，原生 Java + 系统控件实现，不引入任何第三方 UI / 网络框架，整包约 65 KB。

> 本项目为客户端重构技术练习，与哔哩哔哩官方无关，不含其商标与私有协议。内容版权归平台与创作者所有，请遵守平台协议，勿用于商业分发。

## 特性

- 首页三流：推荐（WBI 签名接口）/ 热门 / 排行榜，滚动分页
- 搜索：视频关键词检索，标题去除 HTML 标签
- 播放页：16:9 播放器 + 进度拖拽 + 弹幕开关
- 自研弹幕层：滚动弹幕、顶部/底部弹幕，按原始颜色渲染
- 详情页：UP 主、播放与弹幕数、简介展开、评论区、相关推荐
- 动态流、直播广场（进房播 HLS）、消息中心（回复/赞/@）
- 我的：历史、收藏夹与收藏内容、画质设置、缓存清理
- 扫码登录：官方 passport 二维码，Cookie 仅存本机

## 技术要点

| 模块 | 方案 |
| --- | --- |
| 签名 | WBI：nav 取 img_key/sub_key，64 位置换表取 32 位 mixin key，参数排序后 `md5(query+key)` 生成 `w_rid`，缓存 6h |
| 设备指纹 | `x/frontend/finger/spi` 获取 buvid3/buvid4 |
| 播放 | `player/wbi/playurl` 的 `durl` MP4，MediaPlayer + Referer/UA |
| 直播 | `getRoomPlayInfo` 的 HLS 地址，MediaPlayer 播放 |
| 弹幕 | `dm/list.so` 原始 deflate，依次尝试 gzip / zlib / raw-deflate 解压后解析 XML |
| 图片 | 自研内存 LRU + 磁盘缓存 + 采样解码 |
| 构建 | 无 Gradle，aapt2 + javac + d8 + apksigner 脚本化 |

## 目录结构

```
.
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/bilirebuild/app/    # 20 个源文件
│   └── res/                         # 主题、图标、文案
├── build.sh                         # 一键构建脚本
├── release/BiliRebuild-1.0.0.apk    # 已签名安装包
└── 使用说明.md
```

## 构建

依赖：JDK 17+、Android SDK（platform 34、build-tools 36.0.0），默认路径 `/opt/android-sdk`，可按需修改 `build.sh` 里的 `SDK` 变量。

```bash
./build.sh
# 产物：BiliRebuild-1.0.0.apk
```

## 安装

Android 8.1（API 27）及以上，允许“未知来源”安装。当前为 debug 签名，仅供自用。

## 已知限制

1. 匿名仅取到 720P 以内 MP4；1080P+ 需 DASH，后续可换 Media3/ExoPlayer。
2. 直播实时弹幕需常驻 WebSocket，暂未接入。
3. 投币 / 收藏 / 关注需要 App 签名参数，当前仅点赞可用。
4. 官方开放平台 OAuth 需服务端换取 token，且无法覆盖动态/私信/收藏，账号能力以扫码登录实现。

---
内容由 AI 生成
