<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>菜品维护 · 餐厅点餐预约系统</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 32px; color: #222; }
    h1 { font-size: 20px; margin-bottom: 4px; }
    .sub { color: #666; font-size: 13px; margin: 0 0 16px; }
    table { border-collapse: collapse; }
    th, td { border: 1px solid #ccc; padding: 5px 14px; font-size: 14px; }
    th { background: #f5f5f5; }
    td.num { text-align: right; }
    button { padding: 3px 12px; cursor: pointer; font-size: 13px; }
    .ok { color: #1b5e20; background: #e8f5e9; border: 1px solid #c8e6c9; padding: 8px 12px; margin: 14px 0; font-size: 14px; }
    .off { color: #999; }
    .nav { border-bottom: 1px solid #e0e0e0; padding-bottom: 10px; margin-bottom: 20px; font-size: 14px; }
    .nav a { margin-right: 16px; text-decoration: none; color: #1565c0; }
    .nav .who { float: right; color: #666; }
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

<h1>菜品维护</h1>
<p class="sub">只做上架 / 停售。停售影响新订单，已开的订单按快照价继续算，不受影响。</p>

<c:if test="${not empty message}">
  <div class="ok">${message}</div>
</c:if>

<table>
  <tr><th>分类</th><th>菜品</th><th>当前售价</th><th>状态</th><th>操作</th></tr>
  <c:forEach items="${menuItems}" var="m">
    <tr class="${m.isAvailable ? '' : 'off'}">
      <td>${m.categoryName}</td>
      <td>${m.itemName}</td>
      <td class="num">${m.price}</td>
      <td>${m.isAvailable ? '在售' : '已停售'}</td>
      <td>
        <form method="post" action="${pageContext.request.contextPath}/menu/availability" style="margin:0">
          <input type="hidden" name="menuItemId" value="${m.menuItemId}">
          <input type="hidden" name="available" value="${m.isAvailable ? 'false' : 'true'}">
          <button type="submit">${m.isAvailable ? '停售' : '恢复上架'}</button>
        </form>
      </td>
    </tr>
  </c:forEach>
</table>

</body>
</html>
