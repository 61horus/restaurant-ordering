<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>餐厅点餐预约系统 · 环境自检</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 40px; color: #222; }
    h1 { font-size: 22px; }
    table { border-collapse: collapse; margin-top: 16px; }
    th, td { border: 1px solid #ccc; padding: 6px 14px; font-size: 14px; text-align: left; }
    th { background: #f5f5f5; width: 160px; }
    .note { margin-top: 20px; font-size: 13px; color: #666; }
  </style>
</head>
<body>

<h1>环境自检</h1>
<p>页面能打开，说明 Tomcat 与 war 部署已经通了。</p>

<table>
  <tr><th>应用上下文</th><td><%= request.getContextPath() %></td></tr>
  <tr><th>Servlet 容器</th><td><%= application.getServerInfo() %></td></tr>
  <tr><th>Servlet API</th><td><%= application.getMajorVersion() %>.<%= application.getMinorVersion() %></td></tr>
  <tr><th>Java 版本</th><td><%= System.getProperty("java.version") %></td></tr>
  <tr><th>服务器时间</th><td><%= new java.util.Date() %></td></tr>
</table>

<p class="note">
  数据库连通性单独检查：<a href="<%= request.getContextPath() %>/health">/health</a>
  —— 这个页面由 Servlet 调 MyBatis 查 CUSTOMER 表，能打出行数就说明连接串和映射都对。
</p>

<p class="note">
  功能页面：<a href="<%= request.getContextPath() %>/tables">查空桌</a>
</p>

</body>
</html>
