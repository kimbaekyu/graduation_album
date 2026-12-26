package com.elementaryschool.graduation_album.security.oauth;

import java.util.Map;
import java.util.Objects;

public final class GoogleOAuth2UserInfo implements OAuth2UserInfo {

    private final Map<String, Object> attributes;

    public GoogleOAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = Objects.requireNonNull(attributes, "attributes must not be null");
    }

    @Override
    public String getProviderId() {
        return OAuth2AttributeUtils.identifier(attributes.get("sub"));
    }

    @Override
    public String getEmail() {
        return OAuth2AttributeUtils.text(attributes.get("email"));
    }

    @Override
    public String getName() {
        return OAuth2AttributeUtils.text(attributes.get("name"));
    }

    @Override
    public String getProfileImageUrl() {
        return OAuth2AttributeUtils.text(attributes.get("picture"));
    }
}
