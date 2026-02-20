package com.undoschool.repository;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import com.undoschool.document.CourseDocument;

public interface CourseRepository extends ElasticsearchRepository<CourseDocument, String> {
}