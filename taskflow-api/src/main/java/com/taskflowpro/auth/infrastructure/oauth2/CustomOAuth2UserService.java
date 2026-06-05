package com.taskflowpro.auth.infrastructure.oauth2;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepositoryPort userRepository;
    private final EmailServicePort emailService;

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = super.loadUser(userRequest);

        String provider = userRequest.getClientRegistration().getRegistrationId();
        String providerId = oauthUser.getName();
        String email = oauthUser.getAttribute("email");
        String name = oauthUser.getAttribute("name");
        String picture = oauthUser.getAttribute("picture");

        if (email == null) {
            throw new OAuth2AuthenticationException("Email não disponível via OAuth2");
        }

        String[] nameParts = splitName(name);
        String normalizedEmail = email.toLowerCase().trim();

        userRepository.findByEmailNormalized(normalizedEmail).ifPresentOrElse(
            existing -> {
                if (existing.getProviderId() == null) {
                    existing.setProvider(provider);
                    existing.setProviderId(providerId);
                    if (existing.getAvatarUrl() == null && picture != null) {
                        existing.setAvatarUrl(picture);
                    }
                    existing.setStatus(UserStatus.ACTIVE);
                    userRepository.save(existing);
                }
                log.debug("OAuth2 login existente: userId={} provider={}", existing.getId(), provider);
            },
            () -> {
                User newUser = User.builder()
                    .email(email)
                    .emailNormalized(normalizedEmail)
                    .firstName(nameParts[0])
                    .lastName(nameParts[1])
                    .avatarUrl(picture)
                    .provider(provider)
                    .providerId(providerId)
                    .status(UserStatus.ACTIVE)
                    .emailVerifiedAt(Instant.now())
                    .build();
                userRepository.save(newUser);
                emailService.sendWelcome(email, nameParts[0]);
                log.info("Novo usuário via OAuth2: email={} provider={}", normalizedEmail, provider);
            }
        );

        return oauthUser;
    }

    private String[] splitName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return new String[]{"Usuário", ""};
        }
        int space = fullName.indexOf(' ');
        if (space < 0) {
            return new String[]{fullName, ""};
        }
        return new String[]{fullName.substring(0, space), fullName.substring(space + 1)};
    }
}
