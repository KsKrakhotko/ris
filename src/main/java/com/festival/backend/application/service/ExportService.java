package com.festival.backend.application.service;

import com.festival.backend.api.dto.AdminStatsResponse;
import com.festival.backend.api.dto.FestivalResponse;
import com.festival.backend.api.dto.ProgramItemResponse;
import com.festival.backend.infrastructure.export.SimplePdfExporter;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExportService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private final SimplePdfExporter pdfExporter;

    public ExportService(SimplePdfExporter pdfExporter) {
        this.pdfExporter = pdfExporter;
    }

    public byte[] adminStatsPdf(AdminStatsResponse stats) {
        List<String> lines = new ArrayList<>();
        lines.add("Пользователей: " + stats.totalUsers());
        lines.add("Фестивалей: " + stats.totalFestivals());
        lines.add("  Черновики: " + stats.draftFestivals());
        lines.add("  Опубликовано: " + stats.publishedFestivals());
        lines.add("  Активно: " + stats.activeFestivals());
        lines.add("  Завершено: " + stats.completedFestivals());
        lines.add("  Отменено: " + stats.cancelledFestivals());
        lines.add("Заявок: " + stats.totalApplications());
        lines.add("  Ожидают: " + stats.pendingApplications());
        lines.add("  Одобрено: " + stats.approvedApplications());
        lines.add("  Отклонено: " + stats.rejectedApplications());
        lines.add("Пунктов программы: " + stats.totalProgramItems());
        lines.add("Регистраций на программу: " + stats.totalProgramRegistrations());
        lines.add("Отзывов сервиса: " + stats.totalReviews());
        return pdfExporter.build("FestivalHub: статистика администратора", lines);
    }

    public byte[] adminStatsExcel(AdminStatsResponse s) {
        String html = """
                <html><head><meta charset="UTF-8"></head><body>
                <table border="1">
                <tr><th>Метрика</th><th>Значение</th></tr>
                <tr><td>Пользователей</td><td>%d</td></tr>
                <tr><td>Фестивалей</td><td>%d</td></tr>
                <tr><td>Черновики</td><td>%d</td></tr>
                <tr><td>Опубликовано</td><td>%d</td></tr>
                <tr><td>Активно</td><td>%d</td></tr>
                <tr><td>Завершено</td><td>%d</td></tr>
                <tr><td>Отменено</td><td>%d</td></tr>
                <tr><td>Заявок всего</td><td>%d</td></tr>
                <tr><td>Заявок ожидает</td><td>%d</td></tr>
                <tr><td>Заявок одобрено</td><td>%d</td></tr>
                <tr><td>Заявок отклонено</td><td>%d</td></tr>
                <tr><td>Пунктов программы</td><td>%d</td></tr>
                <tr><td>Регистраций на программу</td><td>%d</td></tr>
                <tr><td>Отзывов сервиса</td><td>%d</td></tr>
                </table></body></html>
                """.formatted(
                s.totalUsers(),
                s.totalFestivals(),
                s.draftFestivals(),
                s.publishedFestivals(),
                s.activeFestivals(),
                s.completedFestivals(),
                s.cancelledFestivals(),
                s.totalApplications(),
                s.pendingApplications(),
                s.approvedApplications(),
                s.rejectedApplications(),
                s.totalProgramItems(),
                s.totalProgramRegistrations(),
                s.totalReviews());
        return html.getBytes(StandardCharsets.UTF_8);
    }

    public byte[] festivalProgramPdf(FestivalResponse festival, List<ProgramItemResponse> items) {
        List<String> lines = new ArrayList<>();
        lines.add("Фестиваль: " + festival.name());
        lines.add("Период: " + festival.startDate() + " - " + festival.endDate());
        lines.add("Локация: " + festival.location());
        lines.add("Статус: " + festival.status());
        lines.add("----------------------------------------");
        if (items.isEmpty()) {
            lines.add("Программа пока не заполнена.");
        } else {
            int i = 1;
            for (ProgramItemResponse p : items) {
                lines.add(i++ + ". " + p.title());
                lines.add("   " + DTF.format(p.startsAt()) + " - " + DTF.format(p.endsAt()));
                lines.add("   Место: " + p.venue());
                lines.add("   Мест: " + p.registeredCount() + "/" + p.capacity());
                if (p.description() != null && !p.description().isBlank()) {
                    lines.add("   " + p.description().trim());
                }
            }
        }
        return pdfExporter.build("Программа фестиваля", lines);
    }
}
