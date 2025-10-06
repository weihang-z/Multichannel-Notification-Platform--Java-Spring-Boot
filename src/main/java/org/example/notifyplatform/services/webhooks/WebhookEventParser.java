package org.example.notifyplatform.services.webhooks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class WebhookEventParser {

  private final ObjectMapper mapper;

  public WebhookEventParser(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  public List<ParsedEvent> parse(String rawJson) throws Exception {
    JsonNode root = mapper.readTree(rawJson);
    List<ParsedEvent> out = new ArrayList<>();
    if (root.isArray()) {
      for (JsonNode n : root) addIfPresent(out, n);
    } else if (root.isObject()) {
      addIfPresent(out, root);
    }
    return out;
  }

  private void addIfPresent(List<ParsedEvent> out, JsonNode n) {
    String id = text(n, "id");
    if (id == null) id = text(n, "notificationId");
    if (id == null) id = text(n.path("data"), "id");
    String status = text(n, "status");
    if (status == null) status = text(n, "event");
    if (status == null) status = text(n.path("data"), "status");
    if (id != null && status != null) {
      out.add(new ParsedEvent(id, status, n.toString()));
    }
  }

  private static String text(JsonNode node, String field) {
    if (node == null || node.isMissingNode()) return null;
    JsonNode v = node.get(field);
    return v == null || v.isNull() ? null : v.asText();
  }

  public record ParsedEvent(String notificationId, String status, String raw) {}
}
