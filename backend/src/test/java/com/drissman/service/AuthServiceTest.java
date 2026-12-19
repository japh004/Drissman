package com.drissman.service;

import com.drissman.api.dto.AuthResponse;
import com.drissman.api.dto.RegisterRequest;
import com.drissman.domain.entity.User;
import com.drissman.domain.repository.SchoolRepository;
import com.drissman.domain.repository.UserRepository;
import com.drissman.domain.port.IdentityProvider;
import com.drissman.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

        @Mock
        private UserRepository userRepository;

        @Mock
        private SchoolRepository schoolRepository;

        @Mock
        private PasswordEncoder passwordEncoder;

        @Mock
        private JwtTokenProvider jwtTokenProvider;

        @Mock
        private IdentityProvider identityProvider;

        @InjectMocks
        private AuthService authService;

        @Test
        void registerCandidat_shouldSucceed() {
                RegisterRequest request = new RegisterRequest();
                request.setEmail("candidat@example.com");
                request.setPassword("password123");
                request.setFirstName("John");
                request.setLastName("Visitor");
                request.setRole("candidat"); // Lowercase as sent by frontend

                when(userRepository.existsByEmail(request.getEmail())).thenReturn(Mono.just(false));
                when(passwordEncoder.encode(request.getPassword())).thenReturn("encodedPassword");

                User savedUser = User.builder()
                                .id(UUID.randomUUID())
                                .email(request.getEmail())
                                .firstName(request.getFirstName())
                                .lastName(request.getLastName())
                                .role(User.Role.CANDIDAT)
                                .build();

                when(userRepository.save(any(User.class))).thenReturn(Mono.just(savedUser));
                when(jwtTokenProvider.generateToken(any(), any(), any(), any())).thenReturn("mockToken");
                when(identityProvider.synchronize(any(User.class))).thenReturn(Mono.empty());

                Mono<AuthResponse> result = authService.register(request);

                StepVerifier.create(result)
                                .expectNextMatches(response -> response.getToken().equals("mockToken") &&
                                                response.getUser().getRole().equals("CANDIDAT"))
                                .verifyComplete();
        }

        private RegisterRequest superAdminRequest(String secretCode) {
                RegisterRequest request = new RegisterRequest();
                request.setEmail("root@example.com");
                request.setPassword("password123");
                request.setFirstName("Root");
                request.setLastName("Admin");
                request.setRole("SUPER_ADMIN");
                request.setSecretCode(secretCode);
                return request;
        }

        @Test
        void registerSuperAdmin_refusedWhenSecretNotConfigured() {
                // Aucun défaut versionné : secret vide = création désactivée,
                // même si le client envoie un code vide.
                ReflectionTestUtils.setField(authService, "superAdminSecret", "");
                when(userRepository.existsByEmail("root@example.com")).thenReturn(Mono.just(false));

                StepVerifier.create(authService.register(superAdminRequest("")))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException rse
                                                && rse.getStatusCode() == HttpStatus.FORBIDDEN)
                                .verify();
                verify(userRepository, never()).save(any(User.class));
        }

        @Test
        void registerSuperAdmin_refusedWithWrongSecret() {
                ReflectionTestUtils.setField(authService, "superAdminSecret", "le-vrai-secret");
                when(userRepository.existsByEmail("root@example.com")).thenReturn(Mono.just(false));

                StepVerifier.create(authService.register(superAdminRequest("mauvais")))
                                .expectErrorMatches(e -> e instanceof ResponseStatusException rse
                                                && rse.getStatusCode() == HttpStatus.UNAUTHORIZED)
                                .verify();
                verify(userRepository, never()).save(any(User.class));
        }
}
