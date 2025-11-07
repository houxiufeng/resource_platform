<%@page import="com.qunar.flight.qmonitor.QMonitor"%>
<%@page import="java.util.Map.Entry"%>
<%@page contentType="text/plain;charset=UTF-8" language="java" %>
<%
for (Entry<String, Object> entry : QMonitor.getValues().entrySet()) {
	String name = entry.getKey();
	Object value = entry.getValue();
	out.append(name + "=" + value + "\n");
}
%>