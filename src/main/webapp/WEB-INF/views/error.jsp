<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>出错了 · 餐厅点餐预约系统</title>
  <style>
    body { font-family: "Microsoft YaHei", Arial, sans-serif; margin: 60px; color: #222; }
    h1 { font-size: 20px; }
    .code { font-size: 46px; color: #b00020; margin: 0; }
    .box { border: 1px solid #e0e0e0; background: #fafafa; padding: 14px 18px; margin-top: 18px; font-size: 13px; color: #555; }
    a { color: #1565c0; }
  </style>
</head>
<body>

<p class="code">${pageContext.errorData.statusCode}</p>
<h1>请求没被处理</h1>

<div class="box">
  状态码：${pageContext.errorData.statusCode}<br>
  请求地址：${pageContext.errorData.requestURI}<br>
  原因：${pageContext.errorData.throwable != null ? pageContext.errorData.throwable.message : '无'}
</div>

<p style="margin-top:22px;font-size:14px">
  <a href="${pageContext.request.contextPath}/">回首页</a> ·
  如果这是 500，去看 Tomcat 日志里的堆栈，别只看这一页。
</p>

</body>
</html>
