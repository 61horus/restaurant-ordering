<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>餐厅点餐预约系统</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 40px; color: #222; }
    h1 { font-size: 22px; margin-bottom: 4px; }
    .sub { color: #666; font-size: 13px; margin: 0 0 22px; }
    table { border-collapse: collapse; margin-top: 14px; }
    th, td { border: 1px solid #ccc; padding: 6px 14px; font-size: 14px; text-align: left; }
    th { background: #f5f5f5; width: 150px; }
    .nav { border-bottom: 1px solid #e0e0e0; padding-bottom: 10px; margin-bottom: 22px; font-size: 14px; }
    .nav a { margin-right: 16px; text-decoration: none; color: #1565c0; }
    .nav .who { float: right; color: #666; }
    .note { margin-top: 20px; font-size: 13px; color: #666; line-height: 1.7; }
  </style>
</head>
<body>

<div class="nav">
  <a href="${pageContext.request.contextPath}/">首页</a>
  <a href="${pageContext.request.contextPath}/tables">查空桌 / 预约</a>
  <a href="${pageContext.request.contextPath}/order">开单点菜</a>
  <a href="${pageContext.request.contextPath}/menu">菜品维护</a>
  <span class="who">${sessionScope.staffName} · <a href="${pageContext.request.contextPath}/logout">退出</a></span>
</div>

<h1>餐厅点餐预约系统</h1>
<p class="sub">预约占桌、开单点菜、结账。三个核心功能，一条完整流程。</p>

<table>
  <tr><th>Servlet 容器</th><td>${serverInfo}</td></tr>
  <tr><th>Java 版本</th><td>${javaVersion}</td></tr>
  <tr><th>当前员工</th><td>${sessionScope.staffName}（${sessionScope.staffRole}）</td></tr>
  <tr><th>服务器时间</th><td><%= new java.util.Date() %></td></tr>
</table>

<p class="note">
  数据库连通性单独检查：<a href="<%= request.getContextPath() %>/health">/health</a>
  —— 由 Controller 调 MyBatis 查 CUSTOMER 表，能打出行数就说明连接串和映射都对。
</p>

</body>
</html>
