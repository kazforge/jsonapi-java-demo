package com.kazforge.jsonapi.demo.spring;

import com.kazforge.jsonapi.annotation.JsonApiAttribute;
import com.kazforge.jsonapi.annotation.JsonApiResource;

@JsonApiResource(type = "articles")
public record ArticleCreateRequest(@JsonApiAttribute String title) {}
