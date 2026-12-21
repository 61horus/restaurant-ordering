<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>查空桌 · 餐厅点餐预约系统</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 32px; color: #222; }
    h1 { font-size: 20px; margin-bottom: 4px; }
    h2 { font-size: 16px; margin: 26px 0 8px; }
    .sub { color: #666; font-size: 13px; margin: 0 0 18px; }
    table { border-collapse: collapse; }
    th, td { border: 1px solid #ccc; padding: 5px 14px; font-size: 14px; }
    th { background: #f5f5f5; }
    form { background: #fafafa; border: 1px solid #e0e0e0; padding: 14px 16px; display: inline-block; }
    form label { margin-right: 18px; font-size: 14px; }
    input[type=date], input[type=time], input[type=number] { padding: 3px 5px; }
    button { padding: 4px 16px; cursor: pointer; }
    .error { color: #b00020; background: #fdecea; border: 1px solid #f5c6cb; padding: 8px 12px; margin: 14px 0; font-size: 14px; }
    .ok { color: #1b5e20; background: #e8f5e9; border: 1px solid #c8e6c9; padding: 8px 12px; margin: 14px 0; font-size: 14px; }
    .empty { color: #888; font-size: 14px; }
    .tag { display: inline-block; padding: 1px 8px; border-radius: 3px; background: #e8f5e9; color: #2e7d32; font-size: 12px; }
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

<h1>查空桌与预约</h1>
<p class="sub">按日期与时段查询可用桌位。占用中的预约（已订 / 已到店）才会挡住桌位，取消和未到不算。</p>

<c:if test="${not empty message}">
  <div class="${messageOk ? 'ok' : 'error'}">${message}</div>
</c:if>

<form method="get" action="${pageContext.request.contextPath}/tables">
  <label>日期 <input type="date" name="date" value="${dateText}" required></label>
  <label>开始 <input type="time" name="start" value="${startText}" step="1800" required></label>
  <label>结束 <input type="time" name="end" value="${endText}" step="1800" required></label>
  <label>人数 <input type="number" name="partySize" value="${partyText}" min="1" max="20" required></label>
  <button type="submit">查询</button>
</form>

<c:if test="${not empty error}">
  <div class="error">${error}</div>
</c:if>

<c:if test="${not empty queryText}">
  <h2>可用桌位 <span class="tag">${queryText}</span></h2>
  <c:choose>
    <c:when test="${empty available}">
      <p class="empty">这个时段没有可用桌位。</p>
    </c:when>
    <c:otherwise>
      <table>
        <tr><th>桌号</th><th>座位数</th></tr>
        <c:forEach items="${available}" var="t">
          <tr><td>${t.tableNo}</td><td>${t.seatCount}</td></tr>
        </c:forEach>
      </table>
    </c:otherwise>
  </c:choose>
</c:if>

<h2>预约下单</h2>
<p class="sub">开始时间必须是整点或半点；一次预约默认占用 2 小时。</p>
<form method="post" action="${pageContext.request.contextPath}/book">
  <label>顾客
    <select name="customerId" required>
      <c:forEach items="${customers}" var="c">
        <option value="${c.customerId}">${c.name}（${c.phone}）</option>
      </c:forEach>
    </select>
  </label>
  <label>桌号
    <select name="tableId" required>
      <c:forEach items="${empty available ? tables : available}" var="t">
        <option value="${t.tableId}">${t.tableNo}（${t.seatCount} 座）</option>
      </c:forEach>
    </select>
  </label>
  <label>日期 <input type="date" name="date" value="${dateText}" required></label>
  <label>开始 <input type="time" name="start" value="${startText}" step="1800" required></label>
  <label>人数 <input type="number" name="partySize" value="${partyText}" min="1" max="20" required></label>
  <button type="submit">提交预约</button>
</form>

<h2>全部桌位（${tables.size()} 张）</h2>
<table>
  <tr><th>桌号</th><th>座位数</th></tr>
  <c:forEach items="${tables}" var="t">
    <tr><td>${t.tableNo}</td><td>${t.seatCount}</td></tr>
  </c:forEach>
</table>

<h2>当天已有的有效预约</h2>
<c:choose>
  <c:when test="${empty reservations}">
    <p class="empty">这一天还没有有效预约。</p>
  </c:when>
  <c:otherwise>
    <table>
      <tr><th>预约号</th><th>桌号</th><th>顾客</th><th>开始</th><th>结束</th><th>人数</th><th>状态</th></tr>
      <c:forEach items="${reservations}" var="r">
        <tr>
          <td>${r.reservationId}</td>
          <td>${r.tableNo}</td>
          <td>${r.customerName}</td>
          <td>${r.startText}</td>
          <td>${r.endText}</td>
          <td>${r.partySize}</td>
          <td>${r.status}</td>
        </tr>
      </c:forEach>
    </table>
  </c:otherwise>
</c:choose>

</body>
</html>
