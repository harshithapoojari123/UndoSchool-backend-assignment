package com.undoschool.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Suggestion;
import co.elastic.clients.json.JsonData;
import com.undoschool.config.ElasticsearchIndexConfig;
import com.undoschool.document.CourseDocument;
import com.undoschool.document.CourseType;
import com.undoschool.service.CourseService;
import com.undoschool.service.dto.CourseSearchResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final CourseService courseService;
    private final ElasticsearchClient elasticsearchClient;

    public SearchController(CourseService courseService, ElasticsearchClient elasticsearchClient) {
        this.courseService = courseService;
        this.elasticsearchClient = elasticsearchClient;
    }

    @GetMapping
    public CourseSearchResponse search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer minAge,
            @RequestParam(required = false) Integer maxAge,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) CourseType type,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            @RequestParam(required = false) ZonedDateTime startDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "upcoming") String sort
    ) {
        return courseService.search(q, minAge, maxAge, category, type, minPrice, maxPrice, startDate, sort, page, size);
    }

    @GetMapping("/suggest")
    public List<String> suggest(@RequestParam String q) throws IOException {
        SearchResponse<JsonData> response = elasticsearchClient.search(search -> search
                        .index(ElasticsearchIndexConfig.COURSE_INDEX)
                        .suggest(suggest -> suggest.suggesters(
                                "title-suggest",
                                suggester -> suggester
                                        .prefix(q)
                                        .completion(completion -> completion
                                                .field("suggest")
                                                .size(10)
                                                .skipDuplicates(true)))),
                JsonData.class);

        Map<String, List<Suggestion<JsonData>>> suggest = response.suggest();
        if (suggest == null || suggest.get("title-suggest") == null) {
            return List.of();
        }

        return suggest.get("title-suggest").stream()
                .flatMap(entry -> entry.isCompletion() ? entry.completion().options().stream() : Stream.empty())
                .map(option -> option.text())
                .distinct()
                .limit(10)
                .toList();
    }
}
