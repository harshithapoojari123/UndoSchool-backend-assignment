package com.undoschool.service.dto;

import java.time.ZonedDateTime;

public record CourseSummary(
        String id,
        String title,
        String category,
        Double price,
        ZonedDateTime nextSessionDate
) {
}
