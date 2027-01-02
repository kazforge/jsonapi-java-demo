package com.kazforge.jsonapi.demo.spring;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WebMvcIntegrationTest {
  private static final String JSON_API = "application/vnd.api+json";
  private final JsonMapper mapper = JsonMapper.builder().build();
  private AnnotationConfigWebApplicationContext context;
  private MockMvc mvc;

  @BeforeEach
  void setup() {
    context = new AnnotationConfigWebApplicationContext();
    context.setServletContext(new MockServletContext());
    context.register(WebMvcConfiguration.class);
    context.refresh();
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @AfterEach
  void close() {
    context.close();
  }

  @Test
  void readsSingleResourceAndCollection() throws Exception {
    JsonNode one =
        body(
            mvc.perform(get("/articles/42").accept(JSON_API))
                .andExpect(status().isOk())
                .andExpect(content().contentType(JSON_API))
                .andExpect(header().string("Vary", "Accept"))
                .andReturn());
    assertEquals("articles", one.at("/data/type").asString());
    assertEquals("42", one.at("/data/id").asString());
    assertEquals("Hello JSON:API", one.at("/data/attributes/title").asString());

    JsonNode many =
        body(
            mvc.perform(get("/articles").accept(JSON_API))
                .andExpect(status().isOk())
                .andExpect(content().contentType(JSON_API))
                .andReturn());
    assertTrue(many.path("data").isArray());
    assertEquals(1, many.path("data").size());
    assertEquals(one.path("data"), many.at("/data/0"));
  }

  @Test
  void bindsCreateDtoWithoutClientId() throws Exception {
    JsonNode created =
        body(
            mvc.perform(
                    post("/articles")
                        .contentType(JSON_API)
                        .accept(JSON_API)
                        .content(
                            """
                            {"data":{"type":"articles","attributes":{"title":"Created without ID"}}}
                            """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/articles/42"))
                .andExpect(header().string("Vary", "Accept"))
                .andExpect(content().contentType(JSON_API))
                .andReturn());
    assertEquals("articles", created.at("/data/type").asString());
    assertEquals("42", created.at("/data/id").asString());
    assertEquals("Created without ID", created.at("/data/attributes/title").asString());
  }

  @Test
  void rejectsClientIdBeforeBindingTheCreateDto() throws Exception {
    // An object cannot bind to the create DTO's String title.
    MvcResult result =
        mvc.perform(
                post("/articles")
                    .contentType(JSON_API)
                    .accept(JSON_API)
                    .content(
                        """
                        {"data":{"type":"articles","id":"client-id","attributes":{"title":{}}}}
                        """))
            .andExpect(status().isForbidden())
            .andReturn();
    JsonNode error = assertError(result, "403");
    assertEquals("CLIENT_GENERATED_ID_NOT_ALLOWED", error.path("code").asString());
    assertEquals("Client-generated IDs are not allowed", error.path("title").asString());
    assertEquals("/data/id", error.at("/source/pointer").asString());
    assertFalse(error.has("detail"));
  }

  @Test
  void followsCreatedArticleLocationWithTheOriginalEncodedPath() throws Exception {
    var created =
        mvc.perform(
                post(URI.create("/publishing/art%69cles?include="))
                    .contextPath("/publishing")
                    .contentType(JSON_API)
                    .accept(JSON_API)
                    .content(
                        """
                        {"data":{"type":"articles","attributes":{"title":"Created"}}}
                        """))
            .andExpect(status().isCreated())
            .andReturn();
    String id = body(created).at("/data/id").asString();
    String location = created.getResponse().getHeader("Location");
    assertEquals("/publishing/art%69cles/" + id, location);
    var fetched =
        mvc.perform(get(URI.create(location)).contextPath("/publishing").accept(JSON_API))
            .andExpect(status().isOk())
            .andReturn();
    assertEquals(id, body(fetched).at("/data/id").asString());
  }

  @Test
  void translatesMalformedInputToSafeProtocolError() throws Exception {
    MvcResult result =
        mvc.perform(
                post("/articles")
                    .contentType(JSON_API)
                    .accept(JSON_API)
                    .content("{private-invalid-input"))
            .andExpect(status().isBadRequest())
            .andReturn();
    assertError(result, "400");
    assertFalse(result.getResponse().getContentAsString().contains("private-invalid-input"));
  }

  @Test
  void leavesOrdinaryMvcReadsAndWritesAlone() throws Exception {
    JsonNode ordinary =
        body(
            mvc.perform(get("/ordinary").queryParam("sort", "").accept("application/json"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(header().doesNotExist("Vary"))
                .andReturn());
    assertEquals("ordinary MVC", ordinary.path("message").asString());
    assertFalse(ordinary.has("data"));
    JsonNode echoed =
        body(
            mvc.perform(
                    post("/ordinary")
                        .contentType("application/json")
                        .accept("application/json")
                        .content("{\"message\":\"ordinary POST\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(header().doesNotExist("Vary"))
                .andReturn());
    assertEquals("ordinary POST", echoed.path("message").asString());
    assertFalse(echoed.has("data"));
  }

  private JsonNode body(MvcResult result) {
    return mapper.readTree(result.getResponse().getContentAsByteArray());
  }

  private JsonNode assertError(MvcResult result, String status) {
    assertEquals(JSON_API, result.getResponse().getContentType());
    JsonNode document = body(result);
    assertFalse(document.has("data"));
    assertTrue(document.path("errors").isArray());
    JsonNode error = document.at("/errors/0");
    assertEquals(status, error.path("status").asString());
    return error;
  }
}
