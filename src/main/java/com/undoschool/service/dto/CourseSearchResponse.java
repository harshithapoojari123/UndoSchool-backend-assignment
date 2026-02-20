package com.undoschool.service.dto;

import java.util.List;

public record CourseSearchResponse(
        long total,
        List<CourseSummary> courses
) {
}
