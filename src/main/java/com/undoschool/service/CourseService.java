package com.undoschool.service;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.json.JsonData;
import com.undoschool.document.CourseDocument;
import com.undoschool.document.CourseType;
import com.undoschool.service.dto.CourseSearchResponse;
import com.undoschool.service.dto.CourseSummary;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class CourseService {

    private final ElasticsearchOperations operations;

    public CourseService(ElasticsearchOperations operations) {
        this.operations = operations;
    }

    public CourseSearchResponse search(
            String q,
            Integer minAge,
            Integer maxAge,
            String category,
            CourseType type,
            Double minPrice,
            Double maxPrice,
            ZonedDateTime startDate,
            String sort,
            int page,
            int size
    ) {
        Query query = buildQuery(q, minAge, maxAge, category, type, minPrice, maxPrice, startDate);

        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(query)
                .withPageable(PageRequest.of(page, size))
                .withSort(resolveSort(sort))
                .build();

        SearchHits<CourseDocument> hits = operations.search(nativeQuery, CourseDocument.class);
        List<CourseSummary> courses = hits.getSearchHits().stream()
                .map(SearchHit::getContent)
                .map(this::toSummary)
                .toList();

        return new CourseSearchResponse(hits.getTotalHits(), courses);
    }

    private Query buildQuery(
            String q,
            Integer minAge,
            Integer maxAge,
            String category,
            CourseType type,
            Double minPrice,
            Double maxPrice,
            ZonedDateTime startDate
    ) {
        List<Query> must = new ArrayList<>();
        List<Query> filter = new ArrayList<>();

        if (StringUtils.hasText(q)) {
            must.add(Query.of(query -> query.multiMatch(multi -> multi
                    .query(q)
                    .fields("title", "description")
                    .fuzziness("AUTO"))));
        } else {
            must.add(Query.of(query -> query.matchAll(matchAll -> matchAll)));
        }

        if (minAge != null) {
            filter.add(Query.of(query -> query.range(range -> range
                    .field("maxAge")
                    .gte(JsonData.of(minAge)))));
        }

        if (maxAge != null) {
            filter.add(Query.of(query -> query.range(range -> range
                    .field("minAge")
                    .lte(JsonData.of(maxAge)))));
        }

        if (minPrice != null) {
            filter.add(Query.of(query -> query.range(range -> range
                    .field("price")
                    .gte(JsonData.of(minPrice)))));
        }

        if (maxPrice != null) {
            filter.add(Query.of(query -> query.range(range -> range
                    .field("price")
                    .lte(JsonData.of(maxPrice)))));
        }

        if (StringUtils.hasText(category)) {
            filter.add(Query.of(query -> query.term(term -> term
                    .field("category")
                    .value(category))));
        }

        if (type != null) {
            filter.add(Query.of(query -> query.term(term -> term
                    .field("type")
                    .value(type.name()))));
        }

        if (startDate != null) {
            filter.add(Query.of(query -> query.range(range -> range
                    .field("nextSessionDate")
                    .gte(JsonData.of(startDate.toString())))));
        }

        return Query.of(query -> query.bool(bool -> bool.must(must).filter(filter)));
    }

    private Sort resolveSort(String sort) {
        if (!StringUtils.hasText(sort) || "upcoming".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.asc("nextSessionDate"));
        }

        String normalized = sort.toLowerCase(Locale.ROOT);
        if ("priceasc".equals(normalized)) {
            return Sort.by(Sort.Order.asc("price"), Sort.Order.asc("nextSessionDate"));
        }
        if ("pricedesc".equals(normalized)) {
            return Sort.by(Sort.Order.desc("price"), Sort.Order.asc("nextSessionDate"));
        }
        return Sort.by(Sort.Order.asc("nextSessionDate"));
    }

    private CourseSummary toSummary(CourseDocument document) {
        return new CourseSummary(
                document.getId(),
                document.getTitle(),
                document.getCategory(),
                document.getPrice(),
                document.getNextSessionDate()
        );
    }
}
