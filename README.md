# Glosc Nutri 官网

这是 Glosc Nutri 的纯静态官网分支，无框架、无构建步骤。

## 文件结构

- `index.html`：页面结构和内容
- `styles.css`：响应式样式
- `script.js`：导航、功能切换和 FAQ 展开交互
- `assets/app-logo.png`：应用 logo
- `assets/screenshots/`：官网使用的应用界面截图

## 本地预览

直接用浏览器打开 `index.html` 即可。也可以用任意静态服务器预览：

```bash
python3 -m http.server 8080
```

然后访问：

```text
http://localhost:8080
```

## 部署

把本目录作为静态站点发布即可，入口文件是 `index.html`。
