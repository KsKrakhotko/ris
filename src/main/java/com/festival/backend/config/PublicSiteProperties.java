package com.festival.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.public")
public record PublicSiteProperties(
        String supportEmail,
        String feedbackInboxEmail,
        String supportPhone,
        String officeHours,
        String officeAddress,
        String mapEmbedUrl,
        String instagramUrl,
        String telegramUrl) {

    public PublicSiteProperties {
        supportEmail = blankToDefault(supportEmail, "kkrahotko@gmail.com");
        feedbackInboxEmail = blankToDefault(feedbackInboxEmail, supportEmail);
        supportPhone = blankToDefault(supportPhone, "+375 (29) 826-77-73");
        officeHours = blankToDefault(officeHours, "Пн–Пт 10:00–18:00 (МСК)");
        officeAddress = blankToDefault(officeAddress, "Минск, проспект Независимости, 1");
        mapEmbedUrl = blankToDefault(
                mapEmbedUrl,
                "https://maps.google.com/maps?width=100%25&height=600&hl=ru&q=%D0%9C%D0%B8%D0%BD%D1%81%D0%BA%2C%20%D0%BF%D1%80%D0%BE%D1%81%D0%BF%D0%B5%D0%BA%D1%82%20%D0%9D%D0%B5%D0%B7%D0%B0%D0%B2%D0%B8%D1%81%D0%B8%D0%BC%D0%BE%D1%81%D1%82%D0%B8%2C%201&t=&z=15&ie=UTF8&iwloc=B&output=embed");
        instagramUrl = blankToDefault(instagramUrl, "https://www.instagram.com/festivalhub_cp/");
        telegramUrl = blankToDefault(telegramUrl, "https://t.me/festivalhub_cp");
    }

    private static String blankToDefault(String v, String d) {
        if (v == null || v.isBlank()) {
            return d;
        }
        return v.trim();
    }
}
