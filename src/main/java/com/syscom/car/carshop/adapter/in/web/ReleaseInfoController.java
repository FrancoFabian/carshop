package com.syscom.car.carshop.adapter.in.web;

import com.syscom.car.carshop.config.ReleaseProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/cart/release", "/api/release"})
public class ReleaseInfoController {

    private static final String CART_FIX_REVISION = "cart-entity-manager-flush-v2";

    private final ReleaseProperties releaseProperties;

    public ReleaseInfoController(ReleaseProperties releaseProperties) {
        this.releaseProperties = releaseProperties;
    }

    @GetMapping
    public ReleaseInfoResponse getReleaseInfo() {
        return new ReleaseInfoResponse(
                "carshop",
                releaseProperties.getChannel(),
                releaseProperties.getVersion(),
                releaseProperties.getCommit(),
                releaseProperties.getBuiltAt(),
                releaseProperties.getSource(),
                CART_FIX_REVISION,
                true);
    }

    public record ReleaseInfoResponse(
            String service,
            String channel,
            String version,
            String commit,
            String builtAt,
            String source,
            String cartFixRevision,
            boolean quantityUpdateFixEnabled) {
    }
}
