package com.elementaryschool.graduation_album.security.oauth;

import java.util.Map;
import java.util.Objects;

public final class KakaoOAuth2UserInfo implements OAuth2UserInfo {

    private final Map<String, Object> attributes;

    public KakaoOAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = Objects.requireNonNull(attributes, "attributes must not be null");
    }

    @Override
    public String getProviderId() {
        return OAuth2AttributeUtils.identifier(attributes.get("id"));
    }

    @Override
    public String getEmail() {
        return OAuth2AttributeUtils.text(account().get("email"));
    }

    @Override
    public String getName() {
        String nickname = OAuth2AttributeUtils.text(profile().get("nickname"));
        if (nickname != null) {
            return nickname;
        }
        return OAuth2AttributeUtils.text(
                OAuth2AttributeUtils.map(attributes.get("properties")).get("nickname"));
    }

    @Override
    public String getProfileImageUrl() {
        String profileImageUrl = OAuth2AttributeUtils.text(profile().get("profile_image_url"));
        if (profileImageUrl != null) {
            return profileImageUrl;
        }
        return OAuth2AttributeUtils.text(
                OAuth2AttributeUtils.map(attributes.get("properties")).get("profile_image"));
    }

    private Map<String, Object> account() {
        return OAuth2AttributeUtils.map(attributes.get("kakao_account"));
    }

    private Map<String, Object> profile() {
        return OAuth2AttributeUtils.map(account().get("profile"));
    }
}
