package dev.riverbank.cards.client;

import java.util.List;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "accounts", url = "${accounts.url:http://accounts:8080}")
public interface AccountsClient {
    @GetMapping("/api/accounts")
    List<AccountSummary> list(@RequestHeader("Authorization") String bearer);
}
