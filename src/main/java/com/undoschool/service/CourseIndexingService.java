package com.undoschool.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.undoschool.config.ElasticsearchIndexConfig;
import com.undoschool.document.CourseDocument;
import com.undoschool.repository.CourseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class CourseIndexingService implements CommandLineRunner {

    private static final String INDEX_NAME = ElasticsearchIndexConfig.COURSE_INDEX;

    private final CourseRepository repository;
    private final ObjectMapper objectMapper;
    private final ElasticsearchClient elasticsearchClient;
    private final boolean bootstrapEnabled;

    public CourseIndexingService(
            CourseRepository repository,
            ObjectMapper objectMapper,
            ElasticsearchClient elasticsearchClient,
            @Value("${app.bootstrap.enabled:true}") boolean bootstrapEnabled
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.elasticsearchClient = elasticsearchClient;
        this.bootstrapEnabled = bootstrapEnabled;
    }

    @Override
    public void run(String... args) throws Exception {
        if (!bootstrapEnabled) {
            return;
        }

        try (InputStream inputStream = new ClassPathResource("sample-courses.json").getInputStream()) {
            recreateCoursesIndex();

            CourseDocument[] parsed = objectMapper.readValue(inputStream, CourseDocument[].class);
            List<CourseDocument> courses = Arrays.stream(parsed)
                    .map(this::attachSuggestField)
                    .toList();

            repository.saveAll(courses);
            System.out.println("Indexed " + courses.size() + " sample courses into Elasticsearch.");
        }
    }

    private void recreateCoursesIndex() throws Exception {
        boolean indexExists = elasticsearchClient.indices()
                .exists(exists -> exists.index(INDEX_NAME))
                .value();

        if (indexExists) {
            elasticsearchClient.indices().delete(delete -> delete.index(INDEX_NAME));
        }

        elasticsearchClient.indices().create(create -> create
                .index(INDEX_NAME)
                .mappings(mapping -> mapping
                        .properties("id", property -> property.keyword(keyword -> keyword))
                        .properties("title", property -> property.text(text -> text))
                        .properties("description", property -> property.text(text -> text))
                        .properties("category", property -> property.keyword(keyword -> keyword))
                        .properties("type", property -> property.keyword(keyword -> keyword))
                        .properties("gradeRange", property -> property.keyword(keyword -> keyword))
                        .properties("minAge", property -> property.integer(integer -> integer))
                        .properties("maxAge", property -> property.integer(integer -> integer))
                        .properties("price", property -> property.double_(number -> number))
                        .properties("nextSessionDate", property -> property.date(date -> date))
                        .properties("suggest", property -> property.completion(completion -> completion))));
    }

    private CourseDocument attachSuggestField(CourseDocument course) {
        course.setSuggest(Map.of("input", List.of(course.getTitle())));
        return course;
    }
}
