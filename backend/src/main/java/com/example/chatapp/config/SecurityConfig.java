package com.example.chatapp.config;

import com.example.chatapp.service.AdminDetailsServiceImpl;
import com.example.chatapp.service.UserDetailsServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Autowired
    @Qualifier("userDetailsServiceImpl")
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    @Qualifier("adminDetailsServiceImpl")
    private AdminDetailsServiceImpl adminDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth

                        // OPTIONS preflight isteklerini her zaman izin ver
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // ✅ Public auth endpointleri
                        .requestMatchers("/user/login", "/user/register").permitAll()
                        .requestMatchers("/admin/login", "/admin/register").permitAll()

                        // ✅ WebSocket — SockJS tüm transport path'leri dahil
                        .requestMatchers(
                                "/ws/**",
                                "/ws/info",
                                "/ws/websocket",
                                "/ws/*/websocket",
                                "/ws/*/xhr_streaming",
                                "/ws/*/xhr_streaming/**",
                                "/ws/*/xhr",
                                "/ws/*/xhr/**",
                                "/ws/*/eventsource",
                                "/ws/*/htmlfile",
                                "/ws/*/jsonp",
                                "/ws/*/jsonp_send"
                        ).permitAll()

                        // ✅ Dosya erişimi
                        .requestMatchers("/user/images/**", "/uploads/**").permitAll()
                        .requestMatchers("/resources/**", "/static/**", "/images/**").permitAll()

                        // ✅ Diğer public endpointler
                        .requestMatchers("/api/users/fix-profile-images").permitAll()
                        .requestMatchers("/user/users/search").permitAll()

                        // ✅ Hata sayfasına izin ver (Gerçek hatayı görebilmek için)
                        .requestMatchers("/error").permitAll()

                        // Geri kalan her şey authentication gerektirir
                        .anyRequest().authenticated()
                )
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // ✅ allowedOrigins yerine allowedOriginPatterns — credentials ile uyumlu
        config.setAllowedOriginPatterns(Arrays.asList(
                "https://zekicalikoglu.info",
                "https://*.zekicalikoglu.info",
                "http://localhost:3000"
        ));

        config.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"
        ));

        config.addAllowedHeader("*");

        // ✅ WebSocket handshake için Upgrade ve Connection header'larını da aç
        config.setExposedHeaders(Arrays.asList(
                "Authorization",
                "Upgrade",
                "Connection"
        ));

        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public WebMvcConfigurer securityResourceConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations("file:uploads/");
                registry.addResourceHandler("/user/images/**")
                        .addResourceLocations("file:uploads/images/");
            }
        };
    }
}