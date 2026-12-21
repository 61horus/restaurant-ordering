<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>开单点菜 · 餐厅点餐预约系统</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 32px; color: #222; }
    h1 { font-size: 20px; margin-bottom: 4px; }
    h2 { font-size: 16px; margin: 26px 0 8px; }
    .sub { color: #666; font-size: 13px; margin: 0 0 16px; }
    table { border-collapse: collapse; }
    th, td { border: 1px solid #ccc; padding: 5px 14px; font-size: 14px; }
    th { background: #f5f5f5; }
    td.num { text-align: right; }
    form { background: #fafafa; border: 1px solid #e0e0e0; padding: 14px 16px; display: inline-block; margin-top: 8px; }
    form label { margin-right: 14px; font-size: 14px; }
    select, input[type=number] { padding: 3px 5px; }
    button { padding: 4px 16px; cursor: pointer; }
    .error { color: #b00020; background: #fdecea; border: 1px solid #f5c6cb; padding: 8px 12px; margin: 14px 0; font-size: 14px; }
    .ok { color: #1b5e20; background: #e8f5e9; border: 1px solid #c8e6c9; padding: 8px 12px; margin: 14px 0; font-size: 14px; }
    .total { font-size: 16px; margin-top: 14px; }
    .total b { color: #b00020; }
    .tag { display: inline-block; padding: 1px 8px; border-radius: 3px; font-size: 12px; background: #e3f2fd; color: #1565c0; }
    .tag.paid { background: #e8f5e9; color: #2e7d32; }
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

<h1>开单点菜</h1>

<c:if test="${not empty message}">
  <div class="${messageOk ? 'ok' : 'error'}">${message}</div>
</c:if>
<c:if test="${not empty error}">
  <div class="error">${error}</div>
</c:if>

<c:choose>
  <%-- ① 还没有订单：给一个开单入口 --%>
  <c:when test="${empty detail}">
    <p class="sub">选一张桌开单。一桌同时只允许一张进行中的订单，重复开单会直接返回原来那张。</p>
    <form method="post" action="${pageContext.request.contextPath}/order/open">
      <label>桌号
        <select name="tableId" required>
          <c:forEach items="${tables}" var="t">
            <option value="${t.tableId}" ${not empty table and table.tableId == t.tableId ? 'selected' : ''}>${t.tableNo}（${t.seatCount} 座）</option>
          </c:forEach>
        </select>
      </label>
      <button type="submit">开单</button>
    </form>
  </c:when>

  <%-- ② 有订单：显示明细、加菜、结账 --%>
  <c:otherwise>
    <p class="sub">
      订单 <b>${detail.orderId}</b> ·
      桌号 ${detail.tableNo} ·
      开单时间 ${detail.orderTimeText} ·
      状态 <span class="tag ${detail.isPaid ? 'paid' : ''}">${detail.status}</span>
    </p>

    <h2>已点菜品（${detail.itemKinds} 种）</h2>
    <c:choose>
      <c:when test="${empty detail.items}">
        <p class="sub">还没点菜。</p>
      </c:when>
      <c:otherwise>
        <table>
          <tr><th>菜品</th><th>数量</th><th>快照单价</th><th>行金额</th></tr>
          <c:forEach items="${detail.items}" var="i">
            <tr>
              <td>${i.itemName}</td>
              <td class="num">${i.quantity}</td>
              <td class="num">${i.unitPrice}</td>
              <td class="num">${i.lineTotal}</td>
            </tr>
          </c:forEach>
        </table>
      </c:otherwise>
    </c:choose>

    <p class="total">合计：<b>${detail.totalAmount}</b> 元</p>

    <c:if test="${detail.open}">
      <h2>加菜</h2>
      <form method="post" action="${pageContext.request.contextPath}/order/add">
        <input type="hidden" name="orderId" value="${detail.orderId}">
        <label>菜品
          <select name="menuItemId" required>
            <c:forEach items="${menuItems}" var="m">
              <option value="${m.menuItemId}" ${m.isAvailable ? '' : 'disabled'}>${m.categoryName} · ${m.itemName}（${m.price} 元）${m.isAvailable ? '' : ' — 已停售'}</option>
            </c:forEach>
          </select>
        </label>
        <label>数量 <input type="number" name="quantity" value="1" min="1" max="99"></label>
        <button type="submit">加入订单</button>
      </form>

      <h2>结账</h2>
      <form method="post" action="${pageContext.request.contextPath}/order/checkout">
        <input type="hidden" name="orderId" value="${detail.orderId}">
        应收 <b>${detail.totalAmount}</b> 元 <button type="submit">确认结账</button>
      </form>
      <p class="sub">结账后订单冻结：不能再加菜，金额不再变化。</p>
    </c:if>

    <c:if test="${!detail.open}">
      <p class="sub">该订单已结账，不能加菜。金额以这里的快照单价为准，之后改菜价不影响它。</p>
    </c:if>
  </c:otherwise>
</c:choose>

</body>
</html>
