package com.elementaryschool.graduation_album.security.oauth;

import java.util.Map;
import java.util.Objects;

public final class NaverOAuth2UserInfo implements OAuth2UserInfo {

    private final Map<String, Object> attributes;

    public NaverOAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = Objects.requireNonNull(attributes, "attributes must not be null");
    }

    @Override
    public String getProviderId() {
        return OAuth2AttributeUtils.identifier(response().get("id"));
    }

    @Override
    public String getEmail() {
        return OAuth2AttributeUtils.text(response().get("email"));
    }

    @Override
    public String getName() {
        String name = OAuth2AttributeUtils.text(response().get("name"));
        return name != null ? name : OAuth2AttributeUtils.text(response().get("nickname"));
    }

    @Override
    public String getProfileImageUrl() {
        return OAuth2AttributeUtils.text(response().get("profile_image"));
    }

    private Map<String, Object> response() {
        return OAuth2AttributeUtils.map(attributes.get("response"));
    }
}
