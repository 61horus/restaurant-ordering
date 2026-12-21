<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>登录 · 餐厅点餐预约系统</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 0; padding: 80px 20px; background: #f7f7f7; }
    .card { max-width: 360px; margin: 0 auto; background: #fff; border: 1px solid #e0e0e0; padding: 28px 30px; }
    h1 { font-size: 18px; margin: 0 0 6px; }
    .sub { color: #666; font-size: 13px; margin: 0 0 20px; }
    label { display: block; font-size: 14px; margin-bottom: 14px; }
    input { width: 100%; box-sizing: border-box; padding: 7px 9px; margin-top: 5px; border: 1px solid #ccc; font-size: 14px; }
    button { width: 100%; padding: 9px; margin-top: 6px; font-size: 15px; cursor: pointer; }
    .error { color: #b00020; background: #fdecea; border: 1px solid #f5c6cb; padding: 8px 12px; margin-bottom: 18px; font-size: 14px; }
    .hint { margin-top: 18px; font-size: 12px; color: #888; line-height: 1.6; }
  </style>
</head>
<body>

<div class="card">
  <h1>员工登录</h1>
  <p class="sub">餐厅点餐预约系统</p>

  <c:if test="${not empty error}">
    <div class="error">${error}</div>
  </c:if>

  <form method="post" action="${pageContext.request.contextPath}/login">
    <input type="hidden" name="from" value="${from}">
    <label>用户名
      <input type="text" name="username" value="${username}" required autofocus>
    </label>
    <label>密码
      <input type="password" name="password" required>
    </label>
    <button type="submit">登录</button>
  </form>

  <p class="hint">演示账号 admin / admin123<br>密码在库里只存 SHA-256，明文不进数据库也不进日志。</p>
</div>

</body>
</html>
