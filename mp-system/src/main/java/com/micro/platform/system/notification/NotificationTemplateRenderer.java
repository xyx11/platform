package com.micro.platform.system.notification;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量模板渲染：只支持 {@code ${name}} 占位符，不做表达式求值。
 *
 * <p>变量缺失时替换为空串，避免把 {@code ${...}} 原样发给用户；邮件渠道对变量做 HTML 转义。</p>
 */
@Component
public class NotificationTemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Za-z0-9_.]+)}");

    public String render(String template, Map<String, ?> variables, boolean htmlEscape) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = variables == null ? null : variables.get(key);
            String text = value == null ? "" : String.valueOf(value);
            if (htmlEscape) {
                text = HtmlUtils.htmlEscape(text);
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(text));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
