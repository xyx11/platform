package com.micro.platform.system.notification;

/**
 * 同步邮件发送出口。出箱调度器依赖它拿到明确的成功/失败结果，
 * 因此不复用 {@code EmailNotificationService} 的 @Async 空返回方法。
 */
public interface EmailSender {

    void sendHtml(String to, String subject, String html) throws Exception;
}
