package org.example.notifyplatform.services.webhooks;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/webhooks")
public class WebhooksController {
  private static final Logger log = LoggerFactory.getLogger(WebhooksController.class);

  private final HmacVerifier verifier;
  private final ProviderSecretService secrets;
  private final WebhookEventParser parser;
  private final NotificationStatusService statusService;

  public WebhooksController(HmacVerifier verifier,
                            ProviderSecretService secrets,
                            WebhookEventParser parser,
                            NotificationStatusService statusService) {
    this.verifier = verifier;
    this.secrets = secrets;
    this.parser = parser;
    this.statusService = statusService;
  }

  @PostMapping("/{channel}/{tenantId}")
  public ResponseEntity<String> handle(
          @PathVariable String channel,
          @PathVariable String tenantId,
          @RequestHeader(value = "X-Signature", required = false) String signature,
          @RequestBody String body) throws Exception {

    String secret = secrets.getSecret(tenantId, channel);
    if (!verifier.verify(secret, body, signature)) {
      return ResponseEntity.status(401).body("{\"error\":\"InvalidSignature\"}");
    }

    List<WebhookEventParser.ParsedEvent> events = parser.parse(body);
    if (events.isEmpty()) {
      return ResponseEntity.badRequest().body("{\"error\":\"NoEvents\",\"message\":\"No id/status fields found\"}");
    }

    statusService.applyEvents(tenantId, channel.toUpperCase(), events);
    return ResponseEntity.ok("{\"ok\":true}");
  }
}
