package com.kazforge.jsonapi.demo.spring;

import com.kazforge.jsonapi.spring.webmvc.JsonApiEndpoint;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/** Stateless example; real applications own persistence and identifier allocation. */
@RestController
@JsonApiEndpoint
public final class ArticleController {
  @GetMapping("/articles/42")
  public Article one() {
    return new Article("42", "Hello JSON:API");
  }

  @GetMapping("/articles")
  public List<Article> many() {
    return List.of(one());
  }

  @PostMapping("/articles")
  @JsonApiEndpoint(allowClientGeneratedIds = false)
  public ResponseEntity<Article> create(
      @RequestBody ArticleCreateRequest input, HttpServletRequest request) {
    Article article = new Article("42", input.title());
    URI location =
        UriComponentsBuilder.fromPath(request.getRequestURI())
            .pathSegment(article.id())
            .build(true)
            .toUri();
    return ResponseEntity.created(location).body(article);
  }
}
